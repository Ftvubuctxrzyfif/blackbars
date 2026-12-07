package com.blackbars.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.blackbars.app.model.OverlayRectangle
import com.blackbars.app.ui.theme.AccentWhite
import com.blackbars.app.ui.theme.OutlineDark
import com.blackbars.app.ui.theme.StatusErrorRed
import com.blackbars.app.ui.theme.SurfaceDark
import com.blackbars.app.ui.theme.SurfaceVariantDark
import com.blackbars.app.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun RectangleEditorCard(
    rectangle: OverlayRectangle?,
    onUpdate: ((OverlayRectangle) -> OverlayRectangle) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SurfaceDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, OutlineDark)
    ) {
        if (rectangle == null) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Select a rectangle above to edit its position and dimensions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            return@Surface
        }

        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Edit ${rectangle.label}",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = StatusErrorRed
                    ),
                    border = BorderStroke(1.dp, StatusErrorRed.copy(alpha = 0.6f))
                ) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete")
                }
            }

            PercentageSliderRow(
                label = "Horizontal Position (X)",
                value = rectangle.xPercent,
                onValueChange = { next -> onUpdate { it.copy(xPercent = roundToHalf(next)) } }
            )

            PercentageSliderRow(
                label = "Vertical Position (Y)",
                value = rectangle.yPercent,
                onValueChange = { next -> onUpdate { it.copy(yPercent = roundToHalf(next)) } }
            )

            PercentageSliderRow(
                label = "Width",
                value = rectangle.widthPercent,
                onValueChange = { next -> onUpdate { it.copy(widthPercent = roundToHalf(next)) } }
            )

            PercentageSliderRow(
                label = "Height",
                value = rectangle.heightPercent,
                onValueChange = { next -> onUpdate { it.copy(heightPercent = roundToHalf(next)) } }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onUpdate {
                            it.copy(
                                xPercent = 0f,
                                yPercent = 0f,
                                widthPercent = 100f,
                                heightPercent = 100f
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Full Screen (100%)")
                }
                OutlinedButton(
                    onClick = {
                        onUpdate {
                            it.copy(
                                xPercent = 0f,
                                yPercent = 0f,
                                widthPercent = 100f,
                                heightPercent = 10f
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Top Bar (10%)")
                }
            }
        }
    }
}

@Composable
private fun PercentageSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Slider(
                value = value.coerceIn(0f, 100f),
                onValueChange = onValueChange,
                valueRange = 0f..100f,
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = AccentWhite,
                    activeTrackColor = AccentWhite,
                    inactiveTrackColor = SurfaceVariantDark
                )
            )
            Text(
                text = String.format(Locale.US, "%5.1f%%", value.coerceIn(0f, 100f)),
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

private fun roundToHalf(value: Float): Float {
    return ((value * 2f).roundToInt() / 2f).coerceIn(0f, 100f)
}
