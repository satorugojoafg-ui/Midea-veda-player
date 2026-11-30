package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class AccentStyle(val primary: Color, val secondary: Color, val tertiary: Color, val label: String) {
  CYAN_NEON(Color(0xFF00E5FF), Color(0xFFD500F9), Color(0xFF651FFF), "Neon Cyan"),
  VIOLET_PULSE(Color(0xFFB388FF), Color(0xFFFF4081), Color(0xFF00B0FF), "Violet Pulse"),
  EMERALD_MATRIX(Color(0xFF00E676), Color(0xFF00B8D4), Color(0xFF64FFDA), "Emerald Matrix"),
  SUNSET_AMBER(Color(0xFFFFAB40), Color(0xFFFF5252), Color(0xFFFFD740), "Sunset Amber")
}

enum class ThemeMode {
  SYSTEM,
  DARK,
  LIGHT
}

val DarkBackground = Color(0xFF0A0D14)
val DarkSurface = Color(0xFF131722)
val DarkSurfaceVariant = Color(0xFF1D2333)
val LightBackground = Color(0xFFF5F7FB)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE8EEF5)
val TextPrimaryDark = Color(0xFFF1F5F9)
val TextSecondaryDark = Color(0xFF94A3B8)
val TextPrimaryLight = Color(0xFF0F172A)
val TextSecondaryLight = Color(0xFF475569)
