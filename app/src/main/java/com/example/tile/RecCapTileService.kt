package com.example.tile

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.R
import com.example.model.RecordingPhase
import com.example.recording.RecordingController

class RecCapTileService : TileService() {

  override fun onStartListening() {
    super.onStartListening()
    refreshTile()
  }

  override fun onClick() {
    super.onClick()
    val controller = RecordingController.getInstance(this)
    if (isLocked) {
      unlockAndRun {
        controller.toggleFromTile(this)
        refreshTile()
      }
    } else {
      controller.toggleFromTile(this)
      refreshTile()
    }
  }

  private fun refreshTile() {
    val tile = qsTile ?: return
    val state = RecordingController.getInstance(this).sessionState.value
    tile.label = getString(R.string.tile_label)
    when (state.phase) {
      RecordingPhase.IDLE -> {
        tile.state = Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          tile.subtitle = getString(R.string.status_idle)
        }
      }
      RecordingPhase.COUNTDOWN -> {
        tile.state = Tile.STATE_ACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          tile.subtitle = getString(R.string.status_countdown, state.countdownRemaining)
        }
      }
      RecordingPhase.RECORDING -> {
        tile.state = Tile.STATE_ACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          tile.subtitle = getString(R.string.status_recording)
        }
      }
      RecordingPhase.PAUSED -> {
        tile.state = Tile.STATE_ACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          tile.subtitle = getString(R.string.status_paused)
        }
      }
    }
    tile.updateTile()
  }
}
