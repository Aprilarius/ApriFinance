package com.aprifinance.app.core.model

enum class AccountType {
  CARD,
  CASH,
  SAVINGS,
}

enum class TransactionType {
  EXPENSE,
  INCOME,
  TRANSFER,
}

enum class TransactionSource {
  MANUAL,
  RECEIPT,
  PUSH,
  IMPORT,
}

enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

enum class RecurrencePeriod {
  DAILY,
  WEEKLY,
  MONTHLY,
  QUARTERLY,
  YEARLY,
}

enum class PendingCaptureStatus {
  PENDING,
  CONFIRMED,
  IGNORED,
}
