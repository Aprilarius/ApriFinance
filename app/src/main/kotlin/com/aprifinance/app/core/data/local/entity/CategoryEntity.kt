package com.aprifinance.app.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.aprifinance.app.core.model.TransactionType

@Entity(tableName = "categories")
data class CategoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val nameEn: String,
  val nameRu: String,
  val type: TransactionType,
  val iconKey: String,
  val colorHex: Long,
  val monthlyBudgetMinor: Long = 0L,
  val isSystem: Boolean = true,
) {
  fun displayName(isRussian: Boolean): String = if (isRussian) nameRu else nameEn
}
