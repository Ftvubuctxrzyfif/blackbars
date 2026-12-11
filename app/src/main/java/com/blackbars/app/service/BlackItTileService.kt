package com.blackbars.app.service

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.blackbars.app.MainActivity
import com.blackbars.app.data.OverlayRepository
import com.blackbars.app.R

/**
 * Quick Settings toggle for the existing overlay foreground service.
 * It only starts/stops the existing overlays; rendering behavior remains unchanged.
 */
class BlackItTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val repository = OverlayRepository(applicationContext)

        if (repository.isOverlaysDesiredActive()) {
            OverlayForegroundService.stop(applicationContext)
            repository.setOverlaysDesiredActive(false)
        } else {
            if (!Settings.canDrawOverlays(this)) {
                val permissionIntent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivityAndCollapse(permissionIntent)
                refreshTile()
                return
            }

            val rectangles = repository.loadRectangles()
            if (rectangles.isEmpty()) {
                val appIntent = Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                startActivityAndCollapse(appIntent)
                refreshTile()
                return
            }

            repository.setOverlaysDesiredActive(true)
            OverlayForegroundService.startOrUpdate(applicationContext, rectangles)
        }

        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val active = OverlayRepository(applicationContext).isOverlaysDesiredActive()
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.qs_tile_label)
        tile.contentDescription = if (active) {
            "BlackBars overlays are on"
        } else {
            "BlackBars overlays are off"
        }
        tile.updateTile()
    }
}
