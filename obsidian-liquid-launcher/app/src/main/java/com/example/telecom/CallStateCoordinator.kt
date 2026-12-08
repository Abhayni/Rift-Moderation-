package com.example.telecom

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import androidx.core.content.ContextCompat
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ManagedCallStage {
    NONE,
    RINGING,
    DIALING,
    ACTIVE,
    HOLDING,
    DISCONNECTED
}

data class ManagedCallUiInfo(
    val id: String,
    val number: String,
    val displayName: String,
    val stage: ManagedCallStage,
    val connectTimeMillis: Long,
    val canHold: Boolean,
    val canSwap: Boolean,
    val disconnectReason: String = "",
    val photoUri: String? = null,
    val simLabel: String? = null
)

data class TelecomCallSnapshot(
    val primaryCall: ManagedCallUiInfo? = null,
    val secondaryCall: ManagedCallUiInfo? = null,
    val isMuted: Boolean = false,
    val audioRoute: Int = CallAudioState.ROUTE_EARPIECE,
    val supportedRouteMask: Int = CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER,
    val isInCallServiceBound: Boolean = false
) {
    val hasActiveSession: Boolean
        get() = primaryCall != null && primaryCall.stage != ManagedCallStage.NONE
}

object CallStateCoordinator {
    private const val INCOMING_CHANNEL_ID = "obsidian_incoming_calls_v1"
    private const val ONGOING_CHANNEL_ID = "obsidian_ongoing_calls_v1"
    private const val CALL_NOTIFICATION_ID = 9410

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var dtmfStopJob: Job? = null

    private var activeService: ObsidianInCallService? = null
    private val trackedCalls = mutableListOf<Call>()
    private val callbacks = mutableMapOf<Call, Call.Callback>()

    private val _snapshot = MutableStateFlow(TelecomCallSnapshot())
    val snapshot: StateFlow<TelecomCallSnapshot> = _snapshot.asStateFlow()

    fun attachService(service: ObsidianInCallService) {
        activeService = service
        ensureChannels(service)
        refreshSnapshot()
    }

    fun detachService(service: ObsidianInCallService) {
        if (activeService === service) {
            activeService = null
        }
        callbacks.forEach { (call, cb) -> runCatching { call.unregisterCallback(cb) } }
        callbacks.clear()
        trackedCalls.clear()
        _snapshot.value = TelecomCallSnapshot()
    }

    fun onCallAdded(service: ObsidianInCallService, call: Call) {
        if (call !in trackedCalls) {
            trackedCalls.add(call)
            val cb = object : Call.Callback() {
                override fun onStateChanged(call: Call, state: Int) {
                    refreshSnapshot()
                    if (state == Call.STATE_DISCONNECTED) {
                        cancelCallNotification(service)
                    }
                }

                override fun onDetailsChanged(call: Call, details: Call.Details?) {
                    refreshSnapshot()
                }
            }
            callbacks[call] = cb
            call.registerCallback(cb)
        }
        refreshSnapshot()
        if (call.state == Call.STATE_RINGING) {
            postIncomingCallNotification(service, call)
        }
        launchInCallActivity(service)
    }

    fun onCallRemoved(service: ObsidianInCallService, call: Call) {
        callbacks.remove(call)?.let { cb -> runCatching { call.unregisterCallback(cb) } }
        trackedCalls.remove(call)
        if (trackedCalls.isEmpty()) {
            cancelCallNotification(service)
        }
        refreshSnapshot()
    }

    fun onAudioStateChanged(audioState: CallAudioState?) {
        val current = _snapshot.value
        if (audioState != null) {
            _snapshot.value = current.copy(
                isMuted = audioState.isMuted,
                audioRoute = audioState.route,
                supportedRouteMask = audioState.supportedRouteMask
            )
        }
    }

    fun answerPrimary() {
        val call = trackedCalls.firstOrNull { it.state == Call.STATE_RINGING } ?: trackedCalls.firstOrNull() ?: return
        call.answer(VideoProfile.STATE_AUDIO_ONLY)
        activeService?.let { cancelCallNotification(it) }
    }

    fun rejectPrimary(smsMessage: String? = null) {
        val call = trackedCalls.firstOrNull { it.state == Call.STATE_RINGING } ?: trackedCalls.firstOrNull() ?: return
        if (!smsMessage.isNullOrBlank()) {
            call.reject(true, smsMessage)
        } else {
            call.reject(false, null)
        }
        activeService?.let { cancelCallNotification(it) }
    }

    fun disconnectPrimary() {
        val call = trackedCalls.firstOrNull() ?: return
        if (call.state == Call.STATE_RINGING) {
            call.reject(false, null)
        } else {
            call.disconnect()
        }
    }

    fun toggleHoldPrimary() {
        val call = trackedCalls.firstOrNull() ?: return
        if (call.state == Call.STATE_HOLDING) {
            call.unhold()
        } else if (call.state == Call.STATE_ACTIVE) {
            call.hold()
        }
    }

    fun swapCalls() {
        val holding = trackedCalls.firstOrNull { it.state == Call.STATE_HOLDING }
        val active = trackedCalls.firstOrNull { it.state == Call.STATE_ACTIVE }
        if (holding != null) {
            active?.hold()
            holding.unhold()
        }
    }

    fun toggleMute() {
        val next = !_snapshot.value.isMuted
        activeService?.setMuted(next)
        _snapshot.value = _snapshot.value.copy(isMuted = next)
    }

    fun setAudioRoute(route: Int) {
        activeService?.setAudioRoute(route)
        _snapshot.value = _snapshot.value.copy(audioRoute = route)
    }

    fun playDtmf(digit: Char) {
        val call = trackedCalls.firstOrNull { it.state == Call.STATE_ACTIVE } ?: trackedCalls.firstOrNull() ?: return
        dtmfStopJob?.cancel()
        runCatching { call.playDtmfTone(digit) }
        dtmfStopJob = scope.launch {
            delay(150L)
            runCatching { call.stopDtmfTone() }
        }
    }

    fun openAddCallDialer(context: Context) {
        runCatching {
            val intent = Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    private fun refreshSnapshot() {
        val ordered = trackedCalls.sortedByDescending { it.state == Call.STATE_ACTIVE || it.state == Call.STATE_RINGING }
        val primary = ordered.getOrNull(0)?.toUiInfo(0)
        val secondary = ordered.getOrNull(1)?.toUiInfo(1)
        val audio = activeService?.callAudioState
        _snapshot.value = TelecomCallSnapshot(
            primaryCall = primary,
            secondaryCall = secondary,
            isMuted = audio?.isMuted ?: false,
            audioRoute = audio?.route ?: CallAudioState.ROUTE_EARPIECE,
            supportedRouteMask = audio?.supportedRouteMask ?: (CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER),
            isInCallServiceBound = activeService != null
        )
    }

    private fun Call.toUiInfo(idx: Int): ManagedCallUiInfo {
        val details = this.details
        val rawNumber = details?.handle?.schemeSpecificPart ?: "Unknown"
        val display = details?.callerDisplayName?.takeIf { it.isNotBlank() }
            ?: details?.contactDisplayName?.takeIf { it.isNotBlank() }
            ?: rawNumber
        val stage = when (state) {
            Call.STATE_RINGING -> ManagedCallStage.RINGING
            Call.STATE_DIALING, Call.STATE_CONNECTING -> ManagedCallStage.DIALING
            Call.STATE_ACTIVE -> ManagedCallStage.ACTIVE
            Call.STATE_HOLDING -> ManagedCallStage.HOLDING
            Call.STATE_DISCONNECTED, Call.STATE_DISCONNECTING -> ManagedCallStage.DISCONNECTED
            else -> ManagedCallStage.DIALING
        }
        val caps = details?.callCapabilities ?: 0
        val service = activeService
        val simLabel = if (service != null && details?.accountHandle != null) {
            runCatching {
                service.getSystemService(TelecomManager::class.java)
                    ?.getPhoneAccount(details.accountHandle)
                    ?.label?.toString()?.takeIf { it.isNotBlank() }
            }.getOrNull()
        } else null
        val photoUri = if (service != null && rawNumber.isNotBlank()) {
            lookupCallerPhotoUri(service, rawNumber)
        } else null

        return ManagedCallUiInfo(
            id = "call_${idx}_${rawNumber}",
            number = rawNumber,
            displayName = display,
            stage = stage,
            connectTimeMillis = details?.connectTimeMillis ?: 0L,
            canHold = (caps and Call.Details.CAPABILITY_HOLD) != 0,
            canSwap = (caps and Call.Details.CAPABILITY_SWAP_CONFERENCE) != 0 || trackedCalls.size > 1,
            disconnectReason = details?.disconnectCause?.label?.toString().orEmpty(),
            photoUri = photoUri,
            simLabel = simLabel
        )
    }

    private fun lookupCallerPhotoUri(context: Context, number: String): String? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return null
        }
        return runCatching {
            val lookupUri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            context.contentResolver.query(
                lookupUri,
                arrayOf(ContactsContract.PhoneLookup.PHOTO_URI),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(ContactsContract.PhoneLookup.PHOTO_URI)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    private fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val incoming = NotificationChannel(
            INCOMING_CHANNEL_ID,
            "Incoming Calls",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Full-screen incoming phone calls"
            setSound(
                ringtoneUri,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            enableVibration(true)
        }
        val ongoing = NotificationChannel(
            ONGOING_CHANNEL_ID,
            "Ongoing Calls",
            NotificationManager.IMPORTANCE_LOW
        )
        nm.createNotificationChannel(incoming)
        nm.createNotificationChannel(ongoing)
    }

    private fun postIncomingCallNotification(context: Context, call: Call) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val number = call.details?.handle?.schemeSpecificPart ?: "Unknown Caller"
        val caller = call.details?.callerDisplayName?.takeIf { it.isNotBlank() } ?: number
        val intent = Intent(context, CallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION
        }
        val fullScreenPending = PendingIntent.getActivity(
            context,
            101,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, INCOMING_CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        builder
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(caller)
            .setContentText("Incoming call · $number")
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_CALL)
            .setContentIntent(fullScreenPending)
            .setFullScreenIntent(fullScreenPending, true)
        runCatching { nm.notify(CALL_NOTIFICATION_ID, builder.build()) }
    }

    private fun cancelCallNotification(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching { nm.cancel(CALL_NOTIFICATION_ID) }
    }

    private fun launchInCallActivity(context: Context) {
        val intent = Intent(context, CallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        runCatching { context.startActivity(intent) }
    }
}
