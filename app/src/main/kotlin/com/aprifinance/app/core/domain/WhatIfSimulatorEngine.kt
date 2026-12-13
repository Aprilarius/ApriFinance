package com.aprifinance.app.core.domain

import kotlin.math.ceil
import kotlin.math.max

data class WhatIfInput(
  val currentMonthlySavingsMinor: Long,
  val monthlyExpenseCutMinor: Long,
  val extraMonthlyIncomeMinor: Long,
  val targetGoalRemainingMinor: Long,
)

data class WhatIfResult(
  val baselineMonthsToGoal: Int?,
  val newMonthsToGoal: Int?,
  val monthsSaved: Int,
  val yearlyExtraSavedMinor: Long,
  val newDailySafeBoostMinor: Long,
)

object WhatIfSimulatorEngine {
  fun simulate(input: WhatIfInput): WhatIfResult {
    val monthlyBoost = max(0L, input.monthlyExpenseCutMinor) + max(0L, input.extraMonthlyIncomeMinor)
    val newMonthlySavings = input.currentMonthlySavingsMinor + monthlyBoost

    val baselineMonths = if (input.targetGoalRemainingMinor > 0L && input.currentMonthlySavingsMinor > 0L) {
      ceil(input.targetGoalRemainingMinor.toDouble() / input.currentMonthlySavingsMinor.toDouble()).toInt()
    } else {
      null
    }

    val newMonths = if (input.targetGoalRemainingMinor > 0L && newMonthlySavings > 0L) {
      ceil(input.targetGoalRemainingMinor.toDouble() / newMonthlySavings.toDouble()).toInt()
    } else {
      null
    }

    val monthsSaved = if (baselineMonths != null && newMonths != null) {
      max(0, baselineMonths - newMonths)
    } else {
      0
    }

    return WhatIfResult(
      baselineMonthsToGoal = baselineMonths,
      newMonthsToGoal = newMonths,
      monthsSaved = monthsSaved,
      yearlyExtraSavedMinor = monthlyBoost * 12L,
      newDailySafeBoostMinor = monthlyBoost / 30L,
    )
  }
}
