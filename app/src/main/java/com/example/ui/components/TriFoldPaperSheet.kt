package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalMotoPalette
import com.example.ui.theme.MotoPalette

private val PaperBaseColor = Color(0xFFFAF3E3)
private val PaperVariantColor = Color(0xFFF1E4C9)
private val PaperBackgroundColor = Color(0xFFF5ECD8)
private val PaperBorderColor = Color(0xFFD8C5A2)
private val PaperFoldShadowColor = Color(0xFF4D3B24)
private val PaperFlapLightColor = Color(0xFFF3E6CB)
private val PaperFlapCreaseColor = Color(0xFFE0CCA4)
private val PaperInkPrimary = Color(0xFF1F1A14)
private val PaperInkMuted = Color(0xFF5D5244)
private val PaperRuleLineColor = Color(0xFF9C8767).copy(alpha = 0.16f)

private fun darkenForPaperInk(color: Color): Color {
  return if (color.luminance() > 0.36f) {
    lerp(color, Color(0xFF1A140E), 0.44f)
  } else {
    color
  }
}

@Composable
fun NotePaperThemeScope(
  basePalette: MotoPalette,
  content: @Composable (paperPalette: MotoPalette) -> Unit,
) {
  val paperPalette =
    remember(basePalette) {
      val inkPrimary = darkenForPaperInk(basePalette.primary)
      val inkSecondary = darkenForPaperInk(basePalette.secondary)
      MotoPalette(
        isDark = false,
        background = PaperBackgroundColor,
        surface = PaperBaseColor,
        surfaceVariant = PaperVariantColor,
        border = PaperBorderColor,
        primary = inkPrimary,
        onPrimary = Color(0xFFFFFBF2),
        secondary = inkSecondary,
        onSecondary = Color(0xFFFFFBF2),
        textPrimary = PaperInkPrimary,
        textMuted = PaperInkMuted,
        serviceAccent = darkenForPaperInk(basePalette.serviceAccent),
        fuelAccent = darkenForPaperInk(basePalette.fuelAccent),
        safeColor = darkenForPaperInk(basePalette.safeColor),
        warningColor = darkenForPaperInk(basePalette.warningColor),
        dangerColor = darkenForPaperInk(basePalette.dangerColor),
      )
    }

  val paperColorScheme =
    remember(paperPalette) {
      lightColorScheme(
        primary = paperPalette.primary,
        onPrimary = paperPalette.onPrimary,
        primaryContainer = paperPalette.primary.copy(alpha = 0.14f),
        onPrimaryContainer = paperPalette.primary,
        secondary = paperPalette.secondary,
        onSecondary = paperPalette.onSecondary,
        secondaryContainer = paperPalette.secondary.copy(alpha = 0.16f),
        onSecondaryContainer = paperPalette.secondary,
        background = paperPalette.background,
        onBackground = paperPalette.textPrimary,
        surface = paperPalette.surface,
        onSurface = paperPalette.textPrimary,
        surfaceVariant = paperPalette.surfaceVariant,
        onSurfaceVariant = paperPalette.textMuted,
        outline = paperPalette.border,
        error = paperPalette.dangerColor,
        onError = Color.White,
      )
    }

  CompositionLocalProvider(LocalMotoPalette provides paperPalette) {
    MaterialTheme(
      colorScheme = paperColorScheme,
      typography = MaterialTheme.typography,
      shapes = MaterialTheme.shapes,
    ) {
      content(paperPalette)
    }
  }
}

private fun notePaperTopShapePx(foldPx: Float, cornerPx: Float) =
  GenericShape { size, _ ->
    val safeFold = foldPx.coerceIn(0f, minOf(size.width * 0.4f, size.height))
    val safeCorner = cornerPx.coerceIn(0f, size.width * 0.2f)
    moveTo(0f, safeCorner)
    quadraticTo(0f, 0f, safeCorner, 0f)
    lineTo((size.width - safeFold).coerceAtLeast(safeCorner), 0f)
    lineTo(size.width, safeFold)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
  }

private fun Modifier.drawNotebookLines(
  marginColor: Color,
  lineSpacingDp: Dp = 28.dp,
  firstLineOffsetDp: Dp = 14.dp,
): Modifier =
  this.drawBehind {
    val spacingPx = lineSpacingDp.toPx()
    val startY = firstLineOffsetDp.toPx()
    var y = startY
    while (y < size.height - 4.dp.toPx()) {
      drawLine(
        color = PaperRuleLineColor,
        start = Offset(0f, y),
        end = Offset(size.width, y),
        strokeWidth = 1.dp.toPx(),
      )
      y += spacingPx
    }
    // Vertical notebook margin line on left
    val marginX = 16.dp.toPx()
    drawLine(
      color = marginColor.copy(alpha = 0.24f),
      start = Offset(marginX, 0f),
      end = Offset(marginX, size.height),
      strokeWidth = 1.2.dp.toPx(),
    )
  }

@Composable
fun TriFoldNotePaperSheet(
  title: String,
  subtitle: String,
  icon: ImageVector,
  rawAccentColor: Color,
  burstProgress: Float,
  deltaFromOrigin: Offset,
  testTag: String,
  onClose: () -> Unit,
  footerContent: @Composable RowScope.(accentInk: Color) -> Unit,
  bodyContent: @Composable ColumnScope.() -> Unit,
) {
  val basePalette = LocalMotoPalette.current
  val density = LocalDensity.current

  val clampedP = burstProgress.coerceIn(0f, 1f)
  val travelP = (clampedP / 0.72f).coerceIn(0f, 1f)
  val invTravel = 1f - travelP
  val packetScale = (0.14f + 0.86f * travelP).coerceAtLeast(0.06f)

  // Staggered 3D vertical tri-fold progress:
  // Top unfolds first on open and folds last on close; bottom unfolds slightly after and folds first
  val topFoldP = ((clampedP - 0.18f) / 0.72f).coerceIn(0f, 1f)
  val bottomFoldP = ((clampedP - 0.26f) / 0.74f).coerceIn(0f, 1f)

  val foldPx = with(density) { 28.dp.toPx() }
  val topCornerPx = with(density) { 10.dp.toPx() }
  val topShape = remember(foldPx, topCornerPx) { notePaperTopShapePx(foldPx, topCornerPx) }
  val bottomShape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)

  NotePaperThemeScope(basePalette = basePalette) { paperPalette ->
    val accentInk = remember(rawAccentColor) { darkenForPaperInk(rawAccentColor) }

    Box(
      modifier =
        Modifier.widthIn(max = 560.dp)
          .fillMaxWidth()
          .graphicsLayer {
            translationX = deltaFromOrigin.x * invTravel
            translationY = deltaFromOrigin.y * invTravel
            scaleX = packetScale
            scaleY = packetScale
            alpha = (clampedP / 0.16f).coerceIn(0f, 1f)
          }
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          )
          .testTag(testTag)
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // 1. TOP FOLD: Header + Dog-Ear Folded Paper Corner
        Surface(
          shape = topShape,
          color = paperPalette.surface,
          shadowElevation = (10f * topFoldP).dp,
          border = BorderStroke(1.dp, paperPalette.border),
          modifier =
            Modifier.fillMaxWidth()
              .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1f)
                rotationX = -92f * (1f - topFoldP)
                cameraDistance = 18f * density.density
                alpha = ((topFoldP - 0.04f) / 0.20f).coerceIn(0f, 1f)
              },
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .drawNotebookLines(marginColor = accentInk, firstLineOffsetDp = 22.dp)
                .drawWithContent {
                  drawContent()
                  // Subtle bottom fold-crease shading while unfolding/folding
                  val creaseAlpha = (1f - topFoldP) * 0.24f
                  if (creaseAlpha > 0.005f) {
                    drawRect(
                      brush =
                        Brush.verticalGradient(
                          colors =
                            listOf(
                              Color.Transparent,
                              PaperFoldShadowColor.copy(alpha = creaseAlpha),
                            )
                        )
                    )
                  }
                  // Draw folded dog-ear paper flap at top-right corner
                  val safeFold = foldPx.coerceIn(0f, minOf(size.width * 0.4f, size.height))
                  val shadowPath =
                    Path().apply {
                      moveTo(size.width - safeFold, 0f)
                      lineTo(size.width - safeFold - 4.dp.toPx(), safeFold + 4.dp.toPx())
                      lineTo(size.width, safeFold)
                      close()
                    }
                  drawPath(
                    path = shadowPath,
                    color = PaperFoldShadowColor.copy(alpha = 0.20f),
                  )
                  val flapPath =
                    Path().apply {
                      moveTo(size.width - safeFold, 0f)
                      lineTo(size.width - safeFold, safeFold)
                      lineTo(size.width, safeFold)
                      close()
                    }
                  drawPath(
                    path = flapPath,
                    brush =
                      Brush.linearGradient(
                        colors = listOf(PaperFlapCreaseColor, PaperFlapLightColor),
                        start = Offset(size.width - safeFold, safeFold),
                        end = Offset(size.width, 0f),
                      ),
                  )
                  // Folded flap crisp border line
                  drawLine(
                    color = PaperBorderColor,
                    start = Offset(size.width - safeFold, 0f),
                    end = Offset(size.width - safeFold, safeFold),
                    strokeWidth = 1.dp.toPx(),
                  )
                  drawLine(
                    color = PaperBorderColor,
                    start = Offset(size.width - safeFold, safeFold),
                    end = Offset(size.width, safeFold),
                    strokeWidth = 1.dp.toPx(),
                  )
                }
          ) {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(start = 24.dp, end = 28.dp, top = 14.dp, bottom = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = CircleShape,
                color = accentInk.copy(alpha = 0.13f),
                border = BorderStroke(1.dp, accentInk.copy(alpha = 0.45f)),
                modifier = Modifier.size(40.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentInk,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = title,
                  style = MaterialTheme.typography.titleMedium,
                  color = paperPalette.textPrimary,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = paperPalette.textMuted,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              IconButton(
                onClick = onClose,
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .testTag("close_settings_subcategory_btn"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Tutup panel $title",
                  tint = paperPalette.textMuted,
                )
              }
            }
          }
        }

        // Top horizontal crease divider
        PaperFoldCreaseStrip(
          accentInk = accentInk,
          foldProgress = topFoldP,
        )

        // 2. CENTER FOLD: Scrollable Ruled Paper Body
        Surface(
          shape = RoundedCornerShape(0.dp),
          color = paperPalette.surface,
          shadowElevation = 14.dp,
          border = BorderStroke(1.dp, paperPalette.border),
          modifier =
            Modifier.fillMaxWidth()
              .weight(1f, fill = false),
        ) {
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .drawNotebookLines(marginColor = accentInk, firstLineOffsetDp = 16.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            content = bodyContent,
          )
        }

        // Bottom horizontal crease divider
        PaperFoldCreaseStrip(
          accentInk = accentInk,
          foldProgress = bottomFoldP,
        )

        // 3. BOTTOM FOLD: Footer Actions (swings down in 3D from bottom crease)
        Surface(
          shape = bottomShape,
          color = paperPalette.surfaceVariant,
          shadowElevation = (12f * bottomFoldP).dp,
          border = BorderStroke(1.dp, paperPalette.border),
          modifier =
            Modifier.fillMaxWidth()
              .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 0f)
                rotationX = 92f * (1f - bottomFoldP)
                cameraDistance = 18f * density.density
                alpha = ((bottomFoldP - 0.04f) / 0.20f).coerceIn(0f, 1f)
              },
        ) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .drawNotebookLines(marginColor = accentInk, firstLineOffsetDp = 18.dp)
                .drawWithContent {
                  drawContent()
                  val creaseAlpha = (1f - bottomFoldP) * 0.26f
                  if (creaseAlpha > 0.005f) {
                    drawRect(
                      brush =
                        Brush.verticalGradient(
                          colors =
                            listOf(
                              PaperFoldShadowColor.copy(alpha = creaseAlpha),
                              Color.Transparent,
                            )
                        )
                    )
                  }
                }
                .padding(start = 24.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = { footerContent(accentInk) },
          )
        }
      }
    }
  }
}

@Composable
private fun PaperFoldCreaseStrip(
  accentInk: Color,
  foldProgress: Float,
) {
  val foldAlpha = (0.35f + 0.45f * (1f - foldProgress)).coerceIn(0f, 0.85f)
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .height(2.dp)
        .background(
          Brush.horizontalGradient(
            colors =
              listOf(
                PaperBorderColor.copy(alpha = foldAlpha),
                PaperFoldShadowColor.copy(alpha = 0.16f + (1f - foldProgress) * 0.24f),
                accentInk.copy(alpha = 0.22f),
              )
          )
        )
  )
}
