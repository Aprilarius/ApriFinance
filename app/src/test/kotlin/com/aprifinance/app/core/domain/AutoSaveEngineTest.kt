package com.aprifinance.app.core.domain

import com.aprifinance.app.core.data.local.entity.GoalEntity
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class AutoSaveEngineTest {
  @Test
  fun computesRoundUpSpareChange() {
    assertEquals(70L, AutoSaveEngine.computeRoundUpMinor(4_30L, 1_00L))
    assertEquals(0L, AutoSaveEngine.computeRoundUpMinor(5_00L, 1_00L))
    assertEquals(1_50L, AutoSaveEngine.computeRoundUpMinor(13_50L, 5_00L))
    assertEquals(0L, AutoSaveEngine.computeRoundUpMinor(10_00L, 0L))
  }

  @Test
  fun computesIncomeAllocation() {
    assertEquals(100_00L, AutoSaveEngine.computeIncomeAllocationMinor(1000_00L, 10))
    assertEquals(500_00L, AutoSaveEngine.computeIncomeAllocationMinor(1000_00L, 80)) // clamped to 50%
    assertEquals(0L, AutoSaveEngine.computeIncomeAllocationMinor(1000_00L, 0))
  }

  @Test
  fun computesGoalMonthlyReserveFromDeadline() {
    val today = LocalDate.of(2026, 12, 13)
    val goal = GoalEntity(
      id = 1L,
      title = "Vacation",
      targetAmountMinor = 1200_00L,
      currentAmountMinor = 200_00L,
      currencyCode = "AZN",
      deadlineEpochDay = today.plusMonths(5).toEpochDay(),
    )
    // remaining = 1000.00 / 5 months = 200.00
    assertEquals(200_00L, AutoSaveEngine.computeGoalMonthlyReserveMinor(goal, today))
  }
}
