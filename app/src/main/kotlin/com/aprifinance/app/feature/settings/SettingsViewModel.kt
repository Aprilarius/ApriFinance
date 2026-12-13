package com.aprifinance.app.feature.settings

import android.content.Context
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aprifinance.app.core.data.local.entity.CategoryEntity
import com.aprifinance.app.core.data.local.entity.ExchangeRateEntity
import com.aprifinance.app.core.data.preferences.UserPreferences
import com.aprifinance.app.core.data.preferences.UserPreferencesRepository
import com.aprifinance.app.core.data.repository.FinanceRepository
import com.aprifinance.app.core.model.ThemeMode
import com.aprifinance.app.core.model.TransactionType
import com.aprifinance.app.core.security.BackupManager
import com.aprifinance.app.core.security.PinHashUtil
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class BackupStatus {
  NONE,
  EXPORT_OK,
  RESTORE_OK,
  ERROR,
}

class SettingsViewModel(
  private val preferencesRepository: UserPreferencesRepository,
  private val backupManager: BackupManager,
  private val financeRepository: FinanceRepository,
) : ViewModel() {

  val preferences: StateFlow<UserPreferences> = preferencesRepository.userPreferences.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = UserPreferences(),
  )

  val categories: StateFlow<List<CategoryEntity>> = financeRepository.observeCategories().stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = emptyList(),
  )

  val exchangeRates: StateFlow<List<ExchangeRateEntity>> = financeRepository.observeExchangeRates().stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = emptyList(),
  )

  private val _backupStatus = MutableStateFlow(BackupStatus.NONE)
  val backupStatus: StateFlow<BackupStatus> = _backupStatus.asStateFlow()

  fun setLanguage(tag: String) {
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    viewModelScope.launch {
      preferencesRepository.setLanguageTag(tag)
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch {
      preferencesRepository.setThemeMode(mode)
    }
  }

  fun setBaseCurrency(code: String) {
    viewModelScope.launch {
      preferencesRepository.setBaseCurrency(code)
    }
  }

  fun setPrivacyMask(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setPrivacyMask(enabled)
    }
  }

  fun setCycleDay(day: Int) {
    viewModelScope.launch {
      preferencesRepository.setCycleDay(day)
    }
  }

  fun enablePinLock(pin: String) {
    if (pin.length != 4 || !pin.all { it.isDigit() }) return
    viewModelScope.launch {
      val hash = withContext(Dispatchers.Default) { PinHashUtil.hashPin(pin) }
      preferencesRepository.setAppLock(enabled = true, pinHash = hash, biometricEnabled = true)
    }
  }

  fun disablePinLock(currentPin: String, onWrongPin: () -> Unit) {
    val storedHash = preferences.value.pinHash
    viewModelScope.launch {
      val valid = withContext(Dispatchers.Default) {
        storedHash.isBlank() || PinHashUtil.verifyPin(currentPin, storedHash)
      }
      if (valid) {
        preferencesRepository.setAppLock(enabled = false, pinHash = "", biometricEnabled = false)
      } else {
        onWrongPin()
      }
    }
  }

  fun setBiometricEnabled(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setBiometricEnabled(enabled)
    }
  }

  fun exportBackup(context: Context, uri: Uri, password: String) {
    viewModelScope.launch {
      try {
        val bytes = backupManager.exportEncrypted(password)
        withContext(Dispatchers.IO) {
          val stream = context.contentResolver.openOutputStream(uri)
            ?: throw IOException("Unable to open backup output stream")
          stream.use { it.write(bytes) }
        }
        _backupStatus.value = BackupStatus.EXPORT_OK
      } catch (_: Exception) {
        _backupStatus.value = BackupStatus.ERROR
      }
    }
  }

  fun restoreBackup(context: Context, uri: Uri, password: String) {
    viewModelScope.launch {
      try {
        val bytes = withContext(Dispatchers.IO) {
          val stream = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open backup input stream")
          stream.use { readBoundedBytes(it, MAX_BACKUP_BYTES) }
        }
        backupManager.importEncrypted(bytes, password)
        _backupStatus.value = BackupStatus.RESTORE_OK
      } catch (_: Exception) {
        _backupStatus.value = BackupStatus.ERROR
      }
    }
  }

  private fun readBoundedBytes(stream: InputStream, maxBytes: Int): ByteArray {
    val buffer = ByteArray(8192)
    val out = ByteArrayOutputStream()
    var total = 0
    while (true) {
      val read = stream.read(buffer)
      if (read < 0) break
      total += read
      if (total > maxBytes) {
        throw IOException("Backup file exceeds maximum allowed size")
      }
      out.write(buffer, 0, read)
    }
    return out.toByteArray()
  }

  companion object {
    private const val MAX_BACKUP_BYTES = 25 * 1024 * 1024
  }

  fun clearBackupStatus() {
    _backupStatus.value = BackupStatus.NONE
  }

  fun addCustomCategory(
    name: String,
    type: TransactionType,
    iconKey: String,
    colorHex: Long,
  ) {
    viewModelScope.launch {
      financeRepository.addCustomCategory(name, type, iconKey, colorHex)
    }
  }

  fun deleteCustomCategory(category: CategoryEntity) {
    viewModelScope.launch {
      financeRepository.deleteCustomCategory(category)
    }
  }

  fun updateExchangeRate(currencyCode: String, ratePerUsd: Double) {
    viewModelScope.launch {
      financeRepository.updateExchangeRate(currencyCode, ratePerUsd)
    }
  }
}
