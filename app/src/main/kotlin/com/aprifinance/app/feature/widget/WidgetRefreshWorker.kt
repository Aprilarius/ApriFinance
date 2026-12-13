package com.aprifinance.app.feature.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WidgetRefreshWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
  override suspend fun doWork(): Result {
    ApriFinanceWidget().updateAll(applicationContext)
    return Result.success()
  }
}

object WidgetUpdater {
  private const val WORK_NAME = "aprifinance_widget_refresh"
  private val refreshScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  fun refreshAll(context: Context) {
    refreshScope.launch {
      try {
        ApriFinanceWidget().updateAll(context.applicationContext)
      } catch (_: Exception) {
      }
    }
  }

  fun schedulePeriodic(context: Context) {
    val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(1, TimeUnit.HOURS).build()
    WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
      WORK_NAME,
      ExistingPeriodicWorkPolicy.KEEP,
      request,
    )
  }
}
