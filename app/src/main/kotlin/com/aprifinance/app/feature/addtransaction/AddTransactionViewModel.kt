package com.aprifinance.app.feature.addtransaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aprifinance.app.core.data.local.entity.AccountEntity
import com.aprifinance.app.core.data.local.entity.CategoryEntity
import com.aprifinance.app.core.data.preferences.UserPreferences
import com.aprifinance.app.core.data.preferences.UserPreferencesRepository
import com.aprifinance.app.core.data.repository.FinanceRepository
import com.aprifinance.app.core.domain.CalculatorEngine
import com.aprifinance.app.core.model.TransactionSource
import com.aprifinance.app.core.model.TransactionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddTransactionDraft(
  val type: TransactionType = TransactionType.EXPENSE,
  val expression: String = "",
  val selectedAccountId: Long? = null,
  val targetAccountId: Long? = null,
  val selectedCategoryId: Long? = null,
  val merchant: String = "",
  val saveAsTemplate: Boolean = false,
)

data class AddTransactionUiState(
  val draft: AddTransactionDraft = AddTransactionDraft(),
  val evaluatedMinor: Long? = null,
  val evaluatedDisplay: String = "0",
  val accounts: List<AccountEntity> = emptyList(),
  val categories: List<CategoryEntity> = emptyList(),
  val preferences: UserPreferences = UserPreferences(),
)

class AddTransactionViewModel(
  private val financeRepository: FinanceRepository,
  preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  private val draft = MutableStateFlow(AddTransactionDraft())

  val uiState: StateFlow<AddTransactionUiState> = combine(
    draft,
    financeRepository.observeAccounts(),
    financeRepository.observeCategories(),
    preferencesRepository.userPreferences,
  ) { currentDraft, accounts, categories, prefs ->
    val resolvedAccountId = currentDraft.selectedAccountId ?: accounts.firstOrNull()?.id
    val resolvedTargetId = currentDraft.targetAccountId
      ?: accounts.firstOrNull { it.id != resolvedAccountId }?.id
    val filteredCategories = categories.filter { it.type == currentDraft.type }
    val resolvedCategoryId = if (
      currentDraft.selectedCategoryId != null &&
      filteredCategories.any { it.id == currentDraft.selectedCategoryId }
    ) {
      currentDraft.selectedCategoryId
    } else {
      filteredCategories.firstOrNull()?.id
    }

    val minor = CalculatorEngine.evaluateToMinorUnits(currentDraft.expression)
    val display = CalculatorEngine.evaluateToDisplay(currentDraft.expression) ?: "0"

    AddTransactionUiState(
      draft = currentDraft.copy(
        selectedAccountId = resolvedAccountId,
        targetAccountId = resolvedTargetId,
        selectedCategoryId = resolvedCategoryId,
      ),
      evaluatedMinor = minor,
      evaluatedDisplay = display,
      accounts = accounts,
      categories = filteredCategories,
      preferences = prefs,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = AddTransactionUiState(),
  )

  fun setType(type: TransactionType) {
    draft.update { it.copy(type = type, selectedCategoryId = null) }
  }

  fun selectAccount(accountId: Long) {
    draft.update { it.copy(selectedAccountId = accountId) }
  }

  fun selectTargetAccount(accountId: Long) {
    draft.update { it.copy(targetAccountId = accountId) }
  }

  fun selectCategory(categoryId: Long) {
    draft.update { it.copy(selectedCategoryId = categoryId) }
  }

  fun updateMerchant(merchant: String) {
    draft.update { it.copy(merchant = merchant) }
  }

  fun toggleSaveAsTemplate() {
    draft.update { it.copy(saveAsTemplate = !it.saveAsTemplate) }
  }

  fun appendKey(key: String) {
    draft.update { current ->
      val expr = current.expression
      val ops = setOf('+', '-', '×', '÷', '*', '/')
      val next = when {
        key == "." && expr.isEmpty() -> "0."
        key == "." && expr.takeLastWhile { it.isDigit() || it == '.' }.contains('.') -> expr
        key.length == 1 && key[0] in ops && expr.isEmpty() -> expr
        key.length == 1 && key[0] in ops && expr.last() in ops -> expr.dropLast(1) + key
        else -> expr + key
      }
      current.copy(expression = next)
    }
  }

  fun backspace() {
    draft.update { it.copy(expression = it.expression.dropLast(1)) }
  }

  fun clearExpression() {
    draft.update { it.copy(expression = "") }
  }

  fun evaluateInPlace() {
    val display = CalculatorEngine.evaluateToDisplay(draft.value.expression) ?: return
    draft.update { it.copy(expression = display) }
  }

  fun save(onSaved: () -> Unit) {
    val state = uiState.value
    val amountMinor = state.evaluatedMinor ?: return
    if (amountMinor <= 0L) return
    val accountId = state.draft.selectedAccountId ?: return
    if (state.draft.type == TransactionType.TRANSFER &&
      (state.draft.targetAccountId == null || state.draft.targetAccountId == accountId)
    ) {
      return
    }
    val category = state.categories.firstOrNull { it.id == state.draft.selectedCategoryId }

    viewModelScope.launch {
      financeRepository.addTransaction(
        accountId = accountId,
        targetAccountId = state.draft.targetAccountId,
        categoryId = state.draft.selectedCategoryId,
        type = state.draft.type,
        amountMinor = amountMinor,
        baseCurrencyCode = state.preferences.baseCurrencyCode,
        merchant = state.draft.merchant,
        source = TransactionSource.MANUAL,
        saveAsTemplate = state.draft.saveAsTemplate,
        templateTitle = state.draft.merchant.ifBlank {
          category?.displayName(state.preferences.languageTag == "ru") ?: ""
        },
        templateIconKey = category?.iconKey ?: "other",
      )
      draft.value = AddTransactionDraft()
      onSaved()
    }
  }
}
