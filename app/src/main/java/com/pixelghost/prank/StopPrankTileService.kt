package com.pixelghost.prank

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class StopPrankTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        PixelOverlayService.stopPrank(applicationContext)
        updateTileState()
    }

    private fun updateTileState() {
        qsTile?.let { tile ->
            val active = PrankStateRepository.isPrankActive.value || PrankStateRepository.isWaitingTrigger.value
            tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            tile.label = "Stop Pixel Defect"
            tile.updateTile()
        }
    }
}
