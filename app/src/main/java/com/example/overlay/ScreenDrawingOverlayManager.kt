package com.example.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import com.example.R
import com.example.model.DrawingTool
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

sealed interface DrawingElement {
  data class Freehand(
    val points: List<Pair<Float, Float>>,
    val color: Int,
    val strokeWidth: Float,
  ) : DrawingElement

  data class Shape(
    val tool: DrawingTool,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val color: Int,
    val strokeWidth: Float,
  ) : DrawingElement
}

class ScreenDrawingOverlayManager(
  private val context: Context,
  private val onTouchThroughChanged: (Boolean) -> Unit,
  private val onClosed: () -> Unit,
) {
  private val windowManager = context.getSystemService(WindowManager::class.java)
  private var canvasView: AnnotationCanvasView? = null
  private var canvasParams: WindowManager.LayoutParams? = null
  private var toolbarView: LinearLayout? = null
  private var toolbarParams: WindowManager.LayoutParams? = null

  private var selectedTool = DrawingTool.PEN
  private var selectedColor = Color.parseColor("#3B82F6")
  private var brushWidthPx = 10f
  private var touchThrough = false
  private var isShown = false

  private val paletteColors =
    listOf(
      Color.parseColor("#FF4D5A"), // Studio Coral
      Color.parseColor("#3B82F6"), // Electric Cobalt
      Color.parseColor("#10B981"), // Mint
      Color.parseColor("#FACC15"), // Solar Yellow
      Color.parseColor("#A855F7"), // Violet
      Color.parseColor("#FFFFFF"), // White
      Color.parseColor("#111827"), // Charcoal
    )

  fun show() {
    if (isShown || !Settings.canDrawOverlays(context)) return
    isShown = true

    val cView = AnnotationCanvasView(context)
    val cParams =
      WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        overlayType(),
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
      )
    runCatching {
      windowManager.addView(cView, cParams)
      canvasView = cView
      canvasParams = cParams
    }

    val tBar = buildToolbar()
    val tParams =
      WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        overlayType(),
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT,
      ).apply {
        gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        y = dp(48)
      }
    runCatching {
      windowManager.addView(tBar, tParams)
      toolbarView = tBar
      toolbarParams = tParams
    }
  }

  fun hide() {
    isShown = false
    canvasView?.let { runCatching { windowManager.removeView(it) } }
    toolbarView?.let { runCatching { windowManager.removeView(it) } }
    canvasView = null
    canvasParams = null
    toolbarView = null
    toolbarParams = null
  }

  fun setTouchThrough(enabled: Boolean) {
    touchThrough = enabled
    val params = canvasParams ?: return
    val view = canvasView ?: return
    params.flags =
      if (enabled) {
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
      } else {
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
      }
    runCatching { windowManager.updateViewLayout(view, params) }
    onTouchThroughChanged(enabled)
  }

  private fun buildToolbar(): LinearLayout {
    val root =
      LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(12), dp(10), dp(12), dp(10))
        background =
          GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.argb(230, 255, 255, 255), Color.argb(218, 224, 238, 255)),
          ).apply {
            cornerRadius = dp(24).toFloat()
            setStroke(dp(1), Color.argb(235, 255, 255, 255))
          }
      }

    // Row 1: Tools
    val toolsRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
    val toolLabels =
      listOf(
        DrawingTool.PEN to context.getString(R.string.drawing_pen),
        DrawingTool.ARROW to context.getString(R.string.drawing_arrow),
        DrawingTool.RECTANGLE to context.getString(R.string.drawing_rect),
        DrawingTool.CIRCLE to context.getString(R.string.drawing_circle),
        DrawingTool.LINE to context.getString(R.string.drawing_line),
        DrawingTool.ERASER to context.getString(R.string.drawing_eraser),
      )

    val chipViews = mutableMapOf<DrawingTool, TextView>()
    toolLabels.forEach { (tool, label) ->
      val chip =
        TextView(context).apply {
          text = label
          setTextColor(if (tool == selectedTool) Color.WHITE else Color.parseColor("#0F172A"))
          setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
          setPadding(dp(12), dp(8), dp(12), dp(8))
          gravity = Gravity.CENTER
          minHeight = dp(48)
          setOnClickListener {
            selectedTool = tool
            if (touchThrough) setTouchThrough(false)
            chipViews.forEach { (t, v) ->
              v.background = chipBg(t == selectedTool)
              v.setTextColor(if (t == selectedTool) Color.WHITE else Color.parseColor("#0F172A"))
            }
          }
          background = chipBg(tool == selectedTool)
        }
      chipViews[tool] = chip
      toolsRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)).apply {
        marginEnd = dp(6)
      })
    }
    val toolsScroll = HorizontalScrollView(context).apply {
      isHorizontalScrollBarEnabled = false
      addView(toolsRow)
    }
    root.addView(toolsScroll)

    // Row 2: Color dots + Brush size slider
    val styleRow =
      LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(6), 0, dp(6))
      }
    val colorDots = mutableMapOf<Int, View>()
    paletteColors.forEach { c ->
      val dot =
        View(context).apply {
          background = dotBg(c, c == selectedColor)
          setOnClickListener {
            selectedColor = c
            if (selectedTool == DrawingTool.ERASER) {
              selectedTool = DrawingTool.PEN
              chipViews.forEach { (t, v) ->
                v.background = chipBg(t == selectedTool)
                v.setTextColor(if (t == selectedTool) Color.WHITE else Color.parseColor("#0F172A"))
              }
            }
            colorDots.forEach { (col, v) -> v.background = dotBg(col, col == selectedColor) }
          }
        }
      colorDots[c] = dot
      styleRow.addView(dot, LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginEnd = dp(6) })
    }

    val sizeSeek =
      SeekBar(context).apply {
        max = 28
        progress = brushWidthPx.roundToInt().coerceIn(3, 28)
        setOnSeekBarChangeListener(
          object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
              brushWidthPx = progress.coerceAtLeast(3).toFloat()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
          }
        )
      }
    styleRow.addView(sizeSeek, LinearLayout.LayoutParams(dp(110), ViewGroup.LayoutParams.WRAP_CONTENT))
    root.addView(styleRow)

    // Row 3: Undo, Redo, Clear, Touch-Through, Done
    val actionRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
    val touchChip =
      TextView(context).apply {
        text = context.getString(R.string.drawing_touch_through)
        setTextColor(if (touchThrough) Color.WHITE else Color.parseColor("#0F172A"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        setPadding(dp(10), dp(8), dp(10), dp(8))
        gravity = Gravity.CENTER
        minHeight = dp(48)
        background = chipBg(touchThrough)
        setOnClickListener {
          setTouchThrough(!touchThrough)
          background = chipBg(touchThrough)
          setTextColor(if (touchThrough) Color.WHITE else Color.parseColor("#0F172A"))
        }
      }

    fun makeActionBtn(label: String, bgHex: String, onClick: () -> Unit): TextView {
      return TextView(context).apply {
        text = label
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        setPadding(dp(10), dp(8), dp(10), dp(8))
        gravity = Gravity.CENTER
        minHeight = dp(48)
        background =
          GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            setColor(Color.parseColor(bgHex))
          }
        setOnClickListener { onClick() }
      }
    }

    val spacingLp = {
      LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)).apply { marginEnd = dp(6) }
    }
    actionRow.addView(makeActionBtn(context.getString(R.string.drawing_undo), "#1D4ED8") { canvasView?.undo() }, spacingLp())
    actionRow.addView(makeActionBtn(context.getString(R.string.drawing_redo), "#1D4ED8") { canvasView?.redo() }, spacingLp())
    actionRow.addView(makeActionBtn(context.getString(R.string.drawing_clear), "#0284C7") { canvasView?.clearAll() }, spacingLp())
    actionRow.addView(touchChip, spacingLp())
    actionRow.addView(
      makeActionBtn(context.getString(R.string.drawing_close), "#DC2626") {
        hide()
        onClosed()
      },
      LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)),
    )

    val actionScroll = HorizontalScrollView(context).apply {
      isHorizontalScrollBarEnabled = false
      addView(actionRow)
    }
    root.addView(actionScroll)

    return root
  }

  private fun chipBg(active: Boolean): GradientDrawable =
    GradientDrawable().apply {
      cornerRadius = dp(14).toFloat()
      setColor(if (active) Color.parseColor("#1D4ED8") else Color.parseColor("#DBEAFE"))
      if (active) setStroke(dp(1), Color.WHITE)
    }

  private fun dotBg(color: Int, selected: Boolean): GradientDrawable =
    GradientDrawable().apply {
      shape = GradientDrawable.OVAL
      setColor(color)
      setStroke(if (selected) dp(3) else dp(1), if (selected) Color.WHITE else Color.argb(120, 255, 255, 255))
    }

  private fun overlayType(): Int =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

  private fun dp(value: Int): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), context.resources.displayMetrics).roundToInt()

  private inner class AnnotationCanvasView(context: Context) : View(context) {
    private val elements = mutableListOf<DrawingElement>()
    private val redoStack = mutableListOf<DrawingElement>()
    private var activePoints = mutableListOf<Pair<Float, Float>>()
    private var dragStartX = 0f
    private var dragStartY = 0f
    private var dragEndX = 0f
    private var dragEndY = 0f
    private var isDrawing = false

    private val paint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
      }

    fun undo() {
      if (elements.isNotEmpty()) {
        redoStack.add(elements.removeAt(elements.lastIndex))
        invalidate()
      }
    }

    fun redo() {
      if (redoStack.isNotEmpty()) {
        elements.add(redoStack.removeAt(redoStack.lastIndex))
        invalidate()
      }
    }

    fun clearAll() {
      if (elements.isNotEmpty()) {
        redoStack.clear()
        elements.clear()
        invalidate()
      }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
      if (touchThrough) return false
      val x = event.x
      val y = event.y

      if (selectedTool == DrawingTool.ERASER) {
        if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
          eraseNear(x, y)
        }
        return true
      }

      when (event.action) {
        MotionEvent.ACTION_DOWN -> {
          isDrawing = true
          dragStartX = x
          dragStartY = y
          dragEndX = x
          dragEndY = y
          activePoints = mutableListOf(x to y)
          invalidate()
        }
        MotionEvent.ACTION_MOVE -> {
          dragEndX = x
          dragEndY = y
          if (selectedTool == DrawingTool.PEN) {
            activePoints.add(x to y)
          }
          invalidate()
        }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
          if (isDrawing) {
            isDrawing = false
            val committed =
              if (selectedTool == DrawingTool.PEN) {
                DrawingElement.Freehand(activePoints.toList(), selectedColor, brushWidthPx)
              } else {
                DrawingElement.Shape(selectedTool, dragStartX, dragStartY, dragEndX, dragEndY, selectedColor, brushWidthPx)
              }
            elements.add(committed)
            redoStack.clear()
            activePoints.clear()
            invalidate()
          }
        }
      }
      return true
    }

    private fun eraseNear(x: Float, y: Float) {
      val threshold = max(brushWidthPx * 2f, 36f)
      val idx =
        elements.indexOfLast { elem ->
          when (elem) {
            is DrawingElement.Freehand -> elem.points.any { (px, py) -> hypot(px - x, py - y) <= threshold }
            is DrawingElement.Shape -> {
              val minX = min(elem.startX, elem.endX) - threshold
              val maxX = max(elem.startX, elem.endX) + threshold
              val minY = min(elem.startY, elem.endY) - threshold
              val maxY = max(elem.startY, elem.endY) + threshold
              x in minX..maxX && y in minY..maxY
            }
          }
        }
      if (idx >= 0) {
        redoStack.add(elements.removeAt(idx))
        invalidate()
      }
    }

    override fun onDraw(canvas: Canvas) {
      super.onDraw(canvas)
      elements.forEach { drawElement(canvas, it) }
      if (isDrawing) {
        if (selectedTool == DrawingTool.PEN) {
          drawElement(canvas, DrawingElement.Freehand(activePoints, selectedColor, brushWidthPx))
        } else {
          drawElement(canvas, DrawingElement.Shape(selectedTool, dragStartX, dragStartY, dragEndX, dragEndY, selectedColor, brushWidthPx))
        }
      }
    }

    private fun drawElement(canvas: Canvas, elem: DrawingElement) {
      when (elem) {
        is DrawingElement.Freehand -> {
          if (elem.points.size < 2) return
          paint.color = elem.color
          paint.strokeWidth = elem.strokeWidth
          val path = Path()
          path.moveTo(elem.points[0].first, elem.points[0].second)
          for (i in 1 until elem.points.size) {
            val prev = elem.points[i - 1]
            val curr = elem.points[i]
            path.quadTo(prev.first, prev.second, (prev.first + curr.first) / 2f, (prev.second + curr.second) / 2f)
          }
          canvas.drawPath(path, paint)
        }
        is DrawingElement.Shape -> {
          paint.color = elem.color
          paint.strokeWidth = elem.strokeWidth
          when (elem.tool) {
            DrawingTool.LINE -> canvas.drawLine(elem.startX, elem.startY, elem.endX, elem.endY, paint)
            DrawingTool.RECTANGLE -> {
              val rect = RectF(min(elem.startX, elem.endX), min(elem.startY, elem.endY), max(elem.startX, elem.endX), max(elem.startY, elem.endY))
              canvas.drawRoundRect(rect, 12f, 12f, paint)
            }
            DrawingTool.CIRCLE -> {
              val rect = RectF(min(elem.startX, elem.endX), min(elem.startY, elem.endY), max(elem.startX, elem.endX), max(elem.startY, elem.endY))
              canvas.drawOval(rect, paint)
            }
            DrawingTool.ARROW -> {
              canvas.drawLine(elem.startX, elem.startY, elem.endX, elem.endY, paint)
              val angle = atan2((elem.endY - elem.startY).toDouble(), (elem.endX - elem.startX).toDouble())
              val headLen = max(24f, elem.strokeWidth * 3.2f)
              val a1 = angle - Math.toRadians(28.0)
              val a2 = angle + Math.toRadians(28.0)
              canvas.drawLine(elem.endX, elem.endY, (elem.endX - headLen * cos(a1)).toFloat(), (elem.endY - headLen * sin(a1)).toFloat(), paint)
              canvas.drawLine(elem.endX, elem.endY, (elem.endX - headLen * cos(a2)).toFloat(), (elem.endY - headLen * sin(a2)).toFloat(), paint)
            }
            else -> Unit
          }
        }
      }
    }
  }
}
