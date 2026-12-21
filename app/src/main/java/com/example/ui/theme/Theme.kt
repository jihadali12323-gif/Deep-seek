package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SemanticStatusColors(
  val success: Color,
  val successContainer: Color,
  val onSuccessContainer: Color,
  val warning: Color,
  val warningContainer: Color,
  val onWarningContainer: Color,
)

private val DarkSemanticColors = SemanticStatusColors(
  success = MintSuccess,
  successContainer = MintContainer,
  onSuccessContainer = OnMintContainer,
  warning = AmberWarning,
  warningContainer = AmberContainer,
  onWarningContainer = OnAmberContainer,
)

private val LightSemanticColors = SemanticStatusColors(
  success = GlacierMint,
  successContainer = GlacierMintContainer,
  onSuccessContainer = OnGlacierMintContainer,
  warning = Color(0xFFB45309),
  warningContainer = Color(0xFFFEF3C7),
  onWarningContainer = Color(0xFF78350F),
)

val LocalSemanticColors = staticCompositionLocalOf { DarkSemanticColors }

private val DarkColorScheme = darkColorScheme(
  primary = ElectricCyan,
  onPrimary = OnElectricCyan,
  primaryContainer = DeepTealContainer,
  onPrimaryContainer = OnDeepTealContainer,
  secondary = SteelBlue,
  onSecondary = OnSteelBlue,
  secondaryContainer = SteelBlueContainer,
  onSecondaryContainer = OnSteelBlueContainer,
  tertiary = MintSuccess,
  onTertiary = OnMintSuccess,
  tertiaryContainer = MintContainer,
  onTertiaryContainer = OnMintContainer,
  background = VoidBackground,
  onBackground = TextPrimaryDark,
  surface = SurfaceObsidian,
  onSurface = TextPrimaryDark,
  surfaceVariant = SurfaceElevated,
  onSurfaceVariant = TextSecondaryDark,
  surfaceContainerLowest = VoidBackground,
  surfaceContainerLow = SurfaceObsidian,
  surfaceContainer = SurfaceElevated,
  surfaceContainerHigh = SurfaceHighest,
  surfaceContainerHighest = Color(0xFF22334F),
  outline = OutlineObsidian,
  outlineVariant = OutlineSubtle,
  error = CrimsonError,
  onError = OnCrimsonError,
  errorContainer = CrimsonContainer,
  onErrorContainer = OnCrimsonContainer,
)

private val LightColorScheme = lightColorScheme(
  primary = OceanCyan,
  onPrimary = OnOceanCyan,
  primaryContainer = OceanCyanContainer,
  onPrimaryContainer = OnOceanCyanContainer,
  secondary = GlacierBlue,
  onSecondary = Color.White,
  secondaryContainer = GlacierBlueContainer,
  onSecondaryContainer = OnGlacierBlueContainer,
  tertiary = GlacierMint,
  onTertiary = Color.White,
  tertiaryContainer = GlacierMintContainer,
  onTertiaryContainer = OnGlacierMintContainer,
  background = GlacierBackground,
  onBackground = TextPrimaryLight,
  surface = GlacierSurface,
  onSurface = TextPrimaryLight,
  surfaceVariant = GlacierSurfaceElevated,
  onSurfaceVariant = TextSecondaryLight,
  surfaceContainerLowest = GlacierSurface,
  surfaceContainerLow = GlacierBackground,
  surfaceContainer = GlacierSurfaceElevated,
  surfaceContainerHigh = GlacierSurfaceHighest,
  surfaceContainerHighest = Color(0xFFD0DCEB),
  outline = GlacierOutline,
  outlineVariant = Color(0xFFDCE5F0),
  error = GlacierError,
  onError = Color.White,
  errorContainer = GlacierErrorContainer,
  onErrorContainer = OnGlacierErrorContainer,
)

val AppShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DeepSeekTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

  androidx.compose.runtime.CompositionLocalProvider(
    LocalSemanticColors provides semanticColors
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      shapes = AppShapes,
      content = content,
    )
  }
}
