package com.aprifinance.app.feature.subscriptions

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aprifinance.app.core.data.local.entity.AccountEntity
import com.aprifinance.app.core.data.local.entity.ExchangeRateEntity
import com.aprifinance.app.core.data.local.entity.RecurringRuleEntity
import com.aprifinance.app.core.data.preferences.UserPreferences
import com.aprifinance.app.core.data.preferences.UserPreferencesRepository
import com.aprifinance.app.core.data.repository.FinanceRepository
import com.aprifinance.app.core.model.RecurrencePeriod
import com.aprifinance.app.core.model.TransactionType
import com.aprifinance.app.core.notifications.SubscriptionNotificationHelper
import com.aprifinance.app.core.notifications.SubscriptionReminderEvaluator
import com.aprifinance.app.core.notifications.SubscriptionReminderWorker
import java.time.LocalDate
import kotlin.math.roundToLong
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SubscriptionsUiState(
  val allRules: List<RecurringRuleEntity> = emptyList(),
  val activeCount: Int = 0,
  val pausedCount: Int = 0,
  val monthlyTotalBaseMinor: Long = 0L,
  val yearlyTotalBaseMinor: Long = 0L,
  val nextUpcoming: RecurringRuleEntity? = null,
  val accounts: List<AccountEntity> = emptyList(),
  val preferences: UserPreferences = UserPreferences(),
)

class SubscriptionsViewModel(
  private val repository: FinanceRepository,
  private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  val uiState: StateFlow<SubscriptionsUiState> = combine(
    repository.observeAllRecurringRules(),
    repository.observeAccounts(),
    repository.observeExchangeRates(),
    preferencesRepository.userPreferences,
  ) { rules, accounts, rates, prefs ->
    val rateMap = rates.associateBy { it.currencyCode }
    val activeExpenses = rules.filter { it.isActive && it.type == TransactionType.EXPENSE }
    val monthlyTotal = activeExpenses.sumOf { rule ->
      val monthlyInCurrency = SubscriptionReminderEvaluator.monthlyEquivalentMinor(
        amountMinor = rule.amountMinor,
        period = rule.periodUnit,
      )
      convertToBase(monthlyInCurrency, rule.currencyCode, prefs.baseCurrencyCode, rateMap)
    }
    val yearlyTotal = activeExpenses.sumOf { rule ->
      val yearlyInCurrency = SubscriptionReminderEvaluator.yearlyEquivalentMinor(
        amountMinor = rule.amountMinor,
        period = rule.periodUnit,
      )
      convertToBase(yearlyInCurrency, rule.currencyCode, prefs.baseCurrencyCode, rateMap)
    }
    val todayDay = LocalDate.now().toEpochDay()
    val nextUpcoming = activeExpenses
      .sortedWith(compareBy<RecurringRuleEntity> { it.nextDueEpochDay < todayDay }.thenBy { it.nextDueEpochDay })
      .firstOrNull()

    SubscriptionsUiState(
      allRules = rules,
      activeCount = rules.count { it.isActive },
      pausedCount = rules.count { !it.isActive },
      monthlyTotalBaseMinor = monthlyTotal,
      yearlyTotalBaseMinor = yearlyTotal,
      nextUpcoming = nextUpcoming,
      accounts = accounts,
      preferences = prefs,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = SubscriptionsUiState(),
  )

  fun saveSubscription(
    existing: RecurringRuleEntity?,
    title: String,
    amountMinor: Long,
    accountId: Long,
    periodUnit: RecurrencePeriod,
    nextDueEpochDay: Long,
    reminderMode: String,
    customReminderDays: Set<Int>,
    iconKey: String,
    colorHex: Long,
    isTrial: Boolean,
    note: String,
  ) {
    if (title.isBlank() || amountMinor <= 0L) return
    viewModelScope.launch {
      val csv = SubscriptionReminderEvaluator.formatReminderDays(customReminderDays)
      val entity = if (existing != null) {
        existing.copy(
          title = title.trim(),
          amountMinor = amountMinor,
          accountId = accountId,
          periodUnit = periodUnit,
          nextDueEpochDay = nextDueEpochDay,
          reminderMode = reminderMode,
          customReminderDaysCsv = csv,
          iconKey = iconKey,
          colorHex = colorHex,
          isTrial = isTrial,
          note = note.trim(),
          lastNotifiedDueDay = 0L,
          lastNotifiedOffsetDays = -1,
        )
      } else {
        RecurringRuleEntity(
          title = title.trim(),
          type = TransactionType.EXPENSE,
          amountMinor = amountMinor,
          currencyCode = uiState.value.accounts.firstOrNull { it.id == accountId }?.currencyCode
            ?: uiState.value.preferences.baseCurrencyCode,
          accountId = accountId,
          periodUnit = periodUnit,
          nextDueEpochDay = nextDueEpochDay,
          reminderMode = reminderMode,
          customReminderDaysCsv = csv,
          iconKey = iconKey,
          colorHex = colorHex,
          isTrial = isTrial,
          note = note.trim(),
        )
      }
      repository.upsertRecurringRule(entity)
    }
  }

  fun toggleActive(rule: RecurringRuleEntity) {
    viewModelScope.launch {
      repository.toggleRecurringRuleActive(rule)
    }
  }

  fun markPaid(rule: RecurringRuleEntity) {
    viewModelScope.launch {
      repository.markRecurringPaid(rule, uiState.value.preferences.baseCurrencyCode)
    }
  }

  fun deleteSubscription(rule: RecurringRuleEntity) {
    viewModelScope.launch {
      repository.deleteRecurringRule(rule)
    }
  }

  fun updateGlobalReminders(
    context: Context,
    enabled: Boolean,
    days: Set<Int>,
    hour: Int,
  ) {
    viewModelScope.launch {
      preferencesRepository.setSubscriptionRemindersEnabled(enabled)
      preferencesRepository.setDefaultSubscriptionReminderDays(days)
      preferencesRepository.setSubscriptionReminderHour(hour)
      if (enabled) {
        SubscriptionReminderWorker.enqueueImmediateCheck(context)
      }
    }
  }

  fun sendTestNotification(context: Context): Boolean {
    val state = uiState.value
    val sampleRule = state.nextUpcoming ?: RecurringRuleEntity(
      id = 999L,
      title = "Netflix",
      type = TransactionType.EXPENSE,
      amountMinor = 1599L,
      currencyCode = state.preferences.baseCurrencyCode,
      accountId = state.accounts.firstOrNull()?.id ?: 0L,
      periodUnit = RecurrencePeriod.MONTHLY,
      nextDueEpochDay = LocalDate.now().plusDays(3).toEpochDay(),
    )
    val accountName = state.accounts.firstOrNull { it.id == sampleRule.accountId }?.name
    val days = (sampleRule.nextDueEpochDay - LocalDate.now().toEpochDay()).toInt().coerceAtLeast(0)
    return SubscriptionNotificationHelper.showSubscriptionReminder(
      context = context,
      rule = sampleRule,
      daysUntilDue = days,
      accountName = accountName,
    )
  }

  private fun convertToBase(
    amountMinor: Long,
    fromCode: String,
    baseCode: String,
    rates: Map<String, ExchangeRateEntity>,
  ): Long {
    if (fromCode.equals(baseCode, ignoreCase = true)) return amountMinor
    val fromUsd = rates[fromCode.uppercase()]?.ratePerUsd ?: 1.0
    val toUsd = rates[baseCode.uppercase()]?.ratePerUsd ?: 1.0
    val rate = if (fromUsd <= 0.0) 1.0 else toUsd / fromUsd
    return (amountMinor * rate).roundToLong()
  }
}
