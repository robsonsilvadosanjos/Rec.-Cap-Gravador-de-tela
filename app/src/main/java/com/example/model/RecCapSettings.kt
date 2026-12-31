package com.example.model

import android.media.MediaFormat

enum class VideoCodec(
  val label: String,
  val mimeType: String,
  val fileExtension: String,
) {
  AVC("H.264 (AVC)", MediaFormat.MIMETYPE_VIDEO_AVC, "mp4"),
  HEVC("H.265 (HEVC)", MediaFormat.MIMETYPE_VIDEO_HEVC, "mp4"),
  VP9("VP9", MediaFormat.MIMETYPE_VIDEO_VP9, "webm"),
  AV1("AV1", "video/av01", "mp4"),
}

enum class RecordingOrientation {
  AUTO,
  PORTRAIT,
  LANDSCAPE,
}

enum class AudioSourceOption {
  NONE,
  MICROPHONE,
  INTERNAL,
  INTERNAL_AND_MIC,
}

enum class FloatingStyle {
  VERTICAL,
  HORIZONTAL,
}

enum class PrivilegedBackend(val orderIndex: Int) {
  SHIZUKU(0),
  DHIZUKU(1),
  ROOT(2),
  NONE(3),
}

enum class AppLanguage(val tag: String, val nativeName: String) {
  SYSTEM("", "System"),
  ENGLISH("en", "English"),
  URDU("ur", "اردو"),
  ARABIC("ar", "العربية"),
  SPANISH("es", "Español"),
  FRENCH("fr", "Français"),
  GERMAN("de", "Deutsch"),
  JAPANESE("ja", "日本語"),
  PORTUGUESE_BR("pt-BR", "Português (pt-br)"),
  RUSSIAN("ru", "Русский"),
  TURKISH("tr", "Türkçe"),
  HINDI("hi", "हिन्दी"),
  CHINESE_SIMPLIFIED("zh-CN", "简体中文"),
}

enum class DrawingTool {
  PEN,
  ARROW,
  RECTANGLE,
  CIRCLE,
  LINE,
  ERASER,
}

enum class AppVisualStyle {
  LIQUID_GLASS,
  MIDNIGHT_PULSE,
  CITRUS_BREEZE,
}

data class RecCapConfig(
  val videoCodec: VideoCodec = VideoCodec.AVC,
  val fps: Int = 60,
  val autoBitrate: Boolean = true,
  val manualBitrateMbps: Int = 16,
  val orientation: RecordingOrientation = RecordingOrientation.AUTO,
  val audioSource: AudioSourceOption = AudioSourceOption.INTERNAL,
  val audioSampleRateHz: Int = 48_000,
  val audioBitrateKbps: Int = 192,
  val countdownSeconds: Int = 3,
  val customStorageUri: String? = null,
  val customStorageDisplay: String? = null,
  val floatingEnabled: Boolean = true,
  val floatingStyle: FloatingStyle = FloatingStyle.HORIZONTAL,
  val edgeDocking: Boolean = true,
  val showPauseButton: Boolean = true,
  val showMuteButton: Boolean = true,
  val showCameraButton: Boolean = true,
  val showDrawButton: Boolean = true,
  val showStopButton: Boolean = true,
  val privilegedBackend: PrivilegedBackend = PrivilegedBackend.SHIZUKU,
  val autoShowTaps: Boolean = false,
  val autoImmersiveMode: Boolean = false,
  val enhancedInternalAudio: Boolean = true,
  val fewerConfirmationSteps: Boolean = true,
  val dynamicColors: Boolean = false,
  val visualStyle: AppVisualStyle = AppVisualStyle.CITRUS_BREEZE,
  val language: AppLanguage = AppLanguage.SYSTEM,
) {
  fun resolvedVideoBitrateBps(width: Int, height: Int): Int {
    if (!autoBitrate) return manualBitrateMbps.coerceIn(2, 60) * 1_000_000
    val pixels = width.toLong() * height.toLong()
    val baseMbps =
      when {
        pixels >= 2_073_600L -> 16 // 1080p+
        pixels >= 921_600L -> 10 // 720p+
        else -> 6
      }
    val fpsFactor = (fps / 30f).coerceIn(0.8f, 2.2f)
    val codecFactor = if (videoCodec == VideoCodec.HEVC || videoCodec == VideoCodec.AV1) 0.78f else 1.0f
    return (baseMbps * fpsFactor * codecFactor * 1_000_000f).toInt().coerceIn(2_000_000, 60_000_000)
  }
}
