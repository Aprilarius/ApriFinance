package com.aprifinance.app.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aprifinance.app.core.data.local.entity.AccountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
  @Query("SELECT * FROM accounts ORDER BY createdAt ASC")
  fun observeAll(): Flow<List<AccountEntity>>

  @Query("SELECT * FROM accounts WHERE id = :id")
  suspend fun getById(id: Long): AccountEntity?

  @Query("SELECT COUNT(*) FROM accounts")
  suspend fun count(): Int

  @Query("SELECT * FROM accounts ORDER BY createdAt ASC")
  suspend fun getAll(): List<AccountEntity>

  @Query("DELETE FROM accounts")
  suspend fun deleteAll()

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(account: AccountEntity): Long

  @Update
  suspend fun update(account: AccountEntity)

  @Delete
  suspend fun delete(account: AccountEntity)

  @Query("UPDATE accounts SET balanceMinor = balanceMinor + :deltaMinor WHERE id = :accountId")
  suspend fun adjustBalance(accountId: Long, deltaMinor: Long)
}
