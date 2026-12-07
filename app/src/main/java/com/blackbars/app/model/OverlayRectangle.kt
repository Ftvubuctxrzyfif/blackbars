package com.blackbars.app.model

import java.util.UUID

/**
 * Represents an independent solid black rectangular overlay configured in screen-percentage units.
 */
data class OverlayRectangle(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "Rectangle",
    val xPercent: Float = 10f,
    val yPercent: Float = 10f,
    val widthPercent: Float = 40f,
    val heightPercent: Float = 15f,
    val colorArgb: Int = DEFAULT_COLOR_BLACK,
    val opacityPercent: Float = 100f
) {
    /**
     * Returns a copy with all numeric properties clamped to valid [0f, 100f] bounds
     * and pure opaque black (#FF000000, 100% opacity) enforced.
     */
    fun sanitized(): OverlayRectangle {
        return copy(
            label = label.ifBlank { "Rectangle" },
            xPercent = sanitizePercent(xPercent),
            yPercent = sanitizePercent(yPercent),
            widthPercent = sanitizePercent(widthPercent),
            heightPercent = sanitizePercent(heightPercent),
            colorArgb = DEFAULT_COLOR_BLACK,
            opacityPercent = FULL_OPACITY_PERCENT
        )
    }

    companion object {
        const val DEFAULT_COLOR_BLACK: Int = 0xFF000000.toInt()
        const val FULL_OPACITY_PERCENT: Float = 100f

        fun sanitizePercent(value: Float): Float {
            if (value.isNaN() || value.isInfinite()) return 0f
            return value.coerceIn(0f, 100f)
        }
    }
}
