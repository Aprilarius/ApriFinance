package com.aprifinance.app

import android.app.Application
import com.aprifinance.app.core.data.AppContainer
import com.aprifinance.app.core.notifications.SubscriptionReminderWorker
import com.aprifinance.app.feature.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ApriFinanceApp : Application() {
  lateinit var container: AppContainer
    private set

  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
    appScope.launch {
      container.financeRepository.ensureSeeded()
    }
    WidgetUpdater.schedulePeriodic(this)
    SubscriptionReminderWorker.schedulePeriodic(this)
  }
}
