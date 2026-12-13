package com.aprifinance.app.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.aprifinance.app.core.model.RecurrencePeriod
import com.aprifinance.app.core.model.TransactionType

@Entity(tableName = "recurring_rules")
data class RecurringRuleEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val type: TransactionType,
  val amountMinor: Long,
  val currencyCode: String,
  val accountId: Long,
  val categoryId: Long? = null,
  val periodUnit: RecurrencePeriod,
  val nextDueEpochDay: Long,
  val remindDaysBefore: Int = 1,
  val isActive: Boolean = true,
  val createdAt: Long = System.currentTimeMillis(),
  val reminderMode: String = "DEFAULT",
  val customReminderDaysCsv: String = "7,3,1",
  val iconKey: String = "subscriptions",
  val colorHex: Long = 0xFFD45A1AL,
  val isTrial: Boolean = false,
  val note: String = "",
  val lastNotifiedDueDay: Long = 0L,
  val lastNotifiedOffsetDays: Int = -1,
)
