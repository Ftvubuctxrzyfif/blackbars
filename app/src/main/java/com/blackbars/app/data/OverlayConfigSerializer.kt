package com.blackbars.app.data

import com.blackbars.app.model.OverlayRectangle
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Serializes and deserializes [OverlayRectangle] lists to and from JSON strings.
 */
object OverlayConfigSerializer {

    private const val KEY_VERSION = "version"
    private const val KEY_RECTANGLES = "rectangles"
    private const val KEY_ID = "id"
    private const val KEY_LABEL = "label"
    private const val KEY_X = "xPercent"
    private const val KEY_Y = "yPercent"
    private const val KEY_WIDTH = "widthPercent"
    private const val KEY_HEIGHT = "heightPercent"
    private const val KEY_COLOR = "colorArgb"
    private const val KEY_OPACITY = "opacityPercent"

    private const val SCHEMA_VERSION = 1

    fun toJson(rectangles: List<OverlayRectangle>): String {
        val root = JSONObject()
        root.put(KEY_VERSION, SCHEMA_VERSION)
        val array = JSONArray()
        rectangles.forEach { rect ->
            val clean = rect.sanitized()
            val obj = JSONObject().apply {
                put(KEY_ID, clean.id)
                put(KEY_LABEL, clean.label)
                put(KEY_X, clean.xPercent.toDouble())
                put(KEY_Y, clean.yPercent.toDouble())
                put(KEY_WIDTH, clean.widthPercent.toDouble())
                put(KEY_HEIGHT, clean.heightPercent.toDouble())
                put(KEY_COLOR, clean.colorArgb)
                put(KEY_OPACITY, clean.opacityPercent.toDouble())
            }
            array.put(obj)
        }
        root.put(KEY_RECTANGLES, array)
        return root.toString()
    }

    fun fromJson(json: String?): List<OverlayRectangle> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val root = JSONObject(json)
            val array = root.optJSONArray(KEY_RECTANGLES) ?: return emptyList()
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString(KEY_ID).takeIf { it.isNotBlank() }
                        ?: UUID.randomUUID().toString()
                    val label = obj.optString(KEY_LABEL).takeIf { it.isNotBlank() }
                        ?: "Rectangle ${i + 1}"
                    val rect = OverlayRectangle(
                        id = id,
                        label = label,
                        xPercent = obj.optDouble(KEY_X, 0.0).toFloat(),
                        yPercent = obj.optDouble(KEY_Y, 0.0).toFloat(),
                        widthPercent = obj.optDouble(KEY_WIDTH, 25.0).toFloat(),
                        heightPercent = obj.optDouble(KEY_HEIGHT, 15.0).toFloat(),
                        colorArgb = OverlayRectangle.DEFAULT_COLOR_BLACK,
                        opacityPercent = OverlayRectangle.FULL_OPACITY_PERCENT
                    ).sanitized()
                    add(rect)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
