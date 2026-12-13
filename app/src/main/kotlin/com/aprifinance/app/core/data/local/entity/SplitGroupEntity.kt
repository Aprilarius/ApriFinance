package com.aprifinance.app.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "split_groups")
data class SplitGroupEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val currencyCode: String,
  val createdAt: Long = System.currentTimeMillis(),
)
