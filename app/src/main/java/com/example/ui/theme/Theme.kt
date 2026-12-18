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
import com.example.data.model.ThemeMode

private val AutoDarkColorScheme = darkColorScheme(
  primary = RacingOrangeLight,
  onPrimary = Color(0xFF1A0800),
  primaryContainer = RacingOrangeDarkSoft,
  onPrimaryContainer = Color(0xFFFFDCC2),
  secondary = SkyBlue,
  onSecondary = Color(0xFF00253A),
  secondaryContainer = SteelBlueDarkSoft,
  onSecondaryContainer = Color(0xFFBAE6FD),
  tertiary = EmeraldLight,
  onTertiary = Color(0xFF00291B),
  background = Slate950,
  onBackground = Slate100,
  surface = Slate800,
  onSurface = Slate100,
  surfaceVariant = Slate700,
  onSurfaceVariant = Slate300,
  surfaceContainerLowest = Slate950,
  surfaceContainerLow = Slate900,
  surfaceContainer = Slate800,
  surfaceContainerHigh = Slate700,
  surfaceContainerHighest = Slate600,
  outline = Color(0xFF334155),
  outlineVariant = Color(0xFF26334A),
  error = RubyLight,
  onError = Color(0xFF450A0A),
  errorContainer = Color(0xFF7F1D1D),
  onErrorContainer = Color(0xFFFEE2E2)
)

private val AutoLightColorScheme = lightColorScheme(
  primary = RacingOrange,
  onPrimary = Color.White,
  primaryContainer = RacingOrangeSoft,
  onPrimaryContainer = Color(0xFF7C2D12),
  secondary = SteelBlue,
  onSecondary = Color.White,
  secondaryContainer = SteelBlueSoft,
  onSecondaryContainer = Color(0xFF0C4A6E),
  tertiary = EmeraldOk,
  onTertiary = Color.White,
  background = Slate50,
  onBackground = Slate900,
  surface = Color.White,
  onSurface = Slate900,
  surfaceVariant = Slate100,
  onSurfaceVariant = Slate600,
  surfaceContainerLowest = Color.White,
  surfaceContainerLow = Color(0xFFF8FAFC),
  surfaceContainer = Color(0xFFF1F5F9),
  surfaceContainerHigh = Color(0xFFE8EEF5),
  surfaceContainerHighest = Slate200,
  outline = Slate300,
  outlineVariant = Slate200,
  error = RubyCrit,
  onError = Color.White,
  errorContainer = RubySoft,
  onErrorContainer = Color(0xFF7F1D1D)
)

private val AutoShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun AutoGestTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  primaryColorOverride: Color? = null,
  secondaryColorOverride: Color? = null,
  content: @Composable () -> Unit
) {
  val darkTheme = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }
  val baseScheme = if (darkTheme) AutoDarkColorScheme else AutoLightColorScheme
  val colorScheme = if (primaryColorOverride != null || secondaryColorOverride != null) {
    val p = primaryColorOverride ?: baseScheme.primary
    val s = secondaryColorOverride ?: baseScheme.secondary
    baseScheme.copy(
      primary = p,
      primaryContainer = p.copy(alpha = if (darkTheme) 0.28f else 0.14f),
      onPrimaryContainer = if (darkTheme) Color.White else Slate900,
      secondary = s,
      secondaryContainer = s.copy(alpha = if (darkTheme) 0.26f else 0.14f),
      onSecondaryContainer = if (darkTheme) Color.White else Slate900
    )
  } else {
    baseScheme
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = AutoShapes,
    content = content
  )
}
