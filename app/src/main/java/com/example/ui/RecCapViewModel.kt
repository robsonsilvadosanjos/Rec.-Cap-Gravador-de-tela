package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.locale.LocaleHelper
import com.example.model.AppLanguage
import com.example.model.AppVisualStyle
import com.example.model.AudioSourceOption
import com.example.model.FloatingStyle
import com.example.model.PrivilegedBackend
import com.example.model.RecCapConfig
import com.example.model.RecordedVideoItem
import com.example.model.RecordingOrientation
import com.example.model.RecordingSessionState
import com.example.model.VideoCodec
import com.example.privileged.BackendAvailability
import com.example.privileged.PrivilegedStatusSnapshot
import com.example.recording.CodecCapabilityHelper
import com.example.recording.RecordingController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RecCapViewModel(application: Application) : AndroidViewModel(application) {
  private val controller = RecordingController.getInstance(application)
  private val settingsRepo = controller.settingsRepository
  private val recordingsRepo = controller.recordingsRepository
  private val privilegedManager = controller.privilegedAccessManager

  val config: StateFlow<RecCapConfig> =
    settingsRepo.configFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = RecCapConfig(),
    )

  val sessionState: StateFlow<RecordingSessionState> = controller.sessionState

  private val _recordings = MutableStateFlow<List<RecordedVideoItem>>(emptyList())
  val recordings: StateFlow<List<RecordedVideoItem>> = _recordings.asStateFlow()

  private val _privilegedStatus = MutableStateFlow(PrivilegedStatusSnapshot())
  val privilegedStatus: StateFlow<PrivilegedStatusSnapshot> = _privilegedStatus.asStateFlow()

  private val _codecSupport = MutableStateFlow<Map<VideoCodec, Boolean>>(emptyMap())
  val codecSupport: StateFlow<Map<VideoCodec, Boolean>> = _codecSupport.asStateFlow()

  init {
    _codecSupport.value = VideoCodec.entries.associateWith { CodecCapabilityHelper.isCodecSupported(it) }
    refreshPrivilegedAndAutoGrant()
    refreshRecordings()

    viewModelScope.launch {
      sessionState.collect { st ->
        if (st.lastSavedUri != null) {
          refreshRecordings()
        }
      }
    }
  }

  fun refreshPrivilegedAndAutoGrant() {
    viewModelScope.launch {
      val current = settingsRepo.configFlow.first()
      var snap = privilegedManager.probeStatus(current)
      val selectedAvail = snap.backendAvailability[current.privilegedBackend]
      if (selectedAvail == BackendAvailability.AVAILABLE_AUTHORIZED &&
        (!snap.hasAudio || !snap.hasOverlay || !snap.hasNotifications || !snap.hasCamera)
      ) {
        privilegedManager.autoGrantSupportedPermissions(current.privilegedBackend)
        snap = privilegedManager.probeStatus(current)
      }
      _privilegedStatus.value = snap
    }
  }

  fun autoGrantPermissionsNow() {
    viewModelScope.launch {
      val current = config.value
      privilegedManager.autoGrantSupportedPermissions(current.privilegedBackend)
      _privilegedStatus.value = privilegedManager.probeStatus(current)
    }
  }

  fun refreshRecordings() {
    viewModelScope.launch {
      val current = settingsRepo.configFlow.first()
      _recordings.value = recordingsRepo.loadRecordings(current.customStorageUri)
    }
  }

  fun deleteRecording(item: RecordedVideoItem) {
    viewModelScope.launch {
      recordingsRepo.deleteRecording(item)
      refreshRecordings()
    }
  }

  fun startRecording(context: Context) = controller.requestStartRecording(context)
  fun stopRecording() = controller.stopRecording()
  fun togglePauseResume() = controller.togglePauseResume()
  fun toggleMute() = controller.toggleMute()
  fun toggleDrawing() = controller.toggleDrawing()
  fun toggleCameraPip() = controller.toggleCameraPip()
  fun openBackendApp(backend: PrivilegedBackend) = privilegedManager.openBackendApp(backend)

  fun setVideoCodec(codec: VideoCodec) = update { it.copy(videoCodec = codec) }
  fun setFps(fps: Int) = update { it.copy(fps = fps) }
  fun setAutoBitrate(auto: Boolean) = update { it.copy(autoBitrate = auto) }
  fun setManualBitrateMbps(mbps: Int) = update { it.copy(manualBitrateMbps = mbps) }
  fun setOrientation(orientation: RecordingOrientation) = update { it.copy(orientation = orientation) }
  fun setAudioSource(source: AudioSourceOption) = update { it.copy(audioSource = source) }
  fun setAudioSampleRate(hz: Int) = update { it.copy(audioSampleRateHz = hz) }
  fun setAudioBitrate(kbps: Int) = update { it.copy(audioBitrateKbps = kbps) }
  fun setCountdownSeconds(sec: Int) = update { it.copy(countdownSeconds = sec) }

  fun setCustomStorage(uri: String?, display: String?) {
    viewModelScope.launch {
      settingsRepo.updateConfig { it.copy(customStorageUri = uri, customStorageDisplay = display) }
      refreshRecordings()
    }
  }

  fun setFloatingEnabled(enabled: Boolean) = update { it.copy(floatingEnabled = enabled) }
  fun setFloatingStyle(style: FloatingStyle) = update { it.copy(floatingStyle = style) }
  fun setEdgeDocking(enabled: Boolean) = update { it.copy(edgeDocking = enabled) }
  fun setShowPauseButton(show: Boolean) = update { it.copy(showPauseButton = show) }
  fun setShowMuteButton(show: Boolean) = update { it.copy(showMuteButton = show) }
  fun setShowCameraButton(show: Boolean) = update { it.copy(showCameraButton = show) }
  fun setShowDrawButton(show: Boolean) = update { it.copy(showDrawButton = show) }
  fun setShowStopButton(show: Boolean) = update { it.copy(showStopButton = show) }

  fun setPrivilegedBackend(backend: PrivilegedBackend) {
    if (sessionState.value.isActiveOrPaused) return
    viewModelScope.launch {
      settingsRepo.updateConfig { it.copy(privilegedBackend = backend) }
      refreshPrivilegedAndAutoGrant()
    }
  }

  fun setAutoShowTaps(enabled: Boolean) = update { it.copy(autoShowTaps = enabled) }
  fun setAutoImmersiveMode(enabled: Boolean) = update { it.copy(autoImmersiveMode = enabled) }
  fun setEnhancedInternalAudio(enabled: Boolean) = update { it.copy(enhancedInternalAudio = enabled) }
  fun setFewerConfirmationSteps(enabled: Boolean) = update { it.copy(fewerConfirmationSteps = enabled) }
  fun setDynamicColors(enabled: Boolean) = update { it.copy(dynamicColors = enabled) }
  fun setVisualStyle(style: AppVisualStyle) = update { it.copy(visualStyle = style) }

  fun setLanguage(language: AppLanguage, onLocaleChanged: () -> Unit) {
    viewModelScope.launch {
      settingsRepo.updateConfig { it.copy(language = language) }
      val changed = LocaleHelper.saveAndApplyLanguage(getApplication(), language)
      if (changed) {
        onLocaleChanged()
      }
    }
  }

  private fun update(transform: (RecCapConfig) -> RecCapConfig) {
    viewModelScope.launch {
      settingsRepo.updateConfig(transform)
      _privilegedStatus.value = privilegedManager.probeStatus(settingsRepo.configFlow.first())
    }
  }
}
