package com.aprifinance.app.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.aprifinance.app.core.model.AccountType

@Entity(tableName = "accounts")
data class AccountEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val type: AccountType,
  val currencyCode: String,
  val balanceMinor: Long,
  val includeInSafeToSpend: Boolean = true,
  val colorHex: Long = 0xFFC85A17,
  val iconKey: String = "card",
  val createdAt: Long = System.currentTimeMillis(),
)
