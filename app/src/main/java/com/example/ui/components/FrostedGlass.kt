package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun AdaptiveFrostedBackdrop(
  modifier: Modifier = Modifier,
) {
  val bg = MaterialTheme.colorScheme.background
  val isDark = bg.luminance() < 0.5f
  val primary = MaterialTheme.colorScheme.primary
  val secondary = MaterialTheme.colorScheme.secondary
  val tertiary = MaterialTheme.colorScheme.tertiary

  val transition = rememberInfiniteTransition(label = "liquidBackdrop")
  val drift by transition.animateFloat(
    initialValue = -0.04f,
    targetValue = 0.04f,
    animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
    label = "liquidDrift",
  )

  Box(modifier = modifier.fillMaxSize()) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawRect(
        brush =
          Brush.verticalGradient(
            colors =
              if (isDark) listOf(bg, Color(0xFF102344), bg)
              else listOf(Color(0xFFD6E8FF), bg, Color(0xFFE7F2FF))
          )
      )
      // Primary liquid orb
      val c1 = Offset(size.width * (0.16f + drift), size.height * (0.14f - drift * 0.5f))
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                primary.copy(alpha = if (isDark) 0.52f else 0.40f),
                primary.copy(alpha = if (isDark) 0.22f else 0.16f),
                Color.Transparent,
              ),
            center = c1,
            radius = size.maxDimension * 0.72f,
          ),
        center = c1,
        radius = size.maxDimension * 0.72f,
      )
      // Secondary cyan liquid orb
      val c2 = Offset(size.width * (0.88f - drift), size.height * (0.44f + drift))
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                secondary.copy(alpha = if (isDark) 0.44f else 0.34f),
                secondary.copy(alpha = if (isDark) 0.16f else 0.12f),
                Color.Transparent,
              ),
            center = c2,
            radius = size.maxDimension * 0.68f,
          ),
        center = c2,
        radius = size.maxDimension * 0.68f,
      )
      // Tertiary iridescent caustic orb
      val c3 = Offset(size.width * (0.28f + drift * 0.7f), size.height * (0.88f - drift * 0.6f))
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                tertiary.copy(alpha = if (isDark) 0.30f else 0.24f),
                tertiary.copy(alpha = if (isDark) 0.10f else 0.08f),
                Color.Transparent,
              ),
            center = c3,
            radius = size.maxDimension * 0.64f,
          ),
        center = c3,
        radius = size.maxDimension * 0.64f,
      )
    }
  }
}

@Composable
fun FrostedGlassCard(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(30.dp),
  tonalAlphaDark: Float = 0.56f,
  tonalAlphaLight: Float = 0.54f,
  content: @Composable ColumnScope.() -> Unit,
) {
  val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val baseFill =
    if (isDark) MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = tonalAlphaDark)
    else Color.White.copy(alpha = tonalAlphaLight)

  // Liquid Glass curved meniscus sheen: luminous top gloss + clear refractive body + subtle bottom bounce
  val liquidSheen =
    Brush.verticalGradient(
      colorStops =
        if (isDark) {
          arrayOf(
            0.0f to Color.White.copy(alpha = 0.22f),
            0.16f to Color.White.copy(alpha = 0.06f),
            0.78f to Color.Transparent,
            1.0f to MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
          )
        } else {
          arrayOf(
            0.0f to Color.White.copy(alpha = 0.74f),
            0.18f to Color.White.copy(alpha = 0.26f),
            0.80f to Color.White.copy(alpha = 0.10f),
            1.0f to MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
          )
        }
    )

  // Specular rim mimicking light refracting around curved liquid glass
  val specularRim =
    Brush.linearGradient(
      colors =
        if (isDark) {
          listOf(
            Color.White.copy(alpha = 0.60f),
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
            Color.White.copy(alpha = 0.12f),
            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
          )
        } else {
          listOf(
            Color.White,
            Color.White.copy(alpha = 0.55f),
            MaterialTheme.colorScheme.primary.copy(alpha = 0.32f),
            Color.White.copy(alpha = 0.92f),
          )
        }
    )

  Card(
    modifier = modifier,
    shape = shape,
    colors = CardDefaults.cardColors(containerColor = baseFill),
    border = BorderStroke(1.4.dp, specularRim),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(modifier = Modifier.background(liquidSheen), content = content)
  }
}

@Composable
fun FrostedInnerSurface(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 20.dp,
  content: @Composable () -> Unit,
) {
  val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val fillColor =
    if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.52f)
    else Color.White.copy(alpha = 0.56f)
  val rimBrush =
    Brush.linearGradient(
      colors =
        if (isDark) {
          listOf(
            Color.White.copy(alpha = 0.36f),
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f),
            Color.White.copy(alpha = 0.14f),
          )
        } else {
          listOf(
            Color.White.copy(alpha = 0.95f),
            MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
            Color.White.copy(alpha = 0.85f),
          )
        }
    )

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(cornerRadius),
    color = fillColor,
    border = BorderStroke(1.dp, rimBrush),
    content = content,
  )
}
