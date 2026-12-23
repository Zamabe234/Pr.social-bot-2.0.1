package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
  primary = ElectricMint,
  onPrimary = ElectricMintDark,
  primaryContainer = MintContainerDark,
  onPrimaryContainer = OnMintContainerDark,
  secondary = CoralPulse,
  onSecondary = Color(0xFF3E0B00),
  secondaryContainer = CoralContainerDark,
  onSecondaryContainer = OnCoralContainerDark,
  tertiary = AmberSignal,
  onTertiary = Color(0xFF332100),
  tertiaryContainer = AmberContainerDark,
  onTertiaryContainer = OnAmberContainerDark,
  background = DarkBackground,
  onBackground = TextPrimaryDark,
  surface = DarkSurface,
  onSurface = TextPrimaryDark,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = TextSecondaryDark,
  surfaceContainerHighest = DarkSurfaceHigh,
  outline = DarkOutline,
  error = Color(0xFFFF5A5F),
  onError = Color(0xFF3B0005),
)

private val LightColorScheme = lightColorScheme(
  primary = EmeraldPrimary,
  onPrimary = Color.White,
  primaryContainer = EmeraldContainerLight,
  onPrimaryContainer = OnEmeraldContainerLight,
  secondary = CoralSecondaryLight,
  onSecondary = Color.White,
  secondaryContainer = CoralContainerLight,
  onSecondaryContainer = OnCoralContainerLight,
  tertiary = AmberTertiaryLight,
  onTertiary = Color.White,
  tertiaryContainer = AmberContainerLight,
  onTertiaryContainer = OnAmberContainerLight,
  background = LightBackground,
  onBackground = TextPrimaryLight,
  surface = LightSurface,
  onSurface = TextPrimaryLight,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = TextSecondaryLight,
  outline = LightOutline,
  error = Color(0xFFBA1A1A),
  onError = Color.White,
)

val TurboShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TurboBotTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = TurboTypography,
    shapes = TurboShapes,
    content = content,
  )
}
