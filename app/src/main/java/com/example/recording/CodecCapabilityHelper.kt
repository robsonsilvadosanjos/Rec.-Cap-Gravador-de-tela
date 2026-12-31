package com.example.recording

import android.media.MediaCodecList
import com.example.model.VideoCodec

object CodecCapabilityHelper {
  fun isCodecSupported(codec: VideoCodec): Boolean {
    return runCatching {
      val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
      list.codecInfos.any { info ->
        info.isEncoder && info.supportedTypes.any { it.equals(codec.mimeType, ignoreCase = true) }
      }
    }.getOrDefault(codec == VideoCodec.AVC)
  }

  fun resolveSupportedCodec(preferred: VideoCodec): VideoCodec {
    if (isCodecSupported(preferred)) return preferred
    if (isCodecSupported(VideoCodec.AVC)) return VideoCodec.AVC
    return VideoCodec.entries.firstOrNull { isCodecSupported(it) } ?: VideoCodec.AVC
  }

  fun evenDimension(value: Int): Int {
    val clamped = value.coerceAtLeast(16)
    return if (clamped % 2 == 0) clamped else clamped - 1
  }
}
