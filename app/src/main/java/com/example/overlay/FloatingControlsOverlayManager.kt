package com.example.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.example.model.FloatingStyle
import com.example.model.RecCapConfig
import com.example.model.RecordingPhase
import com.example.model.RecordingSessionState
import kotlin.math.abs
import kotlin.math.roundToInt

class FloatingControlsOverlayManager(
  private val context: Context,
  private val onTogglePause: () -> Unit,
  private val onToggleMute: () -> Unit,
  private val onToggleCamera: () -> Unit,
  private val onToggleDraw: () -> Unit,
  private val onStop: () -> Unit,
) {
  private val windowManager = context.getSystemService(WindowManager::class.java)
  private var container: FrameLayout? = null
  private var layoutParams: WindowManager.LayoutParams? = null
  private var countdownView: TextView? = null

  private var isExpanded = false
  private var currentConfig = RecCapConfig()
  private var currentState = RecordingSessionState()

  private var timerTextView: TextView? = null
  private var pauseBtn: ImageButton? = null
  private var muteBtn: ImageButton? = null
  private var cameraBtn: ImageButton? = null
  private var drawBtn: ImageButton? = null

  fun canDrawOverlay(): Boolean = Settings.canDrawOverlays(context)

  fun showOrUpdate(config: RecCapConfig, state: RecordingSessionState) {
    if (!canDrawOverlay()) {
      hide()
      return
    }

    if (state.phase == RecordingPhase.COUNTDOWN) {
      showCountdown(state.countdownRemaining)
      hideControlsOnly()
      return
    } else {
      hideCountdown()
    }

    if (!config.floatingEnabled || (state.phase != RecordingPhase.RECORDING && state.phase != RecordingPhase.PAUSED)) {
      hide()
      return
    }

    val styleChanged =
      currentConfig.floatingStyle != config.floatingStyle ||
        currentConfig.showPauseButton != config.showPauseButton ||
        currentConfig.showMuteButton != config.showMuteButton ||
        currentConfig.showCameraButton != config.showCameraButton ||
        currentConfig.showDrawButton != config.showDrawButton ||
        currentConfig.showStopButton != config.showStopButton

    currentConfig = config
    currentState = state

    if (container == null || styleChanged) {
      rebuildOverlay()
    } else {
      updateDynamicValues()
    }
  }

  fun hide() {
    hideCountdown()
    hideControlsOnly()
  }

  private fun hideControlsOnly() {
    container?.let { view ->
      runCatching { windowManager.removeView(view) }
    }
    container = null
    layoutParams = null
    timerTextView = null
    pauseBtn = null
    muteBtn = null
    cameraBtn = null
    drawBtn = null
  }

  private fun isDarkMode(): Boolean {
    val nightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    return nightMask == Configuration.UI_MODE_NIGHT_YES
  }

  private fun showCountdown(seconds: Int) {
    val dark = isDarkMode()
    if (countdownView == null) {
      val tv =
        TextView(context).apply {
          setTextColor(if (dark) Color.WHITE else Color.parseColor("#0F172A"))
          setTextSize(TypedValue.COMPLEX_UNIT_SP, 60f)
          typeface = Typeface.DEFAULT_BOLD
          gravity = Gravity.CENTER
          background =
            GradientDrawable().apply {
              shape = GradientDrawable.OVAL
              setColor(if (dark) Color.argb(232, 26, 44, 77) else Color.argb(242, 245, 249, 255))
              setStroke(dp(3), Color.parseColor(if (dark) "#60A5FA" else "#1D4ED8"))
            }
          val size = dp(128)
          layoutParams = ViewGroup.LayoutParams(size, size)
        }
      val params =
        WindowManager.LayoutParams(
          dp(128),
          dp(128),
          overlayWindowType(),
          WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
          PixelFormat.TRANSLUCENT,
        ).apply {
          gravity = Gravity.CENTER
        }
      runCatching {
        windowManager.addView(tv, params)
        countdownView = tv
      }
    }
    countdownView?.text = seconds.toString()
  }

  private fun hideCountdown() {
    countdownView?.let { runCatching { windowManager.removeView(it) } }
    countdownView = null
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun rebuildOverlay() {
    val prevX = layoutParams?.x
    val prevY = layoutParams?.y
    hideControlsOnly()
    val metrics = context.resources.displayMetrics
    val screenW = metrics.widthPixels
    val screenH = metrics.heightPixels

    val root = FrameLayout(context)
    val params =
      WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        overlayWindowType(),
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT,
      ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = prevX ?: if (currentConfig.edgeDocking) dp(6) else dp(20)
        y = prevY ?: (screenH / 3)
      }

    if (currentConfig.floatingStyle == FloatingStyle.VERTICAL) {
      buildVerticalUi(root, params, screenW)
    } else {
      buildHorizontalUi(root, params, screenW)
    }

    runCatching {
      windowManager.addView(root, params)
      container = root
      layoutParams = params
      updateDynamicValues()
    }
  }

  private fun buildVerticalUi(
    root: FrameLayout,
    params: WindowManager.LayoutParams,
    screenW: Int,
  ) {
    val dark = isDarkMode()
    val topGlass = if (dark) Color.argb(215, 42, 72, 122) else Color.argb(228, 255, 255, 255)
    val bottomGlass = if (dark) Color.argb(210, 20, 36, 66) else Color.argb(215, 224, 238, 255)
    val glassBorder = if (dark) Color.argb(180, 147, 197, 253) else Color.argb(235, 255, 255, 255)

    val pill =
      LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(5), dp(7), dp(5), dp(7))
        background =
          GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(topGlass, bottomGlass)).apply {
            cornerRadius = dp(26).toFloat()
            setStroke(dp(1), glassBorder)
          }
      }

    val handle = createVerticalHandle(isExpanded) {
      isExpanded = !isExpanded
      rebuildOverlay()
    }
    attachDragBehavior(handle, params, screenW)
    pill.addView(handle)

    if (isExpanded) {
      buildActionButtons(dark).forEach { btn ->
        val lp = LinearLayout.LayoutParams(dp(44), dp(44)).apply { topMargin = dp(6) }
        pill.addView(btn, lp)
      }
    }

    root.addView(pill)
  }

  private fun buildHorizontalUi(
    root: FrameLayout,
    params: WindowManager.LayoutParams,
    screenW: Int,
  ) {
    val dark = isDarkMode()
    val topGlass = if (dark) Color.argb(215, 42, 72, 122) else Color.argb(228, 255, 255, 255)
    val bottomGlass = if (dark) Color.argb(210, 20, 36, 66) else Color.argb(215, 224, 238, 255)
    val glassBorder = if (dark) Color.argb(180, 147, 197, 253) else Color.argb(235, 255, 255, 255)

    val bar =
      LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(6), dp(5), dp(6), dp(5))
        background =
          GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(topGlass, bottomGlass)).apply {
            cornerRadius = dp(26).toFloat()
            setStroke(dp(1), glassBorder)
          }
      }

    val handle = createHorizontalHandle {
      isExpanded = !isExpanded
      rebuildOverlay()
    }
    attachDragBehavior(handle, params, screenW)
    bar.addView(handle)

    if (isExpanded) {
      buildActionButtons(dark).forEach { btn ->
        val lp = LinearLayout.LayoutParams(dp(44), dp(44)).apply { marginStart = dp(6) }
        bar.addView(btn, lp)
      }
    }

    root.addView(bar)
  }

  private fun createVerticalHandle(expanded: Boolean, onTap: () -> Unit): LinearLayout {
    val pill =
      LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(6), dp(8), dp(6), dp(8))
        background =
          GradientDrawable().apply {
            cornerRadius = dp(20).toFloat()
            setColor(Color.parseColor("#2563EB"))
            setStroke(dp(1), Color.argb(145, 255, 255, 255))
          }
        setOnClickListener { onTap() }
      }

    // Top tiny recording dot indicator
    val dot =
      View(context).apply {
        background =
          GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.WHITE)
          }
      }
    pill.addView(dot, LinearLayout.LayoutParams(dp(6), dp(6)).apply { bottomMargin = dp(4) })

    val tv =
      TextView(context).apply {
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
        typeface = Typeface.MONOSPACE
        gravity = Gravity.CENTER
        text = formatVerticalTime(currentState.elapsedMillis)
      }
    timerTextView = tv
    pill.addView(tv)

    if (!expanded) {
      // Subtle vertical grab bar
      val grip =
        View(context).apply {
          background =
            GradientDrawable().apply {
              cornerRadius = dp(2).toFloat()
              setColor(Color.argb(180, 255, 255, 255))
            }
        }
      pill.addView(grip, LinearLayout.LayoutParams(dp(16), dp(3)).apply { topMargin = dp(5) })
    }

    pill.layoutParams = ViewGroup.LayoutParams(dp(44), if (expanded) dp(54) else dp(66))
    return pill
  }

  private fun createHorizontalHandle(onTap: () -> Unit): LinearLayout {
    val pill =
      LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(6), dp(12), dp(6))
        background =
          GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#3B82F6"), Color.parseColor("#1D4ED8")),
          ).apply {
            cornerRadius = dp(20).toFloat()
            setStroke(dp(1), Color.argb(190, 255, 255, 255))
          }
        setOnClickListener { onTap() }
      }
    val dot =
      View(context).apply {
        background =
          GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.WHITE)
          }
      }
    pill.addView(dot, LinearLayout.LayoutParams(dp(7), dp(7)).apply { marginEnd = dp(7) })
    val tv =
      TextView(context).apply {
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        typeface = Typeface.MONOSPACE
        gravity = Gravity.CENTER
        text = formatTime(currentState.elapsedMillis)
      }
    timerTextView = tv
    pill.addView(tv)
    pill.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44))
    return pill
  }

  private fun buildActionButtons(dark: Boolean): List<ImageButton> {
    val list = mutableListOf<ImageButton>()
    val neutralBg = if (dark) Color.argb(235, 38, 59, 98) else Color.argb(255, 219, 234, 254)
    val iconTint = if (dark) Color.WHITE else Color.parseColor("#1E3A8A")

    if (currentConfig.showPauseButton) {
      val btn = createActionButton(android.R.drawable.ic_media_pause, neutralBg, iconTint) { onTogglePause() }
      pauseBtn = btn
      list.add(btn)
    }
    if (currentConfig.showMuteButton) {
      val btn = createActionButton(android.R.drawable.ic_btn_speak_now, neutralBg, iconTint) { onToggleMute() }
      muteBtn = btn
      list.add(btn)
    }
    if (currentConfig.showCameraButton) {
      val btn = createActionButton(android.R.drawable.ic_menu_camera, neutralBg, iconTint) { onToggleCamera() }
      cameraBtn = btn
      list.add(btn)
    }
    if (currentConfig.showDrawButton) {
      val btn = createActionButton(android.R.drawable.ic_menu_edit, Color.parseColor("#1D4ED8"), Color.WHITE) {
        onToggleDraw()
      }
      drawBtn = btn
      list.add(btn)
    }
    if (currentConfig.showStopButton) {
      val btn = createActionButton(android.R.drawable.ic_delete, Color.parseColor("#DC2626"), Color.WHITE) { onStop() }
      list.add(btn)
    }
    return list
  }

  private fun createActionButton(
    iconRes: Int,
    bgColor: Int,
    tintColor: Int,
    onClick: () -> Unit,
  ): ImageButton {
    return ImageButton(context).apply {
      setImageResource(iconRes)
      setColorFilter(tintColor)
      scaleType = ImageView.ScaleType.CENTER_INSIDE
      setPadding(dp(10), dp(10), dp(10), dp(10))
      background =
        GradientDrawable().apply {
          cornerRadius = dp(16).toFloat()
          setColor(bgColor)
          setStroke(dp(1), Color.argb(70, 255, 255, 255))
        }
      setOnClickListener { onClick() }
    }
  }

  private fun updateDynamicValues() {
    timerTextView?.text =
      if (currentConfig.floatingStyle == FloatingStyle.VERTICAL) {
        formatVerticalTime(currentState.elapsedMillis)
      } else {
        formatTime(currentState.elapsedMillis)
      }
    pauseBtn?.setImageResource(
      if (currentState.phase == RecordingPhase.PAUSED) android.R.drawable.ic_media_play
      else android.R.drawable.ic_media_pause
    )
    muteBtn?.alpha = if (currentState.isMuted) 0.45f else 1.0f
    cameraBtn?.alpha = if (currentState.isCameraPipActive) 1.0f else 0.72f
    drawBtn?.alpha = if (currentState.isDrawingActive) 1.0f else 0.85f
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun attachDragBehavior(
    target: View,
    params: WindowManager.LayoutParams,
    screenW: Int,
  ) {
    var initX = 0
    var initY = 0
    var touchX = 0f
    var touchY = 0f
    var isDragging = false

    target.setOnTouchListener { v, event ->
      when (event.action) {
        MotionEvent.ACTION_DOWN -> {
          initX = params.x
          initY = params.y
          touchX = event.rawX
          touchY = event.rawY
          isDragging = false
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = (event.rawX - touchX).roundToInt()
          val dy = (event.rawY - touchY).roundToInt()
          if (abs(dx) > dp(6) || abs(dy) > dp(6)) {
            isDragging = true
          }
          if (isDragging) {
            params.x = (initX + dx).coerceIn(0, (screenW - (container?.width ?: v.width)).coerceAtLeast(0))
            params.y = (initY + dy).coerceAtLeast(0)
            container?.let { runCatching { windowManager.updateViewLayout(it, params) } }
          }
          true
        }
        MotionEvent.ACTION_UP -> {
          if (!isDragging) {
            v.performClick()
          } else if (currentConfig.edgeDocking) {
            val viewW = container?.width ?: v.width
            val targetX =
              if (params.x + viewW / 2 < screenW / 2) dp(6)
              else (screenW - viewW - dp(6)).coerceAtLeast(0)
            ValueAnimator.ofInt(params.x, targetX).apply {
              duration = 220L
              interpolator = DecelerateInterpolator()
              addUpdateListener { anim ->
                params.x = anim.animatedValue as Int
                container?.let { runCatching { windowManager.updateViewLayout(it, params) } }
              }
              start()
            }
          }
          true
        }
        else -> false
      }
    }
  }

  private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return String.format("%02d:%02d", totalSec / 60L, totalSec % 60L)
  }

  private fun formatVerticalTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return String.format("%02d\n%02d", totalSec / 60L, totalSec % 60L)
  }

  private fun overlayWindowType(): Int =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    } else {
      @Suppress("DEPRECATION")
      WindowManager.LayoutParams.TYPE_PHONE
    }

  private fun dp(value: Int): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), context.resources.displayMetrics).roundToInt()
}
