package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.preferences.AppFontOption

fun fontFamilyFor(option: AppFontOption): FontFamily {
  val fontRes =
    when (option) {
      AppFontOption.PLUS_JAKARTA_SANS -> R.font.plus_jakarta_sans
      AppFontOption.SPACE_GROTESK -> R.font.space_grotesk
      AppFontOption.OUTFIT -> R.font.outfit
      AppFontOption.INTER -> R.font.inter
      AppFontOption.JETBRAINS_MONO -> R.font.jetbrains_mono
      AppFontOption.ROBOTO_MONO -> R.font.roboto_mono
    }
  return FontFamily(Font(fontRes, FontWeight.Normal))
}

fun buildMotoTypography(fontOption: AppFontOption, fontScale: Float): Typography {
  val family = fontFamilyFor(fontOption)
  val scale = fontScale.coerceIn(0.85f, 1.25f)

  fun style(sizeSp: Float, lineSp: Float, weight: FontWeight, spacing: Float = 0f) =
    TextStyle(
      fontFamily = family,
      fontWeight = weight,
      fontSize = (sizeSp * scale).sp,
      lineHeight = (lineSp * scale).sp,
      letterSpacing = spacing.sp,
    )

  return Typography(
    displaySmall = style(28f, 34f, FontWeight.Bold, -0.3f),
    headlineMedium = style(24f, 30f, FontWeight.Bold, -0.2f),
    headlineSmall = style(20f, 26f, FontWeight.SemiBold, -0.1f),
    titleLarge = style(18f, 24f, FontWeight.Bold),
    titleMedium = style(16f, 22f, FontWeight.SemiBold),
    titleSmall = style(14f, 20f, FontWeight.SemiBold),
    bodyLarge = style(15f, 22f, FontWeight.Normal),
    bodyMedium = style(13.5f, 19f, FontWeight.Normal),
    bodySmall = style(12f, 17f, FontWeight.Normal),
    labelLarge = style(13.5f, 18f, FontWeight.SemiBold, 0.2f),
    labelMedium = style(12f, 16f, FontWeight.Medium, 0.2f),
    labelSmall = style(10.5f, 14f, FontWeight.Medium, 0.3f),
  )
}
