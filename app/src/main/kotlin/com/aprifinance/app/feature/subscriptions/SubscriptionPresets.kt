package com.aprifinance.app.feature.subscriptions

import com.aprifinance.app.core.model.RecurrencePeriod

data class SubscriptionPreset(
  val title: String,
  val iconKey: String,
  val colorHex: Long,
  val defaultPeriod: RecurrencePeriod = RecurrencePeriod.MONTHLY,
)

object SubscriptionPresets {
  val all: List<SubscriptionPreset> = listOf(
    SubscriptionPreset("Netflix", "entertainment", 0xFFE50914L),
    SubscriptionPreset("YouTube Premium", "subscriptions", 0xFFFF0000L),
    SubscriptionPreset("Spotify", "entertainment", 0xFF1DB954L),
    SubscriptionPreset("iCloud+", "freelance", 0xFF2563EBL),
    SubscriptionPreset("Telegram Premium", "subscriptions", 0xFF229ED9L),
    SubscriptionPreset("ChatGPT Plus", "freelance", 0xFF10A37FL),
    SubscriptionPreset("Яндекс Плюс", "subscriptions", 0xFFFC3F1DL),
    SubscriptionPreset("Интернет / Связь", "housing", 0xFF0EA5E9L),
    SubscriptionPreset("Спортзал", "health", 0xFFD45A1AL),
  )
}
