package com.bato.loho.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SavedHomeItem(
    val id: String,
    val title: String,
    val packageName: String? = null,
    val isFolder: Boolean = false,
    val folderApps: List<String> = emptyList(),
    val pageIndex: Int = 0,
    val cellIndex: Int = -1
)

class LohoStorage(context: Context) {
    private val prefs = context.getSharedPreferences("loho_os_prefs", Context.MODE_PRIVATE)

    var onboardingDone: Boolean
        get() = prefs.getBoolean("onboarding_done", false)
        set(value) = prefs.edit().putBoolean("onboarding_done", value).apply()

    var iconPackPkg: String
        get() = prefs.getString("icon_pack_pkg", "") ?: ""
        set(value) = prefs.edit().putString("icon_pack_pkg", value).apply()

    var drawerHorizontal: Boolean
        get() = prefs.getBoolean("drawer_horizontal", false)
        set(value) = prefs.edit().putBoolean("drawer_horizontal", value).apply()

    var savedWidgetIds: Set<String>
        get() = prefs.getStringSet("saved_widget_ids", emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet("saved_widget_ids", value).apply()

    var iconCornerRadius: Float
        get() = prefs.getFloat("icon_corner", 16f)
        set(value) = prefs.edit().putFloat("icon_corner", value).apply()

    var iconSizeDp: Float
        get() = prefs.getFloat("icon_size", 54f)
        set(value) = prefs.edit().putFloat("icon_size", value).apply()

    var iconShape: String
        get() = prefs.getString("icon_shape", "Varsayılan") ?: "Varsayılan"
        set(value) = prefs.edit().putString("icon_shape", value).apply()

    var hideLabels: Boolean
        get() = prefs.getBoolean("hide_labels", false)
        set(value) = prefs.edit().putBoolean("hide_labels", value).apply()

    var gridColumns: Int
        get() = prefs.getInt("grid_cols", 4)
        set(value) = prefs.edit().putInt("grid_cols", value).apply()

    var wallpaperPreset: Int
        get() = prefs.getInt("wallpaper_preset", 0)
        set(value) = prefs.edit().putInt("wallpaper_preset", value).apply()

    var overlayAlpha: Float
        get() = prefs.getFloat("overlay_alpha", 0.20f)
        set(value) = prefs.edit().putFloat("overlay_alpha", value).apply()

    var fontScale: Float
        get() = prefs.getFloat("font_scale", 1.0f)
        set(value) = prefs.edit().putFloat("font_scale", value).apply()

    var pageTransition: String
        get() = prefs.getString("page_transition", "Varsayılan") ?: "Varsayılan"
        set(value) = prefs.edit().putString("page_transition", value).apply()

    var clockStyle: Int
        get() = prefs.getInt("clock_style", 0)
        set(value) = prefs.edit().putInt("clock_style", value).apply()

    var themeMode: String
        get() = prefs.getString("theme_mode", "Koyu") ?: "Koyu"
        set(value) = prefs.edit().putString("theme_mode", value).apply()

    var showFpsOverlay: Boolean
        get() = prefs.getBoolean("show_fps", false)
        set(value) = prefs.edit().putBoolean("show_fps", value).apply()

    var accentColorHex: Long
        get() = prefs.getLong("accent_color", 0xFF0A84FFL)
        set(value) = prefs.edit().putLong("accent_color", value).apply()

    var badgeStyle: String
        get() = prefs.getString("badge_style", "Sayı") ?: "Sayı"
        set(value) = prefs.edit().putString("badge_style", value).apply()

    var badgeColorHex: Long
        get() = prefs.getLong("badge_color", 0xFFFF3B30L)
        set(value) = prefs.edit().putLong("badge_color", value).apply()

    var showNetSpeed: Boolean
        get() = prefs.getBoolean("show_net_speed", false)
        set(value) = prefs.edit().putBoolean("show_net_speed", value).apply()

    var smartPanelEnabled: Boolean
        get() = prefs.getBoolean("smart_panel_enabled", true)
        set(value) = prefs.edit().putBoolean("smart_panel_enabled", value).apply()

    var smartPanelSide: String
        get() = prefs.getString("smart_panel_side", "Sağ") ?: "Sağ"
        set(value) = prefs.edit().putString("smart_panel_side", value).apply()

    var edgeLightingEnabled: Boolean
        get() = prefs.getBoolean("edge_lighting_enabled", true)
        set(value) = prefs.edit().putBoolean("edge_lighting_enabled", value).apply()

    var edgeLightingColorHex: Long
        get() = prefs.getLong("edge_lighting_color", 0xFF0A84FFL)
        set(value) = prefs.edit().putLong("edge_lighting_color", value).apply()

    var zeroScreenEnabled: Boolean
        get() = prefs.getBoolean("zero_screen_enabled", true)
        set(value) = prefs.edit().putBoolean("zero_screen_enabled", value).apply()

    var lockDesktop: Boolean
        get() = prefs.getBoolean("lock_desktop", false)
        set(value) = prefs.edit().putBoolean("lock_desktop", value).apply()

    var doubleTapAction: String
        get() = prefs.getString("double_tap_action", "Ekranı Kilitle") ?: "Ekranı Kilitle"
        set(value) = prefs.edit().putString("double_tap_action", value).apply()

    var swipeUpAction: String
        get() = prefs.getString("swipe_up_action", "Çekmece") ?: "Çekmece"
        set(value) = prefs.edit().putString("swipe_up_action", value).apply()

    var swipeDownAction: String
        get() = prefs.getString("swipe_down_action", "Arama") ?: "Arama"
        set(value) = prefs.edit().putString("swipe_down_action", value).apply()

    var lockedApps: Set<String>
        get() = prefs.getStringSet("locked_apps", emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet("locked_apps", value).apply()

    var hiddenApps: Set<String>
        get() = prefs.getStringSet("hidden_apps", emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet("hidden_apps", value).apply()

    fun saveDockSlots(slots: List<String>) {
        prefs.edit().putString("dock_slots_json", JSONArray(slots).toString()).apply()
    }

    fun loadDockSlots(): List<String> {
        val defaultSlots = listOf("builtin:dial", "builtin:msg", "builtin:drawer", "builtin:calc")
        val raw = prefs.getString("dock_slots_json", null) ?: return defaultSlots
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) list.add(arr.getString(i))
            if (list.size == 4) list else defaultSlots
        } catch (_: Exception) { defaultSlots }
    }

    fun saveCustomLabels(map: Map<String, String>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString("custom_labels_json", obj.toString()).apply()
    }

    fun loadCustomLabels(): Map<String, String> {
        val raw = prefs.getString("custom_labels_json", null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.getString(k)
            }
            map
        } catch (_: Exception) { emptyMap() }
    }

    fun saveHomeItems(items: List<SavedHomeItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("title", item.title)
            obj.put("packageName", item.packageName ?: "")
            obj.put("isFolder", item.isFolder)
            obj.put("pageIndex", item.pageIndex)
            obj.put("cellIndex", item.cellIndex)
            obj.put("folderApps", JSONArray(item.folderApps))
            arr.put(obj)
        }
        prefs.edit().putString("home_items_json", arr.toString()).apply()
    }

    fun loadHomeItems(): List<SavedHomeItem> {
        val raw = prefs.getString("home_items_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<SavedHomeItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val pkg = obj.optString("packageName", "").ifBlank { null }
                val fArr = obj.optJSONArray("folderApps")
                val fApps = mutableListOf<String>()
                if (fArr != null) {
                    for (j in 0 until fArr.length()) fApps.add(fArr.getString(j))
                }
                result.add(
                    SavedHomeItem(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        packageName = pkg,
                        isFolder = obj.optBoolean("isFolder", false),
                        folderApps = fApps,
                        pageIndex = obj.optInt("pageIndex", 0),
                        cellIndex = obj.optInt("cellIndex", -1)
                    )
                )
            }
            result
        } catch (_: Exception) { emptyList() }
    }

    fun exportBackupJson(): String {
        val obj = JSONObject()
        obj.put("icon_corner", iconCornerRadius)
        obj.put("icon_size", iconSizeDp)
        obj.put("icon_shape", iconShape)
        obj.put("icon_pack_pkg", iconPackPkg)
        obj.put("drawer_horizontal", drawerHorizontal)
        obj.put("grid_cols", gridColumns)
        obj.put("wallpaper_preset", wallpaperPreset)
        obj.put("overlay_alpha", overlayAlpha)
        obj.put("font_scale", fontScale)
        obj.put("page_transition", pageTransition)
        obj.put("clock_style", clockStyle)
        obj.put("theme_mode", themeMode)
        obj.put("accent_color", accentColorHex)
        obj.put("badge_style", badgeStyle)
        obj.put("badge_color", badgeColorHex)
        obj.put("smart_panel_enabled", smartPanelEnabled)
        obj.put("edge_lighting_enabled", edgeLightingEnabled)
        obj.put("zero_screen_enabled", zeroScreenEnabled)
        obj.put("lock_desktop", lockDesktop)
        obj.put("home_items_json", prefs.getString("home_items_json", "[]"))
        obj.put("dock_slots_json", prefs.getString("dock_slots_json", "[]"))
        obj.put("custom_labels_json", prefs.getString("custom_labels_json", "{}"))
        return obj.toString(2)
    }

    fun importBackupJson(json: String): Boolean {
        return try {
            val obj = JSONObject(json)
            iconCornerRadius = obj.optDouble("icon_corner", 16.0).toFloat()
            iconSizeDp = obj.optDouble("icon_size", 54.0).toFloat()
            iconShape = obj.optString("icon_shape", "Varsayılan")
            iconPackPkg = obj.optString("icon_pack_pkg", "")
            drawerHorizontal = obj.optBoolean("drawer_horizontal", false)
            gridColumns = obj.optInt("grid_cols", 4)
            wallpaperPreset = obj.optInt("wallpaper_preset", 0)
            overlayAlpha = obj.optDouble("overlay_alpha", 0.2).toFloat()
            fontScale = obj.optDouble("font_scale", 1.0).toFloat()
            pageTransition = obj.optString("page_transition", "Varsayılan")
            clockStyle = obj.optInt("clock_style", 0)
            themeMode = obj.optString("theme_mode", "Koyu")
            accentColorHex = obj.optLong("accent_color", 0xFF0A84FFL)
            badgeStyle = obj.optString("badge_style", "Sayı")
            badgeColorHex = obj.optLong("badge_color", 0xFFFF3B30L)
            smartPanelEnabled = obj.optBoolean("smart_panel_enabled", true)
            edgeLightingEnabled = obj.optBoolean("edge_lighting_enabled", true)
            zeroScreenEnabled = obj.optBoolean("zero_screen_enabled", true)
            lockDesktop = obj.optBoolean("lock_desktop", false)
            val homeRaw = obj.optString("home_items_json", "")
            if (homeRaw.isNotBlank()) prefs.edit().putString("home_items_json", homeRaw).apply()
            val dockRaw = obj.optString("dock_slots_json", "")
            if (dockRaw.isNotBlank()) prefs.edit().putString("dock_slots_json", dockRaw).apply()
            val lblRaw = obj.optString("custom_labels_json", "")
            if (lblRaw.isNotBlank()) prefs.edit().putString("custom_labels_json", lblRaw).apply()
            true
        } catch (_: Exception) { false }
    }
}
