package com.aprifinance.app.feature.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aprifinance.app.R
import com.aprifinance.app.core.data.local.entity.AccountEntity
import com.aprifinance.app.core.data.local.entity.CategoryEntity
import com.aprifinance.app.core.data.local.entity.TransactionEntity
import com.aprifinance.app.core.model.TransactionType
import kotlin.math.roundToLong

@Composable
fun EditTransactionDialog(
  transaction: TransactionEntity,
  accounts: List<AccountEntity>,
  categories: List<CategoryEntity>,
  isRussian: Boolean,
  onDismiss: () -> Unit,
  onSave: (
    accountId: Long,
    categoryId: Long?,
    amountMinor: Long,
    merchant: String,
    note: String,
  ) -> Unit,
) {
  var amountText by remember {
    mutableStateOf(String.format(java.util.Locale.US, "%.2f", transaction.amountMinor / 100.0))
  }
  var merchant by remember { mutableStateOf(transaction.merchant) }
  var note by remember { mutableStateOf(transaction.note) }
  var selectedAccountId by remember { mutableLongStateOf(transaction.accountId) }
  var selectedCategoryId by remember { mutableStateOf(transaction.categoryId) }

  val filteredCategories = remember(categories, transaction.type) {
    categories.filter { it.type == transaction.type }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.tx_edit_title)) },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it },
          label = { Text(stringResource(R.string.subs_amount_hint)) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = merchant,
          onValueChange = { merchant = it },
          label = { Text(stringResource(R.string.tx_note_hint)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text(stringResource(R.string.tx_extra_note_hint)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        if (accounts.isNotEmpty()) {
          Text(stringResource(R.string.tx_account), style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(accounts, key = { it.id }) { acc ->
              FilterChip(
                selected = acc.id == selectedAccountId,
                onClick = { selectedAccountId = acc.id },
                label = { Text(acc.name) },
              )
            }
          }
        }

        if (transaction.type != TransactionType.TRANSFER && filteredCategories.isNotEmpty()) {
          Text(stringResource(R.string.tx_category), style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filteredCategories, key = { it.id }) { cat ->
              FilterChip(
                selected = cat.id == selectedCategoryId,
                onClick = { selectedCategoryId = cat.id },
                label = { Text(cat.displayName(isRussian)) },
              )
            }
          }
        }
      }
    },
    confirmButton = {
      val amountVal = amountText.replace(",", ".").toDoubleOrNull() ?: 0.0
      TextButton(
        onClick = {
          onSave(
            selectedAccountId,
            selectedCategoryId,
            (amountVal * 100.0).roundToLong(),
            merchant,
            note,
          )
        },
        enabled = amountVal > 0.0 && selectedAccountId > 0L,
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.action_cancel))
      }
    },
  )
}
