package com.blackbars.app.data

import android.content.Context
import android.content.SharedPreferences
import com.blackbars.app.model.OverlayRectangle

/**
 * Persists rectangle configurations and service activation state locally in SharedPreferences.
 */
class OverlayRepository(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun saveRectangles(rectangles: List<OverlayRectangle>) {
        val serialized = OverlayConfigSerializer.toJson(rectangles)
        prefs.edit()
            .putString(KEY_SAVED_CONFIG_JSON, serialized)
            .apply()
    }

    fun loadRectangles(): List<OverlayRectangle> {
        val raw = prefs.getString(KEY_SAVED_CONFIG_JSON, null)
        return OverlayConfigSerializer.fromJson(raw)
    }

    fun hasSavedConfig(): Boolean {
        return prefs.contains(KEY_SAVED_CONFIG_JSON)
    }

    fun setOverlaysDesiredActive(active: Boolean) {
        prefs.edit()
            .putBoolean(KEY_OVERLAYS_ACTIVE, active)
            .apply()
    }

    fun isOverlaysDesiredActive(): Boolean {
        return prefs.getBoolean(KEY_OVERLAYS_ACTIVE, false)
    }

    companion object {
        private const val PREFS_NAME = "blackbars_prefs"
        private const val KEY_SAVED_CONFIG_JSON = "saved_rectangles_json"
        private const val KEY_OVERLAYS_ACTIVE = "overlays_desired_active"
    }
}
