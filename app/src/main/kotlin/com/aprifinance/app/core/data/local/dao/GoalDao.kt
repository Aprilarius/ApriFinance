package com.aprifinance.app.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aprifinance.app.core.data.local.entity.GoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {
  @Query("SELECT * FROM savings_goals WHERE isArchived = 0 ORDER BY createdAt ASC")
  fun observeActiveGoals(): Flow<List<GoalEntity>>

  @Query("SELECT * FROM savings_goals WHERE isArchived = 0 ORDER BY createdAt ASC")
  suspend fun getActiveGoals(): List<GoalEntity>

  @Query("SELECT * FROM savings_goals")
  suspend fun getAll(): List<GoalEntity>

  @Query("DELETE FROM savings_goals")
  suspend fun deleteAll()

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(goal: GoalEntity): Long

  @Update
  suspend fun update(goal: GoalEntity)

  @Query("UPDATE savings_goals SET currentAmountMinor = currentAmountMinor + :deltaMinor WHERE id = :goalId")
  suspend fun adjustCurrentAmount(goalId: Long, deltaMinor: Long)

  @Delete
  suspend fun delete(goal: GoalEntity)
}
