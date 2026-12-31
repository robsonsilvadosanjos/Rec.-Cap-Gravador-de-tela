package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.AppVisualStyle
import com.example.model.AudioSourceOption
import com.example.model.FloatingStyle
import com.example.model.PrivilegedBackend
import com.example.model.RecCapConfig
import com.example.model.RecordingOrientation
import com.example.model.VideoCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "rec_cap_settings")

class SettingsRepository(private val context: Context) {

  private object Keys {
    val VIDEO_CODEC = stringPreferencesKey("video_codec")
    val FPS = intPreferencesKey("fps")
    val AUTO_BITRATE = booleanPreferencesKey("auto_bitrate")
    val MANUAL_BITRATE_MBPS = intPreferencesKey("manual_bitrate_mbps")
    val ORIENTATION = stringPreferencesKey("orientation")
    val AUDIO_SOURCE = stringPreferencesKey("audio_source")
    val AUDIO_SAMPLE_RATE = intPreferencesKey("audio_sample_rate")
    val AUDIO_BITRATE_KBPS = intPreferencesKey("audio_bitrate_kbps")
    val COUNTDOWN_SECONDS = intPreferencesKey("countdown_seconds")
    val CUSTOM_STORAGE_URI = stringPreferencesKey("custom_storage_uri")
    val CUSTOM_STORAGE_DISPLAY = stringPreferencesKey("custom_storage_display")
    val FLOATING_ENABLED = booleanPreferencesKey("floating_enabled")
    val FLOATING_STYLE = stringPreferencesKey("floating_style_v2")
    val EDGE_DOCKING = booleanPreferencesKey("edge_docking")
    val SHOW_PAUSE_BTN = booleanPreferencesKey("show_pause_btn")
    val SHOW_MUTE_BTN = booleanPreferencesKey("show_mute_btn")
    val SHOW_CAMERA_BTN = booleanPreferencesKey("show_camera_btn")
    val SHOW_DRAW_BTN = booleanPreferencesKey("show_draw_btn")
    val SHOW_STOP_BTN = booleanPreferencesKey("show_stop_btn")
    val PRIVILEGED_BACKEND = stringPreferencesKey("privileged_backend")
    val AUTO_SHOW_TAPS = booleanPreferencesKey("auto_show_taps")
    val AUTO_IMMERSIVE_MODE = booleanPreferencesKey("auto_immersive_mode")
    val ENHANCED_INTERNAL_AUDIO = booleanPreferencesKey("enhanced_internal_audio")
    val FEWER_CONFIRMATION_STEPS = booleanPreferencesKey("fewer_confirmation_steps")
    val DYNAMIC_COLORS = booleanPreferencesKey("use_system_dynamic_colors_v2")
    val VISUAL_STYLE = stringPreferencesKey("app_visual_style_v2")
    val LANGUAGE_TAG = stringPreferencesKey("language_tag")
  }

  val configFlow: Flow<RecCapConfig> =
    context.dataStore.data.map { prefs ->
      RecCapConfig(
        videoCodec = prefs[Keys.VIDEO_CODEC]?.let { runCatching { VideoCodec.valueOf(it) }.getOrNull() }
          ?: VideoCodec.AVC,
        fps = prefs[Keys.FPS] ?: 60,
        autoBitrate = prefs[Keys.AUTO_BITRATE] ?: true,
        manualBitrateMbps = prefs[Keys.MANUAL_BITRATE_MBPS] ?: 16,
        orientation = prefs[Keys.ORIENTATION]?.let { runCatching { RecordingOrientation.valueOf(it) }.getOrNull() }
          ?: RecordingOrientation.AUTO,
        audioSource = prefs[Keys.AUDIO_SOURCE]?.let { runCatching { AudioSourceOption.valueOf(it) }.getOrNull() }
          ?: AudioSourceOption.INTERNAL,
        audioSampleRateHz = prefs[Keys.AUDIO_SAMPLE_RATE] ?: 48_000,
        audioBitrateKbps = prefs[Keys.AUDIO_BITRATE_KBPS] ?: 192,
        countdownSeconds = prefs[Keys.COUNTDOWN_SECONDS] ?: 3,
        customStorageUri = prefs[Keys.CUSTOM_STORAGE_URI],
        customStorageDisplay = prefs[Keys.CUSTOM_STORAGE_DISPLAY],
        floatingEnabled = prefs[Keys.FLOATING_ENABLED] ?: true,
        floatingStyle = prefs[Keys.FLOATING_STYLE]?.let { runCatching { FloatingStyle.valueOf(it) }.getOrNull() }
          ?: FloatingStyle.HORIZONTAL,
        edgeDocking = prefs[Keys.EDGE_DOCKING] ?: true,
        showPauseButton = prefs[Keys.SHOW_PAUSE_BTN] ?: true,
        showMuteButton = prefs[Keys.SHOW_MUTE_BTN] ?: true,
        showCameraButton = prefs[Keys.SHOW_CAMERA_BTN] ?: true,
        showDrawButton = prefs[Keys.SHOW_DRAW_BTN] ?: true,
        showStopButton = prefs[Keys.SHOW_STOP_BTN] ?: true,
        privilegedBackend = prefs[Keys.PRIVILEGED_BACKEND]?.let {
          runCatching { PrivilegedBackend.valueOf(it) }.getOrNull()
        } ?: PrivilegedBackend.SHIZUKU,
        autoShowTaps = prefs[Keys.AUTO_SHOW_TAPS] ?: false,
        autoImmersiveMode = prefs[Keys.AUTO_IMMERSIVE_MODE] ?: false,
        enhancedInternalAudio = prefs[Keys.ENHANCED_INTERNAL_AUDIO] ?: true,
        fewerConfirmationSteps = prefs[Keys.FEWER_CONFIRMATION_STEPS] ?: true,
        dynamicColors = prefs[Keys.DYNAMIC_COLORS] ?: false,
        visualStyle = prefs[Keys.VISUAL_STYLE]?.let {
          runCatching { AppVisualStyle.valueOf(it) }.getOrNull()
        } ?: AppVisualStyle.MIDNIGHT_PULSE,
        language = prefs[Keys.LANGUAGE_TAG]?.let { tag ->
          AppLanguage.entries.firstOrNull { it.tag == tag }
        } ?: AppLanguage.SYSTEM,
      )
    }

  suspend fun updateConfig(transform: (RecCapConfig) -> RecCapConfig) {
    context.dataStore.edit { prefs ->
      val current =
        RecCapConfig(
          videoCodec = prefs[Keys.VIDEO_CODEC]?.let { runCatching { VideoCodec.valueOf(it) }.getOrNull() }
            ?: VideoCodec.AVC,
          fps = prefs[Keys.FPS] ?: 60,
          autoBitrate = prefs[Keys.AUTO_BITRATE] ?: true,
          manualBitrateMbps = prefs[Keys.MANUAL_BITRATE_MBPS] ?: 16,
          orientation = prefs[Keys.ORIENTATION]?.let { runCatching { RecordingOrientation.valueOf(it) }.getOrNull() }
            ?: RecordingOrientation.AUTO,
          audioSource = prefs[Keys.AUDIO_SOURCE]?.let { runCatching { AudioSourceOption.valueOf(it) }.getOrNull() }
            ?: AudioSourceOption.INTERNAL,
          audioSampleRateHz = prefs[Keys.AUDIO_SAMPLE_RATE] ?: 48_000,
          audioBitrateKbps = prefs[Keys.AUDIO_BITRATE_KBPS] ?: 192,
          countdownSeconds = prefs[Keys.COUNTDOWN_SECONDS] ?: 3,
          customStorageUri = prefs[Keys.CUSTOM_STORAGE_URI],
          customStorageDisplay = prefs[Keys.CUSTOM_STORAGE_DISPLAY],
          floatingEnabled = prefs[Keys.FLOATING_ENABLED] ?: true,
          floatingStyle = prefs[Keys.FLOATING_STYLE]?.let { runCatching { FloatingStyle.valueOf(it) }.getOrNull() }
            ?: FloatingStyle.HORIZONTAL,
          edgeDocking = prefs[Keys.EDGE_DOCKING] ?: true,
          showPauseButton = prefs[Keys.SHOW_PAUSE_BTN] ?: true,
          showMuteButton = prefs[Keys.SHOW_MUTE_BTN] ?: true,
          showCameraButton = prefs[Keys.SHOW_CAMERA_BTN] ?: true,
          showDrawButton = prefs[Keys.SHOW_DRAW_BTN] ?: true,
          showStopButton = prefs[Keys.SHOW_STOP_BTN] ?: true,
          privilegedBackend = prefs[Keys.PRIVILEGED_BACKEND]?.let {
            runCatching { PrivilegedBackend.valueOf(it) }.getOrNull()
          } ?: PrivilegedBackend.SHIZUKU,
          autoShowTaps = prefs[Keys.AUTO_SHOW_TAPS] ?: false,
          autoImmersiveMode = prefs[Keys.AUTO_IMMERSIVE_MODE] ?: false,
          enhancedInternalAudio = prefs[Keys.ENHANCED_INTERNAL_AUDIO] ?: true,
          fewerConfirmationSteps = prefs[Keys.FEWER_CONFIRMATION_STEPS] ?: true,
          dynamicColors = prefs[Keys.DYNAMIC_COLORS] ?: false,
          visualStyle = prefs[Keys.VISUAL_STYLE]?.let {
            runCatching { AppVisualStyle.valueOf(it) }.getOrNull()
          } ?: AppVisualStyle.MIDNIGHT_PULSE,
          language = prefs[Keys.LANGUAGE_TAG]?.let { tag ->
            AppLanguage.entries.firstOrNull { it.tag == tag }
          } ?: AppLanguage.SYSTEM,
        )
      val next = transform(current)
      prefs[Keys.VIDEO_CODEC] = next.videoCodec.name
      prefs[Keys.FPS] = next.fps
      prefs[Keys.AUTO_BITRATE] = next.autoBitrate
      prefs[Keys.MANUAL_BITRATE_MBPS] = next.manualBitrateMbps
      prefs[Keys.ORIENTATION] = next.orientation.name
      prefs[Keys.AUDIO_SOURCE] = next.audioSource.name
      prefs[Keys.AUDIO_SAMPLE_RATE] = next.audioSampleRateHz
      prefs[Keys.AUDIO_BITRATE_KBPS] = next.audioBitrateKbps
      prefs[Keys.COUNTDOWN_SECONDS] = next.countdownSeconds
      if (next.customStorageUri != null) {
        prefs[Keys.CUSTOM_STORAGE_URI] = next.customStorageUri
      } else {
        prefs.remove(Keys.CUSTOM_STORAGE_URI)
      }
      if (next.customStorageDisplay != null) {
        prefs[Keys.CUSTOM_STORAGE_DISPLAY] = next.customStorageDisplay
      } else {
        prefs.remove(Keys.CUSTOM_STORAGE_DISPLAY)
      }
      prefs[Keys.FLOATING_ENABLED] = next.floatingEnabled
      prefs[Keys.FLOATING_STYLE] = next.floatingStyle.name
      prefs[Keys.EDGE_DOCKING] = next.edgeDocking
      prefs[Keys.SHOW_PAUSE_BTN] = next.showPauseButton
      prefs[Keys.SHOW_MUTE_BTN] = next.showMuteButton
      prefs[Keys.SHOW_CAMERA_BTN] = next.showCameraButton
      prefs[Keys.SHOW_DRAW_BTN] = next.showDrawButton
      prefs[Keys.SHOW_STOP_BTN] = next.showStopButton
      prefs[Keys.PRIVILEGED_BACKEND] = next.privilegedBackend.name
      prefs[Keys.AUTO_SHOW_TAPS] = next.autoShowTaps
      prefs[Keys.AUTO_IMMERSIVE_MODE] = next.autoImmersiveMode
      prefs[Keys.ENHANCED_INTERNAL_AUDIO] = next.enhancedInternalAudio
      prefs[Keys.FEWER_CONFIRMATION_STEPS] = next.fewerConfirmationSteps
      prefs[Keys.DYNAMIC_COLORS] = next.dynamicColors
      prefs[Keys.VISUAL_STYLE] = next.visualStyle.name
      prefs[Keys.LANGUAGE_TAG] = next.language.tag
    }
  }
}
