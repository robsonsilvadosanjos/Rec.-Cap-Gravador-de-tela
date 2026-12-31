package com.example.recording

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.service.quicksettings.TileService
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.OutputTarget
import com.example.model.AudioSourceOption
import com.example.model.RecCapConfig
import com.example.model.RecordingPhase
import com.example.overlay.FacecamOverlayManager
import com.example.overlay.FloatingControlsOverlayManager
import com.example.overlay.ScreenDrawingOverlayManager
import com.example.tile.RecCapTileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ScreenRecordingService : Service() {

  companion object {
    const val CHANNEL_ID = "rec_cap_recording"
    const val NOTIF_ID = 1001

    const val ACTION_START = "com.example.action.START"
    const val ACTION_STOP = "com.example.action.STOP"
    const val ACTION_TOGGLE_PAUSE = "com.example.action.TOGGLE_PAUSE"
    const val ACTION_TOGGLE_MUTE = "com.example.action.TOGGLE_MUTE"
    const val ACTION_TOGGLE_DRAW = "com.example.action.TOGGLE_DRAW"
    const val ACTION_TOGGLE_CAMERA = "com.example.action.TOGGLE_CAMERA"
    const val ACTION_SYNC_COUNTDOWN = "com.example.action.SYNC_COUNTDOWN"
    const val ACTION_CANCEL_COUNTDOWN = "com.example.action.CANCEL_COUNTDOWN"

    const val EXTRA_RESULT_CODE = "result_code"
    const val EXTRA_RESULT_DATA = "result_data"
  }

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private lateinit var controller: RecordingController
  private lateinit var floatingOverlay: FloatingControlsOverlayManager
  private lateinit var drawingOverlay: ScreenDrawingOverlayManager
  private lateinit var facecamOverlay: FacecamOverlayManager

  private var engine: ScreenRecorderEngine? = null
  private var activeTarget: OutputTarget? = null
  private var activeConfig: RecCapConfig = RecCapConfig()
  private var timerJob: Job? = null
  private var elapsedMs = 0L
  private var lastTickNs = 0L
  private var isStopping = false

  override fun onCreate() {
    super.onCreate()
    controller = RecordingController.getInstance(this)
    createNotificationChannel()

    floatingOverlay =
      FloatingControlsOverlayManager(
        context = this,
        onTogglePause = { togglePause() },
        onToggleMute = { toggleMute() },
        onToggleCamera = { toggleCamera() },
        onToggleDraw = { toggleDrawing() },
        onStop = { stopCapture() },
      )
    drawingOverlay =
      ScreenDrawingOverlayManager(
        context = this,
        onTouchThroughChanged = { tt ->
          controller.updateSession { it.copy(isTouchThrough = tt) }
        },
        onClosed = {
          controller.updateSession { it.copy(isDrawingActive = false, isTouchThrough = false) }
          floatingOverlay.showOrUpdate(activeConfig, controller.sessionState.value)
        },
      )
    facecamOverlay = FacecamOverlayManager(this)
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_SYNC_COUNTDOWN -> {
        floatingOverlay.showOrUpdate(activeConfig, controller.sessionState.value)
      }
      ACTION_CANCEL_COUNTDOWN -> {
        floatingOverlay.hide()
        stopSelf()
      }
      ACTION_START -> {
        val code = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
        @Suppress("DEPRECATION")
        val data =
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
          } else {
            intent.getParcelableExtra(EXTRA_RESULT_DATA)
          }
        if (code == Activity.RESULT_OK && data != null) {
          startCapture(code, data)
        } else {
          stopSelf()
        }
      }
      ACTION_TOGGLE_PAUSE -> togglePause()
      ACTION_TOGGLE_MUTE -> toggleMute()
      ACTION_TOGGLE_DRAW -> toggleDrawing()
      ACTION_TOGGLE_CAMERA -> toggleCamera()
      ACTION_STOP -> stopCapture()
    }
    return START_NOT_STICKY
  }

  private fun startCapture(resultCode: Int, resultData: Intent) {
    serviceScope.launch {
      val config = controller.settingsRepository.configFlow.first()
      activeConfig = config

      startForegroundWithTypes(config)

      val projManager = getSystemService(MediaProjectionManager::class.java)
      val projection = projManager.getMediaProjection(resultCode, resultData)
      if (projection == null) {
        controller.updateSession {
          it.copy(phase = RecordingPhase.IDLE, errorMessage = getString(R.string.error_projection_unavailable))
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        return@launch
      }

      controller.privilegedAccessManager.applyRecordingTweaks(config)

      val target = controller.recordingsRepository.createOutputTarget(config.videoCodec, config.customStorageUri)
      activeTarget = target

      isStopping = false
      elapsedMs = 0L
      lastTickNs = System.nanoTime()

      val recorder =
        ScreenRecorderEngine(
          context = this@ScreenRecordingService,
          config = config,
          mediaProjection = projection,
          outputTarget = target,
          onError = { msg ->
            serviceScope.launch {
              controller.updateSession { it.copy(errorMessage = msg) }
              stopCapture()
            }
          },
          onProjectionStopped = {
            serviceScope.launch {
              stopCapture()
            }
          },
        )
      engine = recorder
      val started = recorder.start()
      if (!started) {
        engine = null
        activeTarget = null
        controller.recordingsRepository.finalizeOutputTarget(target, false)
        controller.privilegedAccessManager.restoreRecordingTweaks(config)
        controller.updateSession { it.copy(phase = RecordingPhase.IDLE, countdownRemaining = 0) }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        return@launch
      }

      controller.updateSession {
        it.copy(
          phase = RecordingPhase.RECORDING,
          countdownRemaining = 0,
          elapsedMillis = 0L,
          isMuted = false,
          isDrawingActive = false,
          isTouchThrough = false,
          isCameraPipActive = false,
          activeOutputName = target.displayName,
          errorMessage = null,
        )
      }

      floatingOverlay.showOrUpdate(config, controller.sessionState.value)
      updateNotification()
      requestTileRefresh()
      startTimerLoop()
    }
  }

  private fun startForegroundWithTypes(config: RecCapConfig) {
    val notification = buildNotification()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      var fgsType = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
      val wantAudio = config.audioSource != AudioSourceOption.NONE
      val hasMicPerm =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
      if (wantAudio && hasMicPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        fgsType = fgsType or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
      }
      val hasCamPerm =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
      if (hasCamPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        fgsType = fgsType or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
      }
      startForeground(NOTIF_ID, notification, fgsType)
    } else {
      startForeground(NOTIF_ID, notification)
    }
  }

  private fun startTimerLoop() {
    timerJob?.cancel()
    timerJob =
      serviceScope.launch {
        while (true) {
          delay(500L)
          val st = controller.sessionState.value
          if (st.phase == RecordingPhase.RECORDING) {
            val now = System.nanoTime()
            elapsedMs += (now - lastTickNs) / 1_000_000L
            lastTickNs = now
            controller.updateSession { it.copy(elapsedMillis = elapsedMs) }
            floatingOverlay.showOrUpdate(activeConfig, controller.sessionState.value)
            updateNotification()
          } else if (st.phase == RecordingPhase.PAUSED) {
            lastTickNs = System.nanoTime()
          } else {
            break
          }
        }
      }
  }

  private fun togglePause() {
    val current = controller.sessionState.value
    if (current.phase != RecordingPhase.RECORDING && current.phase != RecordingPhase.PAUSED) return
    val nextPaused = current.phase == RecordingPhase.RECORDING
    engine?.setPaused(nextPaused)
    lastTickNs = System.nanoTime()
    controller.updateSession {
      it.copy(phase = if (nextPaused) RecordingPhase.PAUSED else RecordingPhase.RECORDING)
    }
    floatingOverlay.showOrUpdate(activeConfig, controller.sessionState.value)
    updateNotification()
    requestTileRefresh()
  }

  private fun toggleMute() {
    val nextMuted = !controller.sessionState.value.isMuted
    engine?.setMuted(nextMuted)
    controller.updateSession { it.copy(isMuted = nextMuted) }
    floatingOverlay.showOrUpdate(activeConfig, controller.sessionState.value)
    updateNotification()
  }

  private fun toggleDrawing() {
    val nextDrawing = !controller.sessionState.value.isDrawingActive
    if (nextDrawing) {
      drawingOverlay.show()
    } else {
      drawingOverlay.hide()
    }
    controller.updateSession { it.copy(isDrawingActive = nextDrawing, isTouchThrough = false) }
    floatingOverlay.showOrUpdate(activeConfig, controller.sessionState.value)
    updateNotification()
  }

  private fun toggleCamera() {
    val nextCam = !controller.sessionState.value.isCameraPipActive
    val shown =
      if (nextCam) {
        facecamOverlay.show()
      } else {
        facecamOverlay.hide()
        false
      }
    controller.updateSession { it.copy(isCameraPipActive = shown) }
    floatingOverlay.showOrUpdate(activeConfig, controller.sessionState.value)
  }

  private fun stopCapture() {
    if (isStopping) return
    isStopping = true
    timerJob?.cancel()
    timerJob = null

    floatingOverlay.hide()
    drawingOverlay.hide()
    facecamOverlay.hide()

    val currentTarget = activeTarget
    val currentEngine = engine
    engine = null
    activeTarget = null

    serviceScope.launch {
      var savedValid = false
      runCatching {
        kotlinx.coroutines.withContext(Dispatchers.IO) {
          savedValid = currentEngine?.stop() ?: false
          if (currentTarget != null) {
            controller.recordingsRepository.finalizeOutputTarget(currentTarget, savedValid)
          }
          controller.privilegedAccessManager.restoreRecordingTweaks(activeConfig)
        }
      }
      controller.updateSession {
        it.copy(
          phase = RecordingPhase.IDLE,
          countdownRemaining = 0,
          elapsedMillis = 0L,
          isMuted = false,
          isDrawingActive = false,
          isTouchThrough = false,
          isCameraPipActive = false,
          activeOutputName = null,
          lastSavedUri = if (savedValid) currentTarget?.uri else null,
        )
      }
      requestTileRefresh()
      stopForeground(STOP_FOREGROUND_REMOVE)
      stopSelf()
    }
  }

  private fun buildNotification(): Notification {
    val state = controller.sessionState.value
    val isPaused = state.phase == RecordingPhase.PAUSED
    val title =
      if (isPaused) getString(R.string.notif_paused_title)
      else getString(R.string.notif_recording_title)

    val totalSec = state.elapsedMillis / 1000L
    val timeStr = String.format("%02d:%02d", totalSec / 60L, totalSec % 60L)

    val openIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val pauseIntent = servicePendingIntent(1, ACTION_TOGGLE_PAUSE)
    val muteIntent = servicePendingIntent(2, ACTION_TOGGLE_MUTE)
    val drawIntent = servicePendingIntent(3, ACTION_TOGGLE_DRAW)
    val stopIntent = servicePendingIntent(4, ACTION_STOP)

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_tile_record)
      .setContentTitle("$title • $timeStr")
      .setContentText(getString(R.string.notif_tap_to_open))
      .setContentIntent(openIntent)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .addAction(
        if (isPaused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause,
        if (isPaused) getString(R.string.btn_resume) else getString(R.string.btn_pause),
        pauseIntent,
      )
      .addAction(
        android.R.drawable.ic_btn_speak_now,
        if (state.isMuted) getString(R.string.btn_unmute) else getString(R.string.btn_mute),
        muteIntent,
      )
      .addAction(
        android.R.drawable.ic_menu_edit,
        getString(R.string.btn_draw),
        drawIntent,
      )
      .addAction(
        android.R.drawable.ic_delete,
        getString(R.string.btn_stop_recording),
        stopIntent,
      )
      .build()
  }

  private fun servicePendingIntent(reqCode: Int, action: String): PendingIntent {
    val intent = Intent(this, ScreenRecordingService::class.java).apply { this.action = action }
    return PendingIntent.getService(
      this,
      reqCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun updateNotification() {
    val nm = getSystemService(NotificationManager::class.java)
    nm.notify(NOTIF_ID, buildNotification())
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
          CHANNEL_ID,
          getString(R.string.notif_channel_name),
          NotificationManager.IMPORTANCE_LOW,
        ).apply {
          description = getString(R.string.notif_channel_desc)
        }
      getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
  }

  private fun requestTileRefresh() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      runCatching {
        TileService.requestListeningState(this, ComponentName(this, RecCapTileService::class.java))
      }
    }
  }

  override fun onDestroy() {
    timerJob?.cancel()
    floatingOverlay.hide()
    drawingOverlay.hide()
    facecamOverlay.hide()
    serviceScope.cancel()
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null
}
