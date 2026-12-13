package com.aprifinance.app.core.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.aprifinance.app.ApriFinanceApp
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

class SubscriptionReminderWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val container = (applicationContext as? ApriFinanceApp)?.container ?: return Result.success()
    val prefs = container.preferencesRepository.userPreferences.first()
    if (!prefs.subscriptionRemindersEnabled) return Result.success()
    if (!SubscriptionNotificationHelper.hasNotificationPermission(applicationContext)) return Result.success()

    val todayEpochDay = LocalDate.now().toEpochDay()
    val currentHour = LocalTime.now().hour
    val accounts = container.database.accountDao().getAll().associateBy { it.id }
    val activeRules = container.database.recurringRuleDao().getActiveRules()

    activeRules.forEach { rule ->
      val alert = SubscriptionReminderEvaluator.evaluateDueAlert(
        rule = rule,
        prefs = prefs,
        todayEpochDay = todayEpochDay,
        currentHour = currentHour,
      )
      if (alert != null) {
        val posted = SubscriptionNotificationHelper.showSubscriptionReminder(
          context = applicationContext,
          rule = alert.rule,
          daysUntilDue = alert.daysUntilDue,
          accountName = accounts[alert.rule.accountId]?.name,
        )
        if (posted) {
          container.financeRepository.recordSubscriptionNotified(
            ruleId = alert.rule.id,
            dueDay = alert.rule.nextDueEpochDay,
            offsetDays = alert.daysUntilDue,
          )
        }
      }
    }

    return Result.success()
  }

  companion object {
    private const val PERIODIC_WORK_NAME = "apri_subscription_reminders"

    fun schedulePeriodic(context: Context) {
      val request = PeriodicWorkRequestBuilder<SubscriptionReminderWorker>(3, TimeUnit.HOURS)
        .build()
      WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        PERIODIC_WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request,
      )
    }

    fun enqueueImmediateCheck(context: Context) {
      val request = OneTimeWorkRequestBuilder<SubscriptionReminderWorker>().build()
      WorkManager.getInstance(context).enqueue(request)
    }
  }
}
