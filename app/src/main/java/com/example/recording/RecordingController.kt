package com.example.recording

import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.RecordingsRepository
import com.example.data.SettingsRepository
import com.example.model.RecordingPhase
import com.example.model.RecordingSessionState
import com.example.privileged.PrivilegedAccessManager
import com.example.projection.MediaProjectionRequestActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RecordingController(private val appContext: Context) {

  val settingsRepository = SettingsRepository(appContext)
  val recordingsRepository = RecordingsRepository(appContext)
  val privilegedAccessManager = PrivilegedAccessManager(appContext)

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val _sessionState = MutableStateFlow(RecordingSessionState())
  val sessionState: StateFlow<RecordingSessionState> = _sessionState.asStateFlow()

  private var countdownJob: Job? = null

  fun updateSession(transform: (RecordingSessionState) -> RecordingSessionState) {
    _sessionState.update(transform)
  }

  fun requestStartRecording(context: Context) {
    val phase = _sessionState.value.phase
    if (phase != RecordingPhase.IDLE) return

    scope.launch {
      val config = settingsRepository.configFlow.first()
      val countdown = config.countdownSeconds.coerceAtLeast(0)
      if (countdown > 0) {
        countdownJob?.cancel()
        countdownJob =
          scope.launch {
            for (sec in countdown downTo 1) {
              _sessionState.update {
                it.copy(phase = RecordingPhase.COUNTDOWN, countdownRemaining = sec, errorMessage = null)
              }
              sendCountdownServiceSync()
              delay(1000L)
            }
            launchProjectionPrompt(context)
          }
      } else {
        launchProjectionPrompt(context)
      }
    }
  }

  fun cancelCountdown() {
    countdownJob?.cancel()
    countdownJob = null
    _sessionState.update { it.copy(phase = RecordingPhase.IDLE, countdownRemaining = 0) }
    sendServiceAction(ScreenRecordingService.ACTION_CANCEL_COUNTDOWN)
  }

  private fun launchProjectionPrompt(context: Context) {
    val intent =
      Intent(context, MediaProjectionRequestActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    context.startActivity(intent)
  }

  private fun sendCountdownServiceSync() {
    // Sync countdown display if overlay permission is granted
    val intent =
      Intent(appContext, ScreenRecordingService::class.java).apply {
        action = ScreenRecordingService.ACTION_SYNC_COUNTDOWN
      }
    runCatching { appContext.startService(intent) }
  }

  fun togglePauseResume() {
    sendServiceAction(ScreenRecordingService.ACTION_TOGGLE_PAUSE)
  }

  fun toggleMute() {
    sendServiceAction(ScreenRecordingService.ACTION_TOGGLE_MUTE)
  }

  fun toggleDrawing() {
    sendServiceAction(ScreenRecordingService.ACTION_TOGGLE_DRAW)
  }

  fun toggleCameraPip() {
    sendServiceAction(ScreenRecordingService.ACTION_TOGGLE_CAMERA)
  }

  fun stopRecording() {
    if (_sessionState.value.phase == RecordingPhase.COUNTDOWN) {
      cancelCountdown()
      return
    }
    sendServiceAction(ScreenRecordingService.ACTION_STOP)
  }

  fun toggleFromTile(context: Context) {
    when (_sessionState.value.phase) {
      RecordingPhase.IDLE -> requestStartRecording(context)
      RecordingPhase.COUNTDOWN -> cancelCountdown()
      RecordingPhase.RECORDING, RecordingPhase.PAUSED -> stopRecording()
    }
  }

  fun onProjectionResult(resultCode: Int, data: Intent?) {
    if (data == null) {
      _sessionState.update { it.copy(phase = RecordingPhase.IDLE, countdownRemaining = 0) }
      return
    }
    val intent =
      Intent(appContext, ScreenRecordingService::class.java).apply {
        action = ScreenRecordingService.ACTION_START
        putExtra(ScreenRecordingService.EXTRA_RESULT_CODE, resultCode)
        putExtra(ScreenRecordingService.EXTRA_RESULT_DATA, data)
      }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      appContext.startForegroundService(intent)
    } else {
      appContext.startService(intent)
    }
  }

  private fun sendServiceAction(action: String) {
    val intent = Intent(appContext, ScreenRecordingService::class.java).apply { this.action = action }
    runCatching { appContext.startService(intent) }
  }

  companion object {
    @Volatile private var instance: RecordingController? = null

    fun getInstance(context: Context): RecordingController {
      return instance ?: synchronized(this) {
        instance ?: RecordingController(context.applicationContext).also { instance = it }
      }
    }
  }
}
