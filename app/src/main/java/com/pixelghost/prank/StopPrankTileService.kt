package com.pixelghost.prank

import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi

@RequiresApi(Build.VERSION_CODES.N)
class StopPrankTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        val isRunning = PrankStateRepository.isOverlayActive.value ||
            PrankStateRepository.isWaitingTrigger.value

        if (isRunning) {
            stopService(Intent(this, PixelOverlayService::class.java))
            PrankStateRepository.setOverlayActive(false)
            PrankStateRepository.setWaitingTrigger(false)
        }
        updateTileState()
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        val isRunning = PrankStateRepository.isOverlayActive.value ||
            PrankStateRepository.isWaitingTrigger.value

        tile.label = "Stop Pixel Defect"
        tile.state = if (isRunning) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (isRunning) "Tap to Stop" else "Idle"
        }
        tile.updateTile()
    }
}
