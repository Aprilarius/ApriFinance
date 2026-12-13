package com.aprifinance.app.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "savings_goals")
data class GoalEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val targetAmountMinor: Long,
  val currentAmountMinor: Long = 0L,
  val currencyCode: String,
  val deadlineEpochDay: Long? = null,
  val iconKey: String = "savings",
  val colorHex: Long = 0xFF2563EB,
  val roundUpStepMinor: Long = 0L,
  val incomePercentRule: Int = 0,
  val monthlyTargetReserveMinor: Long = 0L,
  val isArchived: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)
