package com.blackbars.app.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import com.blackbars.app.model.OverlayRectangle

/**
 * Manages WindowManager TYPE_APPLICATION_OVERLAY views for all configured rectangles.
 * Every overlay window uses PixelFormat.OPAQUE, LayoutParams.alpha = 1.0f, View.alpha = 1.0f,
 * and pure solid Color.BLACK (0xFF000000) with zero transparency or blending.
 */
class OverlayWindowController(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val activeViews = LinkedHashMap<String, View>()

    fun renderRectangles(rectangles: List<OverlayRectangle>): Result<Int> {
        val bounds = DisplayBoundsProvider.getFullDisplayBounds(context)
        val desiredIds = rectangles.map { it.id }.toSet()

        val toRemove = activeViews.keys.filter { it !in desiredIds }
        for (id in toRemove) {
            removeViewSafely(id)
        }

        var renderedCount = 0
        for (rect in rectangles) {
            val clean = rect.sanitized()
            val pixelBounds = OverlayGeometry.computePixelBounds(
                rectangle = clean,
                displayWidthPx = bounds.widthPx,
                displayHeightPx = bounds.heightPx
            )

            if (!pixelBounds.isVisible) {
                removeViewSafely(clean.id)
                continue
            }

            val params = buildLayoutParams(clean, pixelBounds)
            val existingView = activeViews[clean.id]

            try {
                if (existingView == null) {
                    val overlayView = OpaqueBlackOverlayView(context).apply {
                        alpha = FULL_ALPHA
                        elevation = 0f
                        outlineProvider = null
                        // The overlay is touchable and consumes touches so they do not
                        // reach controls underneath the black bar.
                        isClickable = true
                        isFocusable = false
                        setOnTouchListener { _, _ -> true }
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            isForceDarkAllowed = false
                        }
                    }
                    windowManager.addView(overlayView, params)
                    activeViews[clean.id] = overlayView
                } else {
                    existingView.setBackgroundColor(SOLID_BLACK_COLOR)
                    existingView.alpha = FULL_ALPHA
                    existingView.invalidate()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        existingView.isForceDarkAllowed = false
                    }
                    windowManager.updateViewLayout(existingView, params)
                }
                renderedCount++
            } catch (e: SecurityException) {
                clearAll()
                return Result.failure(e)
            } catch (e: WindowManager.BadTokenException) {
                clearAll()
                return Result.failure(e)
            } catch (_: IllegalArgumentException) {
                activeViews.remove(clean.id)
            }
        }

        return Result.success(renderedCount)
    }

    fun clearAll() {
        val keys = activeViews.keys.toList()
        for (id in keys) {
            removeViewSafely(id)
        }
        activeViews.clear()
    }

    fun activeViewCount(): Int = activeViews.size

    private fun removeViewSafely(id: String) {
        val view = activeViews.remove(id) ?: return
        try {
            if (view.isAttachedToWindow) {
                windowManager.removeViewImmediate(view)
            } else {
                windowManager.removeView(view)
            }
        } catch (_: IllegalArgumentException) {
            // View was already detached by WindowManager
        } catch (_: Exception) {
            // Defensive guard during shutdown
        }
    }

    private fun buildLayoutParams(
        rectangle: OverlayRectangle,
        pixelBounds: PixelBounds
    ): WindowManager.LayoutParams {
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS

        return WindowManager.LayoutParams(
            pixelBounds.width,
            pixelBounds.height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.OPAQUE
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = pixelBounds.x
            y = pixelBounds.y
            alpha = FULL_ALPHA
            dimAmount = 0f
            title = "BlackBars:${rectangle.id}"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
                fitInsetsSides = 0
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    /**
     * A dedicated overlay surface that paints every pixel with opaque black using SRC
     * compositing. This deliberately replaces the destination pixels instead of blending
     * with whatever is behind the overlay.
     */
    private class OpaqueBlackOverlayView(context: Context) : View(context) {
        init {
            setBackgroundColor(SOLID_BLACK_COLOR)
            setWillNotDraw(false)
            setLayerType(View.LAYER_TYPE_NONE, null)
            alpha = FULL_ALPHA
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawColor(SOLID_BLACK_COLOR, PorterDuff.Mode.SRC)
        }
    }

    companion object {
        private const val SOLID_BLACK_COLOR: Int = 0xFF000000.toInt()
        private const val FULL_ALPHA: Float = 1.0f
    }
}
