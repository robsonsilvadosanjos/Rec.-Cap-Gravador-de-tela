package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.model.AppVisualStyle

private val OceanFrostLightColorScheme =
  lightColorScheme(
    primary = OceanBlueLight,
    onPrimary = Color.White,
    primaryContainer = OceanContainerLight,
    onPrimaryContainer = OceanOnContainerLight,
    secondary = AzureCyanLight,
    onSecondary = Color.White,
    secondaryContainer = AzureContainerLight,
    onSecondaryContainer = AzureOnContainerLight,
    tertiary = EmeraldMintLight,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainerLight,
    onTertiaryContainer = EmeraldOnContainerLight,
    background = FrostCanvasLight,
    onBackground = FrostTextPrimaryLight,
    surface = FrostSurfaceLight,
    onSurface = FrostTextPrimaryLight,
    surfaceVariant = FrostCardLight,
    onSurfaceVariant = FrostTextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = FrostCardLowLight,
    surfaceContainer = FrostCardLight,
    surfaceContainerHigh = FrostCardHighLight,
    surfaceContainerHighest = FrostCardHighestLight,
    outline = FrostOutlineLight,
    outlineVariant = FrostOutlineVariantLight,
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
  )

private val OceanFrostDarkColorScheme =
  darkColorScheme(
    primary = OceanBlueDark,
    onPrimary = Color(0xFF062047),
    primaryContainer = OceanContainerDark,
    onPrimaryContainer = OceanOnContainerDark,
    secondary = AzureCyanDark,
    onSecondary = Color(0xFF052438),
    secondaryContainer = AzureContainerDark,
    onSecondaryContainer = AzureOnContainerDark,
    tertiary = EmeraldMintDark,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = EmeraldOnContainerDark,
    background = FrostCanvasDark,
    onBackground = FrostTextPrimaryDark,
    surface = FrostSurfaceDark,
    onSurface = FrostTextPrimaryDark,
    surfaceVariant = FrostCardDark,
    onSurfaceVariant = FrostTextSecondaryDark,
    surfaceContainerLowest = FrostCanvasDark,
    surfaceContainerLow = FrostCardLowDark,
    surfaceContainer = FrostCardDark,
    surfaceContainerHigh = FrostCardHighDark,
    surfaceContainerHighest = FrostCardHighestDark,
    outline = FrostOutlineDark,
    outlineVariant = FrostOutlineVariantDark,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
  )

private val MidnightPulseColorScheme =
  darkColorScheme(
    primary = MidnightElectricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFE0EEFF),
    secondary = MidnightIndigoAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF26355E),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = MidnightCyanGlow,
    onTertiary = Color(0xFF04243A),
    tertiaryContainer = Color(0xFF113556),
    onTertiaryContainer = Color(0xFFE0F2FE),
    background = MidnightBg,
    onBackground = MidnightTextPrimary,
    surface = MidnightCardSurface,
    onSurface = MidnightTextPrimary,
    surfaceVariant = MidnightCardElevated,
    onSurfaceVariant = MidnightTextSecondary,
    surfaceContainerLowest = MidnightBg,
    surfaceContainerLow = MidnightInnerSurface,
    surfaceContainer = MidnightCardSurface,
    surfaceContainerHigh = MidnightCardElevated,
    surfaceContainerHighest = Color(0xFF243456),
    outline = MidnightBorder,
    outlineVariant = MidnightBorder,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
  )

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
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  visualStyle: AppVisualStyle = AppVisualStyle.LIQUID_GLASS,
  previewCitrus: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      previewCitrus || visualStyle == AppVisualStyle.CITRUS_BREEZE -> CitrusBreezeLightColorScheme
      visualStyle == AppVisualStyle.MIDNIGHT_PULSE -> MidnightPulseColorScheme
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> OceanFrostDarkColorScheme
      else -> OceanFrostLightColorScheme
    }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = ExpressiveShapes,
    content = content,
  )
}
