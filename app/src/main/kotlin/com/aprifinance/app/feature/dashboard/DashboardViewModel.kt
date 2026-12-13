package com.aprifinance.app.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aprifinance.app.core.data.local.entity.AccountEntity
import com.aprifinance.app.core.data.local.entity.CategoryEntity
import com.aprifinance.app.core.data.local.entity.ExchangeRateEntity
import com.aprifinance.app.core.data.local.entity.GoalEntity
import com.aprifinance.app.core.data.local.entity.QuickTemplateEntity
import com.aprifinance.app.core.data.local.entity.RecurringRuleEntity
import com.aprifinance.app.core.data.local.entity.TransactionEntity
import com.aprifinance.app.core.data.preferences.UserPreferences
import com.aprifinance.app.core.data.preferences.UserPreferencesRepository
import com.aprifinance.app.core.data.repository.FinanceRepository
import com.aprifinance.app.core.domain.AutoSaveEngine
import com.aprifinance.app.core.domain.CalculatorEngine
import com.aprifinance.app.core.domain.CashFlowForecastEngine
import com.aprifinance.app.core.domain.SafeToSpendCalculator
import com.aprifinance.app.core.domain.SafeToSpendResult
import com.aprifinance.app.core.model.AccountType
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardUiState(
  val preferences: UserPreferences = UserPreferences(),
  val totalBalanceBaseMinor: Long = 0L,
  val safeToSpend: SafeToSpendResult = SafeToSpendResult(0L, 0L, 0L, 1, 0f),
  val reservedObligationsMinor: Long = 0L,
  val reservedGoalsMinor: Long = 0L,
  val pendingCaptureCount: Int = 0,
  val accounts: List<AccountEntity> = emptyList(),
  val categories: Map<Long, CategoryEntity> = emptyMap(),
  val templates: List<QuickTemplateEntity> = emptyList(),
  val recentTransactions: List<TransactionEntity> = emptyList(),
)

class DashboardViewModel(
  private val financeRepository: FinanceRepository,
  private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  val uiState: StateFlow<DashboardUiState> = combine(
    preferencesRepository.userPreferences,
    financeRepository.observeAccounts(),
    financeRepository.observeCategories(),
    financeRepository.observeTopTemplates(),
    financeRepository.observeRecentTransactions(15),
    financeRepository.observeExchangeRates(),
    financeRepository.observeSpentTodayBaseMinor(),
    financeRepository.observeActiveGoals(),
    financeRepository.observeActiveRecurringRules(),
    financeRepository.observePendingCaptureCount(),
  ) { values ->
    @Suppress("UNCHECKED_CAST")
    val prefs = values[0] as UserPreferences
    @Suppress("UNCHECKED_CAST")
    val accounts = values[1] as List<AccountEntity>
    @Suppress("UNCHECKED_CAST")
    val categories = values[2] as List<CategoryEntity>
    @Suppress("UNCHECKED_CAST")
    val templates = values[3] as List<QuickTemplateEntity>
    @Suppress("UNCHECKED_CAST")
    val recentTx = values[4] as List<TransactionEntity>
    @Suppress("UNCHECKED_CAST")
    val rates = values[5] as List<ExchangeRateEntity>
    val spentTodayBaseMinor = values[6] as Long
    @Suppress("UNCHECKED_CAST")
    val goals = values[7] as List<GoalEntity>
    @Suppress("UNCHECKED_CAST")
    val rules = values[8] as List<RecurringRuleEntity>
    val pendingCount = values[9] as Int

    val totalBalance = accounts.sumOf { account ->
      financeRepository.convertToBase(
        amountMinor = account.balanceMinor,
        fromCurrency = account.currencyCode,
        baseCurrency = prefs.baseCurrencyCode,
        rates = rates,
      )
    }

    val liquidBalance = accounts
      .filter { it.includeInSafeToSpend }
      .sumOf { account ->
        financeRepository.convertToBase(
          amountMinor = account.balanceMinor,
          fromCurrency = account.currencyCode,
          baseCurrency = prefs.baseCurrencyCode,
          rates = rates,
        )
      }

    val today = LocalDate.now()
    val remainingDays = SafeToSpendCalculator.remainingDaysInCycle(
      today = today,
      cycleStartDay = prefs.safeSpendCycleDay,
    )

    val reservedObligations = CashFlowForecastEngine.computeUpcomingObligationsUntilCycleEnd(
      rules = rules,
      today = today,
      cycleStartDay = prefs.safeSpendCycleDay,
      convertToBase = { amount, code ->
        financeRepository.convertToBase(amount, code, prefs.baseCurrencyCode, rates)
      },
    )

    val reservedGoals = goals.sumOf { goal ->
      val reserveInGoalCurrency = AutoSaveEngine.computeGoalMonthlyReserveMinor(goal, today)
      financeRepository.convertToBase(reserveInGoalCurrency, goal.currencyCode, prefs.baseCurrencyCode, rates)
    }

    val safeToSpend = SafeToSpendCalculator.calculate(
      liquidBalanceBaseMinor = liquidBalance,
      reservedObligationsMinor = reservedObligations,
      reservedGoalsMinor = reservedGoals,
      spentTodayBaseMinor = spentTodayBaseMinor,
      remainingDaysInCycle = remainingDays,
    )

    DashboardUiState(
      preferences = prefs,
      totalBalanceBaseMinor = totalBalance,
      safeToSpend = safeToSpend,
      reservedObligationsMinor = reservedObligations,
      reservedGoalsMinor = reservedGoals,
      pendingCaptureCount = pendingCount,
      accounts = accounts,
      categories = categories.associateBy { it.id },
      templates = templates,
      recentTransactions = recentTx,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = DashboardUiState(),
  )

  fun togglePrivacyMask() {
    viewModelScope.launch {
      preferencesRepository.togglePrivacyMask()
    }
  }

  fun createAccount(
    name: String,
    type: AccountType,
    currencyCode: String,
    balanceInput: String,
    includeInSafeToSpend: Boolean,
  ) {
    if (name.isBlank()) return
    val balanceMinor = CalculatorEngine.evaluateToMinorUnits(balanceInput) ?: 0L
    viewModelScope.launch {
      financeRepository.createAccount(
        name = name,
        type = type,
        currencyCode = currencyCode,
        balanceMinor = balanceMinor,
        includeInSafeToSpend = includeInSafeToSpend,
      )
    }
  }

  fun logTemplate(template: QuickTemplateEntity) {
    viewModelScope.launch {
      financeRepository.logTemplate(
        template = template,
        baseCurrencyCode = uiState.value.preferences.baseCurrencyCode,
      )
    }
  }

  fun deleteTransaction(transaction: TransactionEntity) {
    viewModelScope.launch {
      financeRepository.deleteTransaction(transaction)
    }
  }

  fun updateTransaction(
    original: TransactionEntity,
    accountId: Long,
    categoryId: Long?,
    amountMinor: Long,
    merchant: String,
    note: String,
  ) {
    viewModelScope.launch {
      financeRepository.updateTransaction(
        original = original,
        newAccountId = accountId,
        newCategoryId = categoryId,
        newAmountMinor = amountMinor,
        newMerchant = merchant,
        newNote = note,
        baseCurrencyCode = uiState.value.preferences.baseCurrencyCode,
      )
    }
  }

  fun updateAccount(account: AccountEntity) {
    viewModelScope.launch {
      financeRepository.updateAccount(account)
    }
  }

  fun deleteAccount(account: AccountEntity) {
    viewModelScope.launch {
      financeRepository.deleteAccount(account)
    }
  }
}
