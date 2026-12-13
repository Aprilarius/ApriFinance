package com.aprifinance.app.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aprifinance.app.core.data.local.entity.TransactionEntity
import com.aprifinance.app.core.model.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
  @Query("SELECT * FROM transactions ORDER BY timestamp DESC, id DESC")
  fun observeAll(): Flow<List<TransactionEntity>>

  @Query("SELECT * FROM transactions ORDER BY timestamp DESC, id DESC LIMIT :limit")
  fun observeRecent(limit: Int): Flow<List<TransactionEntity>>

  @Query(
    "SELECT COALESCE(SUM(baseAmountMinor), 0) FROM transactions " +
      "WHERE type = :type AND timestamp >= :startOfDayMillis AND timestamp < :endOfDayMillis",
  )
  fun observeDailyBaseSum(
    type: TransactionType,
    startOfDayMillis: Long,
    endOfDayMillis: Long,
  ): Flow<Long>

  @Query("SELECT EXISTS(SELECT 1 FROM transactions WHERE dedupHash = :hash AND dedupHash != '')")
  suspend fun existsByDedupHash(hash: String): Boolean

  @Query("SELECT * FROM transactions ORDER BY timestamp DESC, id DESC")
  suspend fun getAll(): List<TransactionEntity>

  @Query("DELETE FROM transactions")
  suspend fun deleteAll()

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(transaction: TransactionEntity): Long

  @Update
  suspend fun update(transaction: TransactionEntity)

  @Delete
  suspend fun delete(transaction: TransactionEntity)
}
