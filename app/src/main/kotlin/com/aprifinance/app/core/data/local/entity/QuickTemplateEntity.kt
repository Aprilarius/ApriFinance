package com.aprifinance.app.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.aprifinance.app.core.model.TransactionType

@Entity(tableName = "quick_templates")
data class QuickTemplateEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val type: TransactionType,
  val amountMinor: Long,
  val currencyCode: String,
  val accountId: Long,
  val categoryId: Long?,
  val iconKey: String,
  val usageCount: Int = 1,
)
