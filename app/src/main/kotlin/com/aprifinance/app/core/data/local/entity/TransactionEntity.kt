package com.aprifinance.app.core.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.aprifinance.app.core.model.TransactionSource
import com.aprifinance.app.core.model.TransactionType

@Entity(
  tableName = "transactions",
  indices = [
    Index("timestamp"),
    Index("accountId"),
    Index("categoryId"),
  ],
)
data class TransactionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val accountId: Long,
  val targetAccountId: Long? = null,
  val categoryId: Long? = null,
  val type: TransactionType,
  val amountMinor: Long,
  val currencyCode: String,
  val exchangeRateToBase: Double = 1.0,
  val baseAmountMinor: Long,
  val timestamp: Long = System.currentTimeMillis(),
  val merchant: String = "",
  val note: String = "",
  val source: TransactionSource = TransactionSource.MANUAL,
  val dedupHash: String = "",
)
