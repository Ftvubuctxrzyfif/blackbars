package com.blackbars.app

import com.blackbars.app.model.OverlayRectangle
import com.blackbars.app.overlay.OverlayGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayGeometryTest {

    @Test
    fun fullScreenRectangleCoversExactDisplayBounds() {
        val rect = OverlayRectangle(
            id = "full",
            xPercent = 0f,
            yPercent = 0f,
            widthPercent = 100f,
            heightPercent = 100f
        )
        val bounds = OverlayGeometry.computePixelBounds(rect, 1080, 2400)
        assertEquals(0, bounds.x)
        assertEquals(0, bounds.y)
        assertEquals(1080, bounds.width)
        assertEquals(2400, bounds.height)
        assertTrue(bounds.isVisible)
    }

    @Test
    fun zeroSizedDimensionMarksOverlayNotVisible() {
        val rect = OverlayRectangle(
            id = "zero",
            xPercent = 20f,
            yPercent = 30f,
            widthPercent = 50f,
            heightPercent = 0f
        )
        val bounds = OverlayGeometry.computePixelBounds(rect, 1080, 2400)
        assertEquals(0, bounds.height)
        assertFalse(bounds.isVisible)
    }

    @Test
    fun ultraThinPositivePercentageRendersAtLeastOnePixel() {
        val rect = OverlayRectangle(
            id = "thin",
            xPercent = 0f,
            yPercent = 50f,
            widthPercent = 100f,
            heightPercent = 0.01f
        )
        val bounds = OverlayGeometry.computePixelBounds(rect, 1080, 2400)
        assertEquals(1, bounds.height)
        assertTrue(bounds.isVisible)
    }

    @Test
    fun outOfRangeCoordinatesAreClamped() {
        val rect = OverlayRectangle(
            id = "clamped",
            xPercent = -20f,
            yPercent = 150f,
            widthPercent = 200f,
            heightPercent = 50f
        )
        val bounds = OverlayGeometry.computePixelBounds(rect, 1000, 2000)
        assertEquals(0, bounds.x)
        assertEquals(2000, bounds.y)
        assertEquals(1000, bounds.width)
        assertEquals(1000, bounds.height)
    }

    @Test
    fun overlayAlwaysUsesFullOpaqueAlpha255() {
        assertEquals(255, OverlayGeometry.computeAlphaByte(0f))
        assertEquals(255, OverlayGeometry.computeAlphaByte(1f))
        assertEquals(255, OverlayGeometry.computeAlphaByte(50f))
        assertEquals(255, OverlayGeometry.computeAlphaByte(100f))
        val rect = OverlayRectangle(
            id = "opaque",
            colorArgb = 0x33123456,
            opacityPercent = 25f
        ).sanitized()
        assertEquals(OverlayRectangle.DEFAULT_COLOR_BLACK, rect.colorArgb)
        assertEquals(100f, rect.opacityPercent, 0.001f)
    }
}
