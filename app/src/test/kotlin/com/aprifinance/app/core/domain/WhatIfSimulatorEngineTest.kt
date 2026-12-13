package com.aprifinance.app.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class WhatIfSimulatorEngineTest {
  @Test
  fun computesGoalAccelerationAndYearlyBoost() {
    val result = WhatIfSimulatorEngine.simulate(
      WhatIfInput(
        currentMonthlySavingsMinor = 100_00L,
        monthlyExpenseCutMinor = 50_00L,
        extraMonthlyIncomeMinor = 50_00L,
        targetGoalRemainingMinor = 600_00L,
      ),
    )

    assertEquals(6, result.baselineMonthsToGoal)
    assertEquals(3, result.newMonthsToGoal)
    assertEquals(3, result.monthsSaved)
    assertEquals(1200_00L, result.yearlyExtraSavedMinor)
  }
}
