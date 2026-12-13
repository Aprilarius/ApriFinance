package com.aprifinance.app.core.domain

import com.aprifinance.app.core.data.local.entity.SplitExpenseEntity
import com.aprifinance.app.core.data.local.entity.SplitMemberEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class SplitSettlementEngineTest {
  @Test
  fun splitsEquallyWithExactSum() {
    val shares = SplitSettlementEngine.splitEquallyMinor(1000L, listOf(1L, 2L, 3L))
    assertEquals(334L, shares[1L])
    assertEquals(333L, shares[2L])
    assertEquals(333L, shares[3L])
    assertEquals(1000L, shares.values.sum())
  }

  @Test
  fun minimizesSettlementTransfers() {
    val members = listOf(
      SplitMemberEntity(id = 1L, groupId = 1L, name = "Me", isMe = true),
      SplitMemberEntity(id = 2L, groupId = 1L, name = "Alex"),
      SplitMemberEntity(id = 3L, groupId = 1L, name = "Sam"),
    )
    val shares = SplitSettlementEngine.splitEquallyMinor(9000L, listOf(1L, 2L, 3L))
    val expenses = listOf(
      SplitExpenseEntity(
        id = 1L,
        groupId = 1L,
        title = "Dinner",
        totalMinor = 9000L,
        paidByMemberId = 1L,
        sharesEncoded = SplitSettlementEngine.encodeShares(shares),
      ),
    )

    val balances = SplitSettlementEngine.calculateBalances(members, expenses)
    val transfers = SplitSettlementEngine.minimizeTransfers(balances)

    assertEquals(2, transfers.size)
    assertEquals(3000L, transfers[0].amountMinor)
    assertEquals(1L, transfers[0].toMemberId)
    assertEquals(3000L, transfers[1].amountMinor)
    assertEquals(1L, transfers[1].toMemberId)
  }
}
