package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  accentStyle: AccentStyle = AccentStyle.CYAN_NEON,
  useRtlFont: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) {
    darkColorScheme(
      primary = accentStyle.primary,
      secondary = accentStyle.secondary,
      tertiary = accentStyle.tertiary,
      primaryContainer = accentStyle.primary.copy(alpha = 0.16f),
      onPrimaryContainer = accentStyle.primary,
      background = DarkBackground,
      surface = DarkSurface,
      surfaceVariant = DarkSurfaceVariant,
      onPrimary = Color(0xFF061018),
      onSecondary = Color.White,
      onBackground = TextPrimaryDark,
      onSurface = TextPrimaryDark,
      onSurfaceVariant = TextSecondaryDark
    )
  } else {
    lightColorScheme(
      primary = accentStyle.tertiary,
      secondary = accentStyle.secondary,
      tertiary = accentStyle.primary,
      primaryContainer = accentStyle.tertiary.copy(alpha = 0.12f),
      onPrimaryContainer = accentStyle.tertiary,
      background = LightBackground,
      surface = LightSurface,
      surfaceVariant = LightSurfaceVariant,
      onPrimary = Color.White,
      onSecondary = Color.White,
      onBackground = TextPrimaryLight,
      onSurface = TextPrimaryLight,
      onSurfaceVariant = TextSecondaryLight
    )
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = createAppTypography(useRtlFont = useRtlFont),
    content = content
  )
}
