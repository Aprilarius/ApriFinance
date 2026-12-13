package com.aprifinance.app.feature.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aprifinance.app.R
import com.aprifinance.app.core.data.local.entity.ExchangeRateEntity
import com.aprifinance.app.core.model.SupportedCurrency
import com.aprifinance.app.core.model.ThemeMode
import com.aprifinance.app.core.model.TransactionType
import com.aprifinance.app.core.ui.components.ApriCard
import com.aprifinance.app.core.ui.components.ApriSegmentedBar
import com.aprifinance.app.core.ui.theme.CategoryIconMapper
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  viewModel: SettingsViewModel,
  onOpenBankImport: () -> Unit,
  onClose: () -> Unit,
) {
  val prefs by viewModel.preferences.collectAsStateWithLifecycle()
  val categories by viewModel.categories.collectAsStateWithLifecycle()
  val exchangeRates by viewModel.exchangeRates.collectAsStateWithLifecycle()
  val backupStatus by viewModel.backupStatus.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val isRussian = prefs.languageTag == "ru"

  var showPinDialog by remember { mutableStateOf(false) }
  var showDisablePinDialog by remember { mutableStateOf(false) }
  var showAddCategoryDialog by remember { mutableStateOf(false) }
  var editingRate by remember { mutableStateOf<ExchangeRateEntity?>(null) }
  var pendingExportUri by remember { mutableStateOf<Uri?>(null) }
  var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
  ) { uri ->
    if (uri != null) pendingExportUri = uri
  }

  val restoreLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) pendingRestoreUri = uri
  }

  Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Scaffold(
      topBar = {
        TopAppBar(
          title = { Text(stringResource(R.string.settings_title), fontWeight = FontWeight.Bold) },
          navigationIcon = {
            IconButton(onClick = onClose) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_cancel),
              )
            }
          },
        )
      },
    ) { innerPadding ->
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      top = innerPadding.calculateTopPadding() + 8.dp,
      bottom = innerPadding.calculateBottomPadding() + 32.dp,
      start = 16.dp,
      end = 16.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Language
    item {
      SettingsCard(title = stringResource(R.string.settings_language)) {
        ApriSegmentedBar(
          options = listOf(
            stringResource(R.string.settings_language_ru),
            stringResource(R.string.settings_language_en),
          ),
          selectedIndex = if (prefs.languageTag == "ru") 0 else 1,
          onSelected = { idx -> viewModel.setLanguage(if (idx == 0) "ru" else "en") },
        )
      }
    }

    // Theme
    item {
      SettingsCard(title = stringResource(R.string.settings_theme)) {
        ApriSegmentedBar(
          options = listOf(
            stringResource(R.string.settings_theme_system),
            stringResource(R.string.settings_theme_light),
            stringResource(R.string.settings_theme_dark),
          ),
          selectedIndex = ThemeMode.entries.indexOf(prefs.themeMode).coerceAtLeast(0),
          onSelected = { idx -> viewModel.setThemeMode(ThemeMode.entries[idx]) },
        )
      }
    }

    // Base Currency
    item {
      SettingsCard(title = stringResource(R.string.settings_base_currency)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(SupportedCurrency.entries) { currency ->
            FilterChip(
              selected = prefs.baseCurrencyCode == currency.code,
              onClick = { viewModel.setBaseCurrency(currency.code) },
              label = { Text("${currency.symbol} ${currency.code}") },
            )
          }
        }
      }
    }

    // Privacy Mask
    item {
      ApriCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.settings_privacy_mask),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
          )
          Switch(
            checked = prefs.privacyMaskEnabled,
            onCheckedChange = viewModel::setPrivacyMask,
          )
        }
      }
    }

    // App Lock & Biometrics
    item {
      SettingsCard(title = stringResource(R.string.settings_security_title)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.settings_app_lock),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
          )
          Switch(
            checked = prefs.appLockEnabled,
            onCheckedChange = { enabled ->
              if (enabled) showPinDialog = true else showDisablePinDialog = true
            },
          )
        }
        if (prefs.appLockEnabled) {
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.settings_biometric),
              style = MaterialTheme.typography.bodyLarge,
              modifier = Modifier.weight(1f),
            )
            Switch(
              checked = prefs.biometricEnabled,
              onCheckedChange = viewModel::setBiometricEnabled,
            )
          }
        }
      }
    }

    // Encrypted Backup (.aprifin)
    item {
      SettingsCard(title = stringResource(R.string.settings_backup_title)) {
        Text(
          text = stringResource(R.string.settings_backup_desc),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = {
              viewModel.clearBackupStatus()
              exportLauncher.launch("aprifinance-backup.aprifin")
            },
            modifier = Modifier.weight(1f),
          ) {
            Text(stringResource(R.string.settings_backup_export))
          }
          OutlinedButton(
            onClick = {
              viewModel.clearBackupStatus()
              restoreLauncher.launch(arrayOf("*/*"))
            },
            modifier = Modifier.weight(1f),
          ) {
            Text(stringResource(R.string.settings_backup_restore))
          }
        }
        if (backupStatus != BackupStatus.NONE) {
          Spacer(modifier = Modifier.height(8.dp))
          val msgRes = when (backupStatus) {
            BackupStatus.EXPORT_OK -> R.string.settings_backup_export_ok
            BackupStatus.RESTORE_OK -> R.string.settings_backup_restore_ok
            BackupStatus.ERROR -> R.string.settings_backup_error
            BackupStatus.NONE -> R.string.settings_backup_error
          }
          Text(
            text = stringResource(msgRes),
            style = MaterialTheme.typography.bodyMedium,
            color = if (backupStatus == BackupStatus.ERROR) {
              MaterialTheme.colorScheme.error
            } else {
              MaterialTheme.colorScheme.primary
            },
          )
        }
      }
    }

    // Budget Cycle Reset Day
    item {
      SettingsCard(title = stringResource(R.string.settings_cycle_day)) {
        Text(
          text = stringResource(R.string.settings_cycle_day_value, prefs.safeSpendCycleDay),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Slider(
          value = prefs.safeSpendCycleDay.toFloat(),
          onValueChange = { viewModel.setCycleDay(it.roundToInt()) },
          valueRange = 1f..28f,
          steps = 26,
        )
      }
    }

    // Custom Categories
    item {
      val customCategories = categories.filter { !it.isSystem }
      SettingsCard(title = stringResource(R.string.settings_categories_title)) {
        if (customCategories.isEmpty()) {
          Text(
            text = stringResource(R.string.settings_categories_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          @OptIn(ExperimentalLayoutApi::class)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            customCategories.forEach { cat ->
              FilterChip(
                selected = false,
                onClick = { viewModel.deleteCustomCategory(cat) },
                leadingIcon = {
                  Icon(
                    imageVector = CategoryIconMapper.iconFor(cat.iconKey),
                    contentDescription = null,
                    tint = Color(cat.colorHex),
                    modifier = Modifier.size(16.dp),
                  )
                },
                trailingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_delete),
                    modifier = Modifier.size(15.dp),
                  )
                },
                label = { Text(cat.displayName(isRussian)) },
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
          onClick = { showAddCategoryDialog = true },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.settings_category_add))
        }
      }
    }

    // Manual Offline Exchange Rates
    item {
      SettingsCard(title = stringResource(R.string.settings_rates_title)) {
        val nonUsdRates = exchangeRates.filter { it.currencyCode != "USD" }.sortedBy { it.currencyCode }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          nonUsdRates.forEach { rate ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { editingRate = rate }
                .padding(horizontal = 8.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "1 USD = ${String.format(java.util.Locale.US, "%.4f", rate.ratePerUsd)} ${rate.currencyCode}",
                style = MaterialTheme.typography.bodyMedium,
              )
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }
    }

    item {
      FilledTonalButton(
        onClick = onOpenBankImport,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(stringResource(R.string.settings_bank_import))
      }
    }

    item {
      val versionName = remember(context) {
        try {
          context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.3.1"
        } catch (_: Exception) {
          "1.3.1"
        }
      }
      Text(
        text = "ApriFinance v$versionName · ${stringResource(R.string.settings_local_notice)}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
      )
    }
  }
    }
  }

  if (showPinDialog) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showPinDialog = false },
      title = { Text(stringResource(R.string.settings_set_pin_title)) },
      text = {
        OutlinedTextField(
          value = pin,
          onValueChange = { input ->
            if (input.length <= 4 && input.all { it.isDigit() }) pin = input
          },
          label = { Text(stringResource(R.string.settings_set_pin_hint)) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            viewModel.enablePinLock(pin)
            showPinDialog = false
          },
          enabled = pin.length == 4,
        ) {
          Text(stringResource(R.string.action_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showPinDialog = false }) { Text(stringResource(R.string.action_cancel)) }
      },
    )
  }

  if (showDisablePinDialog) {
    var pin by remember { mutableStateOf("") }
    var wrongPin by remember { mutableStateOf(false) }
    AlertDialog(
      onDismissRequest = { showDisablePinDialog = false },
      title = { Text(stringResource(R.string.settings_verify_pin_disable)) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          OutlinedTextField(
            value = pin,
            onValueChange = { input ->
              if (input.length <= 4 && input.all { it.isDigit() }) {
                pin = input
                wrongPin = false
              }
            },
            label = { Text(stringResource(R.string.settings_set_pin_hint)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          if (wrongPin) {
            Text(
              text = stringResource(R.string.lock_wrong_pin),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            viewModel.disablePinLock(
              currentPin = pin,
              onWrongPin = {
                wrongPin = true
                pin = ""
              },
            )
            if (!wrongPin) {
              // Dialog closes automatically once appLockEnabled flips to false or keep open if wrong
            }
          },
          enabled = pin.length == 4,
        ) {
          Text(stringResource(R.string.action_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showDisablePinDialog = false }) { Text(stringResource(R.string.action_cancel)) }
      },
    )
    if (!prefs.appLockEnabled) {
      showDisablePinDialog = false
    }
  }

  pendingExportUri?.let { uri ->
    BackupPasswordDialog(
      requireConfirmation = true,
      onDismiss = { pendingExportUri = null },
      onConfirm = { password ->
        viewModel.exportBackup(context, uri, password)
        pendingExportUri = null
      },
    )
  }

  pendingRestoreUri?.let { uri ->
    BackupPasswordDialog(
      requireConfirmation = false,
      onDismiss = { pendingRestoreUri = null },
      onConfirm = { password ->
        viewModel.restoreBackup(context, uri, password)
        pendingRestoreUri = null
      },
    )
  }

  if (showAddCategoryDialog) {
    AddCategoryDialog(
      onDismiss = { showAddCategoryDialog = false },
      onConfirm = { name, type, iconKey, colorHex ->
        viewModel.addCustomCategory(name, type, iconKey, colorHex)
        showAddCategoryDialog = false
      },
    )
  }

  editingRate?.let { rate ->
    EditExchangeRateDialog(
      rate = rate,
      onDismiss = { editingRate = null },
      onConfirm = { newRate ->
        viewModel.updateExchangeRate(rate.currencyCode, newRate)
        editingRate = null
      },
    )
  }
}

@Composable
private fun BackupPasswordDialog(
  requireConfirmation: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var password by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  val passwordsMatch = !requireConfirmation || password == confirmPassword
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.settings_backup_password_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = { Text(stringResource(R.string.settings_backup_password_hint)) },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (requireConfirmation) {
          OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = { Text(stringResource(R.string.settings_backup_confirm_password)) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          if (confirmPassword.isNotEmpty() && !passwordsMatch) {
            Text(
              text = stringResource(R.string.settings_backup_password_mismatch),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = { onConfirm(password) },
        enabled = password.length >= 4 && passwordsMatch,
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}

@Composable
private fun AddCategoryDialog(
  onDismiss: () -> Unit,
  onConfirm: (String, TransactionType, String, Long) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var typeIdx by remember { mutableStateOf(0) }
  val icons = listOf("shopping", "cafe", "transport", "housing", "health", "gift", "freelance", "other")
  var selectedIcon by remember { mutableStateOf("shopping") }
  val colors = listOf(0xFFD45A1AL, 0xFF10B981L, 0xFF2563EBL, 0xFFE11D48L, 0xFF8B5CF6L, 0xFFF59E0BL)
  var selectedColor by remember { mutableStateOf(colors.first()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.settings_category_add)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ApriSegmentedBar(
          options = listOf(
            stringResource(R.string.tx_type_expense),
            stringResource(R.string.tx_type_income),
          ),
          selectedIndex = typeIdx,
          onSelected = { typeIdx = it },
        )
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(stringResource(R.string.settings_category_name)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(icons) { key ->
            FilterChip(
              selected = selectedIcon == key,
              onClick = { selectedIcon = key },
              label = {
                Icon(
                  imageVector = CategoryIconMapper.iconFor(key),
                  contentDescription = key,
                  modifier = Modifier.size(18.dp),
                )
              },
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          colors.forEach { hex ->
            Box(
              modifier = Modifier
                .size(if (selectedColor == hex) 30.dp else 24.dp)
                .clip(CircleShape)
                .background(Color(hex))
                .clickable { selectedColor = hex },
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          onConfirm(
            name,
            if (typeIdx == 0) TransactionType.EXPENSE else TransactionType.INCOME,
            selectedIcon,
            selectedColor,
          )
        },
        enabled = name.isNotBlank(),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}

@Composable
private fun EditExchangeRateDialog(
  rate: ExchangeRateEntity,
  onDismiss: () -> Unit,
  onConfirm: (Double) -> Unit,
) {
  var valueText by remember {
    mutableStateOf(String.format(java.util.Locale.US, "%.4f", rate.ratePerUsd))
  }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("1 USD → ${rate.currencyCode}") },
    text = {
      OutlinedTextField(
        value = valueText,
        onValueChange = { valueText = it },
        label = { Text(stringResource(R.string.settings_rate_value)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    },
    confirmButton = {
      val parsed = valueText.replace(",", ".").toDoubleOrNull() ?: 0.0
      TextButton(
        onClick = { onConfirm(parsed) },
        enabled = parsed > 0.0,
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}

@Composable
private fun SettingsCard(
  title: String,
  content: @Composable () -> Unit,
) {
  ApriCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
    Column(modifier = Modifier.padding(18.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
      )
      Spacer(modifier = Modifier.height(10.dp))
      content()
    }
  }
}
