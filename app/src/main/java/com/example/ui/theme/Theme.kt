package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KeepFishingColorScheme = darkColorScheme(
  primary = AquaPrimary,
  onPrimary = AquaOnPrimary,
  primaryContainer = AquaContainer,
  onPrimaryContainer = AquaOnContainer,
  secondary = CoralMain,
  onSecondary = CoralOnMain,
  secondaryContainer = CoralContainer,
  onSecondaryContainer = CoralOnContainer,
  tertiary = SunnyYellow,
  onTertiary = DeepTealDark,
  background = DeepTealDark,
  onBackground = SandCream,
  surface = DeepTealPanel,
  onSurface = SandCream,
  surfaceVariant = SeafoamCard,
  onSurfaceVariant = SeafoamTextDark,
  outline = DeepTealHighlight,
  error = SickCoral,
  onError = DeepTealDark,
)

private val KeepFishingShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KeepFishingTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = KeepFishingColorScheme,
    typography = KeepFishingTypography,
    shapes = KeepFishingShapes,
    content = content,
  )
}
