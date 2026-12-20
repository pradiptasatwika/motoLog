package com.example.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.repository.ServiceUrgency
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Renders a razor-sharp circular Classic Retro speedometer dial into a compact ARGB_8888 Bitmap
 * suitable for Jetpack Glance RemoteViews without exceeding Android's Binder IPC limit.
 */
object VintageDialRenderer {

  private const val WALNUT_LIGHT = 0xFF7A3B1C.toInt()
  private const val WALNUT_MID = 0xFF562814.toInt()
  private const val WALNUT_DARK = 0xFF281209.toInt()
  private const val WALNUT_SEAM = 0xFF190A04.toInt()

  private const val CREAM_CENTER = 0xFFF8F1E1.toInt()
  private const val CREAM_MID = 0xFFF3E7CE.toInt()
  private const val CREAM_EDGE = 0xFFDFCEAC.toInt()

  private const val DIAL_INK = 0xFF2B170C.toInt()
  private const val SEPIA_INK = 0xFF6B4C32.toInt()
  private const val IVORY_TEXT = 0xFFF7EBD5.toInt()

  private const val CHROME_BRIGHT = 0xFFF2F5F8.toInt()
  private const val CHROME_MID = 0xFF9AA1AA.toInt()
  private const val CHROME_DARK = 0xFF4D535B.toInt()

  private const val VINTAGE_RED = 0xFFC8432E.toInt()
  private const val VINTAGE_AMBER = 0xFFF4A24E.toInt()
  private const val VINTAGE_AMBER_DARK = 0xFF9A5610.toInt()
  private const val VINTAGE_GREEN = 0xFF56A868.toInt()
  private const val VINTAGE_GREEN_DARK = 0xFF246B34.toInt()
  private const val VINTAGE_TEAL_DARK = 0xFF1B5D57.toInt()

  fun renderDialBitmap(
    state: MotoLogWidgetState,
    sizePx: Int = 384,
    compact: Boolean = false,
  ): Bitmap {
    val safeSize = sizePx.coerceIn(240, 400)
    val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val cx = safeSize / 2f
    val cy = safeSize / 2f
    val s = safeSize.toFloat()

    // Radii
    val rShadow = s * 0.485f
    val rChromeOuter = s * 0.468f
    val rWalnutOuter = s * 0.432f
    val rCreamFace = s * 0.392f
    val rArc = s * 0.332f

    // 1. Soft floating drop shadow over wallpaper
    val shadowPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader =
          RadialGradient(
            cx,
            cy + s * 0.015f,
            rShadow,
            intArrayOf(Color.argb(128, 12, 6, 2), Color.argb(90, 12, 6, 2), Color.TRANSPARENT),
            floatArrayOf(0.75f, 0.89f, 1f),
            Shader.TileMode.CLAMP,
          )
      }
    canvas.drawCircle(cx, cy + s * 0.015f, rShadow, shadowPaint)

    // 2. Outer metallic chrome bezel
    val chromePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader =
          LinearGradient(
            cx - rChromeOuter,
            cy - rChromeOuter,
            cx + rChromeOuter,
            cy + rChromeOuter,
            intArrayOf(CHROME_BRIGHT, CHROME_DARK, CHROME_BRIGHT, CHROME_MID, CHROME_DARK),
            floatArrayOf(0f, 0.28f, 0.56f, 0.82f, 1f),
            Shader.TileMode.CLAMP,
          )
      }
    canvas.drawCircle(cx, cy, rChromeOuter, chromePaint)

    val chromeEdgePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = s * 0.005f
        color = Color.argb(135, 30, 34, 40)
      }
    canvas.drawCircle(cx, cy, rChromeOuter, chromeEdgePaint)

    val chromeSpecPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = s * 0.007f
        color = Color.argb(145, 255, 255, 255)
      }
    canvas.drawCircle(cx, cy, rChromeOuter - s * 0.011f, chromeSpecPaint)

    // 3. Walnut wood inner collar
    val walnutPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader =
          LinearGradient(
            cx,
            cy - rWalnutOuter,
            cx,
            cy + rWalnutOuter,
            intArrayOf(WALNUT_LIGHT, WALNUT_MID, WALNUT_DARK),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP,
          )
      }
    canvas.drawCircle(cx, cy, rWalnutOuter, walnutPaint)

    // Thin inner chrome trim separating walnut collar and cream dial face
    val innerTrimPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = s * 0.009f
        shader =
          LinearGradient(
            cx + rCreamFace,
            cy - rCreamFace,
            cx - rCreamFace,
            cy + rCreamFace,
            intArrayOf(CHROME_BRIGHT, CHROME_DARK, CHROME_MID, CHROME_BRIGHT),
            null,
            Shader.TileMode.CLAMP,
          )
      }
    canvas.drawCircle(cx, cy, rCreamFace + s * 0.003f, innerTrimPaint)

    // 4. Cream enamel dial face
    val facePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader =
          RadialGradient(
            cx,
            cy - s * 0.03f,
            rCreamFace * 1.05f,
            intArrayOf(CREAM_CENTER, CREAM_MID, CREAM_EDGE),
            floatArrayOf(0f, 0.65f, 1f),
            Shader.TileMode.CLAMP,
          )
      }
    canvas.drawCircle(cx, cy, rCreamFace, facePaint)

    // Subtle recessed inner bezel shadow ring
    val recessPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = s * 0.014f
        color = Color.argb(46, 43, 23, 12)
      }
    canvas.drawCircle(cx, cy, rCreamFace - s * 0.007f, recessPaint)

    // 5. Concentric vintage hairline rings
    val ringPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = s * 0.0032f
        color = Color.argb(56, 107, 76, 50)
      }
    listOf(0.86f, 0.72f, 0.56f).forEach { factor ->
      canvas.drawCircle(cx, cy, rCreamFace * factor, ringPaint)
    }

    // 6. 250° service gauge arc
    val startAngle = 145f
    val totalSweep = 250f
    val arcRect = RectF(cx - rArc, cy - rArc, cx + rArc, cy + rArc)
    val arcStrokeWidth = s * 0.025f

    val trackPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = arcStrokeWidth
        strokeCap = Paint.Cap.ROUND
        color = Color.argb(46, 107, 76, 50)
      }
    canvas.drawArc(arcRect, startAngle, totalSweep, false, trackPaint)

    // Subtle redline zone at far right (last 18% of arc)
    val redZonePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = arcStrokeWidth * 0.55f
        strokeCap = Paint.Cap.ROUND
        color = Color.argb(85, 200, 67, 46)
      }
    canvas.drawArc(arcRect, startAngle + totalSweep * 0.82f, totalSweep * 0.18f, false, redZonePaint)

    // Active progress arc (fills from left toward red zone as service approaches)
    val fraction = if (state.hasVehicle) state.progressFraction.coerceIn(0.06f, 1f) else 0f
    val activeColor =
      when (state.urgency) {
        ServiceUrgency.OVERDUE -> VINTAGE_RED
        ServiceUrgency.SOON -> VINTAGE_AMBER
        ServiceUrgency.SAFE -> VINTAGE_GREEN
      }
    if (fraction > 0f) {
      val activeArcPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          style = Paint.Style.STROKE
          strokeWidth = arcStrokeWidth
          strokeCap = Paint.Cap.ROUND
          color = activeColor
        }
      canvas.drawArc(arcRect, startAngle, totalSweep * fraction, false, activeArcPaint)
    }

    // 7. Radial tick marks around the 250° dial arc
    val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    val tickCount = 20
    for (i in 0..tickCount) {
      val deg = startAngle + (totalSweep * i / tickCount)
      val rad = deg * PI / 180.0
      val isMajor = i % 4 == 0
      val inner = rCreamFace * if (isMajor) 0.77f else 0.825f
      val outer = rCreamFace * 0.94f
      tickPaint.strokeWidth = s * if (isMajor) 0.0085f else 0.0045f
      tickPaint.color =
        when {
          i >= 17 -> Color.argb(if (isMajor) 230 else 160, 200, 67, 46)
          isMajor -> Color.argb(215, 43, 23, 12)
          else -> Color.argb(120, 107, 76, 50)
        }
      canvas.drawLine(
        cx + (inner * cos(rad)).toFloat(),
        cy + (inner * sin(rad)).toFloat(),
        cx + (outer * cos(rad)).toFloat(),
        cy + (outer * sin(rad)).toFloat(),
        tickPaint,
      )
    }

    // 8. Tapered vintage red needle (drawn before text plates so plates stay 100% readable)
    val needleFrac =
      if (state.hasVehicle) state.progressFraction.coerceIn(0.08f, 0.96f) else 0.14f
    val needleAngle = startAngle + totalSweep * needleFrac
    val needleRad = (needleAngle * PI / 180.0).toFloat()
    val cosN = cos(needleRad)
    val sinN = sin(needleRad)
    val perpX = -sinN
    val perpY = cosN

    val tipLen = rCreamFace * 0.89f
    val tailLen = rCreamFace * 0.15f
    val halfBase = s * 0.014f
    val halfTip = s * 0.0032f

    val needlePath =
      Path().apply {
        moveTo(cx + tipLen * cosN + halfTip * perpX, cy + tipLen * sinN + halfTip * perpY)
        lineTo(cx + tipLen * cosN - halfTip * perpX, cy + tipLen * sinN - halfTip * perpY)
        lineTo(cx - tailLen * cosN - halfBase * perpX, cy - tailLen * sinN - halfBase * perpY)
        lineTo(cx - tailLen * cosN + halfBase * perpX, cy - tailLen * sinN + halfBase * perpY)
        close()
      }

    // Subtle needle shadow
    val needleShadowPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(45, 25, 10, 4) }
    canvas.save()
    canvas.translate(s * 0.005f, s * 0.008f)
    canvas.drawPath(needlePath, needleShadowPaint)
    canvas.restore()

    val needlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = VINTAGE_RED }
    canvas.drawPath(needlePath, needlePaint)

    // Center needle hub cap
    val hubRadius = s * 0.032f
    canvas.drawCircle(cx, cy, hubRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = DIAL_INK })
    canvas.drawCircle(
      cx,
      cy,
      hubRadius * 0.56f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CHROME_BRIGHT },
    )
    canvas.drawCircle(
      cx,
      cy,
      hubRadius * 0.25f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WALNUT_MID },
    )

    // 9. Upper cream enamel info stamp (Vehicle name + Service status badge)
    val namePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = DIAL_INK
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = s * if (compact) 0.056f else 0.052f
      }
    val subPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = SEPIA_INK
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textSize = s * 0.036f
      }

    val displayName =
      trimWithEllipsis(
        if (state.hasVehicle) state.vehicleName else "MotoLog",
        if (compact) 11 else 14,
      )
    val displaySub =
      trimWithEllipsis(
        if (state.hasVehicle) state.plateNumber.ifBlank { state.kpiTitle } else "Ketuk mulai",
        if (compact) 12 else 15,
      )

    // Soft translucent cream halo behind upper text so needle gliding underneath never hurts contrast
    val haloPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(215, 248, 241, 225) }
    val nameY = cy - s * 0.145f
    val upperHalo =
      RectF(
        cx - s * 0.22f,
        nameY - s * 0.056f,
        cx + s * 0.22f,
        cy - s * 0.058f,
      )
    canvas.drawRoundRect(upperHalo, s * 0.04f, s * 0.04f, haloPaint)
    canvas.drawText(displayName, cx, nameY, namePaint)
    if (!compact) {
      canvas.drawText(displaySub, cx, nameY + s * 0.044f, subPaint)
    }

    // Status pill badge right above odometer drum
    val badgeText = trimWithEllipsis(state.shortKpiText, 12)
    val badgeInkColor =
      when (state.urgency) {
        ServiceUrgency.OVERDUE -> VINTAGE_RED
        ServiceUrgency.SOON -> VINTAGE_AMBER_DARK
        ServiceUrgency.SAFE -> VINTAGE_GREEN_DARK
      }
    val badgeBgColor =
      when (state.urgency) {
        ServiceUrgency.OVERDUE -> Color.argb(42, 200, 67, 46)
        ServiceUrgency.SOON -> Color.argb(48, 244, 162, 78)
        ServiceUrgency.SAFE -> Color.argb(42, 86, 168, 104)
      }
    val badgeTextPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = badgeInkColor
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = s * if (compact) 0.044f else 0.040f
      }
    val badgeTextW = badgeTextPaint.measureText(badgeText)
    val badgePadH = s * 0.026f
    val badgeH = s * if (compact) 0.070f else 0.064f
    val badgeCy = cy + s * if (compact) 0.088f else 0.082f
    val badgeRect =
      RectF(
        cx - min(badgeTextW / 2f + badgePadH, s * 0.25f),
        badgeCy - badgeH / 2f,
        cx + min(badgeTextW / 2f + badgePadH, s * 0.25f),
        badgeCy + badgeH / 2f,
      )
    canvas.drawRoundRect(badgeRect, badgeH / 2f, badgeH / 2f, haloPaint)
    canvas.drawRoundRect(
      badgeRect,
      badgeH / 2f,
      badgeH / 2f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeBgColor },
    )
    canvas.drawRoundRect(
      badgeRect,
      badgeH / 2f,
      badgeH / 2f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = s * 0.004f
        color = badgeInkColor
      },
    )
    val badgeMetrics = badgeTextPaint.fontMetrics
    val badgeBaseline = badgeCy - (badgeMetrics.ascent + badgeMetrics.descent) / 2f
    canvas.drawText(badgeText, cx, badgeBaseline, badgeTextPaint)

    // 10. Rolling mechanical 6-digit odometer drum window
    val digits = state.odometerKm.coerceIn(0, 999999).toString().padStart(6, '0')
    val drumW = s * 0.34f
    val drumH = s * 0.078f
    val drumTop = cy + s * 0.140f
    val drumRect = RectF(cx - drumW / 2f, drumTop, cx + drumW / 2f, drumTop + drumH)
    val drumRadius = s * 0.016f
    canvas.drawRoundRect(
      drumRect,
      drumRadius,
      drumRadius,
      Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WALNUT_SEAM },
    )
    canvas.drawRoundRect(
      drumRect,
      drumRadius,
      drumRadius,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = s * 0.006f
        color = CHROME_MID
      },
    )

    val slotPad = s * 0.009f
    val slotGap = s * 0.006f
    val innerDrumW = drumW - slotPad * 2f - slotGap * 5f
    val slotW = innerDrumW / 6f
    val slotTop = drumTop + slotPad
    val slotBottom = drumTop + drumH - slotPad
    val digitPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = s * 0.044f
      }
    val digitMetrics = digitPaint.fontMetrics
    val digitBaseline = (slotTop + slotBottom) / 2f - (digitMetrics.ascent + digitMetrics.descent) / 2f

    digits.forEachIndexed { idx, ch ->
      val isLast = idx == digits.lastIndex
      val left = drumRect.left + slotPad + idx * (slotW + slotGap)
      val slotRect = RectF(left, slotTop, left + slotW, slotBottom)
      canvas.drawRoundRect(
        slotRect,
        s * 0.008f,
        s * 0.008f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = if (isLast) CREAM_MID else 0xFF1A1412.toInt()
        },
      )
      digitPaint.color = if (isLast) DIAL_INK else IVORY_TEXT
      canvas.drawText(ch.toString(), slotRect.centerX(), digitBaseline, digitPaint)
    }

    // 11. Fuel economy stamp below odometer drum
    if (!compact) {
      val fuelLabel = state.avgFuelText.replace(" km/L", "").ifBlank { "--" }
      val fuelPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = VINTAGE_TEAL_DARK
          textAlign = Paint.Align.CENTER
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          textSize = s * 0.042f
        }
      val fuelY = drumRect.bottom + s * 0.056f
      canvas.drawText("$fuelLabel km/L", cx, fuelY, fuelPaint)
    }

    // 12. Subtle top-left curved glass reflection sheen
    val glarePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader =
          RadialGradient(
            cx - rCreamFace * 0.36f,
            cy - rCreamFace * 0.44f,
            rCreamFace * 0.72f,
            intArrayOf(Color.argb(66, 255, 255, 255), Color.argb(18, 255, 255, 255), Color.TRANSPARENT),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP,
          )
      }
    canvas.drawCircle(cx, cy, rCreamFace - s * 0.008f, glarePaint)

    return bitmap
  }

  private fun trimWithEllipsis(raw: String, maxChars: Int): String {
    val clean = raw.trim()
    return if (clean.length <= maxChars) clean
    else clean.take((maxChars - 1).coerceAtLeast(1)).trimEnd() + "…"
  }
}
