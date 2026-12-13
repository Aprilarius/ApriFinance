package com.aprifinance.app.core.domain

import com.aprifinance.app.core.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BankNotificationParserTest {
  @Test
  fun parsesExpensePushInRussian() {
    val alert = BankNotificationParser.parse(
      rawText = "Покупка 14.50 AZN Bravo Supermarket Баланс: 320.00 AZN",
      defaultCurrencyCode = "AZN",
    )
    assertNotNull(alert)
    assertEquals(TransactionType.EXPENSE, alert!!.type)
    assertEquals(1450L, alert.amountMinor)
    assertEquals("AZN", alert.currencyCode)
    assertTrue(alert.merchant.contains("Bravo"))
  }

  @Test
  fun parsesIncomePushInEnglish() {
    val alert = BankNotificationParser.parse(
      rawText = "Salary credited +1500.00 USD Employer LLC",
      defaultCurrencyCode = "AZN",
    )
    assertNotNull(alert)
    assertEquals(TransactionType.INCOME, alert!!.type)
    assertEquals(1500_00L, alert.amountMinor)
    assertEquals("USD", alert.currencyCode)
  }
}
