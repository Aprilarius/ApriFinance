package com.aprifinance.app.feature.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.aprifinance.app.ApriFinanceApp
import com.aprifinance.app.MainActivity
import com.aprifinance.app.core.domain.AutoSaveEngine
import com.aprifinance.app.core.domain.CashFlowForecastEngine
import com.aprifinance.app.core.domain.SafeToSpendCalculator
import com.aprifinance.app.core.model.CurrencyFormatter
import java.time.LocalDate
import kotlinx.coroutines.flow.first

private data class WidgetSnapshot(
  val safeToSpendText: String,
  val totalBalanceText: String,
  val isRussian: Boolean,
)

class ApriFinanceWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(
    setOf(COMPACT_SIZE, WIDE_SIZE),
  )

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val snapshot = loadSnapshot(context)
    provideContent {
      GlanceTheme {
        WidgetContent(snapshot = snapshot)
      }
    }
  }

  private suspend fun loadSnapshot(context: Context): WidgetSnapshot {
    return try {
      val app = context.applicationContext as? ApriFinanceApp
        ?: return WidgetSnapshot("0.00", "0.00", false)
      val container = app.container
      val repo = container.financeRepository

      val prefs = container.preferencesRepository.userPreferences.first()
      val accounts = repo.observeAccounts().first()
      val rates = repo.observeExchangeRates().first()
      val goals = repo.observeActiveGoals().first()
      val rules = repo.observeActiveRecurringRules().first()
      val spentToday = repo.observeSpentTodayBaseMinor().first()

      val convertToBase: (Long, String) -> Long = { amount, code ->
        repo.convertToBase(amount, code, prefs.baseCurrencyCode, rates)
      }

      val totalBalance = accounts.sumOf { convertToBase(it.balanceMinor, it.currencyCode) }
      val liquidBalance = accounts
        .filter { it.includeInSafeToSpend }
        .sumOf { convertToBase(it.balanceMinor, it.currencyCode) }

      val today = LocalDate.now()
      val remainingDays = SafeToSpendCalculator.remainingDaysInCycle(today, prefs.safeSpendCycleDay)
      val obligations = CashFlowForecastEngine.computeUpcomingObligationsUntilCycleEnd(
        rules = rules,
        today = today,
        cycleStartDay = prefs.safeSpendCycleDay,
        convertToBase = convertToBase,
      )
      val reservedGoals = goals.sumOf {
        convertToBase(AutoSaveEngine.computeGoalMonthlyReserveMinor(it, today), it.currencyCode)
      }
      val safe = SafeToSpendCalculator.calculate(
        liquidBalanceBaseMinor = liquidBalance,
        reservedObligationsMinor = obligations,
        reservedGoalsMinor = reservedGoals,
        spentTodayBaseMinor = spentToday,
        remainingDaysInCycle = remainingDays,
      )

      WidgetSnapshot(
        safeToSpendText = CurrencyFormatter.formatMinor(
          safe.remainingTodayMinor,
          prefs.baseCurrencyCode,
          prefs.privacyMaskEnabled,
        ),
        totalBalanceText = CurrencyFormatter.formatMinor(
          totalBalance,
          prefs.baseCurrencyCode,
          prefs.privacyMaskEnabled,
        ),
        isRussian = prefs.languageTag == "ru",
      )
    } catch (_: Throwable) {
      WidgetSnapshot("0.00", "0.00", false)
    }
  }

  @Composable
  private fun WidgetContent(snapshot: WidgetSnapshot) {
    val size = LocalSize.current
    val isWide = size.width >= 220.dp

    val openDashboard = actionStartActivity<MainActivity>()
    val openQuickAdd = actionStartActivity<MainActivity>(
      actionParametersOf(ACTION_PARAM_KEY to MainActivity.ACTION_QUICK_ADD),
    )
    val openScanner = actionStartActivity<MainActivity>(
      actionParametersOf(ACTION_PARAM_KEY to MainActivity.ACTION_OPEN_SCANNER),
    )

    Column(
      modifier = GlanceModifier
        .fillMaxSize()
        .background(GlanceTheme.colors.surface)
        .cornerRadius(20.dp)
        .padding(14.dp)
        .clickable(openDashboard),
    ) {
      Column {
        Text(
          text = if (snapshot.isRussian) "Можно сегодня" else "Safe today",
          style = TextStyle(
            color = GlanceTheme.colors.onSurfaceVariant,
            fontSize = 12.sp,
          ),
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
          text = snapshot.safeToSpendText,
          style = TextStyle(
            color = GlanceTheme.colors.primary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
          ),
        )
        if (isWide) {
          Spacer(modifier = GlanceModifier.height(4.dp))
          val balLabel = if (snapshot.isRussian) "Баланс" else "Balance"
          Text(
            text = "$balLabel: ${snapshot.totalBalanceText}",
            style = TextStyle(
              color = GlanceTheme.colors.onSurfaceVariant,
              fontSize = 12.sp,
            ),
          )
        }
      }

      Spacer(modifier = GlanceModifier.defaultWeight())

      Row(
        modifier = GlanceModifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (isWide) {
          Text(
            text = if (snapshot.isRussian) "Чек" else "Scan",
            style = TextStyle(
              color = GlanceTheme.colors.onSecondaryContainer,
              fontSize = 12.sp,
              fontWeight = FontWeight.Medium,
            ),
            modifier = GlanceModifier
              .background(GlanceTheme.colors.secondaryContainer)
              .cornerRadius(12.dp)
              .padding(horizontal = 10.dp, vertical = 6.dp)
              .clickable(openScanner),
          )
          Spacer(modifier = GlanceModifier.width(8.dp))
        }
        Text(
          text = if (isWide) {
            if (snapshot.isRussian) "+ Расход" else "+ Expense"
          } else {
            "+"
          },
          style = TextStyle(
            color = GlanceTheme.colors.onPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
          ),
          modifier = GlanceModifier
            .background(GlanceTheme.colors.primary)
            .cornerRadius(12.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clickable(openQuickAdd),
        )
      }
    }
  }

  companion object {
    val COMPACT_SIZE = DpSize(140.dp, 120.dp)
    val WIDE_SIZE = DpSize(250.dp, 120.dp)
    val ACTION_PARAM_KEY = ActionParameters.Key<String>(MainActivity.EXTRA_WIDGET_ACTION)
  }
}
