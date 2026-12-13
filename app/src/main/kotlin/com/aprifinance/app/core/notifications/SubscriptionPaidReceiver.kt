package com.aprifinance.app.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.aprifinance.app.ApriFinanceApp
import com.aprifinance.app.feature.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SubscriptionPaidReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val ruleId = intent.getLongExtra(EXTRA_RULE_ID, -1L)
    val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
    if (ruleId <= 0L) return

    val pendingResult = goAsync()
    val appContext = context.applicationContext
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        val container = (appContext as? ApriFinanceApp)?.container
        if (container != null) {
          val baseCurrency = container.preferencesRepository.userPreferences.first().baseCurrencyCode
          container.financeRepository.markRecurringRulePaidById(ruleId, baseCurrency)
          WidgetUpdater.refreshAll(appContext)
        }
        if (notificationId > 0) {
          NotificationManagerCompat.from(appContext).cancel(notificationId)
        }
      } catch (_: Throwable) {
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    const val EXTRA_RULE_ID = "extra_rule_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
  }
}
