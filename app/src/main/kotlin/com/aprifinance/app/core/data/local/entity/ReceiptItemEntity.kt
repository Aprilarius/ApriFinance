package com.aprifinance.app.core.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "receipt_items",
  indices = [Index("transactionId")],
)
data class ReceiptItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val transactionId: Long,
  val name: String,
  val quantity: Double = 1.0,
  val totalMinor: Long,
  val categoryId: Long? = null,
)
