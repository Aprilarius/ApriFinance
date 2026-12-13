package com.aprifinance.app.core.domain

import com.aprifinance.app.core.data.local.entity.RecurringRuleEntity
import com.aprifinance.app.core.model.RecurrencePeriod
import com.aprifinance.app.core.model.TransactionType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CashFlowForecastEngineTest {
  @Test
  fun detectsOverdraftRiskAndLowestBalance() {
    val today = LocalDate.of(2026, 12, 13)
    val rules = listOf(
      RecurringRuleEntity(
        id = 1L,
        title = "Rent",
        type = TransactionType.EXPENSE,
        amountMinor = 600_00L,
        currencyCode = "USD",
        accountId = 1L,
        periodUnit = RecurrencePeriod.MONTHLY,
        nextDueEpochDay = today.plusDays(3).toEpochDay(),
      ),
      RecurringRuleEntity(
        id = 2L,
        title = "Salary",
        type = TransactionType.INCOME,
        amountMinor = 1500_00L,
        currencyCode = "USD",
        accountId = 1L,
        periodUnit = RecurrencePeriod.MONTHLY,
        nextDueEpochDay = today.plusDays(10).toEpochDay(),
      ),
    )

    val result = CashFlowForecastEngine.generateForecast(
      startingBalanceBaseMinor = 400_00L,
      rules = rules,
      today = today,
      horizonDays = 30,
      convertToBase = { amt, _ -> amt },
    )

    assertTrue(result.hasOverdraftRisk)
    assertEquals(today.plusDays(3), result.firstOverdraftDate)
    assertEquals(-200_00L, result.lowestBalanceMinor)
    assertEquals(1300_00L, result.endingBalanceMinor)
  }

  @Test
  fun sumsObligationsUntilCycleReset() {
    val today = LocalDate.of(2026, 12, 13)
    val rules = listOf(
      RecurringRuleEntity(
        id = 1L,
        title = "Internet",
        type = TransactionType.EXPENSE,
        amountMinor = 30_00L,
        currencyCode = "USD",
        accountId = 1L,
        periodUnit = RecurrencePeriod.MONTHLY,
        nextDueEpochDay = today.plusDays(2).toEpochDay(),
      ),
      RecurringRuleEntity(
        id = 2L,
        title = "Gym (next cycle)",
        type = TransactionType.EXPENSE,
        amountMinor = 50_00L,
        currencyCode = "USD",
        accountId = 1L,
        periodUnit = RecurrencePeriod.MONTHLY,
        nextDueEpochDay = LocalDate.of(2027, 1, 5).toEpochDay(),
      ),
    )

    val obligations = CashFlowForecastEngine.computeUpcomingObligationsUntilCycleEnd(
      rules = rules,
      today = today,
      cycleStartDay = 1,
      convertToBase = { amt, _ -> amt },
    )

    assertEquals(30_00L, obligations)
    assertFalse(obligations > 30_00L)
  }
}
