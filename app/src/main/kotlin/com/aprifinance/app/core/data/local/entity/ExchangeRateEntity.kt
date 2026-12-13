package com.aprifinance.app.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "exchange_rates")
data class ExchangeRateEntity(
  @PrimaryKey val currencyCode: String,
  val ratePerUsd: Double,
  val updatedAt: Long = System.currentTimeMillis(),
)
