package com.aprifinance.app.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aprifinance.app.core.data.local.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
  @Query("SELECT * FROM categories ORDER BY id ASC")
  fun observeAll(): Flow<List<CategoryEntity>>

  @Query("SELECT COUNT(*) FROM categories")
  suspend fun count(): Int

  @Query("SELECT * FROM categories ORDER BY id ASC")
  suspend fun getAll(): List<CategoryEntity>

  @Query("DELETE FROM categories")
  suspend fun deleteAll()

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(categories: List<CategoryEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(category: CategoryEntity): Long

  @Update
  suspend fun update(category: CategoryEntity)

  @Delete
  suspend fun delete(category: CategoryEntity)
}
