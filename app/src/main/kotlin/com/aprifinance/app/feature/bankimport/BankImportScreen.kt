package com.aprifinance.app.feature.bankimport

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aprifinance.app.R
import com.aprifinance.app.core.model.CurrencyFormatter
import com.aprifinance.app.core.model.TransactionType
import com.aprifinance.app.core.ui.components.ApriCard
import com.aprifinance.app.core.ui.components.ApriSegmentedBar
import com.aprifinance.app.core.ui.theme.LocalApriColors

private enum class BankImportSubTab {
  INBOX,
  STATEMENTS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankImportScreen(
  viewModel: BankImportViewModel,
  onClose: () -> Unit,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  var subTab by rememberSaveable { mutableStateOf(BankImportSubTab.INBOX) }
  var showPasteSms by remember { mutableStateOf(false) }

  val filePickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      viewModel.loadStatementFile(context, uri)
    }
  }

  Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Scaffold(
      topBar = {
        TopAppBar(
          title = { Text(stringResource(R.string.import_title)) },
          navigationIcon = {
            IconButton(onClick = onClose) {
              Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_cancel))
            }
          },
        )
      },
    ) { innerPadding ->
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
          top = innerPadding.calculateTopPadding() + 8.dp,
          bottom = innerPadding.calculateBottomPadding() + 24.dp,
          start = 16.dp,
          end = 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item {
          ApriSegmentedBar(
            options = listOf(
              stringResource(R.string.import_tab_inbox),
              stringResource(R.string.import_tab_statement),
            ),
            selectedIndex = subTab.ordinal,
            onSelected = { idx -> subTab = BankImportSubTab.entries[idx] },
          )
        }

        if (subTab == BankImportSubTab.INBOX) {
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
              ) {
                items(state.accounts, key = { it.id }) { acc ->
                  FilterChip(
                    selected = acc.id == state.selectedAccountId,
                    onClick = { viewModel.selectAccount(acc.id) },
                    label = { Text(acc.name) },
                  )
                }
              }
              Spacer(modifier = Modifier.width(8.dp))
              FilledTonalButton(onClick = { showPasteSms = true }) {
                Text(stringResource(R.string.import_paste_sms))
              }
            }
          }

          if (state.pendingCaptures.isEmpty()) {
            item {
              ApriCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                Text(
                  text = stringResource(R.string.import_inbox_empty),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(20.dp),
                )
              }
            }
          } else {
            items(state.pendingCaptures, key = { it.id }) { capture ->
              ApriCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = capture.parsedMerchant.ifBlank { capture.appLabel },
                      style = MaterialTheme.typography.titleMedium,
                      modifier = Modifier.weight(1f),
                    )
                    Text(
                      text = CurrencyFormatter.formatMinor(
                        amountMinor = if (capture.detectedType == TransactionType.EXPENSE) {
                          -capture.parsedAmountMinor
                        } else {
                          capture.parsedAmountMinor
                        },
                        currencyCode = capture.parsedCurrencyCode,
                        showPlusSign = capture.detectedType == TransactionType.INCOME,
                      ),
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = if (capture.detectedType == TransactionType.INCOME) {
                        LocalApriColors.current.income
                      } else {
                        LocalApriColors.current.expense
                      },
                    )
                  }
                  Text(
                    text = capture.rawText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                      onClick = { viewModel.confirmCapture(capture) },
                      enabled = state.selectedAccountId != null,
                    ) {
                      Text(stringResource(R.string.import_confirm))
                    }
                    OutlinedButton(onClick = { viewModel.ignoreCapture(capture.id) }) {
                      Text(stringResource(R.string.import_ignore))
                    }
                  }
                }
              }
            }
          }
        } else {
          // Statements tab
          item {
            ApriCard(
              modifier = Modifier.fillMaxWidth(),
              cornerRadius = 20.dp,
            ) {
              Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                  text = stringResource(R.string.import_statement_hint),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  items(state.accounts, key = { it.id }) { acc ->
                    FilterChip(
                      selected = acc.id == state.selectedAccountId,
                      onClick = { viewModel.selectAccount(acc.id) },
                      label = { Text(acc.name) },
                    )
                  }
                }
                Button(
                  onClick = {
                    filePickerLauncher.launch(
                      arrayOf(
                        "text/csv",
                        "text/comma-separated-values",
                        "text/plain",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "application/pdf",
                      ),
                    )
                  },
                  enabled = !state.isImporting,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Icon(Icons.Rounded.UploadFile, contentDescription = null)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(stringResource(R.string.import_pick_file))
                }
                if (state.isImporting) {
                  CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                }
              }
            }
          }

          if (state.rawTable.isNotEmpty()) {
            val headers = state.rawTable.first()
            item {
              ApriCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text(stringResource(R.string.import_col_date), style = MaterialTheme.typography.labelLarge)
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(headers.indices.toList()) { idx ->
                      FilterChip(
                        selected = state.columnMapping.dateCol == idx,
                        onClick = {
                          viewModel.updateColumnMapping(idx, state.columnMapping.amountCol, state.columnMapping.merchantCol)
                        },
                        label = { Text(headers[idx].ifBlank { "#$idx" }) },
                      )
                    }
                  }
                  Text(stringResource(R.string.import_col_amount), style = MaterialTheme.typography.labelLarge)
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(headers.indices.toList()) { idx ->
                      FilterChip(
                        selected = state.columnMapping.amountCol == idx,
                        onClick = {
                          viewModel.updateColumnMapping(state.columnMapping.dateCol, idx, state.columnMapping.merchantCol)
                        },
                        label = { Text(headers[idx].ifBlank { "#$idx" }) },
                      )
                    }
                  }
                  Text(stringResource(R.string.import_col_desc), style = MaterialTheme.typography.labelLarge)
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(headers.indices.toList()) { idx ->
                      FilterChip(
                        selected = state.columnMapping.merchantCol == idx,
                        onClick = {
                          viewModel.updateColumnMapping(state.columnMapping.dateCol, state.columnMapping.amountCol, idx)
                        },
                        label = { Text(headers[idx].ifBlank { "#$idx" }) },
                      )
                    }
                  }
                }
              }
            }
          }

          if (state.parsedStatementRows.isNotEmpty()) {
            item {
              Button(
                onClick = viewModel::runImport,
                enabled = !state.isImporting && state.selectedAccountId != null,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(52.dp),
              ) {
                Text(
                  "${stringResource(R.string.import_run)} (${state.parsedStatementRows.size})",
                )
              }
            }
          }

          state.errorMessage?.let { errorMsg ->
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
              ) {
                Text(
                  text = errorMsg,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.padding(16.dp),
                )
              }
            }
          }

          state.importResult?.let { (imported, skipped) ->
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
              ) {
                Text(
                  text = stringResource(R.string.import_result, imported, skipped),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(16.dp),
                )
              }
            }
          }
        }
      }
    }
  }

  if (showPasteSms) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showPasteSms = false },
      title = { Text(stringResource(R.string.import_paste_sms)) },
      text = {
        OutlinedTextField(
          value = text,
          onValueChange = { text = it },
          placeholder = { Text(stringResource(R.string.import_paste_sms_hint)) },
          minLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            viewModel.parsePastedSms(text)
            showPasteSms = false
          },
          enabled = text.isNotBlank(),
        ) {
          Text(stringResource(R.string.action_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showPasteSms = false }) { Text(stringResource(R.string.action_cancel)) }
      },
    )
  }
}
