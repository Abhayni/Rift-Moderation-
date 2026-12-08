package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.res.XmlResourceParser
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader

data class IconPackInfo(
    val packageName: String,
    val label: String
)

data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val shortLabel: String
)

class IconPackRepository(private val context: Context) {

    fun discoverInstalledIconPacks(): List<IconPackInfo> {
        val pm = context.packageManager
        val actions = listOf(
            "org.adw.Activity.THEMES",
            "com.novalauncher.THEME",
            "com.gau.go.launcherex.theme"
        )
        val found = LinkedHashMap<String, IconPackInfo>()
        for (action in actions) {
            val intent = Intent(action)
            val infos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            for (ri in infos) {
                val pkg = ri.activityInfo.packageName
                if (!found.containsKey(pkg)) {
                    found[pkg] = IconPackInfo(
                        packageName = pkg,
                        label = ri.loadLabel(pm).toString().ifBlank { pkg }
                    )
                }
            }
        }
        return found.values.sortedBy { it.label.lowercase() }
    }

    suspend fun loadIconPackMapping(iconPackPackage: String): Map<String, String> = withContext(Dispatchers.IO) {
        runCatching {
            val packRes = context.packageManager.getResourcesForApplication(iconPackPackage)
            val xmlId = packRes.getIdentifier("appfilter", "xml", iconPackPackage)
            if (xmlId != 0) {
                parseAppFilterXml(packRes.getXml(xmlId))
            } else {
                // Check assets/appfilter.xml fallback
                val stream = packRes.assets.open("appfilter.xml")
                val text = stream.bufferedReader().use { it.readText() }
                parseAppFilterString(text)
            }
        }.getOrDefault(emptyMap())
    }

    fun loadDrawableFromIconPack(iconPackPackage: String, drawableName: String): Drawable? {
        return runCatching {
            val packRes = context.packageManager.getResourcesForApplication(iconPackPackage)
            val resId = packRes.getIdentifier(drawableName, "drawable", iconPackPackage)
            if (resId != 0) packRes.getDrawable(resId, null) else null
        }.getOrNull()
    }

    fun parseAppFilterString(xmlContent: String): Map<String, String> {
        val factory = org.xmlpull.v1.XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xmlContent))
        return parseAppFilterXml(parser)
    }

    private fun parseAppFilterXml(parser: XmlPullParser): Map<String, String> {
        val map = HashMap<String, String>()
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && parser.name == "item") {
                val component = parser.getAttributeValue(null, "component")
                val drawable = parser.getAttributeValue(null, "drawable")
                if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                    // ComponentInfo{com.pkg/com.pkg.Activity} -> extract package and full component
                    val inner = component.removePrefix("ComponentInfo{").removeSuffix("}")
                    val pkg = inner.substringBefore("/")
                    map[inner] = drawable
                    if (!map.containsKey(pkg)) map[pkg] = drawable
                }
            }
            eventType = parser.next()
        }
        return map
    }

    fun loadAppShortcuts(packageName: String): List<AppShortcutItem> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return emptyList()
        return runCatching {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps ?: return emptyList()
            if (!launcherApps.hasShortcutHostPermission()) return emptyList()
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            val list: List<ShortcutInfo> = launcherApps.getShortcuts(query, Process.myUserHandle()).orEmpty()
            list.take(4).map {
                AppShortcutItem(
                    id = it.id,
                    packageName = it.`package`,
                    shortLabel = (it.shortLabel ?: it.longLabel ?: it.id).toString()
                )
            }
        }.getOrDefault(emptyList())
    }

    fun launchAppShortcut(shortcut: AppShortcutItem): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        return runCatching {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps ?: return false
            launcherApps.startShortcut(shortcut.packageName, shortcut.id, null, null, Process.myUserHandle())
            true
        }.getOrDefault(false)
    }
}
