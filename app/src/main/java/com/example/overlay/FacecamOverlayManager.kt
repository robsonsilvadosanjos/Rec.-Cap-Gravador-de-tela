package com.example.overlay

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Outline
import android.graphics.PixelFormat
import android.graphics.SurfaceTexture
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

class FacecamOverlayManager(private val context: Context) {
  private val windowManager = context.getSystemService(WindowManager::class.java)
  private val cameraManager = context.getSystemService(CameraManager::class.java)

  private var container: FrameLayout? = null
  private var cameraDevice: CameraDevice? = null
  private var captureSession: CameraCaptureSession? = null

  fun show(): Boolean {
    if (container != null) return true
    if (!Settings.canDrawOverlays(context)) return false
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
      return false
    }

    val sizePx = dp(116)
    val frame =
      FrameLayout(context).apply {
        background =
          GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.BLACK)
            setStroke(dp(3), Color.parseColor("#3B82F6"))
          }
        clipToOutline = true
        outlineProvider =
          object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
              outline.setOval(0, 0, view.width, view.height)
            }
          }
      }

    val textureView =
      TextureView(context).apply {
        surfaceTextureListener =
          object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
              openFrontCamera(st)
            }
            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {}
            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
              closeCamera()
              return true
            }
            override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
          }
      }
    frame.addView(textureView, FrameLayout.LayoutParams(sizePx, sizePx))

    val params =
      WindowManager.LayoutParams(
        sizePx,
        sizePx,
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT,
      ).apply {
        gravity = Gravity.TOP or Gravity.END
        x = dp(16)
        y = dp(96)
      }

    attachDrag(frame, params)
    runCatching {
      windowManager.addView(frame, params)
      container = frame
      return true
    }
    return false
  }

  fun hide() {
    closeCamera()
    container?.let { runCatching { windowManager.removeView(it) } }
    container = null
  }

  @SuppressLint("MissingPermission")
  private fun openFrontCamera(surfaceTexture: SurfaceTexture) {
    runCatching {
      val cameraId =
        cameraManager.cameraIdList.firstOrNull { id ->
          cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) ==
            CameraCharacteristics.LENS_FACING_FRONT
        } ?: cameraManager.cameraIdList.firstOrNull() ?: return

      surfaceTexture.setDefaultBufferSize(480, 480)
      cameraManager.openCamera(
        cameraId,
        object : CameraDevice.StateCallback() {
          override fun onOpened(camera: CameraDevice) {
            cameraDevice = camera
            val surface = Surface(surfaceTexture)
            runCatching {
              val req = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply { addTarget(surface) }
              @Suppress("DEPRECATION")
              camera.createCaptureSession(
                listOf(surface),
                object : CameraCaptureSession.StateCallback() {
                  override fun onConfigured(session: CameraCaptureSession) {
                    captureSession = session
                    runCatching { session.setRepeatingRequest(req.build(), null, Handler(Looper.getMainLooper())) }
                  }
                  override fun onConfigureFailed(session: CameraCaptureSession) {}
                },
                Handler(Looper.getMainLooper()),
              )
            }
          }
          override fun onDisconnected(camera: CameraDevice) {
            camera.close()
            cameraDevice = null
          }
          override fun onError(camera: CameraDevice, error: Int) {
            camera.close()
            cameraDevice = null
          }
        },
        Handler(Looper.getMainLooper()),
      )
    }
  }

  private fun closeCamera() {
    runCatching { captureSession?.close() }
    captureSession = null
    runCatching { cameraDevice?.close() }
    cameraDevice = null
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun attachDrag(view: View, params: WindowManager.LayoutParams) {
    var initX = 0
    var initY = 0
    var tx = 0f
    var ty = 0f
    view.setOnTouchListener { _, event ->
      when (event.action) {
        MotionEvent.ACTION_DOWN -> {
          initX = params.x
          initY = params.y
          tx = event.rawX
          ty = event.rawY
          true
        }
        MotionEvent.ACTION_MOVE -> {
          params.x = (initX - (event.rawX - tx)).roundToInt().coerceAtLeast(0)
          params.y = (initY + (event.rawY - ty)).roundToInt().coerceAtLeast(0)
          container?.let { runCatching { windowManager.updateViewLayout(it, params) } }
          true
        }
        else -> false
      }
    }
  }

  private fun dp(value: Int): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), context.resources.displayMetrics).roundToInt()
}
