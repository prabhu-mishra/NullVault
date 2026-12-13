package com.example.nullvault

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.os.Build
import com.example.nullvault.data.repository.VaultSettingsRepository
import com.example.nullvault.utils.clearPendingPasswordClip

/**
 * Quick Settings tile that locks NullVault. It sets the same persisted manual-lock flag as the
 * in-app lock button; a running app observes the flag and locks immediately, and a stopped app
 * opens locked.
 */
class LockVaultTileService : TileService() {
    private val settings by lazy { VaultSettingsRepository(applicationContext) }

    override fun onStartListening() {
        updateTile()
    }

    override fun onClick() {
        if (!settings.manualLockRequired()) {
            settings.setManualLockRequired(true)
            settings.setBackgroundedAtMillis(0L)
            clearPendingPasswordClip(applicationContext)
        }
        updateTile()
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val locked = settings.manualLockRequired()
        tile.state = if (locked) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        tile.label = getString(R.string.tile_lock_label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(if (locked) R.string.tile_locked else R.string.tile_tap_to_lock)
        }
        tile.contentDescription = getString(if (locked) R.string.tile_locked_description else R.string.tile_lock_description)
        tile.updateTile()
    }
}
