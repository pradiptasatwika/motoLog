package com.example.ui.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
  private val localeId = Locale("id", "ID")
  private val currencyFormat =
    NumberFormat.getNumberInstance(localeId).apply { maximumFractionDigits = 0 }
  private val decimalFormat =
    NumberFormat.getNumberInstance(localeId).apply {
      minimumFractionDigits = 0
      maximumFractionDigits = 2
    }

  fun rupiah(amount: Double): String = "Rp ${currencyFormat.format(amount)}"

  fun rupiahCompact(amount: Double): String {
    return when {
      amount >= 1_000_000.0 -> String.format(localeId, "%.1fjt", amount / 1_000_000.0)
      amount >= 1_000.0 -> "${(amount / 1_000.0).toInt()}rb"
      else -> amount.toInt().toString()
    }
  }

  fun km(value: Int): String = "${currencyFormat.format(value)} km"

  fun liters(value: Double): String = "${decimalFormat.format(value)} L"

  fun kmPerLiter(value: Double): String = "${decimalFormat.format(value)} km/L"

  fun dateShort(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy", localeId).format(Date(millis))

  fun dateTimeShort(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy, HH:mm", localeId).format(Date(millis))

  fun remainingDaysText(days: Int): String {
    return when {
      days < 0 -> "Lewat ${abs(days)} hari"
      days == 0 -> "Hari ini"
      else -> "$days hari lagi"
    }
  }

  fun remainingKmText(km: Int): String {
    return when {
      km < 0 -> "Lewat ${currencyFormat.format(abs(km))} km"
      km == 0 -> "Tepat batas km"
      else -> "${currencyFormat.format(km)} km lagi"
    }
  }

  fun bytesReadable(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val mb = bytes / (1024.0 * 1024.0)
    if (mb >= 1.0) return String.format(localeId, "%.2f MB", mb)
    val kb = bytes / 1024.0
    return String.format(localeId, "%.0f KB", kb)
  }
}
