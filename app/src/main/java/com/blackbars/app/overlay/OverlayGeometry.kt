package com.blackbars.app.overlay

import com.blackbars.app.model.OverlayRectangle
import kotlin.math.roundToInt

data class PixelBounds(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int
) {
    val isVisible: Boolean
        get() = width > 0 && height > 0
}

/**
 * Pure coordinate math converting percentage-based [OverlayRectangle] definitions into
 * full-display pixel bounds. Decoupled from Android framework types for fast unit testing.
 */
object OverlayGeometry {

    fun computePixelBounds(
        rectangle: OverlayRectangle,
        displayWidthPx: Int,
        displayHeightPx: Int
    ): PixelBounds {
        if (displayWidthPx <= 0 || displayHeightPx <= 0) {
            return PixelBounds(0, 0, 0, 0)
        }

        val clean = rectangle.sanitized()
        val x = ((clean.xPercent / 100f) * displayWidthPx).roundToInt()
        val y = ((clean.yPercent / 100f) * displayHeightPx).roundToInt()

        val width = computeDimensionPx(clean.widthPercent, displayWidthPx)
        val height = computeDimensionPx(clean.heightPercent, displayHeightPx)

        return PixelBounds(
            x = x.coerceIn(0, displayWidthPx),
            y = y.coerceIn(0, displayHeightPx),
            width = width.coerceIn(0, displayWidthPx),
            height = height.coerceIn(0, displayHeightPx)
        )
    }

    const val FULL_ALPHA_BYTE: Int = 255

    fun computeAlphaByte(@Suppress("UNUSED_PARAMETER") opacityPercent: Float): Int {
        return FULL_ALPHA_BYTE
    }

    private fun computeDimensionPx(percent: Float, totalPx: Int): Int {
        if (percent <= 0f) return 0
        if (percent >= 100f) return totalPx
        val raw = ((percent / 100f) * totalPx).roundToInt()
        // Allow ultra-thin bars (e.g. 0.1% - 0.5%) to remain at least 1px tall/wide when > 0%
        return raw.coerceAtLeast(1)
    }
}
