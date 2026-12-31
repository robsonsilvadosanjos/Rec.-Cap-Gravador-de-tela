package com.example.recording

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.view.Display
import android.view.WindowManager
import com.example.data.OutputTarget
import com.example.model.AudioSourceOption
import com.example.model.RecCapConfig
import com.example.model.RecordingOrientation
import com.example.model.VideoCodec
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max
import kotlin.math.min

class ScreenRecorderEngine(
  private val context: Context,
  private val config: RecCapConfig,
  private val mediaProjection: MediaProjection,
  private val outputTarget: OutputTarget,
  private val onError: (String) -> Unit,
) {
  private data class PendingSample(
    val isVideo: Boolean,
    val data: ByteBuffer,
    val info: MediaCodec.BufferInfo,
  )

  private val displayManager = context.getSystemService(DisplayManager::class.java)
  private val windowManager = context.getSystemService(WindowManager::class.java)

  private var pfd: ParcelFileDescriptor? = null
  private var muxer: MediaMuxer? = null
  private var videoEncoder: MediaCodec? = null
  private var audioEncoder: MediaCodec? = null
  private var virtualDisplay: VirtualDisplay? = null
  private var glBridge: GlScreenFrameBridge? = null
  private var projectionCallback: MediaProjection.Callback? = null

  private var micRecord: AudioRecord? = null
  private var playbackRecord: AudioRecord? = null

  private val isRunning = AtomicBoolean(false)
  private val isPaused = AtomicBoolean(false)
  private val isMuted = AtomicBoolean(false)
  private val cleanedUp = AtomicBoolean(false)
  private val muxerLock = Any()

  private var videoTrackIndex = -1
  private var audioTrackIndex = -1
  private var muxerStarted = false
  private var hasAudioTrack = false
  private var videoSamplesWritten = 0
  private var audioSamplesWritten = 0
  private val pendingVideoSamples = ArrayDeque<PendingSample>()
  private val pendingAudioSamples = ArrayDeque<PendingSample>()

  private var videoDrainThread: Thread? = null
  private var audioCaptureThread: Thread? = null
  private var audioDrainThread: Thread? = null
  private var displayListener: DisplayManager.DisplayListener? = null

  private var encodeWidth = 1080
  private var encodeHeight = 1920
  private var densityDpi = 320

  private var lastVideoPtsUs = -1L
  private var lastAudioPtsUs = -1L

  fun start(): Boolean {
    if (!isRunning.compareAndSet(false, true)) return true

    try {
      val (screenW, screenH, dpi) = currentScreenMetrics()
      densityDpi = dpi

      val (targetW, targetH) =
        when (config.orientation) {
          RecordingOrientation.AUTO -> screenW to screenH
          RecordingOrientation.PORTRAIT -> min(screenW, screenH) to max(screenW, screenH)
          RecordingOrientation.LANDSCAPE -> max(screenW, screenH) to min(screenW, screenH)
        }
      encodeWidth = CodecCapabilityHelper.evenDimension(targetW)
      encodeHeight = CodecCapabilityHelper.evenDimension(targetH)

      val resolvedCodec = CodecCapabilityHelper.resolveSupportedCodec(config.videoCodec)
      val muxerFormat =
        if (resolvedCodec == VideoCodec.VP9 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM
        } else {
          MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
        }

      pfd = context.contentResolver.openFileDescriptor(outputTarget.uri, "rw")
        ?: throw IllegalStateException("Cannot open output file descriptor")
      muxer = MediaMuxer(pfd!!.fileDescriptor, muxerFormat)

      setupVideoEncoder(resolvedCodec, encodeWidth, encodeHeight)
      hasAudioTrack = setupAudioIfEnabled()

      val codecInputSurface = videoEncoder!!.createInputSurface()
      videoEncoder!!.start()
      audioEncoder?.start()

      val bridge = GlScreenFrameBridge(encodeWidth, encodeHeight, codecInputSurface)
      val virtualInputSurface = bridge.initializeSync(screenW, screenH)
      glBridge = bridge

      val cb =
        object : MediaProjection.Callback() {
          override fun onStop() {
            stop()
          }
        }
      projectionCallback = cb
      mediaProjection.registerCallback(cb, Handler(Looper.getMainLooper()))

      virtualDisplay =
        mediaProjection.createVirtualDisplay(
          "RecCapDisplay",
          screenW,
          screenH,
          densityDpi,
          DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
          virtualInputSurface,
          null,
          null,
        )

      if (config.orientation == RecordingOrientation.AUTO) {
        registerOrientationListener()
      }

      startDrainLoops()
      return true
    } catch (t: Throwable) {
      isRunning.set(false)
      cleanupResources()
      onError(t.message ?: "Failed to start screen recording")
      return false
    }
  }

  fun setPaused(paused: Boolean) {
    isPaused.set(paused)
    glBridge?.setPaused(paused)
  }

  fun setMuted(muted: Boolean) {
    isMuted.set(muted)
  }

  fun stop(): Boolean {
    if (!isRunning.compareAndSet(true, false)) {
      return hasValidMedia()
    }
    // Unblock AudioRecord reads first so capture thread reaches EOS cleanly
    runCatching { micRecord?.stop() }
    runCatching { playbackRecord?.stop() }
    runCatching { audioCaptureThread?.join(1500) }
    runCatching { videoEncoder?.signalEndOfInputStream() }
    runCatching { videoDrainThread?.join(2000) }
    runCatching { audioDrainThread?.join(1500) }
    val valid = hasValidMedia()
    cleanupResources()
    return valid
  }

  private fun hasValidMedia(): Boolean =
    synchronized(muxerLock) {
      muxerStarted && videoSamplesWritten > 0 && (!hasAudioTrack || audioSamplesWritten > 0)
    }

  private fun setupVideoEncoder(codec: VideoCodec, width: Int, height: Int) {
    val bitrate = config.resolvedVideoBitrateBps(width, height)
    val format =
      MediaFormat.createVideoFormat(codec.mimeType, width, height).apply {
        setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
        setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
        setInteger(MediaFormat.KEY_FRAME_RATE, config.fps)
        setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
      }
    val encoder = MediaCodec.createEncoderByType(codec.mimeType)
    encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
    videoEncoder = encoder
  }

  @SuppressLint("MissingPermission")
  private fun setupAudioIfEnabled(): Boolean {
    if (config.audioSource == AudioSourceOption.NONE) return false
    val sampleRate = config.audioSampleRateHz
    val minBuffer =
      AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
      ).coerceAtLeast(4096)

    val wantMic =
      config.audioSource == AudioSourceOption.MICROPHONE ||
        config.audioSource == AudioSourceOption.INTERNAL_AND_MIC
    val wantInternal =
      (config.audioSource == AudioSourceOption.INTERNAL ||
        config.audioSource == AudioSourceOption.INTERNAL_AND_MIC) &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    var micReady = false
    var internalReady = false

    if (wantMic) {
      runCatching {
        val rec =
          AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuffer * 2,
          )
        if (rec.state == AudioRecord.STATE_INITIALIZED) {
          micRecord = rec
          micReady = true
        } else {
          rec.release()
        }
      }
    }

    if (wantInternal && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      runCatching {
        val playbackConfig =
          AudioPlaybackCaptureConfiguration.Builder(mediaProjection)
            .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
            .addMatchingUsage(AudioAttributes.USAGE_GAME)
            .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
            .build()
        val audioFormat =
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
            .build()
        val rec =
          AudioRecord.Builder()
            .setAudioFormat(audioFormat)
            .setBufferSizeInBytes(minBuffer * 2)
            .setAudioPlaybackCaptureConfig(playbackConfig)
            .build()
        if (rec.state == AudioRecord.STATE_INITIALIZED) {
          playbackRecord = rec
          internalReady = true
        } else {
          rec.release()
        }
      }
    }

    if (!micReady && !internalReady) return false

    val aacFormat =
      MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
        setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
        setInteger(MediaFormat.KEY_BIT_RATE, config.audioBitrateKbps * 1000)
        setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
      }
    val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
    encoder.configure(aacFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
    audioEncoder = encoder
    return true
  }

  private fun startDrainLoops() {
    videoDrainThread =
      Thread({
        val encoder = videoEncoder ?: return@Thread
        val info = MediaCodec.BufferInfo()
        var eosEmptyTries = 0
        while (true) {
          val index =
            runCatching { encoder.dequeueOutputBuffer(info, 10_000L) }
              .getOrDefault(MediaCodec.INFO_TRY_AGAIN_LATER)
          when {
            index == MediaCodec.INFO_TRY_AGAIN_LATER -> {
              if (!isRunning.get() && ++eosEmptyTries >= 50) break
            }
            index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
              synchronized(muxerLock) {
                if (videoTrackIndex == -1) {
                  videoTrackIndex = runCatching { muxer?.addTrack(encoder.outputFormat) ?: -1 }.getOrDefault(-1)
                  maybeStartMuxerAndFlush()
                }
              }
            }
            index >= 0 -> {
              eosEmptyTries = 0
              val outBuf = encoder.getOutputBuffer(index)
              if (outBuf != null && info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                handleEncodedSample(isVideo = true, outBuf = outBuf, info = info)
              }
              runCatching { encoder.releaseOutputBuffer(index, false) }
              if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
            }
          }
        }
      }, "RecCapVideoDrain").apply { start() }

    if (hasAudioTrack && audioEncoder != null) {
      audioCaptureThread =
        Thread({
          val encoder = audioEncoder ?: return@Thread
          val mic = micRecord
          val playback = playbackRecord
          runCatching { mic?.startRecording() }
          runCatching { playback?.startRecording() }

          val chunkSamples = 1024
          val micBuf = ShortArray(chunkSamples)
          val playBuf = ShortArray(chunkSamples)
          val mixBytes = ByteArray(chunkSamples * 2)
          var totalSamplesWritten = 0L
          val sampleRate = config.audioSampleRateHz.toLong()
          val chunkMs = ((chunkSamples * 1000L) / sampleRate).coerceAtLeast(10L)

          while (isRunning.get()) {
            val micRead =
              if (mic != null) mic.read(micBuf, 0, chunkSamples, AudioRecord.READ_NON_BLOCKING).coerceAtLeast(0)
              else 0
            val playRead =
              if (playback != null) playback.read(playBuf, 0, chunkSamples, AudioRecord.READ_NON_BLOCKING).coerceAtLeast(0)
              else 0
            var count = max(micRead, playRead)

            if (isPaused.get()) {
              Thread.sleep(chunkMs)
              continue
            }

            if (count <= 0) {
              // Keep audio clock advancing smoothly with silence when AudioPlaybackCapture has no active playback
              Thread.sleep(chunkMs)
              if (!isRunning.get()) break
              count = chunkSamples
              mixBytes.fill(0)
            } else {
              val muteMic = isMuted.get()
              for (i in 0 until count) {
                val m = if (!muteMic && i < micRead) micBuf[i].toInt() else 0
                val p = if (i < playRead) playBuf[i].toInt() else 0
                val mixed = (m + p).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                mixBytes[i * 2] = (mixed.toInt() and 0xFF).toByte()
                mixBytes[i * 2 + 1] = ((mixed.toInt() shr 8) and 0xFF).toByte()
              }
            }

            val inIndex = runCatching { encoder.dequeueInputBuffer(10_000L) }.getOrDefault(-1)
            if (inIndex >= 0) {
              val inBuf: ByteBuffer? = runCatching { encoder.getInputBuffer(inIndex) }.getOrNull()
              if (inBuf != null) {
                inBuf.clear()
                inBuf.put(mixBytes, 0, count * 2)
                val ptsUs = (totalSamplesWritten * 1_000_000L) / sampleRate
                totalSamplesWritten += count
                runCatching { encoder.queueInputBuffer(inIndex, 0, count * 2, ptsUs, 0) }
              }
            }
          }

          val eosIdx = runCatching { encoder.dequeueInputBuffer(10_000L) }.getOrDefault(-1)
          if (eosIdx >= 0) {
            val ptsUs = (totalSamplesWritten * 1_000_000L) / sampleRate
            runCatching {
              encoder.queueInputBuffer(eosIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            }
          }
          runCatching { mic?.stop() }
          runCatching { playback?.stop() }
        }, "RecCapAudioCapture").apply { start() }

      audioDrainThread =
        Thread({
          val encoder = audioEncoder ?: return@Thread
          val info = MediaCodec.BufferInfo()
          var eosEmptyTries = 0
          while (true) {
            val index =
              runCatching { encoder.dequeueOutputBuffer(info, 10_000L) }
                .getOrDefault(MediaCodec.INFO_TRY_AGAIN_LATER)
            when {
              index == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                if (!isRunning.get() && ++eosEmptyTries >= 50) break
              }
              index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                synchronized(muxerLock) {
                  if (audioTrackIndex == -1) {
                    audioTrackIndex = runCatching { muxer?.addTrack(encoder.outputFormat) ?: -1 }.getOrDefault(-1)
                    maybeStartMuxerAndFlush()
                  }
                }
              }
              index >= 0 -> {
                eosEmptyTries = 0
                val outBuf = encoder.getOutputBuffer(index)
                if (outBuf != null && info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                  handleEncodedSample(isVideo = false, outBuf = outBuf, info = info)
                }
                runCatching { encoder.releaseOutputBuffer(index, false) }
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
              }
            }
          }
        }, "RecCapAudioDrain").apply { start() }
    }
  }

  private fun handleEncodedSample(
    isVideo: Boolean,
    outBuf: ByteBuffer,
    info: MediaCodec.BufferInfo,
  ) {
    synchronized(muxerLock) {
      val dupInfo =
        MediaCodec.BufferInfo().apply {
          set(0, info.size, info.presentationTimeUs, info.flags)
        }
      if (!muxerStarted) {
        val copy = ByteBuffer.allocate(info.size)
        outBuf.position(info.offset)
        outBuf.limit(info.offset + info.size)
        copy.put(outBuf)
        copy.flip()
        val queue = if (isVideo) pendingVideoSamples else pendingAudioSamples
        if (queue.size < 120) {
          queue.addLast(PendingSample(isVideo, copy, dupInfo))
        }
        maybeStartMuxerAndFlush()
      } else {
        outBuf.position(info.offset)
        outBuf.limit(info.offset + info.size)
        writeSampleToMuxerLocked(isVideo, outBuf, dupInfo)
      }
    }
  }

  private fun writeSampleToMuxerLocked(
    isVideo: Boolean,
    data: ByteBuffer,
    info: MediaCodec.BufferInfo,
  ) {
    val activeMuxer = muxer ?: return
    val trackIdx = if (isVideo) videoTrackIndex else audioTrackIndex
    if (!muxerStarted || trackIdx < 0) return

    if (isVideo) {
      if (info.presentationTimeUs <= lastVideoPtsUs) {
        info.presentationTimeUs = lastVideoPtsUs + 1_000L
      }
      lastVideoPtsUs = info.presentationTimeUs
      runCatching {
        activeMuxer.writeSampleData(trackIdx, data, info)
        videoSamplesWritten++
      }
    } else {
      if (info.presentationTimeUs <= lastAudioPtsUs) {
        info.presentationTimeUs = lastAudioPtsUs + 1_000L
      }
      lastAudioPtsUs = info.presentationTimeUs
      runCatching {
        activeMuxer.writeSampleData(trackIdx, data, info)
        audioSamplesWritten++
      }
    }
  }

  private fun maybeStartMuxerAndFlush() {
    if (muxerStarted) return
    val videoReady = videoTrackIndex >= 0 && pendingVideoSamples.isNotEmpty()
    val audioReady = !hasAudioTrack || (audioTrackIndex >= 0 && pendingAudioSamples.isNotEmpty())
    if (videoReady && audioReady) {
      runCatching {
        muxer?.start()
        muxerStarted = true
      }.onFailure {
        return
      }
      while (pendingVideoSamples.isNotEmpty()) {
        val sample = pendingVideoSamples.removeFirst()
        writeSampleToMuxerLocked(true, sample.data, sample.info)
      }
      while (pendingAudioSamples.isNotEmpty()) {
        val sample = pendingAudioSamples.removeFirst()
        writeSampleToMuxerLocked(false, sample.data, sample.info)
      }
    }
  }

  private fun registerOrientationListener() {
    val listener =
      object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {}
        override fun onDisplayRemoved(displayId: Int) {}
        override fun onDisplayChanged(displayId: Int) {
          if (displayId != Display.DEFAULT_DISPLAY || !isRunning.get()) return
          val (newW, newH, newDpi) = currentScreenMetrics()
          val evenW = CodecCapabilityHelper.evenDimension(newW)
          val evenH = CodecCapabilityHelper.evenDimension(newH)
          runCatching { virtualDisplay?.resize(evenW, evenH, newDpi) }
          glBridge?.updateInputDimensions(evenW, evenH)
        }
      }
    displayListener = listener
    displayManager?.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
  }

  private fun currentScreenMetrics(): Triple<Int, Int, Int> {
    val dpi = context.resources.displayMetrics.densityDpi
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = windowManager.maximumWindowMetrics.bounds
      Triple(bounds.width(), bounds.height(), dpi)
    } else {
      val dm = context.resources.displayMetrics
      Triple(dm.widthPixels, dm.heightPixels, dpi)
    }
  }

  private fun cleanupResources() {
    if (!cleanedUp.compareAndSet(false, true)) return

    displayListener?.let { runCatching { displayManager?.unregisterDisplayListener(it) } }
    displayListener = null

    projectionCallback?.let { runCatching { mediaProjection.unregisterCallback(it) } }
    projectionCallback = null

    runCatching { virtualDisplay?.release() }
    virtualDisplay = null

    runCatching { glBridge?.release() }
    glBridge = null

    runCatching { mediaProjection.stop() }

    runCatching { videoEncoder?.stop() }
    runCatching { videoEncoder?.release() }
    videoEncoder = null

    runCatching { audioEncoder?.stop() }
    runCatching { audioEncoder?.release() }
    audioEncoder = null

    runCatching { micRecord?.release() }
    micRecord = null
    runCatching { playbackRecord?.release() }
    playbackRecord = null

    synchronized(muxerLock) {
      pendingVideoSamples.clear()
      pendingAudioSamples.clear()
      val canStopMuxer =
        muxerStarted && videoSamplesWritten > 0 && (!hasAudioTrack || audioSamplesWritten > 0)
      if (canStopMuxer) {
        runCatching { muxer?.stop() }
      }
      runCatching { muxer?.release() }
      muxer = null
      muxerStarted = false
    }
    runCatching { pfd?.close() }
    pfd = null
  }
}
