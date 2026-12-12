package com.custom.edgecursor

import android.content.Context
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class EdgeTileService : TileService() {

    override fun onTileAdded() {
        super.onTileAdded()
        syncTile()
    }

    override fun onStartListening() {
        super.onStartListening()
        syncTile()
    }

    override fun onClick() {
        super.onClick()
        val prefs = getSharedPreferences("edge_prefs", Context.MODE_PRIVATE)
        val nextState = !prefs.getBoolean("triggers_visible", true)
        prefs.edit().putBoolean("triggers_visible", nextState).commit()
        syncTile()
    }

    private fun syncTile() {
        val tile = qsTile ?: return
        val isVisible = getSharedPreferences("edge_prefs", Context.MODE_PRIVATE).getBoolean("triggers_visible", true)
        tile.state = if (isVisible) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = if (isVisible) "EdgeCursor: ON" else "EdgeCursor: OFF"
        tile.updateTile()
    }
}