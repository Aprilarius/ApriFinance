package com.aprifinance.app.core.domain

import com.aprifinance.app.core.data.local.entity.GoalEntity
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.max

object AutoSaveEngine {
  /**
   * Computes spare-change round-up amount for an expense.
   * For example, if expense is 430 (4.30) and step is 100 (1.00), returns 70 (0.70).
   * If expense is an exact multiple of step, returns 0.
   */
  fun computeRoundUpMinor(
    expenseAmountMinor: Long,
    roundUpStepMinor: Long,
  ): Long {
    if (expenseAmountMinor <= 0L || roundUpStepMinor <= 0L) return 0L
    val remainder = expenseAmountMinor % roundUpStepMinor
    return if (remainder == 0L) 0L else roundUpStepMinor - remainder
  }

  /**
   * Computes automatic allocation from an income transaction.
   */
  fun computeIncomeAllocationMinor(
    incomeAmountMinor: Long,
    percent: Int,
  ): Long {
    if (incomeAmountMinor <= 0L || percent <= 0) return 0L
    val clamped = percent.coerceIn(0, 50)
    return (incomeAmountMinor * clamped) / 100L
  }

  /**
   * Computes how much should be reserved in the current monthly cycle for this goal.
   */
  fun computeGoalMonthlyReserveMinor(
    goal: GoalEntity,
    today: LocalDate,
  ): Long {
    if (goal.isArchived) return 0L
    val remaining = max(0L, goal.targetAmountMinor - goal.currentAmountMinor)
    if (remaining <= 0L) return 0L
    if (goal.monthlyTargetReserveMinor > 0L) {
      return minOf(remaining, goal.monthlyTargetReserveMinor)
    }
    val deadlineDay = goal.deadlineEpochDay ?: return 0L
    val deadlineDate = LocalDate.ofEpochDay(deadlineDay)
    if (!deadlineDate.isAfter(today)) return remaining
    val monthsRemaining = max(1L, ChronoUnit.MONTHS.between(today, deadlineDate))
    return max(1L, remaining / monthsRemaining)
  }
}
