package com.aprifinance.app.core.domain

import com.aprifinance.app.core.data.local.entity.SplitExpenseEntity
import com.aprifinance.app.core.data.local.entity.SplitMemberEntity
import com.aprifinance.app.core.model.CurrencyFormatter
import kotlin.math.min

data class MemberBalance(
  val memberId: Long,
  val memberName: String,
  val netBalanceMinor: Long,
)

data class SettlementTransfer(
  val fromMemberId: Long,
  val fromName: String,
  val toMemberId: Long,
  val toName: String,
  val amountMinor: Long,
)

object SplitSettlementEngine {
  fun encodeShares(shares: Map<Long, Long>): String =
    shares.entries.joinToString(";") { "${it.key}:${it.value}" }

  fun decodeShares(encoded: String): Map<Long, Long> {
    if (encoded.isBlank()) return emptyMap()
    val result = mutableMapOf<Long, Long>()
    encoded.split(";").forEach { pair ->
      val parts = pair.split(":")
      if (parts.size == 2) {
        val id = parts[0].toLongOrNull()
        val amount = parts[1].toLongOrNull()
        if (id != null && amount != null) {
          result[id] = amount
        }
      }
    }
    return result
  }

  /**
   * Splits totalMinor equally among memberIds, distributing remainder minor units
   * to the first members so the sum of shares equals totalMinor exactly.
   */
  fun splitEquallyMinor(totalMinor: Long, memberIds: List<Long>): Map<Long, Long> {
    if (memberIds.isEmpty() || totalMinor <= 0L) return emptyMap()
    val count = memberIds.size.toLong()
    val baseShare = totalMinor / count
    val remainder = (totalMinor % count).toInt()
    val map = LinkedHashMap<Long, Long>(memberIds.size)
    memberIds.forEachIndexed { index, id ->
      map[id] = baseShare + if (index < remainder) 1L else 0L
    }
    return map
  }

  fun calculateBalances(
    members: List<SplitMemberEntity>,
    expenses: List<SplitExpenseEntity>,
  ): List<MemberBalance> {
    val netMap = members.associate { it.id to 0L }.toMutableMap()
    for (expense in expenses) {
      if (expense.isSettled) continue
      netMap[expense.paidByMemberId] = (netMap[expense.paidByMemberId] ?: 0L) + expense.totalMinor
      val shares = decodeShares(expense.sharesEncoded)
      for ((memberId, shareMinor) in shares) {
        netMap[memberId] = (netMap[memberId] ?: 0L) - shareMinor
      }
    }
    return members.map { member ->
      MemberBalance(
        memberId = member.id,
        memberName = member.name,
        netBalanceMinor = netMap[member.id] ?: 0L,
      )
    }
  }

  /**
   * Greedy minimal-transfer settlement algorithm.
   */
  fun minimizeTransfers(balances: List<MemberBalance>): List<SettlementTransfer> {
    val debtors = balances
      .filter { it.netBalanceMinor < 0L }
      .map { it.copy(netBalanceMinor = -it.netBalanceMinor) }
      .sortedByDescending { it.netBalanceMinor }
      .toMutableList()

    val creditors = balances
      .filter { it.netBalanceMinor > 0L }
      .sortedByDescending { it.netBalanceMinor }
      .toMutableList()

    val transfers = mutableListOf<SettlementTransfer>()
    var dIdx = 0
    var cIdx = 0

    while (dIdx < debtors.size && cIdx < creditors.size) {
      val debtor = debtors[dIdx]
      val creditor = creditors[cIdx]
      val transferAmount = min(debtor.netBalanceMinor, creditor.netBalanceMinor)

      if (transferAmount > 0L) {
        transfers.add(
          SettlementTransfer(
            fromMemberId = debtor.memberId,
            fromName = debtor.memberName,
            toMemberId = creditor.memberId,
            toName = creditor.memberName,
            amountMinor = transferAmount,
          ),
        )
      }

      val remDebt = debtor.netBalanceMinor - transferAmount
      val remCred = creditor.netBalanceMinor - transferAmount
      debtors[dIdx] = debtor.copy(netBalanceMinor = remDebt)
      creditors[cIdx] = creditor.copy(netBalanceMinor = remCred)

      if (remDebt == 0L) dIdx++
      if (remCred == 0L) cIdx++
    }

    return transfers
  }

  fun formatSummaryText(
    groupName: String,
    currencyCode: String,
    transfers: List<SettlementTransfer>,
    isRussian: Boolean,
  ): String {
    if (transfers.isEmpty()) {
      return if (isRussian) {
        "ApriFinance · $groupName: все расчёты закрыты."
      } else {
        "ApriFinance · $groupName: all settled."
      }
    }
    val header = if (isRussian) {
      "ApriFinance · $groupName — взаиморасчёты:"
    } else {
      "ApriFinance · $groupName — settlements:"
    }
    val lines = transfers.map { t ->
      val amt = CurrencyFormatter.formatMinor(t.amountMinor, currencyCode)
      if (isRussian) {
        "• ${t.fromName} → ${t.toName}: $amt"
      } else {
        "• ${t.fromName} → ${t.toName}: $amt"
      }
    }
    return (listOf(header) + lines).joinToString("\n")
  }
}
