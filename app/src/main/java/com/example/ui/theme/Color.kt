package com.example.ui.theme

import androidx.compose.ui.graphics.Color

data class MotoPalette(
  val isDark: Boolean,
  val background: Color,
  val surface: Color,
  val surfaceVariant: Color,
  val border: Color,
  val primary: Color,
  val onPrimary: Color,
  val secondary: Color,
  val onSecondary: Color,
  val textPrimary: Color,
  val textMuted: Color,
  val serviceAccent: Color,
  val fuelAccent: Color,
  val safeColor: Color,
  val warningColor: Color,
  val dangerColor: Color,
)

val DarkAutomotivePalette =
  MotoPalette(
    isDark = true,
    background = Color(0xFF0B0F14),
    surface = Color(0xFF141B24),
    surfaceVariant = Color(0xFF1C2633),
    border = Color(0xFF283548),
    primary = Color(0xFFFF7A00),
    onPrimary = Color(0xFF0B0F14),
    secondary = Color(0xFF22D3EE),
    onSecondary = Color(0xFF082F49),
    textPrimary = Color(0xFFF1F5F9),
    textMuted = Color(0xFF94A3B8),
    serviceAccent = Color(0xFFFF7A00),
    fuelAccent = Color(0xFF22D3EE),
    safeColor = Color(0xFF22C55E),
    warningColor = Color(0xFFF59E0B),
    dangerColor = Color(0xFFEF4444),
  )

val MidnightNeonPalette =
  MotoPalette(
    isDark = true,
    background = Color(0xFF070B19),
    surface = Color(0xFF101830),
    surfaceVariant = Color(0xFF172242),
    border = Color(0xFF263868),
    primary = Color(0xFF00E5FF),
    onPrimary = Color(0xFF051324),
    secondary = Color(0xFFA855F7),
    onSecondary = Color(0xFFFFFFFF),
    textPrimary = Color(0xFFE2E8F0),
    textMuted = Color(0xFF8CA0C4),
    serviceAccent = Color(0xFFA855F7),
    fuelAccent = Color(0xFF00E5FF),
    safeColor = Color(0xFF34D399),
    warningColor = Color(0xFFFBBF24),
    dangerColor = Color(0xFFF43F5E),
  )

val CarbonSportPalette =
  MotoPalette(
    isDark = true,
    background = Color(0xFF101012),
    surface = Color(0xFF1A1A1F),
    surfaceVariant = Color(0xFF24242B),
    border = Color(0xFF353540),
    primary = Color(0xFFEF4444),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFFF59E0B),
    onSecondary = Color(0xFF181104),
    textPrimary = Color(0xFFFAFAFA),
    textMuted = Color(0xFFA1A1AA),
    serviceAccent = Color(0xFFEF4444),
    fuelAccent = Color(0xFFF59E0B),
    safeColor = Color(0xFF22C55E),
    warningColor = Color(0xFFF59E0B),
    dangerColor = Color(0xFFFF4D6D),
  )

val CleanDaylightPalette =
  MotoPalette(
    isDark = false,
    background = Color(0xFFF4F6FA),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE9EEF6),
    border = Color(0xFFD2DCE8),
    primary = Color(0xFF2563EB),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF0D9488),
    onSecondary = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF0F172A),
    textMuted = Color(0xFF64748B),
    serviceAccent = Color(0xFF2563EB),
    fuelAccent = Color(0xFF0D9488),
    safeColor = Color(0xFF16A34A),
    warningColor = Color(0xFFD97706),
    dangerColor = Color(0xFFDC2626),
  )

val TouringForestPalette =
  MotoPalette(
    isDark = true,
    background = Color(0xFF0A140F),
    surface = Color(0xFF122119),
    surfaceVariant = Color(0xFF1B3025),
    border = Color(0xFF2A4738),
    primary = Color(0xFFEAB308),
    onPrimary = Color(0xFF1A1402),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF052E1E),
    textPrimary = Color(0xFFECFDF5),
    textMuted = Color(0xFF8FB3A2),
    serviceAccent = Color(0xFFEAB308),
    fuelAccent = Color(0xFF34D399),
    safeColor = Color(0xFF4ADE80),
    warningColor = Color(0xFFFBBF24),
    dangerColor = Color(0xFFF87171),
  )

data class ColorSwatchOption(val name: String, val hex: String, val color: Color)

val AccentColorSwatches =
  listOf(
    ColorSwatchOption("Bawaan Tema", "", Color.Transparent),
    ColorSwatchOption("Amber", "#FF7A00", Color(0xFFFF7A00)),
    ColorSwatchOption("Cyan", "#22D3EE", Color(0xFF22D3EE)),
    ColorSwatchOption("Sport Red", "#EF4444", Color(0xFFEF4444)),
    ColorSwatchOption("Emerald", "#10B981", Color(0xFF10B981)),
    ColorSwatchOption("Cobalt", "#3B82F6", Color(0xFF3B82F6)),
    ColorSwatchOption("Violet", "#A855F7", Color(0xFFA855F7)),
    ColorSwatchOption("Gold", "#EAB308", Color(0xFFEAB308)),
  )

val TextColorSwatches =
  listOf(
    ColorSwatchOption("Bawaan Tema", "", Color.Transparent),
    ColorSwatchOption("Putih Salju", "#F8FAFC", Color(0xFFF8FAFC)),
    ColorSwatchOption("Perak Hangat", "#E2E8F0", Color(0xFFE2E8F0)),
    ColorSwatchOption("Krem Lembut", "#FEF3C7", Color(0xFFFEF3C7)),
    ColorSwatchOption("Mint Muda", "#D1FAE5", Color(0xFFD1FAE5)),
    ColorSwatchOption("Biru Es", "#E0F2FE", Color(0xFFE0F2FE)),
    ColorSwatchOption("Hitam Tinta", "#0F172A", Color(0xFF0F172A)),
    ColorSwatchOption("Abu Gelap", "#334155", Color(0xFF334155)),
  )

fun parseHexColorOrNull(hex: String): Color? {
  if (hex.isBlank()) return null
  return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()
}
