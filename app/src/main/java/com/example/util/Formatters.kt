package com.example.util

import com.example.data.local.AppCurrency
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object Formatters {
  fun formatCurrency(
    amount: Double,
    currency: AppCurrency = AppCurrency.INR,
    includeDecimalsIfNeeded: Boolean = false,
  ): String {
    val absVal = abs(amount)
    val hasFraction = currency.allowDecimals && includeDecimalsIfNeeded && (absVal % 1.0) > 0.005
    val numberFormat = NumberFormat.getNumberInstance(currency.formatLocale).apply {
      if (hasFraction) {
        minimumFractionDigits = 0
        maximumFractionDigits = 2
      } else {
        maximumFractionDigits = 0
      }
    }
    val formatted = if (hasFraction) {
      numberFormat.format(absVal)
    } else {
      numberFormat.format(absVal.roundToLong())
    }
    return "${currency.symbol}$formatted"
  }

  fun formatSignedCurrency(
    amount: Double,
    isCredit: Boolean,
    currency: AppCurrency = AppCurrency.INR,
  ): String {
    val prefix = if (isCredit) "+" else "-"
    return "$prefix${formatCurrency(amount, currency = currency, includeDecimalsIfNeeded = true)}"
  }

  fun maskedBalance(currency: AppCurrency = AppCurrency.INR): String {
    return "${currency.symbol.trim()} ••••••"
  }

  fun formatInr(amount: Double, includeDecimalsIfNeeded: Boolean = false): String =
    formatCurrency(amount, currency = AppCurrency.INR, includeDecimalsIfNeeded = includeDecimalsIfNeeded)

  fun formatSignedInr(amount: Double, isCredit: Boolean): String =
    formatSignedCurrency(amount, isCredit = isCredit, currency = AppCurrency.INR)

  fun initialsFromName(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
      parts.isEmpty() -> "AM"
      parts.size == 1 -> parts[0].take(2).uppercase(Locale.US)
      else -> "${parts.first().first()}${parts.last().first()}".uppercase(Locale.US)
    }
  }

  fun firstName(name: String): String =
    name.trim().split(Regex("\\s+")).firstOrNull()?.takeIf { it.isNotBlank() } ?: "there"

  fun todayDateString(): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return fmt.format(Calendar.getInstance().time)
  }

  fun currentTimeString(): String {
    val fmt = SimpleDateFormat("HH:mm", Locale.US)
    return fmt.format(Calendar.getInstance().time)
  }

  fun yesterdayDateString(): String {
    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
  }

  fun currentMonthPrefix(): String =
    SimpleDateFormat("yyyy-MM", Locale.US).format(Calendar.getInstance().time)

  fun previousMonthPrefix(): String {
    val cal = Calendar.getInstance().apply { add(Calendar.MONTH, -1) }
    return SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
  }

  fun threeMonthsAgoStartDate(): String {
    val cal = Calendar.getInstance().apply {
      add(Calendar.MONTH, -2)
      set(Calendar.DAY_OF_MONTH, 1)
    }
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
  }

  fun sevenDaysAgoDateString(): String {
    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -6) }
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
  }
}
