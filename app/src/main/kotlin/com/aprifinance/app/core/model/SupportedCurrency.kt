package com.aprifinance.app.core.model

enum class SupportedCurrency(
  val code: String,
  val symbol: String,
  val displayNameEn: String,
  val displayNameRu: String,
  val minorUnits: Int = 2,
) {
  AZN("AZN", "₼", "Azerbaijani Manat", "Азербайджанский манат"),
  RUB("RUB", "₽", "Russian Ruble", "Российский рубль"),
  USD("USD", "$", "US Dollar", "Доллар США"),
  EUR("EUR", "€", "Euro", "Евро"),
  TRY("TRY", "₺", "Turkish Lira", "Турецкая лира"),
  GBP("GBP", "£", "British Pound", "Фунт стерлингов"),
  KZT("KZT", "₸", "Kazakhstani Tenge", "Казахстанский тенге"),
  UAH("UAH", "₴", "Ukrainian Hryvnia", "Украинская гривна");

  fun displayName(isRussian: Boolean): String = if (isRussian) displayNameRu else displayNameEn

  companion object {
    fun fromCode(code: String): SupportedCurrency =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: USD
  }
}
