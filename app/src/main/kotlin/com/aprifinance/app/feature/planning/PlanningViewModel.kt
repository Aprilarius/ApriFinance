package com.aprifinance.app.feature.planning

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aprifinance.app.core.data.local.entity.AccountEntity
import com.aprifinance.app.core.data.local.entity.CategoryEntity
import com.aprifinance.app.core.data.local.entity.ExchangeRateEntity
import com.aprifinance.app.core.data.local.entity.GoalEntity
import com.aprifinance.app.core.data.local.entity.RecurringRuleEntity
import com.aprifinance.app.core.data.preferences.UserPreferences
import com.aprifinance.app.core.data.preferences.UserPreferencesRepository
import com.aprifinance.app.core.data.repository.FinanceRepository
import com.aprifinance.app.core.domain.AutoSaveEngine
import com.aprifinance.app.core.domain.CalculatorEngine
import com.aprifinance.app.core.domain.CashFlowForecastEngine
import com.aprifinance.app.core.domain.CashFlowForecastResult
import com.aprifinance.app.core.domain.SafeToSpendCalculator
import com.aprifinance.app.core.domain.SafeToSpendResult
import com.aprifinance.app.core.model.RecurrencePeriod
import com.aprifinance.app.core.model.TransactionType
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlanningUiState(
  val preferences: UserPreferences = UserPreferences(),
  val selectedHorizonDays: Int = 30,
  val liquidBalanceBaseMinor: Long = 0L,
  val reservedObligationsMinor: Long = 0L,
  val reservedGoalsMinor: Long = 0L,
  val safeToSpend: SafeToSpendResult = SafeToSpendResult(0L, 0L, 0L, 1, 0f),
  val forecast: CashFlowForecastResult = CashFlowForecastResult(
    horizonDays = 30,
    startingBalanceMinor = 0L,
    endingBalanceMinor = 0L,
    lowestBalanceMinor = 0L,
    lowestBalanceDate = LocalDate.now(),
    hasOverdraftRisk = false,
    firstOverdraftDate = null,
    points = emptyList(),
    upcomingOccurrences = emptyList(),
  ),
  val goals: List<GoalEntity> = emptyList(),
  val recurringRules: List<RecurringRuleEntity> = emptyList(),
  val accounts: List<AccountEntity> = emptyList(),
  val categories: List<CategoryEntity> = emptyList(),
)

class PlanningViewModel(
  private val financeRepository: FinanceRepository,
  preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  private val selectedHorizonDays = MutableStateFlow(30)

  val uiState: StateFlow<PlanningUiState> = combine(
    selectedHorizonDays,
    preferencesRepository.userPreferences,
    financeRepository.observeAccounts(),
    financeRepository.observeCategories(),
    financeRepository.observeExchangeRates(),
    financeRepository.observeActiveGoals(),
    financeRepository.observeActiveRecurringRules(),
    financeRepository.observeSpentTodayBaseMinor(),
  ) { values ->
    val horizon = values[0] as Int
    val prefs = values[1] as UserPreferences
    @Suppress("UNCHECKED_CAST")
    val accounts = values[2] as List<AccountEntity>
    @Suppress("UNCHECKED_CAST")
    val categories = values[3] as List<CategoryEntity>
    @Suppress("UNCHECKED_CAST")
    val rates = values[4] as List<ExchangeRateEntity>
    @Suppress("UNCHECKED_CAST")
    val goals = values[5] as List<GoalEntity>
    @Suppress("UNCHECKED_CAST")
    val rules = values[6] as List<RecurringRuleEntity>
    val spentTodayBaseMinor = values[7] as Long

    val convertToBase: (Long, String) -> Long = { amount, code ->
      financeRepository.convertToBase(amount, code, prefs.baseCurrencyCode, rates)
    }

    val liquidBalance = accounts
      .filter { it.includeInSafeToSpend }
      .sumOf { convertToBase(it.balanceMinor, it.currencyCode) }

    val today = LocalDate.now()
    val remainingDays = SafeToSpendCalculator.remainingDaysInCycle(
      today = today,
      cycleStartDay = prefs.safeSpendCycleDay,
    )

    val reservedObligations = CashFlowForecastEngine.computeUpcomingObligationsUntilCycleEnd(
      rules = rules,
      today = today,
      cycleStartDay = prefs.safeSpendCycleDay,
      convertToBase = convertToBase,
    )

    val reservedGoals = goals.sumOf { goal ->
      val reserveInGoal = AutoSaveEngine.computeGoalMonthlyReserveMinor(goal, today)
      convertToBase(reserveInGoal, goal.currencyCode)
    }

    val safeToSpend = SafeToSpendCalculator.calculate(
      liquidBalanceBaseMinor = liquidBalance,
      reservedObligationsMinor = reservedObligations,
      reservedGoalsMinor = reservedGoals,
      spentTodayBaseMinor = spentTodayBaseMinor,
      remainingDaysInCycle = remainingDays,
    )

    val forecast = CashFlowForecastEngine.generateForecast(
      startingBalanceBaseMinor = liquidBalance,
      rules = rules,
      today = today,
      horizonDays = horizon,
      convertToBase = convertToBase,
    )

    PlanningUiState(
      preferences = prefs,
      selectedHorizonDays = horizon,
      liquidBalanceBaseMinor = liquidBalance,
      reservedObligationsMinor = reservedObligations,
      reservedGoalsMinor = reservedGoals,
      safeToSpend = safeToSpend,
      forecast = forecast,
      goals = goals,
      recurringRules = rules,
      accounts = accounts,
      categories = categories,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = PlanningUiState(),
  )

  fun selectHorizon(days: Int) {
    selectedHorizonDays.value = days
  }

  fun createGoal(
    title: String,
    targetInput: String,
    currencyCode: String,
    deadlineMonths: Int?,
    roundUpStepMinor: Long,
    incomePercentRule: Int,
  ) {
    val targetMinor = CalculatorEngine.evaluateToMinorUnits(targetInput) ?: return
    if (title.isBlank() || targetMinor <= 0L) return
    val deadlineEpoch = deadlineMonths?.let { LocalDate.now().plusMonths(it.toLong()).toEpochDay() }
    viewModelScope.launch {
      financeRepository.createGoal(
        title = title,
        targetAmountMinor = targetMinor,
        currencyCode = currencyCode,
        deadlineEpochDay = deadlineEpoch,
        roundUpStepMinor = roundUpStepMinor,
        incomePercentRule = incomePercentRule,
      )
    }
  }

  fun contributeToGoal(goalId: Long, amountInput: String) {
    val delta = CalculatorEngine.evaluateToMinorUnits(amountInput) ?: return
    if (delta <= 0L) return
    viewModelScope.launch {
      financeRepository.contributeToGoal(goalId, delta)
    }
  }

  fun deleteGoal(goal: GoalEntity) {
    viewModelScope.launch {
      financeRepository.deleteGoal(goal)
    }
  }

  fun createRecurringRule(
    title: String,
    type: TransactionType,
    amountInput: String,
    accountId: Long,
    categoryId: Long?,
    period: RecurrencePeriod,
    dueInDays: Int,
  ) {
    val amountMinor = CalculatorEngine.evaluateToMinorUnits(amountInput) ?: return
    if (title.isBlank() || amountMinor <= 0L) return
    val nextDue = LocalDate.now().plusDays(dueInDays.coerceAtLeast(0).toLong()).toEpochDay()
    viewModelScope.launch {
      financeRepository.createRecurringRule(
        title = title,
        type = type,
        amountMinor = amountMinor,
        accountId = accountId,
        categoryId = categoryId,
        periodUnit = period,
        nextDueEpochDay = nextDue,
      )
    }
  }

  fun markRecurringPaid(rule: RecurringRuleEntity) {
    viewModelScope.launch {
      financeRepository.markRecurringPaid(
        rule = rule,
        baseCurrencyCode = uiState.value.preferences.baseCurrencyCode,
      )
    }
  }

  fun deleteRecurringRule(rule: RecurringRuleEntity) {
    viewModelScope.launch {
      financeRepository.deleteRecurringRule(rule)
    }
  }
}
