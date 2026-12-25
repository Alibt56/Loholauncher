package com.bato.loho.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class LohoStorage(context: Context) {
    private val prefs = context.getSharedPreferences("loho_os_prefs", Context.MODE_PRIVATE)

    var iconCornerRadius: Float
        get() = prefs.getFloat("icon_corner", 16f)
        set(value) = prefs.edit().putFloat("icon_corner", value).apply()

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

    var showFpsOverlay: Boolean
        get() = prefs.getBoolean("show_fps", false)
        set(value) = prefs.edit().putBoolean("show_fps", value).apply()

    var lockedApps: Set<String>
        get() = prefs.getStringSet("locked_apps", emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet("locked_apps", value).apply()

    var hiddenApps: Set<String>
        get() = prefs.getStringSet("hidden_apps", emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet("hidden_apps", value).apply()

    fun exportBackupJson(): String {
        val obj = JSONObject()
        obj.put("icon_corner", iconCornerRadius)
        obj.put("grid_cols", gridColumns)
        obj.put("wallpaper_preset", wallpaperPreset)
        obj.put("overlay_alpha", overlayAlpha)
        obj.put("font_scale", fontScale)
        obj.put("page_transition", pageTransition)
        obj.put("locked_apps", JSONArray(lockedApps.toList()))
        obj.put("hidden_apps", JSONArray(hiddenApps.toList()))
        return obj.toString(2)
    }

    fun importBackupJson(json: String): Boolean {
        return try {
            val obj = JSONObject(json)
            iconCornerRadius = obj.optDouble("icon_corner", 16.0).toFloat()
            gridColumns = obj.optInt("grid_cols", 4)
            wallpaperPreset = obj.optInt("wallpaper_preset", 0)
            overlayAlpha = obj.optDouble("overlay_alpha", 0.2).toFloat()
            fontScale = obj.optDouble("font_scale", 1.0).toFloat()
            pageTransition = obj.optString("page_transition", "Varsayılan")
            true
        } catch (_: Exception) {
            false
        }
    }
}
