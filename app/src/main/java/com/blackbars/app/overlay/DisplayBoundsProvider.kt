package com.blackbars.app.overlay

import android.content.Context
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager

data class DisplayBounds(
    val widthPx: Int,
    val heightPx: Int
)

/**
 * Resolves the full physical display coordinate space (including status bar, navigation bar,
 * and display cutout regions where permitted by the OS) rather than app content bounds.
 */
object DisplayBoundsProvider {

    fun getFullDisplayBounds(context: Context): DisplayBounds {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.maximumWindowMetrics.bounds
            DisplayBounds(
                widthPx = bounds.width().coerceAtLeast(1),
                heightPx = bounds.height().coerceAtLeast(1)
            )
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(metrics)
            DisplayBounds(
                widthPx = metrics.widthPixels.coerceAtLeast(1),
                heightPx = metrics.heightPixels.coerceAtLeast(1)
            )
        }
    }
}
