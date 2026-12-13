package com.aprifinance.app.feature.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aprifinance.app.core.data.local.entity.AccountEntity
import com.aprifinance.app.core.data.local.entity.CategoryEntity
import com.aprifinance.app.core.data.local.entity.TransactionEntity
import com.aprifinance.app.core.data.preferences.UserPreferences
import com.aprifinance.app.core.data.preferences.UserPreferencesRepository
import com.aprifinance.app.core.data.repository.FinanceRepository
import com.aprifinance.app.core.model.TransactionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TransactionsUiState(
  val query: String = "",
  val selectedType: TransactionType? = null,
  val transactions: List<TransactionEntity> = emptyList(),
  val accounts: List<AccountEntity> = emptyList(),
  val categories: Map<Long, CategoryEntity> = emptyMap(),
  val preferences: UserPreferences = UserPreferences(),
)

class TransactionsViewModel(
  private val financeRepository: FinanceRepository,
  preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  private val searchQuery = MutableStateFlow("")
  private val typeFilter = MutableStateFlow<TransactionType?>(null)

  val uiState: StateFlow<TransactionsUiState> = combine(
    searchQuery,
    typeFilter,
    financeRepository.observeTransactions(),
    financeRepository.observeAccounts(),
    financeRepository.observeCategories(),
    preferencesRepository.userPreferences,
  ) { values ->
    val query = values[0] as String
    val filter = values[1] as TransactionType?
    @Suppress("UNCHECKED_CAST")
    val allTx = values[2] as List<TransactionEntity>
    @Suppress("UNCHECKED_CAST")
    val accounts = values[3] as List<AccountEntity>
    @Suppress("UNCHECKED_CAST")
    val categories = values[4] as List<CategoryEntity>
    val prefs = values[5] as UserPreferences

    val categoryMap = categories.associateBy { it.id }
    val isRussian = prefs.languageTag == "ru"

    val filtered = allTx.filter { tx ->
      val matchesType = filter == null || tx.type == filter
      val categoryName = tx.categoryId?.let { categoryMap[it]?.displayName(isRussian) }.orEmpty()
      val matchesQuery = query.isBlank() ||
        tx.merchant.contains(query, ignoreCase = true) ||
        tx.note.contains(query, ignoreCase = true) ||
        categoryName.contains(query, ignoreCase = true)
      matchesType && matchesQuery
    }

    TransactionsUiState(
      query = query,
      selectedType = filter,
      transactions = filtered,
      accounts = accounts,
      categories = categoryMap,
      preferences = prefs,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = TransactionsUiState(),
  )

  fun updateQuery(query: String) {
    searchQuery.value = query
  }

  fun selectType(type: TransactionType?) {
    typeFilter.value = type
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

  fun deleteTransaction(transaction: TransactionEntity) {
    viewModelScope.launch {
      financeRepository.deleteTransaction(transaction)
    }
  }
}
