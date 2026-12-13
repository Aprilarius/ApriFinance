package com.aprifinance.app.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aprifinance.app.core.data.local.entity.SplitExpenseEntity
import com.aprifinance.app.core.data.local.entity.SplitGroupEntity
import com.aprifinance.app.core.data.local.entity.SplitMemberEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SplitDao {
  @Query("SELECT * FROM split_groups ORDER BY createdAt DESC")
  fun observeGroups(): Flow<List<SplitGroupEntity>>

  @Query("SELECT * FROM split_groups")
  suspend fun getAllGroups(): List<SplitGroupEntity>

  @Query("SELECT * FROM split_members")
  suspend fun getAllMembers(): List<SplitMemberEntity>

  @Query("SELECT * FROM split_expenses")
  suspend fun getAllExpenses(): List<SplitExpenseEntity>

  @Query("DELETE FROM split_expenses")
  suspend fun deleteAllExpenses()

  @Query("DELETE FROM split_members")
  suspend fun deleteAllMembers()

  @Query("DELETE FROM split_groups")
  suspend fun deleteAllGroups()

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertGroup(group: SplitGroupEntity): Long

  @Delete
  suspend fun deleteGroup(group: SplitGroupEntity)

  @Query("SELECT * FROM split_members WHERE groupId = :groupId ORDER BY id ASC")
  fun observeMembers(groupId: Long): Flow<List<SplitMemberEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMembers(members: List<SplitMemberEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMember(member: SplitMemberEntity): Long

  @Query("SELECT * FROM split_expenses WHERE groupId = :groupId ORDER BY timestamp DESC, id DESC")
  fun observeExpenses(groupId: Long): Flow<List<SplitExpenseEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertExpense(expense: SplitExpenseEntity): Long

  @Delete
  suspend fun deleteExpense(expense: SplitExpenseEntity)

  @Query("DELETE FROM split_members WHERE groupId = :groupId")
  suspend fun deleteMembersByGroup(groupId: Long)

  @Query("DELETE FROM split_expenses WHERE groupId = :groupId")
  suspend fun deleteExpensesByGroup(groupId: Long)
}
