package com.aprifinance.app.feature.split

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aprifinance.app.core.data.local.entity.SplitExpenseEntity
import com.aprifinance.app.core.data.local.entity.SplitGroupEntity
import com.aprifinance.app.core.data.local.entity.SplitMemberEntity
import com.aprifinance.app.core.data.preferences.UserPreferences
import com.aprifinance.app.core.data.preferences.UserPreferencesRepository
import com.aprifinance.app.core.data.repository.FinanceRepository
import com.aprifinance.app.core.domain.CalculatorEngine
import com.aprifinance.app.core.domain.MemberBalance
import com.aprifinance.app.core.domain.SettlementTransfer
import com.aprifinance.app.core.domain.SplitSettlementEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SplitUiState(
  val preferences: UserPreferences = UserPreferences(),
  val groups: List<SplitGroupEntity> = emptyList(),
  val selectedGroup: SplitGroupEntity? = null,
  val members: List<SplitMemberEntity> = emptyList(),
  val expenses: List<SplitExpenseEntity> = emptyList(),
  val balances: List<MemberBalance> = emptyList(),
  val transfers: List<SettlementTransfer> = emptyList(),
  val totalGroupSpentMinor: Long = 0L,
)

@OptIn(ExperimentalCoroutinesApi::class)
class SplitViewModel(
  private val financeRepository: FinanceRepository,
  preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

  private val selectedGroupId = MutableStateFlow<Long?>(null)

  private val selectedMembersFlow = selectedGroupId.flatMapLatest { id ->
    if (id == null) flowOf(emptyList()) else financeRepository.observeSplitMembers(id)
  }

  private val selectedExpensesFlow = selectedGroupId.flatMapLatest { id ->
    if (id == null) flowOf(emptyList()) else financeRepository.observeSplitExpenses(id)
  }

  val uiState: StateFlow<SplitUiState> = combine(
    preferencesRepository.userPreferences,
    financeRepository.observeSplitGroups(),
    selectedGroupId,
    selectedMembersFlow,
    selectedExpensesFlow,
  ) { prefs, groups, selId, members, expenses ->
    val resolvedGroup = groups.firstOrNull { it.id == selId } ?: groups.firstOrNull()
    if (resolvedGroup != null && selId != resolvedGroup.id) {
      selectedGroupId.value = resolvedGroup.id
    }
    val balances = SplitSettlementEngine.calculateBalances(members, expenses)
    val transfers = SplitSettlementEngine.minimizeTransfers(balances)
    val totalSpent = expenses.sumOf { it.totalMinor }

    SplitUiState(
      preferences = prefs,
      groups = groups,
      selectedGroup = resolvedGroup,
      members = members,
      expenses = expenses,
      balances = balances,
      transfers = transfers,
      totalGroupSpentMinor = totalSpent,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = SplitUiState(),
  )

  fun selectGroup(groupId: Long) {
    selectedGroupId.value = groupId
  }

  fun createGroup(name: String, currencyCode: String, membersCsv: String) {
    val names = membersCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
    if (name.isBlank() || names.isEmpty()) return
    viewModelScope.launch {
      val id = financeRepository.createSplitGroup(name, currencyCode, names)
      if (id > 0L) selectedGroupId.value = id
    }
  }

  fun addMember(name: String) {
    val group = uiState.value.selectedGroup ?: return
    if (name.isBlank()) return
    viewModelScope.launch {
      financeRepository.addSplitMember(group.id, name)
    }
  }

  fun addExpense(
    title: String,
    amountInput: String,
    paidByMemberId: Long,
    participantIds: List<Long>,
    customShares: Map<Long, Long>? = null,
  ) {
    val group = uiState.value.selectedGroup ?: return
    val totalMinor = CalculatorEngine.evaluateToMinorUnits(amountInput) ?: return
    if (title.isBlank() || totalMinor <= 0L) return

    val shares = if (!customShares.isNullOrEmpty()) {
      customShares.filterValues { it > 0L }
    } else {
      val targetIds = participantIds.ifEmpty { uiState.value.members.map { it.id } }
      SplitSettlementEngine.splitEquallyMinor(totalMinor, targetIds)
    }
    if (shares.isEmpty()) return

    viewModelScope.launch {
      financeRepository.addSplitExpense(
        groupId = group.id,
        title = title,
        totalMinor = totalMinor,
        paidByMemberId = paidByMemberId,
        shares = shares,
      )
    }
  }

  fun settleTransfer(transfer: SettlementTransfer, settlementTitle: String) {
    val group = uiState.value.selectedGroup ?: return
    viewModelScope.launch {
      financeRepository.recordSplitSettlement(
        groupId = group.id,
        fromMemberId = transfer.fromMemberId,
        toMemberId = transfer.toMemberId,
        amountMinor = transfer.amountMinor,
        title = settlementTitle,
      )
    }
  }

  fun deleteExpense(expense: SplitExpenseEntity) {
    viewModelScope.launch {
      financeRepository.deleteSplitExpense(expense)
    }
  }

  fun deleteGroup(group: SplitGroupEntity) {
    viewModelScope.launch {
      financeRepository.deleteSplitGroup(group)
      if (selectedGroupId.value == group.id) {
        selectedGroupId.value = null
      }
    }
  }

  fun buildShareText(): String {
    val state = uiState.value
    val group = state.selectedGroup ?: return ""
    return SplitSettlementEngine.formatSummaryText(
      groupName = group.name,
      currencyCode = group.currencyCode,
      transfers = state.transfers,
      isRussian = state.preferences.languageTag == "ru",
    )
  }
}
