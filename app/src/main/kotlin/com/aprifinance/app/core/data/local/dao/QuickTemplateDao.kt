package com.aprifinance.app.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aprifinance.app.core.data.local.entity.QuickTemplateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QuickTemplateDao {
  @Query("SELECT * FROM quick_templates ORDER BY usageCount DESC, id DESC LIMIT 12")
  fun observeTopTemplates(): Flow<List<QuickTemplateEntity>>

  @Query("SELECT * FROM quick_templates")
  suspend fun getAll(): List<QuickTemplateEntity>

  @Query("DELETE FROM quick_templates")
  suspend fun deleteAll()

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(template: QuickTemplateEntity): Long

  @Query("UPDATE quick_templates SET usageCount = usageCount + 1 WHERE id = :id")
  suspend fun incrementUsage(id: Long)
}
