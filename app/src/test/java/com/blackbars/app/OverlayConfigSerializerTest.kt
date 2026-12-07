package com.blackbars.app

import com.blackbars.app.data.OverlayConfigSerializer
import com.blackbars.app.model.OverlayRectangle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayConfigSerializerTest {

    @Test
    fun roundTripPreservesAllRectangleProperties() {
        val input = listOf(
            OverlayRectangle(
                id = "rect-1",
                label = "Top Cover",
                xPercent = 0f,
                yPercent = 0f,
                widthPercent = 100f,
                heightPercent = 12.5f
            ),
            OverlayRectangle(
                id = "rect-2",
                label = "Bottom Nav",
                xPercent = 5f,
                yPercent = 92f,
                widthPercent = 90f,
                heightPercent = 8f
            )
        )

        val json = OverlayConfigSerializer.toJson(input)
        val decoded = OverlayConfigSerializer.fromJson(json)

        assertEquals(2, decoded.size)
        assertEquals("rect-1", decoded[0].id)
        assertEquals("Top Cover", decoded[0].label)
        assertEquals(12.5f, decoded[0].heightPercent, 0.01f)
        assertEquals("rect-2", decoded[1].id)
        assertEquals(92f, decoded[1].yPercent, 0.01f)
        assertEquals(OverlayRectangle.DEFAULT_COLOR_BLACK, decoded[0].colorArgb)
        assertEquals(100f, decoded[0].opacityPercent, 0.01f)
    }

    @Test
    fun invalidJsonReturnsEmptyListSafely() {
        assertTrue(OverlayConfigSerializer.fromJson("not-json").isEmpty())
        assertTrue(OverlayConfigSerializer.fromJson("").isEmpty())
        assertTrue(OverlayConfigSerializer.fromJson(null).isEmpty())
    }

    @Test
    fun legacyPartialOpacityJsonUpgradesToPureOpaqueBlack() {
        val legacyJson = """
            {
              "version": 1,
              "rectangles": [
                {
                  "id": "legacy-1",
                  "label": "Dimmed",
                  "xPercent": 10.0,
                  "yPercent": 20.0,
                  "widthPercent": 50.0,
                  "heightPercent": 30.0,
                  "colorArgb": 855638016,
                  "opacityPercent": 45.0
                }
              ]
            }
        """.trimIndent()

        val decoded = OverlayConfigSerializer.fromJson(legacyJson)
        assertEquals(1, decoded.size)
        assertEquals(OverlayRectangle.DEFAULT_COLOR_BLACK, decoded[0].colorArgb)
        assertEquals(100f, decoded[0].opacityPercent, 0.001f)
    }
}
