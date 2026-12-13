package com.aprifinance.app.core.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.aprifinance.app.core.model.PendingCaptureStatus
import com.aprifinance.app.core.model.TransactionType

@Entity(
  tableName = "pending_captures",
  indices = [
    Index("status"),
    Index("dedupHash"),
  ],
)
data class PendingCaptureEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val packageName: String,
  val appLabel: String,
  val rawText: String,
  val detectedType: TransactionType,
  val parsedAmountMinor: Long,
  val parsedCurrencyCode: String,
  val parsedMerchant: String,
  val suggestedCategoryKey: String = "other",
  val dedupHash: String,
  val detectedAt: Long = System.currentTimeMillis(),
  val status: PendingCaptureStatus = PendingCaptureStatus.PENDING,
)
