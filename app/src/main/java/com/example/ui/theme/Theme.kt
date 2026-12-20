package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AppFontOption
import com.example.data.preferences.DashboardTemplate
import com.example.data.preferences.ThemePreset
import com.example.data.preferences.UserPreferences

val LocalMotoPalette = staticCompositionLocalOf { DarkAutomotivePalette }

val MotoShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun MotoLogTheme(
  prefs: UserPreferences = UserPreferences(),
  content: @Composable () -> Unit,
) {
  val basePalette =
    when (prefs.themePreset) {
      ThemePreset.DARK_AUTOMOTIVE -> DarkAutomotivePalette
      ThemePreset.MIDNIGHT_NEON -> MidnightNeonPalette
      ThemePreset.CARBON_SPORT -> CarbonSportPalette
      ThemePreset.CLEAN_DAYLIGHT -> CleanDaylightPalette
      ThemePreset.TOURING_FOREST -> TouringForestPalette
    }

  val customAccent = parseHexColorOrNull(prefs.customAccentColorHex)
  val customText = parseHexColorOrNull(prefs.customTextColorHex)

  val resolvedPrimary = customAccent ?: basePalette.primary
  val resolvedOnPrimary =
    if (resolvedPrimary.luminance() > 0.55f) Color(0xFF0B0F14) else Color(0xFFFFFFFF)
  val resolvedText = customText ?: basePalette.textPrimary
  val resolvedMuted =
    if (customText != null) customText.copy(alpha = 0.7f) else basePalette.textMuted

  val finalPalette =
    basePalette.copy(
      primary = resolvedPrimary,
      onPrimary = resolvedOnPrimary,
      textPrimary = resolvedText,
      textMuted = resolvedMuted,
      serviceAccent = customAccent ?: basePalette.serviceAccent,
    )

  val colorScheme =
    if (finalPalette.isDark) {
      darkColorScheme(
        primary = finalPalette.primary,
        onPrimary = finalPalette.onPrimary,
        primaryContainer = finalPalette.primary.copy(alpha = 0.18f),
        onPrimaryContainer = finalPalette.primary,
        secondary = finalPalette.secondary,
        onSecondary = finalPalette.onSecondary,
        secondaryContainer = finalPalette.secondary.copy(alpha = 0.18f),
        onSecondaryContainer = finalPalette.secondary,
        background = finalPalette.background,
        onBackground = finalPalette.textPrimary,
        surface = finalPalette.surface,
        onSurface = finalPalette.textPrimary,
        surfaceVariant = finalPalette.surfaceVariant,
        onSurfaceVariant = finalPalette.textMuted,
        outline = finalPalette.border,
        error = finalPalette.dangerColor,
        onError = Color.White,
      )
    } else {
      lightColorScheme(
        primary = finalPalette.primary,
        onPrimary = finalPalette.onPrimary,
        primaryContainer = finalPalette.primary.copy(alpha = 0.14f),
        onPrimaryContainer = finalPalette.primary,
        secondary = finalPalette.secondary,
        onSecondary = finalPalette.onSecondary,
        secondaryContainer = finalPalette.secondary.copy(alpha = 0.14f),
        onSecondaryContainer = finalPalette.secondary,
        background = finalPalette.background,
        onBackground = finalPalette.textPrimary,
        surface = finalPalette.surface,
        onSurface = finalPalette.textPrimary,
        surfaceVariant = finalPalette.surfaceVariant,
        onSurfaceVariant = finalPalette.textMuted,
        outline = finalPalette.border,
        error = finalPalette.dangerColor,
        onError = Color.White,
      )
    }

  val typography = buildMotoTypography(prefs.fontOption, prefs.fontScale)
  val isVintageChrome = prefs.dashboardTemplate == DashboardTemplate.VINTAGE_CHROME

  CompositionLocalProvider(
    LocalMotoPalette provides finalPalette,
    LocalIsVintageChrome provides isVintageChrome,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = typography,
      shapes = MotoShapes,
      content = content,
    )
  }
}
