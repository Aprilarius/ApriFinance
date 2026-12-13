package com.aprifinance.app.feature.split

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aprifinance.app.R
import com.aprifinance.app.core.data.local.entity.SplitExpenseEntity
import com.aprifinance.app.core.data.local.entity.SplitGroupEntity
import com.aprifinance.app.core.data.local.entity.SplitMemberEntity
import com.aprifinance.app.core.domain.CalculatorEngine
import com.aprifinance.app.core.model.CurrencyFormatter
import com.aprifinance.app.core.model.SupportedCurrency
import com.aprifinance.app.core.ui.components.AnimatedBalanceText
import com.aprifinance.app.core.ui.components.ApriCard
import com.aprifinance.app.core.ui.components.ApriHeroCard
import com.aprifinance.app.core.ui.components.ApriIconBadge
import com.aprifinance.app.core.ui.components.ApriSegmentedBar
import com.aprifinance.app.core.ui.theme.LocalApriColors

@Composable
fun SplitScreen(
  viewModel: SplitViewModel,
  contentPadding: PaddingValues,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val prefs = state.preferences
  val apriColors = LocalApriColors.current
  val context = LocalContext.current

  var showCreateGroup by remember { mutableStateOf(false) }
  var showAddExpense by remember { mutableStateOf(false) }
  var showAddMember by remember { mutableStateOf(false) }
  var pendingDeleteGroup by remember { mutableStateOf<SplitGroupEntity?>(null) }
  var pendingDeleteExpense by remember { mutableStateOf<SplitExpenseEntity?>(null) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      top = contentPadding.calculateTopPadding() + 8.dp,
      bottom = contentPadding.calculateBottomPadding() + 108.dp,
      start = 16.dp,
      end = 16.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.split_title),
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
        )
        FilledTonalButton(onClick = { showCreateGroup = true }) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = stringResource(R.string.split_new_group),
            maxLines = 1,
            softWrap = false,
          )
        }
      }
    }

    if (state.groups.isEmpty()) {
      item {
        ApriCard(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 24.dp,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            ApriIconBadge(
              icon = Icons.Rounded.Group,
              tint = MaterialTheme.colorScheme.primary,
              size = 56.dp,
              iconSize = 28.dp,
              cornerRadius = 18.dp,
            )
            Text(
              text = stringResource(R.string.split_empty_groups),
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = { showCreateGroup = true }) {
              Text(stringResource(R.string.split_new_group))
            }
          }
        }
      }
    } else {
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(state.groups, key = { it.id }) { group ->
            FilterChip(
              selected = state.selectedGroup?.id == group.id,
              onClick = { viewModel.selectGroup(group.id) },
              label = { Text("${group.name} (${SupportedCurrency.fromCode(group.currencyCode).symbol})") },
            )
          }
        }
      }

      state.selectedGroup?.let { group ->
        // Group Obsidian Hero Summary Card
        item {
          ApriHeroCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                  )
                  Text(
                    text = stringResource(R.string.split_members_count, state.members.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.72f),
                  )
                }
                Row {
                  IconButton(onClick = { showAddMember = true }) {
                    Icon(
                      imageVector = Icons.Rounded.PersonAdd,
                      contentDescription = stringResource(R.string.split_add_member),
                      tint = Color.White,
                    )
                  }
                  IconButton(
                    onClick = {
                      try {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                          type = "text/plain"
                          putExtra(Intent.EXTRA_TEXT, viewModel.buildShareText())
                        }
                        context.startActivity(Intent.createChooser(shareIntent, group.name))
                      } catch (_: Throwable) {
                      }
                    },
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Share,
                      contentDescription = stringResource(R.string.split_share),
                      tint = Color.White,
                    )
                  }
                  IconButton(onClick = { pendingDeleteGroup = group }) {
                    Icon(
                      imageVector = Icons.Rounded.DeleteOutline,
                      contentDescription = stringResource(R.string.action_delete),
                      tint = Color.White.copy(alpha = 0.85f),
                    )
                  }
                }
              }

              Column {
                Text(
                  text = stringResource(R.string.split_total_spent),
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White.copy(alpha = 0.72f),
                )
                AnimatedBalanceText(
                  amountMinor = state.totalGroupSpentMinor,
                  currencyCode = group.currencyCode,
                  masked = prefs.privacyMaskEnabled,
                  style = MaterialTheme.typography.displaySmall,
                  color = Color.White,
                )
              }
            }
          }
        }

        // Members & Net Balances Row
        item {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.balances, key = { it.memberId }) { bal ->
              val balColor = when {
                bal.netBalanceMinor > 0L -> apriColors.income
                bal.netBalanceMinor < 0L -> apriColors.expense
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              }
              ApriCard(
                modifier = Modifier.width(140.dp),
                cornerRadius = 18.dp,
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(32.dp)
                      .clip(CircleShape)
                      .background(balColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = bal.memberName.take(1).uppercase(),
                      style = MaterialTheme.typography.labelLarge,
                      color = balColor,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  Text(
                    text = bal.memberName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = CurrencyFormatter.formatMinor(
                      bal.netBalanceMinor,
                      group.currencyCode,
                      prefs.privacyMaskEnabled,
                      showPlusSign = bal.netBalanceMinor > 0L,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = balColor,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }

        // Settlements Card
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, apriColors.cardBorder),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
          ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = stringResource(R.string.split_settlements_title),
                style = MaterialTheme.typography.titleMedium,
              )

              if (state.transfers.isEmpty()) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = apriColors.income,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = stringResource(R.string.split_all_settled),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              } else {
                state.transfers.forEach { transfer ->
                  val settlementTitle = stringResource(
                    R.string.split_settlement_title,
                    transfer.fromName,
                    transfer.toName,
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = stringResource(R.string.split_owes, transfer.fromName, transfer.toName),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                      )
                      Text(
                        text = CurrencyFormatter.formatMinor(
                          transfer.amountMinor,
                          group.currencyCode,
                          prefs.privacyMaskEnabled,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    }
                    OutlinedButton(
                      onClick = { viewModel.settleTransfer(transfer, settlementTitle) },
                    ) {
                      Text(stringResource(R.string.split_settle_up))
                    }
                  }
                }
              }
            }
          }
        }

        // Expenses Header
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.split_expenses_title),
              style = MaterialTheme.typography.titleMedium,
            )
            Button(onClick = { showAddExpense = true }) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(stringResource(R.string.split_add_expense))
            }
          }
        }

        if (state.expenses.isEmpty()) {
          item {
            Text(
              text = stringResource(R.string.split_no_expenses),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          val memberNames = state.members.associate { it.id to it.name }
          items(state.expenses, key = { it.id }) { exp ->
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(1.dp, apriColors.cardBorder),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(exp.title, style = MaterialTheme.typography.titleMedium)
                  Text(
                    text = "${stringResource(R.string.split_paid_by)}: ${memberNames[exp.paidByMemberId].orEmpty()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = CurrencyFormatter.formatMinor(
                    exp.totalMinor,
                    group.currencyCode,
                    prefs.privacyMaskEnabled,
                  ),
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                )
                IconButton(onClick = { pendingDeleteExpense = exp }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete))
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCreateGroup) {
    CreateSplitGroupDialog(
      defaultCurrency = prefs.baseCurrencyCode,
      onDismiss = { showCreateGroup = false },
      onConfirm = { name, currency, membersCsv ->
        viewModel.createGroup(name, currency, membersCsv)
        showCreateGroup = false
      },
    )
  }

  if (showAddMember) {
    var memberName by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showAddMember = false },
      title = { Text(stringResource(R.string.split_add_member)) },
      text = {
        OutlinedTextField(
          value = memberName,
          onValueChange = { memberName = it },
          label = { Text(stringResource(R.string.split_member_name)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            viewModel.addMember(memberName)
            showAddMember = false
          },
          enabled = memberName.isNotBlank(),
        ) {
          Text(stringResource(R.string.action_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showAddMember = false }) { Text(stringResource(R.string.action_cancel)) }
      },
    )
  }

  if (showAddExpense && state.members.isNotEmpty()) {
    AddSplitExpenseDialog(
      members = state.members,
      currencyCode = state.selectedGroup?.currencyCode ?: prefs.baseCurrencyCode,
      onDismiss = { showAddExpense = false },
      onConfirm = { title, amount, payerId, participantIds, customShares ->
        viewModel.addExpense(title, amount, payerId, participantIds, customShares)
        showAddExpense = false
      },
    )
  }

  pendingDeleteGroup?.let { group ->
    AlertDialog(
      onDismissRequest = { pendingDeleteGroup = null },
      title = { Text(stringResource(R.string.split_delete_group_title)) },
      text = { Text(stringResource(R.string.split_delete_group_msg)) },
      confirmButton = {
        TextButton(
          onClick = {
            viewModel.deleteGroup(group)
            pendingDeleteGroup = null
          },
        ) {
          Text(stringResource(R.string.action_delete))
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteGroup = null }) { Text(stringResource(R.string.action_cancel)) }
      },
    )
  }

  pendingDeleteExpense?.let { exp ->
    AlertDialog(
      onDismissRequest = { pendingDeleteExpense = null },
      title = { Text(stringResource(R.string.history_delete_title)) },
      confirmButton = {
        TextButton(
          onClick = {
            viewModel.deleteExpense(exp)
            pendingDeleteExpense = null
          },
        ) {
          Text(stringResource(R.string.action_delete))
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteExpense = null }) { Text(stringResource(R.string.action_cancel)) }
      },
    )
  }
}

@Composable
private fun CreateSplitGroupDialog(
  defaultCurrency: String,
  onDismiss: () -> Unit,
  onConfirm: (String, String, String) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  val defaultMembers = stringResource(R.string.split_members_default)
  var membersCsv by remember { mutableStateOf(defaultMembers) }
  var currency by remember { mutableStateOf(SupportedCurrency.fromCode(defaultCurrency)) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.split_new_group)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(stringResource(R.string.split_group_name)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = membersCsv,
          onValueChange = { membersCsv = it },
          label = { Text(stringResource(R.string.split_members_hint)) },
          modifier = Modifier.fillMaxWidth(),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(SupportedCurrency.entries) { item ->
            FilterChip(
              selected = currency == item,
              onClick = { currency = item },
              label = { Text("${item.symbol} ${item.code}") },
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = { onConfirm(name, currency.code, membersCsv) },
        enabled = name.isNotBlank() && membersCsv.isNotBlank(),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddSplitExpenseDialog(
  members: List<SplitMemberEntity>,
  currencyCode: String,
  onDismiss: () -> Unit,
  onConfirm: (String, String, Long, List<Long>, Map<Long, Long>?) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var amount by remember { mutableStateOf("") }
  var payerId by remember { mutableLongStateOf(members.firstOrNull()?.id ?: 0L) }
  var modeIndex by remember { mutableIntStateOf(0) } // 0 = Equal, 1 = Custom
  val selectedParticipants = remember(members) {
    mutableStateMapOf<Long, Boolean>().apply {
      members.forEach { put(it.id, true) }
    }
  }
  val customInputs = remember(members) { mutableStateMapOf<Long, String>() }

  val symbol = SupportedCurrency.fromCode(currencyCode).symbol
  val totalMinor = CalculatorEngine.evaluateToMinorUnits(amount) ?: 0L
  val activeParticipantIds = members.map { it.id }.filter { selectedParticipants[it] == true }

  val customSharesMap = members.associate { member ->
    member.id to (CalculatorEngine.evaluateToMinorUnits(customInputs[member.id].orEmpty()) ?: 0L)
  }
  val customAssignedSum = customSharesMap.values.sum()
  val remainingCustom = totalMinor - customAssignedSum

  val canSave = title.isNotBlank() &&
    totalMinor > 0L &&
    payerId > 0L &&
    if (modeIndex == 0) {
      activeParticipantIds.isNotEmpty()
    } else {
      remainingCustom == 0L && customAssignedSum > 0L
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.split_add_expense)) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(stringResource(R.string.split_expense_title)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = amount,
          onValueChange = { amount = it },
          label = { Text(stringResource(R.string.subs_amount_label)) },
          suffix = { Text(symbol) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(R.string.split_paid_by), style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(members, key = { it.id }) { member ->
            FilterChip(
              selected = payerId == member.id,
              onClick = { payerId = member.id },
              label = { Text(member.name) },
            )
          }
        }

        ApriSegmentedBar(
          options = listOf(
            stringResource(R.string.split_mode_equal),
            stringResource(R.string.split_mode_custom),
          ),
          selectedIndex = modeIndex,
          onSelected = { modeIndex = it },
        )

        if (modeIndex == 0) {
          Text(stringResource(R.string.split_participants), style = MaterialTheme.typography.labelLarge)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            members.forEach { member ->
              val checked = selectedParticipants[member.id] == true
              FilterChip(
                selected = checked,
                onClick = { selectedParticipants[member.id] = !checked },
                label = { Text(member.name) },
              )
            }
          }
        } else {
          Text(
            text = stringResource(
              R.string.split_remaining_to_assign,
              CurrencyFormatter.formatMinor(remainingCustom, currencyCode),
            ),
            style = MaterialTheme.typography.labelLarge,
            color = if (remainingCustom == 0L) LocalApriColors.current.income else LocalApriColors.current.expense,
          )
          members.forEach { member ->
            OutlinedTextField(
              value = customInputs[member.id].orEmpty(),
              onValueChange = { customInputs[member.id] = it },
              label = { Text(member.name) },
              suffix = { Text(symbol) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          onConfirm(
            title,
            amount,
            payerId,
            activeParticipantIds,
            if (modeIndex == 1) customSharesMap else null,
          )
        },
        enabled = canSave,
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}
