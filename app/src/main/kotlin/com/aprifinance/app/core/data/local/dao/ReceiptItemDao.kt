package com.aprifinance.app.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aprifinance.app.core.data.local.entity.ReceiptItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReceiptItemDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(items: List<ReceiptItemEntity>)

  @Query("SELECT * FROM receipt_items WHERE transactionId = :txId ORDER BY id ASC")
  fun observeByTransaction(txId: Long): Flow<List<ReceiptItemEntity>>

  @Query("DELETE FROM receipt_items WHERE transactionId = :txId")
  suspend fun deleteByTransaction(txId: Long)

  @Query("DELETE FROM receipt_items")
  suspend fun deleteAll()
}
