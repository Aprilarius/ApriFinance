package com.aprifinance.app.feature.addtransaction

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aprifinance.app.R
import com.aprifinance.app.core.model.SupportedCurrency
import com.aprifinance.app.core.model.TransactionType
import com.aprifinance.app.core.ui.components.ApriSegmentedBar
import com.aprifinance.app.core.ui.theme.CategoryIconMapper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddTransactionSheet(
  viewModel: AddTransactionViewModel,
  onDismiss: () -> Unit,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val isRussian = state.preferences.languageTag == "ru"
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val selectedAccount = state.accounts.firstOrNull { it.id == state.draft.selectedAccountId }
  val currencySymbol = SupportedCurrency.fromCode(
    selectedAccount?.currencyCode ?: state.preferences.baseCurrencyCode,
  ).symbol

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 16.dp)
        .padding(bottom = 16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Type selector
      ApriSegmentedBar(
        options = listOf(
          stringResource(R.string.tx_type_expense),
          stringResource(R.string.tx_type_income),
          stringResource(R.string.tx_type_transfer),
        ),
        selectedIndex = state.draft.type.ordinal,
        onSelected = { idx -> viewModel.setType(TransactionType.entries[idx]) },
      )

      // Amount Display
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalAlignment = Alignment.End,
        ) {
          if (state.draft.expression.isNotBlank()) {
            Text(
              text = state.draft.expression,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.End,
            )
          }
          Text(
            text = "${state.evaluatedDisplay} $currencySymbol",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
          )
        }
      }

      // Account Selector
      Text(
        text = stringResource(R.string.tx_account),
        style = MaterialTheme.typography.labelLarge,
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(state.accounts, key = { it.id }) { account ->
          FilterChip(
            selected = account.id == state.draft.selectedAccountId,
            onClick = { viewModel.selectAccount(account.id) },
            label = { Text("${account.name} (${SupportedCurrency.fromCode(account.currencyCode).symbol})") },
          )
        }
      }

      // Target Account for Transfers
      if (state.draft.type == TransactionType.TRANSFER && state.accounts.size > 1) {
        Text(
          text = stringResource(R.string.tx_target_account),
          style = MaterialTheme.typography.labelLarge,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(state.accounts.filter { it.id != state.draft.selectedAccountId }, key = { it.id }) { account ->
            FilterChip(
              selected = account.id == state.draft.targetAccountId,
              onClick = { viewModel.selectTargetAccount(account.id) },
              label = { Text("${account.name} (${SupportedCurrency.fromCode(account.currencyCode).symbol})") },
            )
          }
        }
      }

      // Categories
      if (state.draft.type != TransactionType.TRANSFER) {
        Text(
          text = stringResource(R.string.tx_category),
          style = MaterialTheme.typography.labelLarge,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(state.categories, key = { it.id }) { category ->
            FilterChip(
              selected = category.id == state.draft.selectedCategoryId,
              onClick = { viewModel.selectCategory(category.id) },
              leadingIcon = {
                Icon(
                  imageVector = CategoryIconMapper.iconFor(category.iconKey),
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = { Text(category.displayName(isRussian)) },
            )
          }
        }
      }

      // Merchant / Note
      OutlinedTextField(
        value = state.draft.merchant,
        onValueChange = viewModel::updateMerchant,
        placeholder = { Text(stringResource(R.string.tx_merchant_hint)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      if (state.draft.type != TransactionType.TRANSFER) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Checkbox(
            checked = state.draft.saveAsTemplate,
            onCheckedChange = { viewModel.toggleSaveAsTemplate() },
          )
          Text(
            text = stringResource(R.string.tx_save_template),
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }

      // Built-in Calculator Keypad
      CalculatorKeypad(
        onKey = viewModel::appendKey,
        onBackspace = viewModel::backspace,
        onClear = viewModel::clearExpression,
        onEquals = viewModel::evaluateInPlace,
      )

      Spacer(modifier = Modifier.height(4.dp))
      val isValidTransfer = state.draft.type != TransactionType.TRANSFER ||
        (state.draft.targetAccountId != null && state.draft.targetAccountId != state.draft.selectedAccountId)
      Button(
        onClick = { viewModel.save(onDismiss) },
        enabled = (state.evaluatedMinor ?: 0L) > 0L && state.draft.selectedAccountId != null && isValidTransfer,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
      ) {
        Text(
          text = stringResource(R.string.tx_save),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

@Composable
private fun CalculatorKeypad(
  onKey: (String) -> Unit,
  onBackspace: () -> Unit,
  onClear: () -> Unit,
  onEquals: () -> Unit,
) {
  val rows = listOf(
    listOf("7", "8", "9", "÷"),
    listOf("4", "5", "6", "×"),
    listOf("1", "2", "3", "-"),
    listOf(".", "0", "⌫", "+"),
  )

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val ops = setOf("÷", "×", "-", "+")
      rows.forEach { row ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        row.forEach { key ->
          val isOp = key in ops
          FilledTonalButton(
            onClick = {
              if (key == "⌫") onBackspace() else onKey(key)
            },
            shape = RoundedCornerShape(14.dp),
            colors = if (isOp) {
              ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            } else {
              ButtonDefaults.filledTonalButtonColors()
            },
            modifier = Modifier
              .weight(1f)
              .height(44.dp),
          ) {
            if (key == "⌫") {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = "Backspace",
                modifier = Modifier.size(20.dp),
              )
            } else {
              Text(
                text = key,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilledTonalButton(
        onClick = onClear,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .weight(1f)
          .height(44.dp),
      ) {
        Text(stringResource(R.string.tx_clear), fontWeight = FontWeight.SemiBold)
      }
      FilledTonalButton(
        onClick = { onKey("%") },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .weight(1f)
          .height(44.dp),
      ) {
        Text("%", fontWeight = FontWeight.SemiBold)
      }
      FilledTonalButton(
        onClick = onEquals,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier
          .weight(2f)
          .height(44.dp),
      ) {
        Text(stringResource(R.string.tx_equals), fontWeight = FontWeight.Bold)
      }
    }
  }
}
