package com.aprifinance.app.core.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "split_expenses",
  indices = [Index("groupId")],
)
data class SplitExpenseEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val groupId: Long,
  val title: String,
  val totalMinor: Long,
  val paidByMemberId: Long,
  val sharesEncoded: String,
  val timestamp: Long = System.currentTimeMillis(),
  val isSettled: Boolean = false,
)
