package com.blackbars.app

import android.Manifest
import android.app.StatusBarManager
import android.provider.Settings
import android.content.ComponentName
import android.graphics.drawable.Icon
import android.widget.Toast
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blackbars.app.overlay.DisplayBoundsProvider
import com.blackbars.app.service.BlackItTileService
import com.blackbars.app.R
import com.blackbars.app.ui.BlackBarsViewModel
import com.blackbars.app.ui.screens.MainScreen
import com.blackbars.app.ui.theme.BlackBarsTheme
import com.blackbars.app.util.PermissionHelper

class MainActivity : ComponentActivity() {

    private val viewModel: BlackBarsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            BlackBarsTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current

                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) {
                    viewModel.refreshPermissions()
                }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            viewModel.refreshPermissions()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                val bounds = DisplayBoundsProvider.getFullDisplayBounds(context)
                val aspectRatio = bounds.widthPx.toFloat() / bounds.heightPx.toFloat()

                MainScreen(
                    uiState = uiState,
                    displayAspectRatio = aspectRatio,
                    onRequestOverlayPermission = {
                        PermissionHelper.openOverlayPermissionSettings(context)
                    },
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onAddRectangle = viewModel::addRectangle,
                    onSelectRectangle = viewModel::selectRectangle,
                    onUpdateSelectedRectangle = viewModel::updateSelectedRectangle,
                    onDeleteSelectedRectangle = viewModel::deleteSelectedRectangle,
                    onSaveConfiguration = viewModel::saveConfiguration,
                    onReloadSavedConfiguration = viewModel::reloadSavedConfiguration,
                    onStartOverlays = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !PermissionHelper.hasNotificationPermission(context)
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        viewModel.startOverlays()
                    },
                    onStopOverlays = viewModel::stopOverlays,
                    onAddQuickSettingsTile = { requestQuickSettingsTile() },
                    onRequestUsageAccess = {
                        startActivity(android.content.Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    },
                    onSetAppBlocked = viewModel::setAppBlocked,
                    onSetAllAppsBlocked = viewModel::setAllAppsBlocked,
                    profileTargetPackage = uiState.profileTargetPackage,
                    appsWithProfiles = uiState.appsWithProfiles,
                    onSelectProfileTarget = viewModel::selectProfileTarget,
                    onSaveAppProfile = viewModel::saveProfileForSelectedApp,
                    onLoadAppProfile = viewModel::loadProfileForSelectedApp
                )
            }
        }
    }

    private fun requestQuickSettingsTile() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val statusBarManager = getSystemService(StatusBarManager::class.java)
            if (statusBarManager == null) {
                Toast.makeText(this, "Quick Settings service is unavailable.", Toast.LENGTH_LONG).show()
                return
            }

            statusBarManager.requestAddTileService(
                ComponentName(this, BlackItTileService::class.java),
                getString(R.string.qs_tile_label),
                Icon.createWithResource(this, R.drawable.ic_qs_blackit),
                mainExecutor
            ) { result: Int ->
                val message = when (result) {
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                        "BlackBars tile added to Quick Settings."
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                        "BlackBars tile is already in Quick Settings."
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED ->
                        "Tile was not added. Add it from Edit Quick Settings."
                    else -> "Quick Settings request finished (code $result)."
                }
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(
                this,
                "Open Quick Settings, tap Edit, then add BlackBars.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
