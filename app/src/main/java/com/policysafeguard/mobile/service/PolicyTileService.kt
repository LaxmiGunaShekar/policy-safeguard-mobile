package com.policysafeguard.mobile.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import com.policysafeguard.mobile.MainActivity

/**
 * Android Quick Settings Tile ("Scan Policy"):
 * Lets users scan ANY screen on demand — even short dialogs or apps where
 * the floating pill was dismissed. Falls back to opening Policy Safeguard
 * (for Screenshot OCR / Paste) if the target app blocks Accessibility (FLAG_SECURE).
 */
class PolicyTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            label = "Scan Policy"
            state = if (PolicyAccessibilityService.instance != null) {
                Tile.STATE_ACTIVE
            } else {
                Tile.STATE_INACTIVE
            }
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val svc = PolicyAccessibilityService.instance
        if (svc != null && svc.triggerManualScan()) {
            return
        }

        val hint = if (svc == null) {
            "Enable Accessibility Scanner or use Screenshot OCR"
        } else {
            "App blocked screen reading — share a screenshot for OCR!"
        }
        Toast.makeText(this, hint, Toast.LENGTH_LONG).show()

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
