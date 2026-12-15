package com.blackbars.app.data

import android.content.Context

/** Stores packages for which BlackBars must stay hidden. Empty means the normal all-apps behavior. */
class AppVisibilityPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("app_visibility", Context.MODE_PRIVATE)

    fun blockedPackages(): Set<String> = prefs.getStringSet(KEY_BLOCKED, emptySet())?.toSet() ?: emptySet()

    fun setBlocked(packageName: String, blocked: Boolean) {
        val updated = blockedPackages().toMutableSet()
        if (blocked) updated.add(packageName) else updated.remove(packageName)
        prefs.edit().putStringSet(KEY_BLOCKED, updated).apply()
    }

    fun setAllBlocked(packageNames: Collection<String>, blocked: Boolean) {
        val updated = blockedPackages().toMutableSet()
        if (blocked) updated.addAll(packageNames) else updated.removeAll(packageNames.toSet())
        prefs.edit().putStringSet(KEY_BLOCKED, updated).apply()
    }

    companion object { private const val KEY_BLOCKED = "blocked_packages" }
}
