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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    onAddQuickSettingsTile: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onSetAppBlocked: (String, Boolean) -> Unit,
    onSetAllAppsBlocked: (Boolean) -> Unit,
    profileTargetPackage: String?,
    appsWithProfiles: Set<String>,
    onSelectProfileTarget: (String) -> Unit,
    onSaveAppProfile: () -> Unit,
    onLoadAppProfile: () -> Unit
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

            AppVisibilitySection(
                apps = uiState.installedApps,
                blockedPackages = uiState.blockedPackages,
                hasUsageAccess = uiState.hasUsageAccess,
                onRequestUsageAccess = onRequestUsageAccess,
                onSetAppBlocked = onSetAppBlocked,
                onSetAllAppsBlocked = onSetAllAppsBlocked,
                profileTargetPackage = uiState.profileTargetPackage,
                appsWithProfiles = uiState.appsWithProfiles,
                onSelectProfileTarget = onSelectProfileTarget,
                onSaveAppProfile = onSaveAppProfile,
                onLoadAppProfile = onLoadAppProfile
            )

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


@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private fun AppVisibilitySection(
    apps: List<com.blackbars.app.model.InstalledAppEntry>,
    blockedPackages: Set<String>,
    hasUsageAccess: Boolean,
    onRequestUsageAccess: () -> Unit,
    onSetAppBlocked: (String, Boolean) -> Unit,
    onSetAllAppsBlocked: (Boolean) -> Unit,
    profileTargetPackage: String?,
    appsWithProfiles: Set<String>,
    onSelectProfileTarget: (String) -> Unit,
    onSaveAppProfile: () -> Unit,
    onLoadAppProfile: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = SurfaceDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, OutlineDark)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("App Visibility", style = MaterialTheme.typography.titleMedium)
            Text(
                "Choose apps where BlackBars must be hidden. All other apps remain allowed.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            if (!hasUsageAccess) {
                Text(
                    "Usage access is required so Android can tell which app is currently open.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusErrorRed
                )
                Button(onClick = onRequestUsageAccess, modifier = Modifier.fillMaxWidth()) {
                    Text("Grant Usage Access")
                }
            } else {
                Text("Usage access granted", color = StatusActiveGreen, style = MaterialTheme.typography.bodySmall)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onSetAllAppsBlocked(false) }) { Text("Allow all") }
                TextButton(onClick = { onSetAllAppsBlocked(true) }) { Text("Block all") }
            }
            Text("Per-app rectangle profiles", style = MaterialTheme.typography.titleSmall)
            var profileMenuExpanded by remember { mutableStateOf(false) }
            val selectedProfileApp = apps.firstOrNull { it.packageName == profileTargetPackage }
            androidx.compose.material3.ExposedDropdownMenuBox(
                expanded = profileMenuExpanded,
                onExpandedChange = { profileMenuExpanded = !profileMenuExpanded }
            ) {
                OutlinedTextField(
                    value = selectedProfileApp?.label ?: "Choose an app",
                    onValueChange = {}, readOnly = true, modifier = Modifier.menuAnchor().fillMaxWidth(),
                    label = { Text("App profile") }
                )
                ExposedDropdownMenu(
                    expanded = profileMenuExpanded,
                    onDismissRequest = { profileMenuExpanded = false }
                ) {
                    apps.forEach { app ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(app.label) },
                            onClick = { onSelectProfileTarget(app.packageName); profileMenuExpanded = false }
                        )
                    }
                }
            }
            Text("Save the current rectangle layout for the selected app, or load its saved layout. Apps without a profile use the default layout.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onSaveAppProfile, enabled = profileTargetPackage != null, modifier = Modifier.weight(1f)) { Text("Save for app") }
                OutlinedButton(onClick = onLoadAppProfile, enabled = profileTargetPackage in appsWithProfiles, modifier = Modifier.weight(1f)) { Text("Load profile") }
            }
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Search apps") }
            )
            val filteredApps = apps.filter {
                it.label.contains(search, ignoreCase = true) || it.packageName.contains(search, ignoreCase = true)
            }
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                filteredApps.forEach { app ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.bodyMedium)
                            Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Checkbox(
                            checked = app.packageName in blockedPackages,
                            onCheckedChange = { blocked -> onSetAppBlocked(app.packageName, blocked) }
                        )
                    }
                }
                if (filteredApps.isEmpty()) Text("No matching apps", color = TextSecondary)
            }
            Text(
                "Checked apps are blocked. BlackBars also hides its own overlays while you open its settings.",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}
