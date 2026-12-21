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

  private const val WALNUT_LIGHT = 0xFF7D3E1E.toInt()
  private const val WALNUT_MID = 0xFF562814.toInt()
  private const val WALNUT_DARK = 0xFF281209.toInt()
  private const val WALNUT_SEAM = 0xFF190A04.toInt()
  private const val WALNUT_GRAIN = 0xFF3A1A0C.toInt()

  private const val CREAM_CENTER = 0xFFF8F1E1.toInt()
  private const val CREAM_MID = 0xFFF3E7CE.toInt()
  private const val CREAM_EDGE = 0xFFDFCEAC.toInt()

  private const val DIAL_INK = 0xFF2B170C.toInt()
  private const val SEPIA_INK = 0xFF6B4C32.toInt()
  private const val IVORY_TEXT = 0xFFF7EBD5.toInt()
  private const val BRASS_DOT = 0xFFE3C288.toInt()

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

    // Radii: widened walnut wood collar for crisp curved ivory vehicle name & plate number
    val rShadow = s * 0.492f
    val rChromeOuter = s * 0.478f
    val rWalnutOuter = s * 0.452f
    val rCreamFace = s * 0.360f
    val rWalnutTextMid = (rWalnutOuter + rCreamFace) / 2f
    val rArc = rCreamFace * 0.845f

    // 1. Soft floating drop shadow over wallpaper
    val shadowPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader =
          RadialGradient(
            cx,
            cy + s * 0.012f,
            rShadow,
            intArrayOf(Color.argb(132, 12, 6, 2), Color.argb(92, 12, 6, 2), Color.TRANSPARENT),
            floatArrayOf(0.76f, 0.90f, 1f),
            Shader.TileMode.CLAMP,
          )
      }
    canvas.drawCircle(cx, cy + s * 0.012f, rShadow, shadowPaint)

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
        strokeWidth = s * 0.006f
        color = Color.argb(145, 255, 255, 255)
      }
    canvas.drawCircle(cx, cy, rChromeOuter - s * 0.009f, chromeSpecPaint)

    // 3. Widened walnut wood collar with subtle concentric grain rings
    val walnutPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader =
          LinearGradient(
            cx,
            cy - rWalnutOuter,
            cx,
            cy + rWalnutOuter,
            intArrayOf(WALNUT_LIGHT, WALNUT_MID, WALNUT_DARK),
            floatArrayOf(0f, 0.50f, 1f),
            Shader.TileMode.CLAMP,
          )
      }
    canvas.drawCircle(cx, cy, rWalnutOuter, walnutPaint)

    val grainPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = s * 0.003f
        color = Color.argb(72, 25, 10, 4)
      }
    listOf(0.20f, 0.42f, 0.65f, 0.84f).forEach { factor ->
      val rGrain = rCreamFace + (rWalnutOuter - rCreamFace) * factor
      canvas.drawCircle(cx, cy, rGrain, grainPaint)
    }
    // Warm bevel highlight along outer edge of walnut band
    val walnutHighlight =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = s * 0.004f
        color = Color.argb(55, 255, 224, 180)
      }
    canvas.drawCircle(cx, cy, rWalnutOuter - s * 0.005f, walnutHighlight)

    // Subtle engraved groove right inside walnut band
    val walnutInnerShadow =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = s * 0.008f
        color = WALNUT_GRAIN
      }
    canvas.drawCircle(cx, cy, rCreamFace + s * 0.009f, walnutInnerShadow)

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

    // 3b. Curved ivory vehicle name (top arc) & plate number (bottom upright arc) on walnut collar
    val vehicleLabel =
      (if (state.hasVehicle) state.vehicleName else "MotoLog")
        .trim()
        .uppercase()
    drawCurvedWalnutText(
      canvas = canvas,
      text = vehicleLabel,
      cx = cx,
      cy = cy,
      radius = rWalnutTextMid,
      isTopArc = true,
      maxArcDegrees = 162f,
      baseTextSize = s * if (compact) 0.048f else 0.050f,
      minTextSize = s * 0.029f,
      letterSpacing = 0.045f,
    )

    val plateLabel =
      if (state.hasVehicle) state.plateNumber.trim().uppercase() else "KETUK MULAI"
    if (plateLabel.isNotBlank()) {
      drawCurvedWalnutText(
        canvas = canvas,
        text = plateLabel,
        cx = cx,
        cy = cy,
        radius = rWalnutTextMid,
        isTopArc = false,
        maxArcDegrees = 148f,
        baseTextSize = s * if (compact) 0.044f else 0.046f,
        minTextSize = s * 0.028f,
        letterSpacing = 0.08f,
      )

      // Small decorative brass rivets at 9 o'clock & 3 o'clock separating top and bottom text
      val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BRASS_DOT }
      val dotRadius = s * 0.0085f
      canvas.drawCircle(cx - rWalnutTextMid, cy, dotRadius, dotPaint)
      canvas.drawCircle(cx + rWalnutTextMid, cy, dotRadius, dotPaint)
      val dotShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = s * 0.0025f
        color = Color.argb(140, 25, 10, 4)
      }
      canvas.drawCircle(cx - rWalnutTextMid, cy, dotRadius, dotShadow)
      canvas.drawCircle(cx + rWalnutTextMid, cy, dotRadius, dotShadow)
    }

    // 4. Cream enamel dial face
    val facePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader =
          RadialGradient(
            cx,
            cy - s * 0.025f,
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
        strokeWidth = s * 0.013f
        color = Color.argb(46, 43, 23, 12)
      }
    canvas.drawCircle(cx, cy, rCreamFace - s * 0.0065f, recessPaint)

    // 5. Concentric vintage hairline rings
    val ringPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = s * 0.003f
        color = Color.argb(56, 107, 76, 50)
      }
    listOf(0.86f, 0.72f, 0.56f).forEach { factor ->
      canvas.drawCircle(cx, cy, rCreamFace * factor, ringPaint)
    }

    // 6. 250° service gauge arc
    val startAngle = 145f
    val totalSweep = 250f
    val arcRect = RectF(cx - rArc, cy - rArc, cx + rArc, cy + rArc)
    val arcStrokeWidth = s * 0.023f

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
      tickPaint.strokeWidth = s * if (isMajor) 0.008f else 0.0042f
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

    // 8. Tapered vintage red needle (drawn behind status badge & odometer drum for clear reading)
    val needleFrac =
      if (state.hasVehicle) state.progressFraction.coerceIn(0.08f, 0.96f) else 0.14f
    val needleAngle = startAngle + totalSweep * needleFrac
    val needleRad = (needleAngle * PI / 180.0).toFloat()
    val cosN = cos(needleRad)
    val sinN = sin(needleRad)
    val perpX = -sinN
    val perpY = cosN

    val tipLen = rCreamFace * 0.89f
    val tailLen = rCreamFace * 0.14f
    val halfBase = s * 0.013f
    val halfTip = s * 0.003f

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
    val hubRadius = s * 0.028f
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

    // 9. Upper cream dial face: subtle brand micro-label + prominent service status badge
    val haloPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(226, 248, 241, 225) }

    if (!compact) {
      val brandPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.argb(175, 107, 76, 50)
          textAlign = Paint.Align.CENTER
          typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
          letterSpacing = 0.14f
          textSize = s * 0.028f
        }
      canvas.drawText("MOTOLOG", cx, cy - s * 0.195f, brandPaint)
    }

    val badgeText = trimWithEllipsis(state.shortKpiText, 12)
    val badgeInkColor =
      when (state.urgency) {
        ServiceUrgency.OVERDUE -> VINTAGE_RED
        ServiceUrgency.SOON -> VINTAGE_AMBER_DARK
        ServiceUrgency.SAFE -> VINTAGE_GREEN_DARK
      }
    val badgeBgColor =
      when (state.urgency) {
        ServiceUrgency.OVERDUE -> Color.argb(44, 200, 67, 46)
        ServiceUrgency.SOON -> Color.argb(50, 244, 162, 78)
        ServiceUrgency.SAFE -> Color.argb(44, 86, 168, 104)
      }
    val badgeTextPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = badgeInkColor
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = s * if (compact) 0.048f else 0.044f
      }
    val badgeTextW = badgeTextPaint.measureText(badgeText)
    val badgePadH = s * 0.028f
    val badgeH = s * if (compact) 0.074f else 0.068f
    val badgeCy = cy - s * if (compact) 0.118f else 0.122f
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
        strokeWidth = s * 0.0045f
        color = badgeInkColor
      },
    )
    val badgeMetrics = badgeTextPaint.fontMetrics
    val badgeBaseline = badgeCy - (badgeMetrics.ascent + badgeMetrics.descent) / 2f
    canvas.drawText(badgeText, cx, badgeBaseline, badgeTextPaint)

    // 10. Enlarged rolling mechanical 6-digit odometer drum window
    val digits = state.odometerKm.coerceIn(0, 999999).toString().padStart(6, '0')
    val drumW = s * 0.50f
    val drumH = s * 0.112f
    val drumTop = cy + s * 0.078f
    val drumRect = RectF(cx - drumW / 2f, drumTop, cx + drumW / 2f, drumTop + drumH)
    val drumRadius = s * 0.018f

    // Subtle odometer shadow & frame
    val drumShadowRect = RectF(drumRect).apply { offset(0f, s * 0.005f) }
    canvas.drawRoundRect(
      drumShadowRect,
      drumRadius,
      drumRadius,
      Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 25, 10, 4) },
    )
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
        strokeWidth = s * 0.007f
        color = CHROME_MID
      },
    )

    val slotPad = s * 0.010f
    val slotGap = s * 0.007f
    val innerDrumW = drumW - slotPad * 2f - slotGap * 5f
    val slotW = innerDrumW / 6f
    val slotTop = drumTop + slotPad
    val slotBottom = drumTop + drumH - slotPad
    val digitPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = s * 0.068f
      }
    val digitMetrics = digitPaint.fontMetrics
    val digitBaseline = (slotTop + slotBottom) / 2f - (digitMetrics.ascent + digitMetrics.descent) / 2f

    digits.forEachIndexed { idx, ch ->
      val isLast = idx == digits.lastIndex
      val left = drumRect.left + slotPad + idx * (slotW + slotGap)
      val slotRect = RectF(left, slotTop, left + slotW, slotBottom)
      canvas.drawRoundRect(
        slotRect,
        s * 0.009f,
        s * 0.009f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = if (isLast) CREAM_MID else 0xFF1A1412.toInt()
        },
      )
      digitPaint.color = if (isLast) DIAL_INK else IVORY_TEXT
      canvas.drawText(ch.toString(), slotRect.centerX(), digitBaseline, digitPaint)
    }

    // 11. Fuel economy stamp below enlarged odometer drum
    val fuelLabel = state.avgFuelText.replace(" km/L", "").ifBlank { "--" }
    val fuelPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = VINTAGE_TEAL_DARK
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = s * if (compact) 0.044f else 0.046f
      }
    val fuelY = drumRect.bottom + s * if (compact) 0.062f else 0.064f
    canvas.drawText("$fuelLabel km/L", cx, fuelY, fuelPaint)

    // 12. Subtle top-left curved glass reflection sheen
    val glarePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader =
          RadialGradient(
            cx - rCreamFace * 0.36f,
            cy - rCreamFace * 0.44f,
            rCreamFace * 0.72f,
            intArrayOf(Color.argb(60, 255, 255, 255), Color.argb(16, 255, 255, 255), Color.TRANSPARENT),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP,
          )
      }
    canvas.drawCircle(cx, cy, rCreamFace - s * 0.008f, glarePaint)

    return bitmap
  }

  /**
   * Renders ivory text curved neatly along either the top or bottom walnut wood collar arc.
   * Bottom arc uses a counter-clockwise path so text always reads upright left-to-right.
   * Font size scales down automatically so long vehicle names or plates never truncate.
   */
  private fun drawCurvedWalnutText(
    canvas: Canvas,
    text: String,
    cx: Float,
    cy: Float,
    radius: Float,
    isTopArc: Boolean,
    maxArcDegrees: Float,
    baseTextSize: Float,
    minTextSize: Float,
    letterSpacing: Float,
  ) {
    if (text.isBlank()) return
    val paint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = IVORY_TEXT
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        this.letterSpacing = letterSpacing
        textSize = baseTextSize
        setShadowLayer(2f, 0f, 1.2f, Color.argb(180, 20, 8, 2))
      }

    // Ensure full text fits cleanly inside the allotted arc length
    val maxArcLength = (radius * Math.toRadians(maxArcDegrees.toDouble())).toFloat()
    var textWidth = paint.measureText(text)
    if (textWidth > maxArcLength && textWidth > 0f) {
      val scaled = (baseTextSize * (maxArcLength / textWidth)).coerceAtLeast(minTextSize)
      paint.textSize = scaled
      textWidth = paint.measureText(text)
    }

    // Fallback safety only for extraordinarily long strings (30+ chars)
    val safeText =
      if (textWidth > maxArcLength * 1.05f) {
        var trimmed = text
        while (trimmed.length > 4 && paint.measureText("$trimmed…") > maxArcLength) {
          trimmed = trimmed.dropLast(1).trimEnd()
        }
        "$trimmed…"
      } else {
        text
      }

    val arcRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
    val path =
      Path().apply {
        if (isTopArc) {
          // Clockwise from 9 o'clock across 12 o'clock to 3 o'clock (reads left-to-right)
          addArc(arcRect, 180f, 180f)
        } else {
          // Counter-clockwise from 9 o'clock across 6 o'clock to 3 o'clock (upright left-to-right)
          addArc(arcRect, 180f, -180f)
        }
      }

    // Since tangent at both 12 and 6 o'clock points left-to-right (+X),
    // positive vOffset shifts downward in both locations and centers glyph height exactly on radius.
    val fm = paint.fontMetrics
    val vOffset = -(fm.ascent + fm.descent) / 2f
    canvas.drawTextOnPath(safeText, path, 0f, vOffset, paint)
  }

  private fun trimWithEllipsis(raw: String, maxChars: Int): String {
    val clean = raw.trim()
    return if (clean.length <= maxChars) clean
    else clean.take((maxChars - 1).coerceAtLeast(1)).trimEnd() + "…"
  }
}
