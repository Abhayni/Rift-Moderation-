package com.example.notifications

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.text.TextUtils
import com.example.data.db.NotificationHistoryEntity
import com.example.data.db.ObsidianDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

data class NotificationActionItem(
    val index: Int,
    val title: String,
    val hasRemoteInput: Boolean = false,
    val remoteInputLabel: String? = null
)

data class LiveSystemNotification(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val body: String,
    val postTimeMs: Long,
    val isOngoing: Boolean,
    val isClearable: Boolean,
    val groupKey: String,
    val contentIntent: PendingIntent? = null,
    val actions: List<NotificationActionItem> = emptyList(),
    val priority: Int = 0,
    val importance: Int = 3,
    val category: String? = null,
    val isGroupSummary: Boolean = false,
    val subText: String? = null
)

object NotificationMirrorHub {
    private var serviceRef: ObsidianNotificationListenerService? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val rawActionsByKey = ConcurrentHashMap<String, List<Notification.Action>>()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _activeNotifications = MutableStateFlow<List<LiveSystemNotification>>(emptyList())
    val activeNotifications: StateFlow<List<LiveSystemNotification>> = _activeNotifications.asStateFlow()

    fun isListenerEnabled(context: Context): Boolean {
        val pkgName = context.packageName
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
        val names = flat.split(":")
        val target = ComponentName(pkgName, ObsidianNotificationListenerService::class.java.name).flattenToString()
        return names.any { TextUtils.equals(it, target) || it.contains(pkgName) }
    }

    fun openNotificationListenerSettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    internal fun attach(service: ObsidianNotificationListenerService) {
        serviceRef = service
        _isConnected.value = true
        syncFromService(service)
    }

    internal fun detach(service: ObsidianNotificationListenerService) {
        if (serviceRef === service) {
            serviceRef = null
            _isConnected.value = false
            rawActionsByKey.clear()
        }
    }

    internal fun onPosted(service: ObsidianNotificationListenerService, sbn: StatusBarNotification?) {
        syncFromService(service)
        if (sbn != null) {
            val mapped = sbn.toLiveItem(service) ?: return
            if (!mapped.isOngoing && !mapped.isGroupSummary) {
                scope.launch {
                    runCatching {
                        ObsidianDatabase.getInstance(service.applicationContext).obsidianDao()
                            .upsertNotificationHistory(
                                NotificationHistoryEntity(
                                    id = "${mapped.key}_${mapped.postTimeMs}",
                                    packageName = mapped.packageName,
                                    appLabel = mapped.appLabel,
                                    title = mapped.title,
                                    body = mapped.body,
                                    postTimeMs = mapped.postTimeMs
                                )
                            )
                    }
                }
            }
        }
    }

    internal fun onRemoved(service: ObsidianNotificationListenerService) {
        syncFromService(service)
    }

    fun refreshNow() {
        serviceRef?.let { syncFromService(it) }
    }

    fun dismissSingle(key: String) {
        val service = serviceRef ?: return
        runCatching { service.cancelNotification(key) }
    }

    fun dismissAllClearable() {
        val service = serviceRef ?: return
        runCatching { service.cancelAllNotifications() }
    }

    fun openNotification(item: LiveSystemNotification): Boolean {
        return runCatching {
            val pi = item.contentIntent
            if (pi != null) {
                pi.send()
                true
            } else {
                val svc = serviceRef ?: return false
                val launch = svc.packageManager.getLaunchIntentForPackage(item.packageName) ?: return false
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                svc.startActivity(launch)
                true
            }
        }.getOrDefault(false)
    }

    fun triggerAction(key: String, actionIndex: Int, replyText: String? = null): Boolean {
        val svc = serviceRef ?: return false
        val action = rawActionsByKey[key]?.getOrNull(actionIndex) ?: return false
        val pendingIntent = action.actionIntent ?: return false
        return runCatching {
            val remoteInputs = action.remoteInputs
            if (!remoteInputs.isNullOrEmpty() && !replyText.isNullOrBlank()) {
                val fillIn = Intent()
                val bundle = Bundle().apply {
                    remoteInputs.forEach { ri ->
                        putCharSequence(ri.resultKey, replyText)
                    }
                }
                RemoteInput.addResultsToIntent(remoteInputs, fillIn, bundle)
                pendingIntent.send(svc, 0, fillIn)
            } else {
                pendingIntent.send()
            }
            true
        }.getOrDefault(false)
    }

    private fun syncFromService(service: ObsidianNotificationListenerService) {
        val rankingMap = runCatching { service.currentRanking }.getOrNull()
        val rawList = runCatching {
            service.activeNotifications?.toList().orEmpty()
        }.getOrDefault(emptyList())

        val mapped = rawList.mapNotNull { sbn ->
            val rankOut = NotificationListenerService.Ranking()
            val hasRank = rankingMap?.getRanking(sbn.key, rankOut) == true
            val importance = if (hasRank && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                rankOut.importance
            } else {
                3
            }
            sbn.toLiveItem(service, importance)
        }

        // Rebuild action map cleanly to prevent stale PendingIntent references
        val activeKeys = mapped.mapTo(HashSet()) { it.key }
        rawActionsByKey.keys.retainAll(activeKeys)

        val sorted = mapped.sortedWith(
            compareByDescending<LiveSystemNotification> { it.importance }
                .thenByDescending { it.priority }
                .thenByDescending { it.postTimeMs }
        )
        _activeNotifications.value = sorted
    }

    private fun StatusBarNotification.toLiveItem(
        context: Context,
        importance: Int = 3
    ): LiveSystemNotification? {
        val n = notification ?: return null
        val extras = n.extras
        val rawTitle = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val rawText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.takeIf { it.isNotBlank() }
        val isSummary = (n.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        if (rawTitle.isBlank() && rawText.isBlank()) return null

        val pm = context.packageManager
        val appLabel = runCatching {
            val ai = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(ai).toString()
        }.getOrDefault(packageName)

        val nActions = n.actions?.toList().orEmpty()
        if (nActions.isNotEmpty()) {
            rawActionsByKey[key] = nActions
        }
        val mappedActions = nActions.mapIndexedNotNull { idx, act ->
            val label = act.title?.toString()?.trim().orEmpty()
            if (label.isBlank()) null
            else {
                val ri = act.remoteInputs?.firstOrNull()
                NotificationActionItem(
                    index = idx,
                    title = label,
                    hasRemoteInput = ri != null,
                    remoteInputLabel = ri?.label?.toString()
                )
            }
        }

        val resolvedGroupKey = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            groupKey?.takeIf { it.isNotBlank() } ?: packageName
        } else {
            packageName
        }

        return LiveSystemNotification(
            key = key,
            packageName = packageName,
            appLabel = appLabel,
            title = rawTitle.ifBlank { appLabel },
            body = rawText,
            postTimeMs = postTime,
            isOngoing = (n.flags and Notification.FLAG_ONGOING_EVENT) != 0,
            isClearable = isClearable,
            groupKey = resolvedGroupKey,
            contentIntent = n.contentIntent,
            actions = mappedActions,
            priority = @Suppress("DEPRECATION") n.priority,
            importance = importance,
            category = n.category,
            isGroupSummary = isSummary,
            subText = subText
        )
    }
}

class ObsidianNotificationListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationMirrorHub.attach(this)
    }

    override fun onListenerDisconnected() {
        NotificationMirrorHub.detach(this)
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        NotificationMirrorHub.onPosted(this, sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        NotificationMirrorHub.onRemoved(this)
    }
}
