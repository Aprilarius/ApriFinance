package com.aprifinance.app.core.domain

import com.aprifinance.app.core.data.local.entity.CategoryEntity
import com.aprifinance.app.core.data.local.entity.TransactionEntity
import com.aprifinance.app.core.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpendingAnalyticsEngineTest {
  @Test
  fun detectsHiddenLeaksAndAnomalies() {
    val now = 1_765_600_000_000L
    val categories = mapOf(
      1L to CategoryEntity(id = 1L, nameEn = "Cafes", nameRu = "Кафе", type = TransactionType.EXPENSE, iconKey = "cafe", colorHex = 0xFFEA580C),
    )
    val txs = listOf(
      TransactionEntity(id = 1L, accountId = 1L, categoryId = 1L, type = TransactionType.EXPENSE, amountMinor = 400L, currencyCode = "AZN", baseAmountMinor = 400L, timestamp = now - 1000L, merchant = "CoffeeBot"),
      TransactionEntity(id = 2L, accountId = 1L, categoryId = 1L, type = TransactionType.EXPENSE, amountMinor = 450L, currencyCode = "AZN", baseAmountMinor = 450L, timestamp = now - 2000L, merchant = "CoffeeBot"),
      TransactionEntity(id = 3L, accountId = 1L, categoryId = 1L, type = TransactionType.EXPENSE, amountMinor = 450L, currencyCode = "AZN", baseAmountMinor = 450L, timestamp = now - 3000L, merchant = "CoffeeBot"),
      TransactionEntity(id = 4L, accountId = 1L, categoryId = 1L, type = TransactionType.EXPENSE, amountMinor = 6000L, currencyCode = "AZN", baseAmountMinor = 6000L, timestamp = now - 4000L, merchant = "Big Dinner"),
      TransactionEntity(id = 5L, accountId = 1L, categoryId = null, type = TransactionType.INCOME, amountMinor = 20000L, currencyCode = "AZN", baseAmountMinor = 20000L, timestamp = now - 5000L, merchant = "Salary"),
    )

    val snapshot = SpendingAnalyticsEngine.analyze(txs, categories, isRussian = false, nowMillis = now)

    assertEquals(7300L, snapshot.totalExpense30dMinor)
    assertEquals(20000L, snapshot.totalIncome30dMinor)
    assertEquals(63, snapshot.savingsRatePercent)
    assertEquals(1, snapshot.hiddenLeaks.size)
    assertEquals("CoffeeBot", snapshot.hiddenLeaks.first().merchant)
    assertTrue(snapshot.anomalies.any { it.merchant == "Big Dinner" })
  }
}
