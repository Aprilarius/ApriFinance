package com.aprifinance.app.core.domain

import com.aprifinance.app.core.data.local.entity.RecurringRuleEntity
import com.aprifinance.app.core.model.RecurrencePeriod
import com.aprifinance.app.core.model.TransactionType
import java.time.LocalDate

data class ScheduledOccurrence(
  val ruleId: Long,
  val title: String,
  val type: TransactionType,
  val date: LocalDate,
  val amountMinor: Long,
  val currencyCode: String,
  val baseAmountMinor: Long,
)

data class CashFlowPoint(
  val dayOffset: Int,
  val date: LocalDate,
  val projectedBalanceMinor: Long,
)

data class CashFlowForecastResult(
  val horizonDays: Int,
  val startingBalanceMinor: Long,
  val endingBalanceMinor: Long,
  val lowestBalanceMinor: Long,
  val lowestBalanceDate: LocalDate,
  val hasOverdraftRisk: Boolean,
  val firstOverdraftDate: LocalDate?,
  val points: List<CashFlowPoint>,
  val upcomingOccurrences: List<ScheduledOccurrence>,
)

object CashFlowForecastEngine {
  fun advanceDate(date: LocalDate, period: RecurrencePeriod): LocalDate = when (period) {
    RecurrencePeriod.DAILY -> date.plusDays(1)
    RecurrencePeriod.WEEKLY -> date.plusWeeks(1)
    RecurrencePeriod.MONTHLY -> date.plusMonths(1)
    RecurrencePeriod.QUARTERLY -> date.plusMonths(3)
    RecurrencePeriod.YEARLY -> date.plusYears(1)
  }

  fun generateForecast(
    startingBalanceBaseMinor: Long,
    rules: List<RecurringRuleEntity>,
    today: LocalDate,
    horizonDays: Int,
    convertToBase: (Long, String) -> Long,
  ): CashFlowForecastResult {
    val safeHorizon = horizonDays.coerceIn(1, 365)
    val endDate = today.plusDays(safeHorizon.toLong())
    val occurrences = mutableListOf<ScheduledOccurrence>()

    rules.filter { it.isActive && it.type != TransactionType.TRANSFER }.forEach { rule ->
      var due = LocalDate.ofEpochDay(rule.nextDueEpochDay)
      val baseAmount = convertToBase(rule.amountMinor, rule.currencyCode)
      if (due.isBefore(today)) {
        // Overdue occurrence impacts today's projection, then resumes from today's cadence
        occurrences.add(
          ScheduledOccurrence(
            ruleId = rule.id,
            title = rule.title,
            type = rule.type,
            date = today,
            amountMinor = rule.amountMinor,
            currencyCode = rule.currencyCode,
            baseAmountMinor = baseAmount,
          ),
        )
        due = advanceDate(today, rule.periodUnit)
      }

      var guard = 0
      while (!due.isAfter(endDate) && guard < 400) {
        occurrences.add(
          ScheduledOccurrence(
            ruleId = rule.id,
            title = rule.title,
            type = rule.type,
            date = due,
            amountMinor = rule.amountMinor,
            currencyCode = rule.currencyCode,
            baseAmountMinor = baseAmount,
          ),
        )
        due = advanceDate(due, rule.periodUnit)
        guard++
      }
    }

    val sortedOccurrences = occurrences.sortedBy { it.date }
    val deltaByDate = sortedOccurrences.groupBy { it.date }.mapValues { (_, list) ->
      list.sumOf { occ ->
        when (occ.type) {
          TransactionType.INCOME -> occ.baseAmountMinor
          TransactionType.EXPENSE -> -occ.baseAmountMinor
          TransactionType.TRANSFER -> 0L
        }
      }
    }

    var runningBalance = startingBalanceBaseMinor
    var lowestBalance = startingBalanceBaseMinor
    var lowestDate = today
    var firstOverdraft: LocalDate? = null
    val points = ArrayList<CashFlowPoint>(safeHorizon + 1)

    for (offset in 0..safeHorizon) {
      val date = today.plusDays(offset.toLong())
      runningBalance += deltaByDate[date] ?: 0L
      if (runningBalance < lowestBalance) {
        lowestBalance = runningBalance
        lowestDate = date
      }
      if (runningBalance < 0L && firstOverdraft == null) {
        firstOverdraft = date
      }
      points.add(
        CashFlowPoint(
          dayOffset = offset,
          date = date,
          projectedBalanceMinor = runningBalance,
        ),
      )
    }

    return CashFlowForecastResult(
      horizonDays = safeHorizon,
      startingBalanceMinor = startingBalanceBaseMinor,
      endingBalanceMinor = runningBalance,
      lowestBalanceMinor = lowestBalance,
      lowestBalanceDate = lowestDate,
      hasOverdraftRisk = lowestBalance < 0L,
      firstOverdraftDate = firstOverdraft,
      points = points,
      upcomingOccurrences = sortedOccurrences,
    )
  }

  /**
   * Sums all active EXPENSE obligations scheduled in [today, nextResetDate) for Safe-to-Spend.
   */
  fun computeUpcomingObligationsUntilCycleEnd(
    rules: List<RecurringRuleEntity>,
    today: LocalDate,
    cycleStartDay: Int,
    convertToBase: (Long, String) -> Long,
  ): Long {
    val clampedStart = cycleStartDay.coerceIn(1, 28)
    val nextReset = if (today.dayOfMonth >= clampedStart) {
      today.plusMonths(1).withDayOfMonth(clampedStart)
    } else {
      today.withDayOfMonth(clampedStart)
    }

    var total = 0L
    rules.filter { it.isActive && it.type == TransactionType.EXPENSE }.forEach { rule ->
      var due = LocalDate.ofEpochDay(rule.nextDueEpochDay)
      val baseAmount = convertToBase(rule.amountMinor, rule.currencyCode)
      if (due.isBefore(today)) {
        total += baseAmount
        due = advanceDate(today, rule.periodUnit)
      }
      var guard = 0
      while (due.isBefore(nextReset) && guard < 60) {
        total += baseAmount
        due = advanceDate(due, rule.periodUnit)
        guard++
      }
    }
    return total
  }
}
