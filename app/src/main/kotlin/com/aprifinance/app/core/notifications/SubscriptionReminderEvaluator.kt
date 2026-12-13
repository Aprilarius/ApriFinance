package com.aprifinance.app.core.notifications

import com.aprifinance.app.core.data.local.entity.RecurringRuleEntity
import com.aprifinance.app.core.data.preferences.UserPreferences
import com.aprifinance.app.core.model.RecurrencePeriod
import kotlin.math.roundToLong

data class SubscriptionDueAlert(
  val rule: RecurringRuleEntity,
  val daysUntilDue: Int,
)

object SubscriptionReminderEvaluator {
  val SUPPORTED_OFFSETS = listOf(7, 3, 1, 0)

  fun parseReminderDays(csv: String): Set<Int> =
    csv.split(",")
      .mapNotNull { it.trim().toIntOrNull() }
      .filter { it in SUPPORTED_OFFSETS }
      .toSet()

  fun formatReminderDays(days: Set<Int>): String =
    days.filter { it in SUPPORTED_OFFSETS }
      .sortedDescending()
      .joinToString(",")

  fun effectiveReminderDays(
    rule: RecurringRuleEntity,
    prefs: UserPreferences,
  ): Set<Int> {
    if (!prefs.subscriptionRemindersEnabled || !rule.isActive) return emptySet()
    return when (rule.reminderMode.uppercase()) {
      "OFF" -> emptySet()
      "CUSTOM" -> parseReminderDays(rule.customReminderDaysCsv)
      else -> prefs.defaultSubscriptionReminderDays
    }
  }

  fun evaluateDueAlert(
    rule: RecurringRuleEntity,
    prefs: UserPreferences,
    todayEpochDay: Long,
    currentHour: Int,
  ): SubscriptionDueAlert? {
    if (currentHour < prefs.subscriptionReminderHour) return null
    val activeOffsets = effectiveReminderDays(rule, prefs)
    if (activeOffsets.isEmpty()) return null

    val daysUntilDue = (rule.nextDueEpochDay - todayEpochDay).toInt()
    if (daysUntilDue < 0) return null
    if (daysUntilDue !in activeOffsets) return null

    val alreadyNotifiedSameOffset =
      rule.lastNotifiedDueDay == rule.nextDueEpochDay &&
        rule.lastNotifiedOffsetDays == daysUntilDue
    if (alreadyNotifiedSameOffset) return null

    return SubscriptionDueAlert(rule = rule, daysUntilDue = daysUntilDue)
  }

  fun monthlyEquivalentMinor(amountMinor: Long, period: RecurrencePeriod): Long = when (period) {
    RecurrencePeriod.DAILY -> (amountMinor * 30.0).roundToLong()
    RecurrencePeriod.WEEKLY -> (amountMinor * 4.33).roundToLong()
    RecurrencePeriod.MONTHLY -> amountMinor
    RecurrencePeriod.QUARTERLY -> (amountMinor / 3.0).roundToLong()
    RecurrencePeriod.YEARLY -> (amountMinor / 12.0).roundToLong()
  }

  fun yearlyEquivalentMinor(amountMinor: Long, period: RecurrencePeriod): Long = when (period) {
    RecurrencePeriod.DAILY -> amountMinor * 365L
    RecurrencePeriod.WEEKLY -> amountMinor * 52L
    RecurrencePeriod.MONTHLY -> amountMinor * 12L
    RecurrencePeriod.QUARTERLY -> amountMinor * 4L
    RecurrencePeriod.YEARLY -> amountMinor
  }
}
