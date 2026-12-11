package com.blackbars.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.content.ComponentName
import android.graphics.drawable.Icon
import android.app.PendingIntent
import android.content.Intent
import android.service.quicksettings.TileService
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
                    onAddQuickSettingsTile = { requestQuickSettingsTile() }
                )
            }
        }
    }
    private fun requestQuickSettingsTile() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val component = ComponentName(this, com.blackbars.app.service.BlackBarsTileService::class.java)
            val resultIntent = PendingIntent.getActivity(
                this,
                3106,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            TileService.requestAddTileService(
                this,
                component,
                getString(com.blackbars.app.R.string.qs_tile_label),
                Icon.createWithResource(this, com.blackbars.app.R.drawable.ic_qs_blackbars),
                resultIntent
            )
        }
    }

}
