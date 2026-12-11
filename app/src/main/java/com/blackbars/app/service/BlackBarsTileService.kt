package com.blackbars.app.service

import android.content.Intent
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.blackbars.app.MainActivity
import com.blackbars.app.data.OverlayRepository

/** Quick Settings switch for the existing BlackBars overlay service. */
class BlackBarsTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val repository = OverlayRepository(applicationContext)

        if (!Settings.canDrawOverlays(this)) {
            // Open the app so the user can grant the required overlay permission.
            startActivity(Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            })
            return
        }

        val enable = !repository.isOverlaysDesiredActive()
        if (enable) {
            OverlayForegroundService.startOrUpdate(applicationContext)
        } else {
            OverlayForegroundService.stop(applicationContext)
        }
        qsTile?.state = if (enable) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        qsTile?.updateTile()
    }

    private fun refreshTile() {
        val active = OverlayRepository(applicationContext).isOverlaysDesiredActive()
        qsTile?.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        qsTile?.label = getString(com.blackbars.app.R.string.qs_tile_label)
        qsTile?.updateTile()
    }
}
