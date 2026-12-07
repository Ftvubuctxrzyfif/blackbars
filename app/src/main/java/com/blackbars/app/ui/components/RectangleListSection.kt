package com.blackbars.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.blackbars.app.model.OverlayRectangle
import com.blackbars.app.ui.theme.AccentTextOnWhite
import com.blackbars.app.ui.theme.AccentWhite
import com.blackbars.app.ui.theme.OutlineDark
import com.blackbars.app.ui.theme.SurfaceDark
import com.blackbars.app.ui.theme.SurfaceVariantDark
import com.blackbars.app.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun RectangleListSection(
    rectangles: List<OverlayRectangle>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onAddRectangle: () -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Rectangles (${rectangles.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                Button(
                    onClick = onAddRectangle,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentWhite,
                        contentColor = AccentTextOnWhite
                    )
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Rectangle")
                }
            }

            if (rectangles.isEmpty()) {
                Text(
                    text = "No rectangles configured yet. Tap Add Rectangle to create an overlay.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rectangles.forEachIndexed { index, rect ->
                        val isSelected = rect.id == selectedId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(rect.id) },
                            color = if (isSelected) SurfaceVariantDark else SurfaceDark,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) AccentWhite else OutlineDark
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${index + 1}. ${rect.label}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "X %.1f%% · Y %.1f%% · W %.1f%% · H %.1f%%",
                                            rect.xPercent,
                                            rect.yPercent,
                                            rect.widthPercent,
                                            rect.heightPercent
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary
                                    )
                                }
                                if (isSelected) {
                                    Text(
                                        text = "Editing",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AccentWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
