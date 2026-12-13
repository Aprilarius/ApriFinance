package com.aprifinance.app.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aprifinance.app.core.data.local.entity.RecurringRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringRuleDao {
  @Query("SELECT * FROM recurring_rules WHERE isActive = 1 ORDER BY nextDueEpochDay ASC, id ASC")
  fun observeActiveRules(): Flow<List<RecurringRuleEntity>>

  @Query("SELECT * FROM recurring_rules ORDER BY isActive DESC, nextDueEpochDay ASC, id ASC")
  fun observeAllRules(): Flow<List<RecurringRuleEntity>>

  @Query("SELECT * FROM recurring_rules WHERE isActive = 1 ORDER BY nextDueEpochDay ASC, id ASC")
  suspend fun getActiveRules(): List<RecurringRuleEntity>

  @Query("SELECT * FROM recurring_rules WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): RecurringRuleEntity?

  @Query("SELECT * FROM recurring_rules")
  suspend fun getAll(): List<RecurringRuleEntity>

  @Query("UPDATE recurring_rules SET lastNotifiedDueDay = :dueDay, lastNotifiedOffsetDays = :offsetDays WHERE id = :id")
  suspend fun updateNotificationState(id: Long, dueDay: Long, offsetDays: Int)

  @Query("DELETE FROM recurring_rules")
  suspend fun deleteAll()

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(rule: RecurringRuleEntity): Long

  @Update
  suspend fun update(rule: RecurringRuleEntity)

  @Delete
  suspend fun delete(rule: RecurringRuleEntity)
}
