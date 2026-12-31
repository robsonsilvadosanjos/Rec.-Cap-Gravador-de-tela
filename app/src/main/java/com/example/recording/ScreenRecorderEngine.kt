package com.example.recording

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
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
import androidx.core.content.ContextCompat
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
  private val onProjectionStopped: (() -> Unit)? = null,
) {
  private data class PendingSample(
    val isVideo: Boolean,
    val data: ByteBuffer,
    val info: MediaCodec.BufferInfo,
  )

  private class PcmRingBuffer(
    private val capacityFrames: Int,
    private val channels: Int,
  ) {
    private val buf = ShortArray(capacityFrames * channels)
    private var headFrame = 0
    private var tailFrame = 0
    private var countFrames = 0

    @Synchronized
    fun writeFrames(src: ShortArray, frameCount: Int) {
      if (frameCount <= 0) return
      val overflow = countFrames + frameCount - capacityFrames
      if (overflow > 0) {
        val drop = overflow.coerceAtMost(countFrames)
        headFrame = (headFrame + drop) % capacityFrames
        countFrames -= drop
      }
      val startFrame = if (frameCount > capacityFrames) frameCount - capacityFrames else 0
      for (f in startFrame until frameCount) {
        val srcOff = f * channels
        val dstOff = tailFrame * channels
        for (c in 0 until channels) {
          buf[dstOff + c] = src[srcOff + c]
        }
        tailFrame = (tailFrame + 1) % capacityFrames
        countFrames++
      }
    }

    @Synchronized
    fun availableFrames(): Int = countFrames

    @Synchronized
    fun readFrames(dst: ShortArray, requestedFrames: Int): Int {
      val toRead = min(requestedFrames, countFrames)
      for (f in 0 until toRead) {
        val srcOff = headFrame * channels
        val dstOff = f * channels
        for (c in 0 until channels) {
          dst[dstOff + c] = buf[srcOff + c]
        }
        headFrame = (headFrame + 1) % capacityFrames
        countFrames--
      }
      return toRead
    }

    @Synchronized
    fun discardOldestFrames(framesToDrop: Int) {
      val drop = min(framesToDrop, countFrames).coerceAtLeast(0)
      headFrame = (headFrame + drop) % capacityFrames
      countFrames -= drop
    }

    @Synchronized
    fun clear() {
      headFrame = 0
      tailFrame = 0
      countFrames = 0
    }
  }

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
  private var actualAudioSampleRate = 48_000
  private var audioOutputChannels = 2
  private var playbackChannels = 2
  private var micRing: PcmRingBuffer? = null
  private var playbackRing: PcmRingBuffer? = null

  private val isRunning = AtomicBoolean(false)
  private val isPaused = AtomicBoolean(false)
  private val isMuted = AtomicBoolean(false)
  private val cleanedUp = AtomicBoolean(false)
  private val muxerLock = Any()
  private val mixLock = Object()

  private var audioStartNs = 0L
  private var pauseStartedNs = 0L
  private var totalPausedAudioNs = 0L
  @Volatile private var lastPlaybackDataNs = 0L

  private var videoOutputFormat: MediaFormat? = null
  private var audioOutputFormat: MediaFormat? = null
  private var hasSeenVideoKeyFrame = false
  private var videoTrackIndex = -1
  private var audioTrackIndex = -1
  private var muxerStarted = false
  private var hasAudioTrack = false
  private var videoSamplesWritten = 0
  private var audioSamplesWritten = 0
  private val pendingVideoSamples = ArrayDeque<PendingSample>()
  private val pendingAudioSamples = ArrayDeque<PendingSample>()

  private var videoDrainThread: Thread? = null
  private var micReaderThread: Thread? = null
  private var playbackReaderThread: Thread? = null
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
            val callback = onProjectionStopped
            if (callback != null) {
              callback()
            } else {
              Thread({ stop() }, "RecCapProjectionStop").start()
            }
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
    synchronized(mixLock) {
      val wasPaused = isPaused.getAndSet(paused)
      if (paused && !wasPaused) {
        pauseStartedNs = System.nanoTime()
        micRing?.clear()
        playbackRing?.clear()
      } else if (!paused && wasPaused) {
        if (pauseStartedNs > 0L) {
          totalPausedAudioNs += (System.nanoTime() - pauseStartedNs).coerceAtLeast(0L)
          pauseStartedNs = 0L
        }
        micRing?.clear()
        playbackRing?.clear()
      }
      mixLock.notifyAll()
    }
    glBridge?.setPaused(paused)
  }

  fun setMuted(muted: Boolean) {
    isMuted.set(muted)
  }

  fun stop(): Boolean {
    if (!isRunning.compareAndSet(true, false)) {
      return hasValidMedia()
    }
    synchronized(mixLock) { mixLock.notifyAll() }
    // Unblock AudioRecord reads first so reader and mixer threads reach EOS cleanly
    runCatching { micRecord?.stop() }
    runCatching { playbackRecord?.stop() }
    runCatching { micReaderThread?.join(800) }
    runCatching { playbackReaderThread?.join(800) }
    runCatching { audioCaptureThread?.join(1800) }

    // Stop VirtualDisplay & GL input before signaling encoder EOS so no eglSwapBuffers races with EOS
    runCatching { virtualDisplay?.release() }
    virtualDisplay = null
    runCatching { glBridge?.stopInput() }
    runCatching { videoEncoder?.signalEndOfInputStream() }
    runCatching { videoDrainThread?.join(2500) }
    runCatching { audioDrainThread?.join(2000) }

    synchronized(muxerLock) {
      finalizeUnstartedMuxerFallbackLocked()
    }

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

    val hasRecordAudioPerm =
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    if (!hasRecordAudioPerm) return false

    val wantMic =
      config.audioSource == AudioSourceOption.MICROPHONE ||
        config.audioSource == AudioSourceOption.INTERNAL_AND_MIC
    val wantInternal =
      (config.audioSource == AudioSourceOption.INTERNAL ||
        config.audioSource == AudioSourceOption.INTERNAL_AND_MIC) &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    val candidateRates = listOf(config.audioSampleRateHz, 48_000, 44_100).distinct()

    var micReady = false
    var internalReady = false
    var chosenSampleRate = config.audioSampleRateHz
    var chosenPlayChannels = 2

    if (wantInternal && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val channelCandidates = listOf(
        AudioFormat.CHANNEL_IN_STEREO to 2,
        AudioFormat.CHANNEL_IN_MONO to 1,
      )
      loop@ for (rate in candidateRates) {
        for ((chMask, chCount) in channelCandidates) {
          val minBuf = AudioRecord.getMinBufferSize(rate, chMask, AudioFormat.ENCODING_PCM_16BIT)
          if (minBuf <= 0) continue
          val bufBytes = (minBuf * 4).coerceAtLeast(16_384)
          val created = runCatching {
            val playbackConfig =
              AudioPlaybackCaptureConfiguration.Builder(mediaProjection)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                .build()
            val audioFormat =
              AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(rate)
                .setChannelMask(chMask)
                .build()
            AudioRecord.Builder()
              .setAudioFormat(audioFormat)
              .setBufferSizeInBytes(bufBytes)
              .setAudioPlaybackCaptureConfig(playbackConfig)
              .build()
          }.getOrNull()

          if (created != null && created.state == AudioRecord.STATE_INITIALIZED) {
            playbackRecord = created
            chosenSampleRate = rate
            chosenPlayChannels = chCount
            internalReady = true
            break@loop
          } else {
            runCatching { created?.release() }
          }
        }
      }
    }

    if (wantMic) {
      val micRates = if (internalReady) listOf(chosenSampleRate) else candidateRates
      for (rate in micRates) {
        val minBuf = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minBuf <= 0) continue
        val bufBytes = (minBuf * 4).coerceAtLeast(8_192)
        val created = runCatching {
          AudioRecord(
            MediaRecorder.AudioSource.MIC,
            rate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufBytes,
          )
        }.getOrNull()
        if (created != null && created.state == AudioRecord.STATE_INITIALIZED) {
          micRecord = created
          if (!internalReady) {
            chosenSampleRate = rate
          }
          micReady = true
          break
        } else {
          runCatching { created?.release() }
        }
      }
    }

    if (!micReady && !internalReady) return false

    actualAudioSampleRate = chosenSampleRate
    playbackChannels = chosenPlayChannels
    audioOutputChannels = if (internalReady) chosenPlayChannels else 1

    if (micReady) {
      micRing = PcmRingBuffer(capacityFrames = 24_576, channels = 1)
    }
    if (internalReady) {
      playbackRing = PcmRingBuffer(capacityFrames = 24_576, channels = playbackChannels)
    }

    val aacFormat =
      MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, actualAudioSampleRate, audioOutputChannels).apply {
        setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
        setInteger(MediaFormat.KEY_BIT_RATE, config.audioBitrateKbps * 1000)
        setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
      }
    val encoder =
      runCatching {
        MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
          configure(aacFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        }
      }.getOrNull()
    if (encoder == null) {
      runCatching { micRecord?.release() }
      micRecord = null
      runCatching { playbackRecord?.release() }
      playbackRecord = null
      micRing = null
      playbackRing = null
      return false
    }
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
                if (videoOutputFormat == null) {
                  videoOutputFormat = encoder.outputFormat
                  maybeStartMuxerAndFlushLocked()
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
      val chunkFrames = 1024

      playbackRecord?.let { playback ->
        val pRing = playbackRing
        playbackReaderThread =
          Thread({
            val readBuf = ShortArray(chunkFrames * playbackChannels)
            runCatching { playback.startRecording() }
            while (isRunning.get()) {
              val readShorts =
                runCatching {
                  playback.read(readBuf, 0, readBuf.size, AudioRecord.READ_BLOCKING)
                }.getOrDefault(-1)
              if (readShorts < 0) {
                if (!isRunning.get()) break
                runCatching { Thread.sleep(10L) }
                continue
              }
              if (readShorts == 0) {
                if (!isRunning.get()) break
                continue
              }
              if (isPaused.get()) continue
              val frames = readShorts / playbackChannels
              if (frames > 0 && pRing != null) {
                pRing.writeFrames(readBuf, frames)
                lastPlaybackDataNs = System.nanoTime()
                synchronized(mixLock) { mixLock.notifyAll() }
              }
            }
            runCatching { playback.stop() }
          }, "RecCapPlaybackReader").apply { start() }
      }

      micRecord?.let { mic ->
        val mRing = micRing
        micReaderThread =
          Thread({
            val readBuf = ShortArray(chunkFrames)
            runCatching { mic.startRecording() }
            while (isRunning.get()) {
              val readShorts =
                runCatching {
                  mic.read(readBuf, 0, readBuf.size, AudioRecord.READ_BLOCKING)
                }.getOrDefault(-1)
              if (readShorts < 0) {
                if (!isRunning.get()) break
                runCatching { Thread.sleep(10L) }
                continue
              }
              if (readShorts == 0) {
                if (!isRunning.get()) break
                continue
              }
              if (isPaused.get()) continue
              if (mRing != null) {
                mRing.writeFrames(readBuf, readShorts)
                synchronized(mixLock) { mixLock.notifyAll() }
              }
            }
            runCatching { mic.stop() }
          }, "RecCapMicReader").apply { start() }
      }

      audioCaptureThread =
        Thread({
          val encoder = audioEncoder ?: return@Thread
          val sampleRate = actualAudioSampleRate.toLong()
          val outCh = audioOutputChannels
          val mRing = micRing
          val pRing = playbackRing

          val micChunk = ShortArray(chunkFrames)
          val playChunk = ShortArray(chunkFrames * playbackChannels)
          val mixBytes = ByteArray(chunkFrames * outCh * 2)

          audioStartNs = System.nanoTime()
          totalPausedAudioNs = 0L
          var totalFramesWritten = 0L
          val graceFrames = chunkFrames * 3L // ~64ms tolerance before emitting silence when playback is idle

          while (isRunning.get()) {
            val micAvailable: Int
            val playAvailable: Int
            val emitChunk: Boolean
            val useMicFromRing: Boolean
            val usePlayFromRing: Boolean

            synchronized(mixLock) {
              if (isPaused.get()) {
                mRing?.clear()
                pRing?.clear()
                mixLock.wait(20L)
                emitChunk = false
                useMicFromRing = false
                usePlayFromRing = false
              } else {
                val activeNs = (System.nanoTime() - audioStartNs - totalPausedAudioNs).coerceAtLeast(0L)
                val expectedFrames = (activeNs * sampleRate) / 1_000_000_000L
                val lagFrames = expectedFrames - totalFramesWritten

                micAvailable = mRing?.availableFrames() ?: 0
                playAvailable = pRing?.availableFrames() ?: 0

                // Keep buffered latency bounded in case hardware clocks slightly outpace wall clock
                if (pRing != null && playAvailable > chunkFrames * 10) {
                  pRing.discardOldestFrames(playAvailable - chunkFrames * 4)
                }
                if (mRing != null && micAvailable > chunkFrames * 10) {
                  mRing.discardOldestFrames(micAvailable - chunkFrames * 4)
                }

                val micReadyFrame = mRing != null && mRing.availableFrames() >= chunkFrames
                val playReadyFrame = pRing != null && pRing.availableFrames() >= chunkFrames

                when {
                  mRing != null && pRing == null -> {
                    if (micReadyFrame) {
                      emitChunk = true
                      useMicFromRing = true
                      usePlayFromRing = false
                    } else if (lagFrames >= graceFrames) {
                      // Emit silence if microphone input stalls so the AAC track stays active and synced
                      emitChunk = true
                      useMicFromRing = false
                      usePlayFromRing = false
                    } else {
                      emitChunk = false
                      useMicFromRing = false
                      usePlayFromRing = false
                      mixLock.wait(10L)
                    }
                  }
                  mRing == null && pRing != null -> {
                    if (playReadyFrame) {
                      emitChunk = true
                      useMicFromRing = false
                      usePlayFromRing = true
                    } else if (lagFrames >= graceFrames) {
                      // No app is playing audio; emit silence so video/audio timestamps stay synced
                      emitChunk = true
                      useMicFromRing = false
                      usePlayFromRing = false
                    } else {
                      emitChunk = false
                      useMicFromRing = false
                      usePlayFromRing = false
                      mixLock.wait(10L)
                    }
                  }
                  mRing != null && pRing != null -> {
                    val playbackActiveRecently = (System.nanoTime() - lastPlaybackDataNs) < 45_000_000L
                    if (micReadyFrame && (playReadyFrame || !playbackActiveRecently)) {
                      emitChunk = true
                      useMicFromRing = true
                      usePlayFromRing = playReadyFrame
                    } else if (playReadyFrame && !micReadyFrame && lagFrames >= graceFrames) {
                      emitChunk = true
                      useMicFromRing = false
                      usePlayFromRing = true
                    } else if (!micReadyFrame && !playReadyFrame && lagFrames >= graceFrames) {
                      emitChunk = true
                      useMicFromRing = false
                      usePlayFromRing = false
                    } else {
                      emitChunk = false
                      useMicFromRing = false
                      usePlayFromRing = false
                      mixLock.wait(8L)
                    }
                  }
                  else -> {
                    emitChunk = false
                    useMicFromRing = false
                    usePlayFromRing = false
                  }
                }
              }
            }

            if (!emitChunk) continue

            val micRead = if (useMicFromRing && mRing != null) mRing.readFrames(micChunk, chunkFrames) else 0
            val playRead = if (usePlayFromRing && pRing != null) pRing.readFrames(playChunk, chunkFrames) else 0
            val muteMic = isMuted.get()

            var bytePos = 0
            for (f in 0 until chunkFrames) {
              val micSample = if (!muteMic && f < micRead) micChunk[f].toInt() else 0
              for (c in 0 until outCh) {
                val playSample =
                  if (f < playRead) {
                    val pCh = if (c < playbackChannels) c else 0
                    playChunk[f * playbackChannels + pCh].toInt()
                  } else {
                    0
                  }
                val mixed = (micSample + playSample).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                mixBytes[bytePos++] = (mixed and 0xFF).toByte()
                mixBytes[bytePos++] = ((mixed shr 8) and 0xFF).toByte()
              }
            }

            val totalBytes = bytePos
            var queued = false
            while (isRunning.get() && !queued) {
              val inIndex = runCatching { encoder.dequeueInputBuffer(20_000L) }.getOrDefault(-1)
              if (inIndex >= 0) {
                val inBuf: ByteBuffer? = runCatching { encoder.getInputBuffer(inIndex) }.getOrNull()
                if (inBuf != null) {
                  inBuf.clear()
                  val bytesToWrite = min(totalBytes, inBuf.remaining())
                  inBuf.put(mixBytes, 0, bytesToWrite)
                  val ptsUs = (totalFramesWritten * 1_000_000L) / sampleRate
                  val writtenFrames = bytesToWrite.toLong() / (outCh * 2L)
                  totalFramesWritten += writtenFrames
                  runCatching { encoder.queueInputBuffer(inIndex, 0, bytesToWrite, ptsUs, 0) }
                }
                queued = true
              }
            }
          }

          var eosSent = false
          for (attempt in 0 until 25) {
            val eosIdx = runCatching { encoder.dequeueInputBuffer(20_000L) }.getOrDefault(-1)
            if (eosIdx >= 0) {
              val ptsUs = (totalFramesWritten * 1_000_000L) / sampleRate
              runCatching {
                encoder.queueInputBuffer(eosIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
              }
              eosSent = true
              break
            }
          }
          if (!eosSent) {
            val finalIdx = runCatching { encoder.dequeueInputBuffer(20_000L) }.getOrDefault(-1)
            if (finalIdx >= 0) {
              val ptsUs = (totalFramesWritten * 1_000_000L) / sampleRate
              runCatching {
                encoder.queueInputBuffer(finalIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
              }
            }
          }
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
                  if (audioOutputFormat == null) {
                    audioOutputFormat = encoder.outputFormat
                    maybeStartMuxerAndFlushLocked()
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
      val cleanFlags =
        info.flags and (MediaCodec.BUFFER_FLAG_END_OF_STREAM or MediaCodec.BUFFER_FLAG_CODEC_CONFIG).inv()
      if (isVideo && !hasSeenVideoKeyFrame) {
        if (cleanFlags and MediaCodec.BUFFER_FLAG_KEY_FRAME == 0) {
          return
        }
        hasSeenVideoKeyFrame = true
      }

      val dupInfo =
        MediaCodec.BufferInfo().apply {
          set(0, info.size, info.presentationTimeUs, cleanFlags)
        }
      if (!muxerStarted) {
        val copy = ByteBuffer.allocate(info.size)
        outBuf.position(info.offset)
        outBuf.limit(info.offset + info.size)
        copy.put(outBuf)
        copy.flip()
        val queue = if (isVideo) pendingVideoSamples else pendingAudioSamples
        if (queue.size < 450) {
          queue.addLast(PendingSample(isVideo, copy, dupInfo))
        }
        maybeStartMuxerAndFlushLocked()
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

  private fun maybeStartMuxerAndFlushLocked() {
    if (muxerStarted) return
    val activeMuxer = muxer ?: return
    val vFormat = videoOutputFormat ?: return
    if (pendingVideoSamples.isEmpty()) return
    val aFormat = if (hasAudioTrack) audioOutputFormat ?: return else null
    if (hasAudioTrack && pendingAudioSamples.isEmpty()) return

    val started =
      runCatching {
        if (videoTrackIndex == -1) {
          videoTrackIndex = activeMuxer.addTrack(vFormat)
        }
        if (hasAudioTrack && audioTrackIndex == -1 && aFormat != null) {
          audioTrackIndex = activeMuxer.addTrack(aFormat)
        }
        if (videoTrackIndex < 0 || (hasAudioTrack && audioTrackIndex < 0)) {
          false
        } else {
          activeMuxer.start()
          muxerStarted = true
          true
        }
      }.getOrDefault(false)
    if (!started) return

    while (pendingVideoSamples.isNotEmpty()) {
      val sample = pendingVideoSamples.removeFirst()
      writeSampleToMuxerLocked(true, sample.data, sample.info)
    }
    while (pendingAudioSamples.isNotEmpty()) {
      val sample = pendingAudioSamples.removeFirst()
      writeSampleToMuxerLocked(false, sample.data, sample.info)
    }
  }

  private fun finalizeUnstartedMuxerFallbackLocked() {
    if (muxerStarted) return
    maybeStartMuxerAndFlushLocked()
    if (muxerStarted) return

    // If video succeeded while audio failed to yield any samples before stop, save video-only cleanly
    if (hasAudioTrack && videoOutputFormat != null && pendingVideoSamples.isNotEmpty()) {
      hasAudioTrack = false
      pendingAudioSamples.clear()
      audioOutputFormat = null
      maybeStartMuxerAndFlushLocked()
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

    micRing?.clear()
    micRing = null
    playbackRing?.clear()
    playbackRing = null

    synchronized(muxerLock) {
      pendingVideoSamples.clear()
      pendingAudioSamples.clear()
      if (muxerStarted) {
        runCatching { muxer?.stop() }
        muxerStarted = false
      }
      runCatching { muxer?.release() }
      muxer = null
      videoTrackIndex = -1
      audioTrackIndex = -1
      videoOutputFormat = null
      audioOutputFormat = null
    }
    runCatching { pfd?.close() }
    pfd = null
  }
}
