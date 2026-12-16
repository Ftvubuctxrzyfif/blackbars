package com.blackbars.app.data

import android.content.Context
import com.blackbars.app.model.OverlayRectangle

/** Stores an independent rectangle layout for each app package. */
class AppProfileRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("app_profiles", Context.MODE_PRIVATE)
    fun load(packageName: String): List<OverlayRectangle>? {
        val raw = prefs.getString(packageName, null) ?: return null
        return OverlayConfigSerializer.fromJson(raw)
    }
    fun save(packageName: String, rectangles: List<OverlayRectangle>) {
        prefs.edit().putString(packageName, OverlayConfigSerializer.toJson(rectangles)).apply()
    }
    fun hasProfile(packageName: String): Boolean = prefs.contains(packageName)
}
