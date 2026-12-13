package com.aprifinance.app.feature.onboarding

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aprifinance.app.core.data.preferences.UserPreferencesRepository
import com.aprifinance.app.core.data.repository.FinanceRepository
import com.aprifinance.app.core.domain.CalculatorEngine
import com.aprifinance.app.core.model.SupportedCurrency
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
  val step: Int = 0,
  val languageTag: String = "ru",
  val selectedCurrency: SupportedCurrency = SupportedCurrency.AZN,
  val accountName: String = "",
  val initialBalanceText: String = "",
  val isSubmitting: Boolean = false,
)

class OnboardingViewModel(
  private val financeRepository: FinanceRepository,
  private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(OnboardingUiState())
  val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

  fun selectLanguage(tag: String) {
    _uiState.update { it.copy(languageTag = tag) }
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    viewModelScope.launch {
      preferencesRepository.setLanguageTag(tag)
    }
  }

  fun selectCurrency(currency: SupportedCurrency) {
    _uiState.update { it.copy(selectedCurrency = currency) }
  }

  fun nextStep() {
    _uiState.update { it.copy(step = 1) }
  }

  fun previousStep() {
    _uiState.update { it.copy(step = 0) }
  }

  fun updateAccountName(name: String) {
    _uiState.update { it.copy(accountName = name) }
  }

  fun updateInitialBalance(text: String) {
    _uiState.update { it.copy(initialBalanceText = text) }
  }

  fun finishOnboarding(defaultAccountName: String) {
    val state = _uiState.value
    if (state.isSubmitting) return
    _uiState.update { it.copy(isSubmitting = true) }

    val balanceMinor = CalculatorEngine.evaluateToMinorUnits(state.initialBalanceText) ?: 0L
    viewModelScope.launch {
      financeRepository.completeOnboarding(
        languageTag = state.languageTag,
        baseCurrencyCode = state.selectedCurrency.code,
        initialAccountName = state.accountName.ifBlank { defaultAccountName },
        initialBalanceMinor = balanceMinor,
      )
    }
  }
}
