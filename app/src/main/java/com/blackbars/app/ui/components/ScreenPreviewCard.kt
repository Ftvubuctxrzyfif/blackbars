package com.blackbars.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.blackbars.app.model.OverlayRectangle
import com.blackbars.app.ui.theme.OutlineDark
import com.blackbars.app.ui.theme.SurfaceDark
import com.blackbars.app.ui.theme.TextSecondary

@Composable
fun ScreenPreviewCard(
    rectangles: List<OverlayRectangle>,
    selectedId: String?,
    displayAspectRatio: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SurfaceDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, OutlineDark)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Full-Screen Overlay Preview",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "${rectangles.size} active",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }

            Box(
                modifier = Modifier
                    .widthIn(max = 180.dp)
                    .aspectRatio(displayAspectRatio.coerceIn(0.42f, 2.2f)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Simulated underlying screen background
                    drawRect(color = Color(0xFF283044))

                    // Subtle status bar & nav bar boundary guides
                    val statusHeight = size.height * 0.045f
                    val navHeight = size.height * 0.055f
                    drawRect(
                        color = Color(0xFF333D54),
                        topLeft = Offset.Zero,
                        size = Size(size.width, statusHeight)
                    )
                    drawRect(
                        color = Color(0xFF333D54),
                        topLeft = Offset(0f, size.height - navHeight),
                        size = Size(size.width, navHeight)
                    )

                    // Render rectangles in exact stack order
                    rectangles.forEach { rect ->
                        val left = (rect.xPercent / 100f) * size.width
                        val top = (rect.yPercent / 100f) * size.height
                        val w = (rect.widthPercent / 100f) * size.width
                        val h = (rect.heightPercent / 100f) * size.height

                        if (w > 0f && h > 0f) {
                            drawRect(
                                color = Color.Black,
                                topLeft = Offset(left, top),
                                size = Size(w, h)
                            )
                            if (rect.id == selectedId) {
                                drawRect(
                                    color = Color(0xFF60A5FA),
                                    topLeft = Offset(left, top),
                                    size = Size(w, h),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }
                    }

                    // Screen outer border
                    drawRect(
                        color = Color(0xFF475569),
                        topLeft = Offset.Zero,
                        size = size,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }

            Text(
                text = "Includes status & navigation bar regions where OS allows. Lock screen, notification shade, and system permission dialogs remain protected by Android.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}
