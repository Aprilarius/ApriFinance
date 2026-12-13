package com.aprifinance.app.core.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.max

data class SafeToSpendResult(
  val dailyAllowanceMinor: Long,
  val spentTodayMinor: Long,
  val remainingTodayMinor: Long,
  val remainingDaysInCycle: Int,
  val progressFraction: Float,
)

object SafeToSpendCalculator {
  fun calculate(
    liquidBalanceBaseMinor: Long,
    reservedObligationsMinor: Long,
    reservedGoalsMinor: Long,
    spentTodayBaseMinor: Long,
    remainingDaysInCycle: Int,
  ): SafeToSpendResult {
    val safeDays = max(1, remainingDaysInCycle)
    val safeSpentToday = max(0L, spentTodayBaseMinor)
    val availableBeforeToday =
      (liquidBalanceBaseMinor + safeSpentToday) - reservedObligationsMinor - reservedGoalsMinor
    val dailyAllowance = max(0L, availableBeforeToday / safeDays)
    val remainingToday = dailyAllowance - safeSpentToday

    val progress = when {
      dailyAllowance <= 0L -> if (safeSpentToday > 0L) 1f else 0f
      else -> (safeSpentToday.toFloat() / dailyAllowance.toFloat()).coerceIn(0f, 1f)
    }

    return SafeToSpendResult(
      dailyAllowanceMinor = dailyAllowance,
      spentTodayMinor = safeSpentToday,
      remainingTodayMinor = remainingToday,
      remainingDaysInCycle = safeDays,
      progressFraction = progress,
    )
  }

  /**
   * Computes inclusive remaining days in the current monthly budget cycle.
   * For example, if today is the 13th and cycleStartDay is 1, the cycle ends on the last day of this month.
   */
  fun remainingDaysInCycle(today: LocalDate, cycleStartDay: Int): Int {
    val clampedStart = cycleStartDay.coerceIn(1, 28)
    val nextReset = if (today.dayOfMonth >= clampedStart) {
      today.plusMonths(1).withDayOfMonth(clampedStart)
    } else {
      today.withDayOfMonth(clampedStart)
    }
    return max(1, ChronoUnit.DAYS.between(today, nextReset).toInt())
  }
}
