package com.aprifinance.app.feature.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aprifinance.app.core.data.local.entity.AccountEntity
import com.aprifinance.app.core.data.local.entity.CategoryEntity
import com.aprifinance.app.core.data.local.entity.SplitGroupEntity
import com.aprifinance.app.core.data.preferences.UserPreferences
import com.aprifinance.app.core.data.preferences.UserPreferencesRepository
import com.aprifinance.app.core.data.repository.FinanceRepository
import com.aprifinance.app.core.domain.CalculatorEngine
import com.aprifinance.app.core.domain.ParsedReceiptLine
import com.aprifinance.app.core.domain.ReceiptParser
import com.aprifinance.app.core.domain.SplitSettlementEngine
import com.aprifinance.app.core.model.TransactionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditableReceiptItem(
  val id: Long,
  val name: String,
  val totalMinor: Long,
  val categoryId: Long?,
)

data class ReceiptScannerUiState(
  val isReviewing: Boolean = false,
  val isProcessing: Boolean = false,
  val merchant: String = "",
  val items: List<EditableReceiptItem> = emptyList(),
  val selectedAccountId: Long? = null,
  val accounts: List<AccountEntity> = emptyList(),
  val expenseCategories: List<CategoryEntity> = emptyList(),
  val splitGroups: List<SplitGroupEntity> = emptyList(),
  val preferences: UserPreferences = UserPreferences(),
) {
  val totalMinor: Long get() = items.sumOf { it.totalMinor }
}

class ReceiptScannerViewModel(
  private val financeRepository: FinanceRepository,
  preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  private data class DraftState(
    val isReviewing: Boolean = false,
    val isProcessing: Boolean = false,
    val merchant: String = "",
    val items: List<EditableReceiptItem> = emptyList(),
    val selectedAccountId: Long? = null,
  )

  private val draft = MutableStateFlow(DraftState())

  val uiState: StateFlow<ReceiptScannerUiState> = combine(
    draft,
    financeRepository.observeAccounts(),
    financeRepository.observeCategories(),
    financeRepository.observeSplitGroups(),
    preferencesRepository.userPreferences,
  ) { current, accounts, categories, splitGroups, prefs ->
    val expenseCats = categories.filter { it.type == TransactionType.EXPENSE }
    val resolvedAccount = current.selectedAccountId ?: accounts.firstOrNull()?.id
    ReceiptScannerUiState(
      isReviewing = current.isReviewing,
      isProcessing = current.isProcessing,
      merchant = current.merchant,
      items = current.items,
      selectedAccountId = resolvedAccount,
      accounts = accounts,
      expenseCategories = expenseCats,
      splitGroups = splitGroups,
      preferences = prefs,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = ReceiptScannerUiState(),
  )

  fun setProcessing(processing: Boolean) {
    draft.update { it.copy(isProcessing = processing) }
  }

  fun onScanResult(ocrText: String, qrValues: List<String>) {
    val qrParsed = qrValues.firstNotNullOfOrNull { ReceiptParser.parseQrCode(it) }
    val ocrParsed = if (ocrText.isNotBlank()) ReceiptParser.parseOcrText(ocrText) else null
    val categories = uiState.value.expenseCategories

    val merchant = ocrParsed?.merchant?.takeIf { it.isNotBlank() } ?: qrParsed?.merchant.orEmpty()
    val parsedLines = when {
      ocrParsed != null && ocrParsed.lines.isNotEmpty() -> ocrParsed.lines
      qrParsed != null -> qrParsed.lines
      else -> emptyList()
    }

    val editable = parsedLines.map { line ->
      val matchedCat = categories.firstOrNull { it.iconKey == line.suggestedCategoryKey }
        ?: categories.firstOrNull()
      EditableReceiptItem(
        id = line.id,
        name = line.name,
        totalMinor = line.totalMinor,
        categoryId = matchedCat?.id,
      )
    }

    draft.update {
      it.copy(
        isReviewing = true,
        isProcessing = false,
        merchant = merchant,
        items = editable,
      )
    }
  }

  fun rescan() {
    draft.update { it.copy(isReviewing = false, isProcessing = false, items = emptyList(), merchant = "") }
  }

  fun updateMerchant(merchant: String) {
    draft.update { it.copy(merchant = merchant) }
  }

  fun selectAccount(accountId: Long) {
    draft.update { it.copy(selectedAccountId = accountId) }
  }

  fun setItemCategory(itemId: Long, categoryId: Long) {
    draft.update { current ->
      current.copy(
        items = current.items.map { item ->
          if (item.id == itemId) item.copy(categoryId = categoryId) else item
        },
      )
    }
  }

  fun removeItem(itemId: Long) {
    draft.update { current ->
      current.copy(items = current.items.filterNot { it.id == itemId })
    }
  }

  fun updateItem(itemId: Long, name: String, priceInput: String) {
    val priceMinor = CalculatorEngine.evaluateToMinorUnits(priceInput) ?: return
    if (name.isBlank() || priceMinor <= 0L) return
    draft.update { current ->
      current.copy(
        items = current.items.map { item ->
          if (item.id == itemId) {
            item.copy(name = name.trim(), totalMinor = priceMinor)
          } else {
            item
          }
        },
      )
    }
  }

  fun addManualItem(name: String, priceInput: String) {
    val priceMinor = CalculatorEngine.evaluateToMinorUnits(priceInput) ?: return
    if (name.isBlank() || priceMinor <= 0L) return
    val defaultCatId = uiState.value.expenseCategories.firstOrNull()?.id
    draft.update { current ->
      val nextId = (current.items.maxOfOrNull { it.id } ?: 0L) + 1L
      current.copy(
        items = current.items + EditableReceiptItem(
          id = nextId,
          name = name.trim(),
          totalMinor = priceMinor,
          categoryId = defaultCatId,
        ),
      )
    }
  }

  fun saveAsExpense(onSaved: () -> Unit) {
    val state = uiState.value
    val accountId = state.selectedAccountId ?: return
    if (state.items.isEmpty() || state.totalMinor <= 0L) return

    val pairs = state.items.map { item ->
      ParsedReceiptLine(
        id = item.id,
        name = item.name,
        totalMinor = item.totalMinor,
      ) to item.categoryId
    }

    viewModelScope.launch {
      financeRepository.addReceiptTransaction(
        accountId = accountId,
        baseCurrencyCode = state.preferences.baseCurrencyCode,
        merchant = state.merchant.ifBlank { "Receipt" },
        lines = pairs,
      )
      rescan()
      onSaved()
    }
  }

  fun sendToSplitGroup(groupId: Long, onSent: () -> Unit) {
    val state = uiState.value
    val totalMinor = state.totalMinor
    if (totalMinor <= 0L) return

    viewModelScope.launch {
      val members = financeRepository.observeSplitMembers(groupId).first()
      if (members.isEmpty()) return@launch
      val payerId = members.firstOrNull { it.isMe }?.id ?: members.first().id
      val shares = SplitSettlementEngine.splitEquallyMinor(
        totalMinor = totalMinor,
        memberIds = members.map { it.id },
      )
      financeRepository.addSplitExpense(
        groupId = groupId,
        title = state.merchant.ifBlank { "Receipt" },
        totalMinor = totalMinor,
        paidByMemberId = payerId,
        shares = shares,
      )
      rescan()
      onSent()
    }
  }
}
