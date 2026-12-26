package com.bato.loho.data

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Process
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

data class IconPackInfo(val label: String, val packageName: String)

object LohoIconPackManager {

    // Yüklü 3. parti ikon paketlerini bulur
    fun getInstalledIconPacks(context: Context): List<IconPackInfo> {
        val pm = context.packageManager
        val actions = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.gau.go.launcherex.theme"
        )
        val packs = mutableMapOf<String, IconPackInfo>()
        actions.forEach { action ->
            val list = pm.queryIntentActivities(Intent(action), PackageManager.MATCH_ALL)
            list.forEach { ri ->
                val pkg = ri.activityInfo.packageName
                if (!packs.containsKey(pkg)) {
                    packs[pkg] = IconPackInfo(ri.loadLabel(pm).toString(), pkg)
                }
            }
        }
        return packs.values.sortedBy { it.label.lowercase() }
    }

    // Seçili ikon paketinin appfilter.xml haritasını okur (pkg -> drawableName)
    fun loadIconPackMap(context: Context, packPackage: String): Map<String, String> {
        if (packPackage.isBlank()) return emptyMap()
        val map = mutableMapOf<String, String>()
        try {
            val res = context.packageManager.getResourcesForApplication(packPackage)
            val xmlId = res.getIdentifier("appfilter", "xml", packPackage)
            val parser: XmlPullParser = if (xmlId != 0) {
                res.getXml(xmlId)
            } else {
                val stream = res.assets.open("appfilter.xml")
                XmlPullParserFactory.newInstance().newPullParser().apply {
                    setInput(stream, "UTF-8")
                }
            }

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && parser.name == "item") {
                    val comp = parser.getAttributeValue(null, "component") ?: ""
                    val drawable = parser.getAttributeValue(null, "drawable") ?: ""
                    if (comp.startsWith("ComponentInfo{") && drawable.isNotBlank()) {
                        val pkg = comp.removePrefix("ComponentInfo{").substringBefore("/")
                        if (pkg.isNotBlank() && !map.containsKey(pkg)) {
                            map[pkg] = drawable
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Exception) {}
        return map
    }

    // İkon paketinden ilgili uygulamanın ikonunu çeker
    fun loadPackIcon(context: Context, packPackage: String, drawableName: String): ImageBitmap? {
        return try {
            val res = context.packageManager.getResourcesForApplication(packPackage)
            val id = res.getIdentifier(drawableName, "drawable", packPackage)
            if (id != 0) {
                val dr = res.getDrawable(id, null)
                drawableToBitmap(dr)
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun drawableToBitmap(drawable: Drawable): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) return drawable.bitmap.asImageBitmap()
        val w = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 96
        val h = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 96
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bmp.asImageBitmap()
    }

    // Dinamik Uygulama Kısayollarını (App Shortcuts) çeker (Varsayılan başlatıcıyken çalışır)
    fun getAppShortcuts(context: Context, packageName: String): List<ShortcutInfo> {
        return try {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            if (!launcherApps.hasShortcutHostPermission()) return emptyList()
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            launcherApps.getShortcuts(query, Process.myUserHandle())?.take(4) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun startAppShortcut(context: Context, shortcut: ShortcutInfo) {
        try {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            launcherApps.startShortcut(shortcut, null, null)
        } catch (_: Exception) {}
    }
}
