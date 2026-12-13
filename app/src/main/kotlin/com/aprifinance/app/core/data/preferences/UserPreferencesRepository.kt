package com.aprifinance.app.core.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aprifinance.app.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "aprifinance_user_prefs",
)

data class UserPreferences(
  val onboardingCompleted: Boolean = false,
  val baseCurrencyCode: String = "AZN",
  val languageTag: String = "ru",
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val privacyMaskEnabled: Boolean = false,
  val safeSpendCycleDay: Int = 1,
  val appLockEnabled: Boolean = false,
  val biometricEnabled: Boolean = false,
  val pinHash: String = "",
  val subscriptionRemindersEnabled: Boolean = true,
  val defaultSubscriptionReminderDays: Set<Int> = setOf(7, 3, 1),
  val subscriptionReminderHour: Int = 10,
)

class UserPreferencesRepository(private val context: Context) {
  private object Keys {
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val BASE_CURRENCY = stringPreferencesKey("base_currency")
    val LANGUAGE_TAG = stringPreferencesKey("language_tag")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val PRIVACY_MASK = booleanPreferencesKey("privacy_mask")
    val CYCLE_DAY = intPreferencesKey("cycle_day")
    val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
    val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    val PIN_HASH = stringPreferencesKey("pin_hash")
    val SUB_REMINDERS_ENABLED = booleanPreferencesKey("sub_reminders_enabled")
    val SUB_REMINDER_DAYS_CSV = stringPreferencesKey("sub_reminder_days_csv")
    val SUB_REMINDER_HOUR = intPreferencesKey("sub_reminder_hour")
  }

  val userPreferences: Flow<UserPreferences> = context.userPrefsDataStore.data.map { prefs ->
    val reminderDaysCsv = prefs[Keys.SUB_REMINDER_DAYS_CSV] ?: "7,3,1"
    val parsedDays = reminderDaysCsv.split(",")
      .mapNotNull { it.trim().toIntOrNull() }
      .filter { it in setOf(0, 1, 3, 7) }
      .toSet()

    UserPreferences(
      onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
      baseCurrencyCode = prefs[Keys.BASE_CURRENCY] ?: "AZN",
      languageTag = prefs[Keys.LANGUAGE_TAG] ?: "ru",
      themeMode = prefs[Keys.THEME_MODE]?.let { name ->
        ThemeMode.entries.firstOrNull { it.name == name }
      } ?: ThemeMode.SYSTEM,
      privacyMaskEnabled = prefs[Keys.PRIVACY_MASK] ?: false,
      safeSpendCycleDay = (prefs[Keys.CYCLE_DAY] ?: 1).coerceIn(1, 28),
      appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
      biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
      pinHash = prefs[Keys.PIN_HASH] ?: "",
      subscriptionRemindersEnabled = prefs[Keys.SUB_REMINDERS_ENABLED] ?: true,
      defaultSubscriptionReminderDays = parsedDays,
      subscriptionReminderHour = (prefs[Keys.SUB_REMINDER_HOUR] ?: 10).coerceIn(8, 21),
    )
  }

  suspend fun setOnboardingCompleted(completed: Boolean) {
    context.userPrefsDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
  }

  suspend fun setBaseCurrency(currencyCode: String) {
    context.userPrefsDataStore.edit { it[Keys.BASE_CURRENCY] = currencyCode }
  }

  suspend fun setLanguageTag(languageTag: String) {
    context.userPrefsDataStore.edit { it[Keys.LANGUAGE_TAG] = languageTag }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.userPrefsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun togglePrivacyMask() {
    context.userPrefsDataStore.edit { prefs ->
      val current = prefs[Keys.PRIVACY_MASK] ?: false
      prefs[Keys.PRIVACY_MASK] = !current
    }
  }

  suspend fun setPrivacyMask(enabled: Boolean) {
    context.userPrefsDataStore.edit { it[Keys.PRIVACY_MASK] = enabled }
  }

  suspend fun setCycleDay(day: Int) {
    context.userPrefsDataStore.edit { it[Keys.CYCLE_DAY] = day.coerceIn(1, 28) }
  }

  suspend fun setAppLock(enabled: Boolean, pinHash: String, biometricEnabled: Boolean) {
    context.userPrefsDataStore.edit {
      it[Keys.APP_LOCK_ENABLED] = enabled
      it[Keys.PIN_HASH] = pinHash
      it[Keys.BIOMETRIC_ENABLED] = biometricEnabled
    }
  }

  suspend fun setBiometricEnabled(enabled: Boolean) {
    context.userPrefsDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
  }

  suspend fun setSubscriptionRemindersEnabled(enabled: Boolean) {
    context.userPrefsDataStore.edit { it[Keys.SUB_REMINDERS_ENABLED] = enabled }
  }

  suspend fun setDefaultSubscriptionReminderDays(days: Set<Int>) {
    val csv = days.filter { it in setOf(0, 1, 3, 7) }.sortedDescending().joinToString(",")
    context.userPrefsDataStore.edit { it[Keys.SUB_REMINDER_DAYS_CSV] = csv }
  }

  suspend fun setSubscriptionReminderHour(hour: Int) {
    context.userPrefsDataStore.edit { it[Keys.SUB_REMINDER_HOUR] = hour.coerceIn(8, 21) }
  }
}
