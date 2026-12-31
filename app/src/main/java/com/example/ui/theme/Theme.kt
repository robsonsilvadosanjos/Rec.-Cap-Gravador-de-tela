package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val CitrusBreezeLightColorScheme =
  lightColorScheme(
    primary = CitrusGreenPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5F2D2),
    onPrimaryContainer = Color(0xFF284706),
    secondary = CitrusOrangePrimary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFCE9D4),
    onSecondaryContainer = Color(0xFF643100),
    tertiary = CitrusGreenPrimary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE6F0D8),
    onTertiaryContainer = Color(0xFF243B0B),
    background = CitrusCanvasBase,
    onBackground = CitrusTextPrimary,
    surface = Color(0xFFFBFBF7),
    onSurface = CitrusTextPrimary,
    surfaceVariant = Color(0xFFEDEFE5),
    onSurfaceVariant = CitrusTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F8F2),
    surfaceContainer = Color(0xFFF1F3EA),
    surfaceContainerHigh = Color(0xFFE9ECE0),
    surfaceContainerHighest = Color(0xFFDFE3D4),
    outline = CitrusGreenBorder,
    outlineVariant = CitrusGlassBorder,
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
  )

val ExpressiveShapes =
  Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp),
  )

@Composable
fun RecCapTheme(
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        dynamicLightColorScheme(LocalContext.current)
      }
      else -> CitrusBreezeLightColorScheme
    }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = ExpressiveShapes,
    content = content,
  )
}
