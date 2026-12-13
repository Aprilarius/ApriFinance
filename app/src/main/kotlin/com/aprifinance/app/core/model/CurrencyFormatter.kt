package com.aprifinance.app.core.model

import kotlin.math.abs

object CurrencyFormatter {
  fun formatMinor(
    amountMinor: Long,
    currencyCode: String,
    masked: Boolean = false,
    showPlusSign: Boolean = false,
  ): String {
    val currency = SupportedCurrency.fromCode(currencyCode)
    if (masked) {
      return "•••• ${currency.symbol}"
    }

    val sign = when {
      amountMinor < 0L -> "-"
      amountMinor > 0L && showPlusSign -> "+"
      else -> ""
    }
    val absAmount = abs(amountMinor)
    val major = absAmount / 100L
    val minor = absAmount % 100L

    val majorFormatted = formatThousands(major)
    val minorFormatted = minor.toString().padStart(2, '0')
    return "$sign$majorFormatted.$minorFormatted ${currency.symbol}"
  }

  private fun formatThousands(value: Long): String {
    val raw = value.toString()
    if (raw.length <= 3) return raw
    val sb = StringBuilder(raw.length + raw.length / 3)
    var count = 0
    for (i in raw.length - 1 downTo 0) {
      sb.append(raw[i])
      count++
      if (count % 3 == 0 && i != 0) {
        sb.append(' ')
      }
    }
    return sb.reverse().toString()
  }
}
