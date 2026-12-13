package com.aprifinance.app.core.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "split_members",
  indices = [Index("groupId")],
)
data class SplitMemberEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val groupId: Long,
  val name: String,
  val isMe: Boolean = false,
)
