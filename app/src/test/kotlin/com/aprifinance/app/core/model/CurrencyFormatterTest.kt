package com.aprifinance.app.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CurrencyFormatterTest {
  @Test
  fun formatsPositiveAndNegativeMinorUnits() {
    assertEquals("1 250.50 ₼", CurrencyFormatter.formatMinor(1250_50L, "AZN"))
    assertEquals("-45.00 ₽", CurrencyFormatter.formatMinor(-45_00L, "RUB"))
    assertEquals("+99.99 $", CurrencyFormatter.formatMinor(99_99L, "USD", showPlusSign = true))
  }

  @Test
  fun formatsMaskedAmounts() {
    assertEquals("•••• €", CurrencyFormatter.formatMinor(5000_00L, "EUR", masked = true))
  }
}
