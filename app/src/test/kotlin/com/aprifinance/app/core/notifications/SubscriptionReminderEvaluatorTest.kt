package com.aprifinance.app.core.notifications

import com.aprifinance.app.core.data.local.entity.RecurringRuleEntity
import com.aprifinance.app.core.data.preferences.UserPreferences
import com.aprifinance.app.core.model.RecurrencePeriod
import com.aprifinance.app.core.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SubscriptionReminderEvaluatorTest {
  private fun sampleRule(
    nextDueDay: Long = 100L,
    reminderMode: String = "DEFAULT",
    customCsv: String = "7,3,1",
    isActive: Boolean = true,
    lastNotifiedDueDay: Long = 0L,
    lastNotifiedOffsetDays: Int = -1,
  ) = RecurringRuleEntity(
    id = 1L,
    title = "Netflix",
    type = TransactionType.EXPENSE,
    amountMinor = 1599L,
    currencyCode = "AZN",
    accountId = 1L,
    periodUnit = RecurrencePeriod.MONTHLY,
    nextDueEpochDay = nextDueDay,
    isActive = isActive,
    reminderMode = reminderMode,
    customReminderDaysCsv = customCsv,
    lastNotifiedDueDay = lastNotifiedDueDay,
    lastNotifiedOffsetDays = lastNotifiedOffsetDays,
  )

  @Test
  fun defaultModeUsesGlobalOffsetsAndRespectsHour() {
    val prefs = UserPreferences(
      subscriptionRemindersEnabled = true,
      defaultSubscriptionReminderDays = setOf(7, 3, 1),
      subscriptionReminderHour = 10,
    )
    val rule = sampleRule(nextDueDay = 107L)

    // Before reminder hour -> suppressed
    assertNull(SubscriptionReminderEvaluator.evaluateDueAlert(rule, prefs, todayEpochDay = 100L, currentHour = 9))

    // At reminder hour -> fires 7d alert
    val alert = SubscriptionReminderEvaluator.evaluateDueAlert(rule, prefs, todayEpochDay = 100L, currentHour = 10)
    assertNotNull(alert)
    assertEquals(7, alert?.daysUntilDue)

    // Same cycle & offset already notified -> suppressed
    val notified = rule.copy(lastNotifiedDueDay = 107L, lastNotifiedOffsetDays = 7)
    assertNull(SubscriptionReminderEvaluator.evaluateDueAlert(notified, prefs, todayEpochDay = 100L, currentHour = 14))

    // 3 days before still fires!
    val alert3d = SubscriptionReminderEvaluator.evaluateDueAlert(notified, prefs, todayEpochDay = 104L, currentHour = 10)
    assertEquals(3, alert3d?.daysUntilDue)
  }

  @Test
  fun customAndOffModesOverrideGlobalDefaults() {
    val prefs = UserPreferences(
      subscriptionRemindersEnabled = true,
      defaultSubscriptionReminderDays = setOf(7, 3, 1),
      subscriptionReminderHour = 10,
    )
    val customRule = sampleRule(nextDueDay = 100L, reminderMode = "CUSTOM", customCsv = "0")
    assertNull(SubscriptionReminderEvaluator.evaluateDueAlert(customRule, prefs, todayEpochDay = 99L, currentHour = 12))
    assertEquals(0, SubscriptionReminderEvaluator.evaluateDueAlert(customRule, prefs, todayEpochDay = 100L, currentHour = 12)?.daysUntilDue)

    val offRule = sampleRule(nextDueDay = 100L, reminderMode = "OFF")
    assertNull(SubscriptionReminderEvaluator.evaluateDueAlert(offRule, prefs, todayEpochDay = 100L, currentHour = 12))
  }

  @Test
  fun monthlyAndYearlyEquivalentsCalculateCorrectly() {
    assertEquals(1000L, SubscriptionReminderEvaluator.monthlyEquivalentMinor(12000L, RecurrencePeriod.YEARLY))
    assertEquals(1000L, SubscriptionReminderEvaluator.monthlyEquivalentMinor(3000L, RecurrencePeriod.QUARTERLY))
    assertEquals(12000L, SubscriptionReminderEvaluator.yearlyEquivalentMinor(3000L, RecurrencePeriod.QUARTERLY))
  }
}
