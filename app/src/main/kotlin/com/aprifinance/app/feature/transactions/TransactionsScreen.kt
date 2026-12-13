package com.aprifinance.app.feature.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aprifinance.app.R
import com.aprifinance.app.core.data.local.entity.TransactionEntity
import com.aprifinance.app.core.model.TransactionType
import com.aprifinance.app.core.ui.components.ApriCard
import com.aprifinance.app.core.ui.components.ApriSegmentedBar
import com.aprifinance.app.core.ui.theme.LocalApriColors
import com.aprifinance.app.feature.dashboard.TransactionRow

@Composable
fun TransactionsScreen(
  viewModel: TransactionsViewModel,
  contentPadding: PaddingValues,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val isRussian = state.preferences.languageTag == "ru"
  var pendingDelete by remember { mutableStateOf<TransactionEntity?>(null) }
  var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(top = contentPadding.calculateTopPadding() + 8.dp),
  ) {
    Text(
      text = stringResource(R.string.history_title),
      style = MaterialTheme.typography.headlineMedium,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 16.dp),
    )

    val apriColors = LocalApriColors.current
    OutlinedTextField(
      value = state.query,
      onValueChange = viewModel::updateQuery,
      leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
      placeholder = { Text(stringResource(R.string.history_search_hint)) },
      singleLine = true,
      shape = RoundedCornerShape(18.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = apriColors.cardSurface,
        unfocusedContainerColor = apriColors.cardSurface,
        unfocusedBorderColor = apriColors.cardBorder,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
    )

    val filterOptions = listOf(
      stringResource(R.string.history_filter_all),
      stringResource(R.string.tx_type_expense),
      stringResource(R.string.tx_type_income),
      stringResource(R.string.tx_type_transfer),
    )
    val selectedFilterIdx = when (state.selectedType) {
      null -> 0
      TransactionType.EXPENSE -> 1
      TransactionType.INCOME -> 2
      TransactionType.TRANSFER -> 3
    }
    ApriSegmentedBar(
      options = filterOptions,
      selectedIndex = selectedFilterIdx,
      onSelected = { idx ->
        viewModel.selectType(
          when (idx) {
            1 -> TransactionType.EXPENSE
            2 -> TransactionType.INCOME
            3 -> TransactionType.TRANSFER
            else -> null
          },
        )
      },
      modifier = Modifier.padding(horizontal = 16.dp),
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(
        top = 12.dp,
        bottom = contentPadding.calculateBottomPadding() + 108.dp,
        start = 16.dp,
        end = 16.dp,
      ),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (state.transactions.isEmpty()) {
        item {
          ApriCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp, horizontal = 16.dp),
              horizontalArrangement = Arrangement.Center,
            ) {
              Text(
                text = stringResource(R.string.history_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(state.transactions, key = { it.id }) { tx ->
          TransactionRow(
            transaction = tx,
            category = tx.categoryId?.let { state.categories[it] },
            isRussian = isRussian,
            masked = state.preferences.privacyMaskEnabled,
            onClick = { editingTx = tx },
            onDelete = { pendingDelete = tx },
          )
        }
      }
    }
  }

  editingTx?.let { tx ->
    EditTransactionDialog(
      transaction = tx,
      accounts = state.accounts,
      categories = state.categories.values.toList(),
      isRussian = isRussian,
      onDismiss = { editingTx = null },
      onSave = { accountId, categoryId, amountMinor, merchant, note ->
        viewModel.updateTransaction(tx, accountId, categoryId, amountMinor, merchant, note)
        editingTx = null
      },
    )
  }

  pendingDelete?.let { tx ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      title = { Text(stringResource(R.string.history_delete_title)) },
      text = { Text(stringResource(R.string.history_delete_message)) },
      confirmButton = {
        TextButton(
          onClick = {
            viewModel.deleteTransaction(tx)
            pendingDelete = null
          },
        ) {
          Text(stringResource(R.string.action_delete))
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDelete = null }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }
}
