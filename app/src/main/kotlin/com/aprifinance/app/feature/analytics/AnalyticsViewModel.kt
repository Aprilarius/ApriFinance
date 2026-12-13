package com.aprifinance.app.feature.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aprifinance.app.core.ai.AiInsightResult
import com.aprifinance.app.core.ai.AiSource
import com.aprifinance.app.core.ai.OnDeviceAiAdvisor
import com.aprifinance.app.core.data.local.entity.CategoryEntity
import com.aprifinance.app.core.data.local.entity.GoalEntity
import com.aprifinance.app.core.data.local.entity.TransactionEntity
import com.aprifinance.app.core.data.preferences.UserPreferences
import com.aprifinance.app.core.data.preferences.UserPreferencesRepository
import com.aprifinance.app.core.data.repository.FinanceRepository
import com.aprifinance.app.core.domain.AnalyticsSnapshot
import com.aprifinance.app.core.domain.SpendingAnalyticsEngine
import com.aprifinance.app.core.domain.WhatIfInput
import com.aprifinance.app.core.domain.WhatIfResult
import com.aprifinance.app.core.domain.WhatIfSimulatorEngine
import kotlin.math.max
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AnalyticsUiState(
  val preferences: UserPreferences = UserPreferences(),
  val snapshot: AnalyticsSnapshot = AnalyticsSnapshot(0L, 0L, 0, 0L, emptyList(), emptyList(), emptyList()),
  val aiInsight: AiInsightResult? = null,
  val isGeneratingAi: Boolean = false,
  val goals: List<GoalEntity> = emptyList(),
  val selectedGoalId: Long? = null,
  val expenseCutMinor: Long = 0L,
  val extraIncomeMinor: Long = 0L,
  val whatIfResult: WhatIfResult = WhatIfResult(null, null, 0, 0L, 0L),
)

class AnalyticsViewModel(
  financeRepository: FinanceRepository,
  preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  private val advisor = OnDeviceAiAdvisor()

  private data class SimState(
    val selectedGoalId: Long? = null,
    val expenseCutMinor: Long = 50_00L,
    val extraIncomeMinor: Long = 0L,
    val aiInsight: AiInsightResult? = null,
    val isGeneratingAi: Boolean = false,
  )

  private val simState = MutableStateFlow(SimState())

  val uiState: StateFlow<AnalyticsUiState> = combine(
    preferencesRepository.userPreferences,
    financeRepository.observeTransactions(),
    financeRepository.observeCategories(),
    financeRepository.observeActiveGoals(),
    simState,
  ) { prefs, transactions, categories, goals, sim ->
    val isRussian = prefs.languageTag == "ru"
    val catMap = categories.associateBy { it.id }
    val snapshot = SpendingAnalyticsEngine.analyze(transactions, catMap, isRussian)

    val resolvedGoal = goals.firstOrNull { it.id == sim.selectedGoalId } ?: goals.firstOrNull()
    val remainingGoal = resolvedGoal?.let {
      max(0L, it.targetAmountMinor - it.currentAmountMinor)
    } ?: 0L

    val currentMonthlySavings = max(0L, snapshot.totalIncome30dMinor - snapshot.totalExpense30dMinor)
    val whatIf = WhatIfSimulatorEngine.simulate(
      WhatIfInput(
        currentMonthlySavingsMinor = currentMonthlySavings,
        monthlyExpenseCutMinor = sim.expenseCutMinor,
        extraMonthlyIncomeMinor = sim.extraIncomeMinor,
        targetGoalRemainingMinor = remainingGoal,
      ),
    )

    AnalyticsUiState(
      preferences = prefs,
      snapshot = snapshot,
      aiInsight = sim.aiInsight,
      isGeneratingAi = sim.isGeneratingAi,
      goals = goals,
      selectedGoalId = resolvedGoal?.id,
      expenseCutMinor = sim.expenseCutMinor,
      extraIncomeMinor = sim.extraIncomeMinor,
      whatIfResult = whatIf,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = AnalyticsUiState(),
  )

  fun refreshAiInsight() {
    val state = uiState.value
    if (state.isGeneratingAi) return
    simState.update { it.copy(isGeneratingAi = true) }
    viewModelScope.launch {
      val result = advisor.generateInsight(
        snapshot = state.snapshot,
        baseCurrencyCode = state.preferences.baseCurrencyCode,
        isRussian = state.preferences.languageTag == "ru",
      )
      simState.update { it.copy(aiInsight = result, isGeneratingAi = false) }
    }
  }

  fun selectGoal(goalId: Long) {
    simState.update { it.copy(selectedGoalId = goalId) }
  }

  fun updateExpenseCut(minor: Long) {
    simState.update { it.copy(expenseCutMinor = minor) }
  }

  fun updateExtraIncome(minor: Long) {
    simState.update { it.copy(extraIncomeMinor = minor) }
  }

  override fun onCleared() {
    advisor.close()
    super.onCleared()
  }
}
