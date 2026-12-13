package com.aprifinance.app.core.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class SafeToSpendCalculatorTest {
  @Test
  fun computesDailyAllowanceAndRemainingToday() {
    val result = SafeToSpendCalculator.calculate(
      liquidBalanceBaseMinor = 900_00L,
      reservedObligationsMinor = 200_00L,
      reservedGoalsMinor = 100_00L,
      spentTodayBaseMinor = 25_00L,
      remainingDaysInCycle = 10,
    )
    // availableBeforeToday = (900 + 25) - 200 - 100 = 625.00
    // dailyAllowance = 625.00 / 10 = 62.50
    // remainingToday = 62.50 - 25.00 = 37.50
    assertEquals(62_50L, result.dailyAllowanceMinor)
    assertEquals(25_00L, result.spentTodayMinor)
    assertEquals(37_50L, result.remainingTodayMinor)
    assertEquals(0.4f, result.progressFraction, 0.001f)
  }

  @Test
  fun clampsNegativeAllowanceToZero() {
    val result = SafeToSpendCalculator.calculate(
      liquidBalanceBaseMinor = 100_00L,
      reservedObligationsMinor = 250_00L,
      reservedGoalsMinor = 0L,
      spentTodayBaseMinor = 10_00L,
      remainingDaysInCycle = 5,
    )
    assertEquals(0L, result.dailyAllowanceMinor)
    assertEquals(-10_00L, result.remainingTodayMinor)
    assertEquals(1.0f, result.progressFraction, 0.001f)
  }

  @Test
  fun computesRemainingDaysInMonthlyCycle() {
    val days = SafeToSpendCalculator.remainingDaysInCycle(
      today = LocalDate.of(2026, 12, 13),
      cycleStartDay = 1,
    )
    // Dec 13 -> Jan 1 = 19 days
    assertEquals(19, days)
  }
}
