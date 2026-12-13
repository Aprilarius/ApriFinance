package com.aprifinance.app.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aprifinance.app.core.data.local.entity.ExchangeRateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExchangeRateDao {
  @Query("SELECT * FROM exchange_rates")
  fun observeAll(): Flow<List<ExchangeRateEntity>>

  @Query("SELECT * FROM exchange_rates")
  suspend fun getAll(): List<ExchangeRateEntity>

  @Query("SELECT COUNT(*) FROM exchange_rates")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(rates: List<ExchangeRateEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(rate: ExchangeRateEntity)
}
