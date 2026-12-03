package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val AdMasterDarkColorScheme =
  darkColorScheme(
    primary = CyanBrand,
    onPrimary = InputSurface,
    secondary = EmeraldGreen,
    onSecondary = InputSurface,
    tertiary = HighPerfBadge,
    background = BgGradientTop,
    onBackground = TextPrimary,
    surface = PanelSurface,
    onSurface = TextPrimary,
    surfaceVariant = SubPanelSurface,
    onSurfaceVariant = TextSecondary,
    outline = PanelBorder,
    error = GizokraijawBadge,
    onError = TextPrimary,
  )

@Composable
fun AdMasterProTheme(content: @Composable () -> Unit) {
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).apply {
          isAppearanceLightStatusBars = false
          isAppearanceLightNavigationBars = false
        }
      }
    }
  }

  MaterialTheme(
    colorScheme = AdMasterDarkColorScheme,
    typography = AppTypography,
    content = content,
  )
}
