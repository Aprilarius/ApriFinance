package com.aprifinance.app.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aprifinance.app.core.data.local.entity.PendingCaptureEntity
import com.aprifinance.app.core.model.PendingCaptureStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingCaptureDao {
  @Query("SELECT * FROM pending_captures WHERE status = 'PENDING' ORDER BY detectedAt DESC, id DESC")
  fun observePending(): Flow<List<PendingCaptureEntity>>

  @Query("SELECT COUNT(*) FROM pending_captures WHERE status = 'PENDING'")
  fun observePendingCount(): Flow<Int>

  @Query("SELECT EXISTS(SELECT 1 FROM pending_captures WHERE dedupHash = :hash AND dedupHash != '')")
  suspend fun existsByDedupHash(hash: String): Boolean

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: PendingCaptureEntity): Long

  @Query("UPDATE pending_captures SET status = :status WHERE id = :id")
  suspend fun updateStatus(id: Long, status: PendingCaptureStatus)

  @Query("DELETE FROM pending_captures")
  suspend fun deleteAll()
}
