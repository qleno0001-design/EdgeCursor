package com.custom.edgecursor

import android.content.Context
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class EdgeTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        val prefs = getSharedPreferences("edge_prefs", Context.MODE_PRIVATE)
        val current = prefs.getBoolean("triggers_visible", true)
        prefs.edit().putBoolean("triggers_visible", !current).apply()
        updateTileState()
    }

    private fun updateTileState() {
        val prefs = getSharedPreferences("edge_prefs", Context.MODE_PRIVATE)
        val isVisible = prefs.getBoolean("triggers_visible", true)
        qsTile?.apply {
            state = if (isVisible) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = if (isVisible) "EdgeCursor: ON" else "EdgeCursor: OFF"
            updateTile()
        }
    }
}