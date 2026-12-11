package com.blackbars.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.blackbars.app.ui.BlackBarsUiState
import com.blackbars.app.ui.components.PermissionBanner
import com.blackbars.app.ui.components.RectangleEditorCard
import com.blackbars.app.ui.components.RectangleListSection
import com.blackbars.app.ui.components.ScreenPreviewCard
import com.blackbars.app.ui.theme.AccentTextOnWhite
import com.blackbars.app.ui.theme.AccentWhite
import com.blackbars.app.ui.theme.BackgroundDark
import com.blackbars.app.ui.theme.OutlineDark
import com.blackbars.app.ui.theme.StatusActiveGreen
import com.blackbars.app.ui.theme.StatusErrorRed
import com.blackbars.app.ui.theme.SurfaceDark
import com.blackbars.app.ui.theme.TextSecondary

@Composable
fun MainScreen(
    uiState: BlackBarsUiState,
    displayAspectRatio: Float,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onAddRectangle: () -> Unit,
    onSelectRectangle: (String) -> Unit,
    onUpdateSelectedRectangle: ((com.blackbars.app.model.OverlayRectangle) -> com.blackbars.app.model.OverlayRectangle) -> Unit,
    onDeleteSelectedRectangle: () -> Unit,
    onSaveConfiguration: () -> Unit,
    onReloadSavedConfiguration: () -> Unit,
    onStartOverlays: () -> Unit,
    onStopOverlays: () -> Unit,
    onAddQuickSettingsTile: () -> Unit
) {
    Scaffold(
        containerColor = BackgroundDark,
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "BlackBars v${com.blackbars.app.BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = if (uiState.isOverlaysRunning) {
                            "Service active (${uiState.activeOverlayCount} overlay${if (uiState.activeOverlayCount == 1) "" else "s"})"
                        } else {
                            "Service stopped"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (uiState.isOverlaysRunning) StatusActiveGreen else TextSecondary
                    )
                }
            }

            PermissionBanner(
                hasOverlayPermission = uiState.hasOverlayPermission,
                hasNotificationPermission = uiState.hasNotificationPermission,
                onRequestOverlayPermission = onRequestOverlayPermission,
                onRequestNotificationPermission = onRequestNotificationPermission
            )

            // Primary Service Control Actions
            Surface(
                modifier = Modifier.fillMaxWidth(),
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onStartOverlays,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentWhite,
                                contentColor = AccentTextOnWhite
                            )
                        ) {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (uiState.isOverlaysRunning) "Update Overlays" else "Start Overlays")
                        }

                        OutlinedButton(
                            onClick = onStopOverlays,
                            enabled = uiState.isOverlaysRunning,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(
                                1.dp,
                                if (uiState.isOverlaysRunning) StatusErrorRed else OutlineDark
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (uiState.isOverlaysRunning) StatusErrorRed else TextSecondary
                            )
                        ) {
                            Icon(imageVector = Icons.Default.Stop, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Stop Overlays")
                        }
                    }

                    OutlinedButton(
                        onClick = onAddQuickSettingsTile,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add BlackBars to Quick Settings")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSaveConfiguration,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Save, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (uiState.hasUnsavedChanges) "Save Config*" else "Save Config")
                        }

                        OutlinedButton(
                            onClick = onReloadSavedConfiguration,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reload Saved")
                        }
                    }

                    uiState.errorMessage?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusErrorRed
                        )
                    }
                    uiState.statusMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            RectangleListSection(
                rectangles = uiState.rectangles,
                selectedId = uiState.selectedId,
                onSelect = onSelectRectangle,
                onAddRectangle = onAddRectangle
            )

            RectangleEditorCard(
                rectangle = uiState.selectedRectangle,
                onUpdate = onUpdateSelectedRectangle,
                onDelete = onDeleteSelectedRectangle
            )

            ScreenPreviewCard(
                rectangles = uiState.rectangles,
                selectedId = uiState.selectedId,
                displayAspectRatio = displayAspectRatio
            )
        }
    }
}
