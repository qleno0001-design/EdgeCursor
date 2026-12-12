package com.custom.edgecursor

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.view.accessibility.AccessibilityManager

class EdgeTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        if (!isServiceEnabled()) {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startActivityAndCollapse(android.app.PendingIntent.getActivity(this, 0, intent, android.app.PendingIntent.FLAG_IMMUTABLE))
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
            return
        }
        val prefs = getSharedPreferences("edge_prefs", Context.MODE_PRIVATE)
        val current = prefs.getBoolean("triggers_visible", true)
        prefs.edit().putBoolean("triggers_visible", !current).apply()
        updateTileState()
    }

    private fun isServiceEnabled(): Boolean {
        val am = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        return am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).any {
            it.resolveInfo.serviceInfo.packageName == packageName &&
            it.resolveInfo.serviceInfo.name == EdgeCursorService::class.java.name
        }
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        if (!isServiceEnabled()) {
            tile.state = Tile.STATE_INACTIVE
            tile.label = "EdgeCursor (Setup)"
            tile.updateTile()
            return
        }
        val prefs = getSharedPreferences("edge_prefs", Context.MODE_PRIVATE)
        val isVisible = prefs.getBoolean("triggers_visible", true)
        tile.state = if (isVisible) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = if (isVisible) "EdgeCursor: ON" else "EdgeCursor: OFF"
        tile.updateTile()
    }
}