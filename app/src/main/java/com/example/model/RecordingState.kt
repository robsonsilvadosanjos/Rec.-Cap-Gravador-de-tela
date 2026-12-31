package com.example.model

import android.net.Uri

enum class RecordingPhase {
  IDLE,
  COUNTDOWN,
  RECORDING,
  PAUSED,
}

data class RecordingSessionState(
  val phase: RecordingPhase = RecordingPhase.IDLE,
  val countdownRemaining: Int = 0,
  val elapsedMillis: Long = 0L,
  val isMuted: Boolean = false,
  val isDrawingActive: Boolean = false,
  val isTouchThrough: Boolean = false,
  val isCameraPipActive: Boolean = false,
  val activeOutputName: String? = null,
  val lastSavedUri: Uri? = null,
  val errorMessage: String? = null,
) {
  val isActiveOrPaused: Boolean
    get() = phase == RecordingPhase.RECORDING || phase == RecordingPhase.PAUSED || phase == RecordingPhase.COUNTDOWN
}

data class RecordedVideoItem(
  val uri: Uri,
  val displayName: String,
  val durationMs: Long,
  val sizeBytes: Long,
  val dateModifiedSec: Long,
  val mimeType: String,
  val isFromCustomFolder: Boolean = false,
)
