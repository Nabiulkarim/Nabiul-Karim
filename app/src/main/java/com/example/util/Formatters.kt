package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
  private val indiaLocale = Locale("en", "IN")
  private val symbols = DecimalFormatSymbols(indiaLocale)
  private val wholeRupeeFormat = DecimalFormat("#,##,##0", symbols)
  private val decimalRupeeFormat = DecimalFormat("#,##,##0.00", symbols)

  fun formatRupees(amount: Double, showDecimalsIfNeeded: Boolean = true): String {
    val absVal = abs(amount)
    val isWhole = abs(absVal - absVal.toLong()) < 0.005
    val formatted =
      if (!showDecimalsIfNeeded || isWhole) {
        wholeRupeeFormat.format(absVal.toLong())
      } else {
        decimalRupeeFormat.format(absVal)
      }
    return if (amount < -0.004) "-₹$formatted" else "₹$formatted"
  }

  fun formatRate(rate: Double): String = "${formatRupees(rate)}/hr"

  fun formatStopwatch(durationMillis: Long): String {
    val totalSeconds = (durationMillis.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
  }

  fun formatHoursShort(durationMillis: Long): String {
    val hours = durationMillis.coerceAtLeast(0L).toDouble() / 3_600_000.0
    val rounded = (hours * 100.0).toLong() / 100.0
    return if (abs(rounded - rounded.toLong()) < 0.01) {
      "${rounded.toLong()} hrs"
    } else {
      String.format(Locale.US, "%.2f hrs", rounded)
    }
  }

  fun formatDate(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy", indiaLocale)
    return sdf.format(Date(millis))
  }

  fun formatDateTime(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM, hh:mm a", indiaLocale)
    return sdf.format(Date(millis))
  }

  fun formatTime(millis: Long): String {
    val sdf = SimpleDateFormat("hh:mm a", indiaLocale)
    return sdf.format(Date(millis))
  }
}
