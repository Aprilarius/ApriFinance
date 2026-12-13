package com.aprifinance.app.core.data.local

import com.aprifinance.app.core.data.local.entity.CategoryEntity
import com.aprifinance.app.core.data.local.entity.ExchangeRateEntity
import com.aprifinance.app.core.model.TransactionType

object DefaultSeedData {
  val categories: List<CategoryEntity> = listOf(
    CategoryEntity(
      nameEn = "Groceries",
      nameRu = "Продукты",
      type = TransactionType.EXPENSE,
      iconKey = "groceries",
      colorHex = 0xFF16A34A,
    ),
    CategoryEntity(
      nameEn = "Cafes & Dining",
      nameRu = "Кафе и рестораны",
      type = TransactionType.EXPENSE,
      iconKey = "cafe",
      colorHex = 0xFFEA580C,
    ),
    CategoryEntity(
      nameEn = "Transport",
      nameRu = "Транспорт",
      type = TransactionType.EXPENSE,
      iconKey = "transport",
      colorHex = 0xFF0284C7,
    ),
    CategoryEntity(
      nameEn = "Housing & Bills",
      nameRu = "Жильё и ЖКУ",
      type = TransactionType.EXPENSE,
      iconKey = "housing",
      colorHex = 0xFF7C3AED,
    ),
    CategoryEntity(
      nameEn = "Health",
      nameRu = "Здоровье",
      type = TransactionType.EXPENSE,
      iconKey = "health",
      colorHex = 0xFFDC2626,
    ),
    CategoryEntity(
      nameEn = "Shopping",
      nameRu = "Покупки",
      type = TransactionType.EXPENSE,
      iconKey = "shopping",
      colorHex = 0xFFDB2777,
    ),
    CategoryEntity(
      nameEn = "Subscriptions",
      nameRu = "Подписки",
      type = TransactionType.EXPENSE,
      iconKey = "subscriptions",
      colorHex = 0xFF4F46E5,
    ),
    CategoryEntity(
      nameEn = "Entertainment",
      nameRu = "Развлечения",
      type = TransactionType.EXPENSE,
      iconKey = "entertainment",
      colorHex = 0xFFD97706,
    ),
    CategoryEntity(
      nameEn = "Other",
      nameRu = "Другое",
      type = TransactionType.EXPENSE,
      iconKey = "other",
      colorHex = 0xFF64748B,
    ),
    CategoryEntity(
      nameEn = "Salary",
      nameRu = "Зарплата",
      type = TransactionType.INCOME,
      iconKey = "salary",
      colorHex = 0xFF15803D,
    ),
    CategoryEntity(
      nameEn = "Freelance",
      nameRu = "Фриланс",
      type = TransactionType.INCOME,
      iconKey = "freelance",
      colorHex = 0xFF0D9488,
    ),
    CategoryEntity(
      nameEn = "Cashback & Gifts",
      nameRu = "Кэшбэк и подарки",
      type = TransactionType.INCOME,
      iconKey = "gift",
      colorHex = 0xFF2563EB,
    ),
  )

  // Approximate baseline rates per 1 USD (local offline cache, editable later)
  val exchangeRates: List<ExchangeRateEntity> = listOf(
    ExchangeRateEntity(currencyCode = "USD", ratePerUsd = 1.0),
    ExchangeRateEntity(currencyCode = "AZN", ratePerUsd = 1.70),
    ExchangeRateEntity(currencyCode = "EUR", ratePerUsd = 0.92),
    ExchangeRateEntity(currencyCode = "RUB", ratePerUsd = 95.0),
    ExchangeRateEntity(currencyCode = "TRY", ratePerUsd = 34.5),
    ExchangeRateEntity(currencyCode = "GBP", ratePerUsd = 0.79),
    ExchangeRateEntity(currencyCode = "KZT", ratePerUsd = 495.0),
    ExchangeRateEntity(currencyCode = "UAH", ratePerUsd = 41.5),
  )
}
