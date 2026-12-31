package com.example.recording

import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.Matrix
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

/**
 * EGL/GLES20 bridge that takes frames from VirtualDisplay -> SurfaceTexture,
 * scales & letterboxes/pillarboxes them into the fixed starting encoder frame
 * (supporting seamless portrait/landscape rotation in one continuous video with black bars),
 * and feeds the MediaCodec input Surface with pause-compensated timestamps.
 */
class GlScreenFrameBridge(
  private val outputWidth: Int,
  private val outputHeight: Int,
  private val encoderInputSurface: Surface,
) {
  private val glThread = HandlerThread("RecCapGlThread").apply { start() }
  private val glHandler = Handler(glThread.looper)

  private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
  private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
  private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
  private var supportsPresentationTime = false

  private var programId = 0
  private var textureId = 0
  private var posHandle = 0
  private var texHandle = 0
  private var texMatrixHandle = 0

  private var surfaceTexture: SurfaceTexture? = null
  @Volatile var inputSurface: Surface? = null
    private set

  @Volatile private var inputWidth = outputWidth
  @Volatile private var inputHeight = outputHeight
  @Volatile private var isPaused = false
  @Volatile private var acceptingFrames = true
  @Volatile private var released = false

  private var pauseStartedNs = 0L
  private var totalPausedNs = 0L
  private var firstFrameNs = -1L
  private var lastPresentedNs = -1L
  private val initialized = AtomicBoolean(false)

  private val texMatrix = FloatArray(16)
  private val vertexCoords =
    floatArrayOf(
      -1f, -1f, 0f, 0f,
       1f, -1f, 1f, 0f,
      -1f,  1f, 0f, 1f,
       1f,  1f, 1f, 1f,
    )
  private val vertexBuffer: FloatBuffer =
    ByteBuffer.allocateDirect(vertexCoords.size * 4)
      .order(ByteOrder.nativeOrder())
      .asFloatBuffer()
      .apply {
        put(vertexCoords)
        position(0)
      }

  fun initializeSync(initialInputWidth: Int, initialInputHeight: Int): Surface {
    inputWidth = initialInputWidth.coerceAtLeast(2)
    inputHeight = initialInputHeight.coerceAtLeast(2)
    val latch = java.util.concurrent.CountDownLatch(1)
    var initError: Throwable? = null

    glHandler.post {
      try {
        setupEgl()
        setupGl()
        val st = SurfaceTexture(textureId)
        st.setDefaultBufferSize(inputWidth, inputHeight)
        st.setOnFrameAvailableListener({ drawLatestFrame() }, glHandler)
        surfaceTexture = st
        inputSurface = Surface(st)
        initialized.set(true)
      } catch (t: Throwable) {
        initError = t
      } finally {
        latch.countDown()
      }
    }

    latch.await()
    initError?.let { throw it }
    return requireNotNull(inputSurface)
  }

  fun updateInputDimensions(newWidth: Int, newHeight: Int) {
    val safeW = CodecCapabilityHelper.evenDimension(newWidth)
    val safeH = CodecCapabilityHelper.evenDimension(newHeight)
    if (safeW == inputWidth && safeH == inputHeight) return
    inputWidth = safeW
    inputHeight = safeH
    glHandler.post {
      if (!released) {
        surfaceTexture?.setDefaultBufferSize(safeW, safeH)
      }
    }
  }

  fun setPaused(paused: Boolean) {
    glHandler.post {
      if (paused && !isPaused) {
        isPaused = true
        pauseStartedNs = System.nanoTime()
      } else if (!paused && isPaused) {
        isPaused = false
        if (pauseStartedNs > 0L) {
          totalPausedNs += (System.nanoTime() - pauseStartedNs).coerceAtLeast(0L)
          pauseStartedNs = 0L
        }
      }
    }
  }

  private fun drawLatestFrame() {
    if (released || !acceptingFrames || !initialized.get() || !encoderInputSurface.isValid) return
    if (eglDisplay === EGL14.EGL_NO_DISPLAY || eglSurface === EGL14.EGL_NO_SURFACE || eglContext === EGL14.EGL_NO_CONTEXT) return
    if (EGL14.eglGetCurrentContext() != eglContext || EGL14.eglGetCurrentSurface(EGL14.EGL_DRAW) != eglSurface) {
      if (!EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) {
        EGL14.eglGetError()
        return
      }
    }
    val st = surfaceTexture ?: return
    runCatching {
      st.updateTexImage()
    }.onFailure { return }

    if (isPaused || !acceptingFrames) return

    val rawNs = st.timestamp.takeIf { it > 0L } ?: System.nanoTime()
    if (firstFrameNs < 0L) {
      firstFrameNs = rawNs
    }
    val baseAdjustedNs = (rawNs - firstFrameNs - totalPausedNs).coerceAtLeast(0L)
    val monotonicNs =
      if (lastPresentedNs < 0L) {
        baseAdjustedNs
      } else {
        maxOf(baseAdjustedNs, lastPresentedNs + 1_000_000L)
      }
    lastPresentedNs = monotonicNs

    st.getTransformMatrix(texMatrix)

    GLES20.glViewport(0, 0, outputWidth, outputHeight)
    GLES20.glClearColor(0f, 0f, 0f, 1f)
    GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

    // Compute aspect-preserving viewport inside outputWidth x outputHeight (letterbox/pillarbox with black bars)
    val inAspect = inputWidth.toFloat() / inputHeight.toFloat().coerceAtLeast(1f)
    val outAspect = outputWidth.toFloat() / outputHeight.toFloat().coerceAtLeast(1f)

    val vpW: Int
    val vpH: Int
    if (inAspect > outAspect) {
      vpW = outputWidth
      vpH = (outputWidth / inAspect).roundToInt().coerceIn(1, outputHeight)
    } else {
      vpH = outputHeight
      vpW = (outputHeight * inAspect).roundToInt().coerceIn(1, outputWidth)
    }
    val vpX = (outputWidth - vpW) / 2
    val vpY = (outputHeight - vpH) / 2
    GLES20.glViewport(vpX, vpY, vpW, vpH)

    GLES20.glUseProgram(programId)
    GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
    GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId)

    vertexBuffer.position(0)
    GLES20.glEnableVertexAttribArray(posHandle)
    GLES20.glVertexAttribPointer(posHandle, 2, GLES20.GL_FLOAT, false, 16, vertexBuffer)

    vertexBuffer.position(2)
    GLES20.glEnableVertexAttribArray(texHandle)
    GLES20.glVertexAttribPointer(texHandle, 2, GLES20.GL_FLOAT, false, 16, vertexBuffer)

    GLES20.glUniformMatrix4fv(texMatrixHandle, 1, false, texMatrix, 0)
    GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

    if (supportsPresentationTime) {
      EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, monotonicNs)
    }
    EGL14.eglSwapBuffers(eglDisplay, eglSurface)
  }

  fun stopInput() {
    if (released || !acceptingFrames) return
    acceptingFrames = false
    val latch = java.util.concurrent.CountDownLatch(1)
    val posted =
      glHandler.post {
        runCatching { surfaceTexture?.setOnFrameAvailableListener(null) }
        latch.countDown()
      }
    if (posted) {
      runCatching { latch.await(400L, java.util.concurrent.TimeUnit.MILLISECONDS) }
    }
  }

  fun release() {
    if (released) return
    released = true
    acceptingFrames = false
    val latch = java.util.concurrent.CountDownLatch(1)
    glHandler.post {
      runCatching {
        inputSurface?.release()
        inputSurface = null
        surfaceTexture?.setOnFrameAvailableListener(null)
        surfaceTexture?.release()
        surfaceTexture = null
        if (programId != 0) {
          GLES20.glDeleteProgram(programId)
          programId = 0
        }
        if (textureId != 0) {
          GLES20.glDeleteTextures(1, intArrayOf(textureId), 0)
          textureId = 0
        }
        if (eglDisplay !== EGL14.EGL_NO_DISPLAY) {
          EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
          if (eglSurface !== EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(eglDisplay, eglSurface)
          if (eglContext !== EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(eglDisplay, eglContext)
          EGL14.eglReleaseThread()
          EGL14.eglTerminate(eglDisplay)
        }
      }
      eglDisplay = EGL14.EGL_NO_DISPLAY
      eglContext = EGL14.EGL_NO_CONTEXT
      eglSurface = EGL14.EGL_NO_SURFACE
      latch.countDown()
    }
    latch.await()
    glThread.quitSafely()
  }

  private fun setupEgl() {
    check(encoderInputSurface.isValid) { "Encoder input surface is invalid" }
    eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
    check(eglDisplay !== EGL14.EGL_NO_DISPLAY) { "Unable to get EGL14 display" }
    val version = IntArray(2)
    check(EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) { "Unable to initialize EGL14" }

    supportsPresentationTime =
      EGL14.eglQueryString(eglDisplay, EGL14.EGL_EXTENSIONS)
        ?.contains("EGL_ANDROID_presentation_time") == true

    val primaryAttribs =
      intArrayOf(
        EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
        EGL14.EGL_RED_SIZE, 8,
        EGL14.EGL_GREEN_SIZE, 8,
        EGL14.EGL_BLUE_SIZE, 8,
        EGL14.EGL_ALPHA_SIZE, 8,
        EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
        0x3142, 1, // EGL_RECORDABLE_ANDROID
        EGL14.EGL_NONE,
      )
    val fallbackAttribs =
      intArrayOf(
        EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
        EGL14.EGL_RED_SIZE, 8,
        EGL14.EGL_GREEN_SIZE, 8,
        EGL14.EGL_BLUE_SIZE, 8,
        EGL14.EGL_ALPHA_SIZE, 8,
        EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
        EGL14.EGL_NONE,
      )
    val configs = arrayOfNulls<EGLConfig>(1)
    val numConfigs = IntArray(1)
    val chosePrimary =
      EGL14.eglChooseConfig(eglDisplay, primaryAttribs, 0, configs, 0, 1, numConfigs, 0) &&
        numConfigs[0] > 0 &&
        configs[0] != null
    if (!chosePrimary) {
      EGL14.eglGetError()
      check(
        EGL14.eglChooseConfig(eglDisplay, fallbackAttribs, 0, configs, 0, 1, numConfigs, 0) &&
          numConfigs[0] > 0
      ) {
        "Unable to choose EGLConfig"
      }
    }
    val config = requireNotNull(configs[0])
    EGL14.eglGetError()
    val contextAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
    eglContext = EGL14.eglCreateContext(eglDisplay, config, EGL14.EGL_NO_CONTEXT, contextAttribs, 0)
    check(eglContext !== EGL14.EGL_NO_CONTEXT) { "Unable to create EGLContext" }

    val surfaceAttribs = intArrayOf(EGL14.EGL_NONE)
    eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, config, encoderInputSurface, surfaceAttribs, 0)
    check(eglSurface !== EGL14.EGL_NO_SURFACE) { "Unable to create EGLSurface" }
    check(EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) {
      "eglMakeCurrent failed"
    }
    Matrix.setIdentityM(texMatrix, 0)
  }

  private fun setupGl() {
    val vertexShader =
      """
      attribute vec4 aPosition;
      attribute vec2 aTexCoord;
      uniform mat4 uTexMatrix;
      varying vec2 vTexCoord;
      void main() {
        gl_Position = aPosition;
        vTexCoord = (uTexMatrix * vec4(aTexCoord, 0.0, 1.0)).xy;
      }
      """.trimIndent()

    val fragmentShader =
      """
      #extension GL_OES_EGL_image_external : require
      precision mediump float;
      varying vec2 vTexCoord;
      uniform samplerExternalOES sTexture;
      void main() {
        gl_FragColor = texture2D(sTexture, vTexCoord);
      }
      """.trimIndent()

    val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexShader)
    val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentShader)
    programId = GLES20.glCreateProgram()
    GLES20.glAttachShader(programId, vs)
    GLES20.glAttachShader(programId, fs)
    GLES20.glLinkProgram(programId)
    val linkStatus = IntArray(1)
    GLES20.glGetProgramiv(programId, GLES20.GL_LINK_STATUS, linkStatus, 0)
    check(linkStatus[0] == GLES20.GL_TRUE) { "GL program link error: ${GLES20.glGetProgramInfoLog(programId)}" }
    GLES20.glDeleteShader(vs)
    GLES20.glDeleteShader(fs)

    posHandle = GLES20.glGetAttribLocation(programId, "aPosition")
    texHandle = GLES20.glGetAttribLocation(programId, "aTexCoord")
    texMatrixHandle = GLES20.glGetUniformLocation(programId, "uTexMatrix")

    val textures = IntArray(1)
    GLES20.glGenTextures(1, textures, 0)
    textureId = textures[0]
    GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId)
    GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
    GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
    GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
    GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
  }

  private fun compileShader(type: Int, source: String): Int {
    val shader = GLES20.glCreateShader(type)
    GLES20.glShaderSource(shader, source)
    GLES20.glCompileShader(shader)
    val compiled = IntArray(1)
    GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
    check(compiled[0] != 0) { "GL shader error: ${GLES20.glGetShaderInfoLog(shader)}" }
    return shader
  }
}
