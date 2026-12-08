package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class AppCategory(val displayName: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    RECENT("Recent"),
    GOOGLE("Google"),
    SYSTEM("System"),
    TOOLS("Tools")
}

data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: Drawable?,
    val category: AppCategory,
    val isSystemApp: Boolean
)

class InstalledAppsRepository(private val context: Context) {

    suspend fun loadInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        resolveInfos
            .asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { "${it.activityInfo.packageName}/${it.activityInfo.name}" }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val appInfo = info.activityInfo.applicationInfo
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val label = info.loadLabel(pm).toString().ifBlank { pkg }
                val icon = runCatching { info.loadIcon(pm) }.getOrNull()
                val category = classifyApp(pkg, label, isSystem)
                InstalledApp(
                    packageName = pkg,
                    activityName = info.activityInfo.name,
                    label = label,
                    icon = icon,
                    category = category,
                    isSystemApp = isSystem
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    private fun classifyApp(pkg: String, label: String, isSystem: Boolean): AppCategory {
        val lowerPkg = pkg.lowercase()
        val lowerLabel = label.lowercase()
        return when {
            lowerPkg.startsWith("com.google.") || lowerPkg.startsWith("com.android.vending") -> AppCategory.GOOGLE
            lowerLabel.contains("calc") || lowerLabel.contains("clock") || lowerLabel.contains("file") ||
                lowerLabel.contains("note") || lowerLabel.contains("record") || lowerLabel.contains("camera") -> AppCategory.TOOLS
            isSystem || lowerPkg.startsWith("com.android.") -> AppCategory.SYSTEM
            else -> AppCategory.TOOLS
        }
    }

    fun launchApp(app: InstalledApp, useTransition: Boolean = true): Boolean {
        val optionsBundle = if (useTransition) {
            runCatching {
                android.app.ActivityOptions.makeCustomAnimation(
                    context,
                    android.R.anim.fade_in,
                    android.R.anim.fade_out
                ).toBundle()
            }.getOrNull()
        } else null

        return runCatching {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setClassName(app.packageName, app.activityName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            if (optionsBundle != null) {
                context.startActivity(intent, optionsBundle)
            } else {
                context.startActivity(intent)
            }
            true
        }.getOrElse {
            runCatching {
                val fallback = context.packageManager.getLaunchIntentForPackage(app.packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                } ?: return@getOrElse false
                if (optionsBundle != null) {
                    context.startActivity(fallback, optionsBundle)
                } else {
                    context.startActivity(fallback)
                }
                true
            }.getOrDefault(false)
        }
    }

    fun launchByPackage(packageName: String, useTransition: Boolean = true): Boolean {
        val optionsBundle = if (useTransition) {
            runCatching {
                android.app.ActivityOptions.makeCustomAnimation(
                    context,
                    android.R.anim.fade_in,
                    android.R.anim.fade_out
                ).toBundle()
            }.getOrNull()
        } else null

        return runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } ?: return@runCatching false
            if (optionsBundle != null) {
                context.startActivity(intent, optionsBundle)
            } else {
                context.startActivity(intent)
            }
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
