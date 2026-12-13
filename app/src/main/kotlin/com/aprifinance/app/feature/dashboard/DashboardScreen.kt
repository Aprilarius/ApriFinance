package com.aprifinance.app.feature.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoveToInbox
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aprifinance.app.R
import com.aprifinance.app.core.data.local.entity.AccountEntity
import com.aprifinance.app.core.data.local.entity.CategoryEntity
import com.aprifinance.app.core.data.local.entity.TransactionEntity
import com.aprifinance.app.core.model.AccountType
import com.aprifinance.app.core.model.CurrencyFormatter
import com.aprifinance.app.core.model.SupportedCurrency
import com.aprifinance.app.core.model.TransactionType
import com.aprifinance.app.core.ui.components.AnimatedBalanceText
import com.aprifinance.app.core.ui.components.ApriCard
import com.aprifinance.app.core.ui.components.ApriHeroCard
import com.aprifinance.app.core.ui.components.ApriIconBadge
import com.aprifinance.app.core.ui.theme.CategoryIconMapper
import com.aprifinance.app.core.ui.theme.LocalApriColors
import com.aprifinance.app.feature.transactions.EditTransactionDialog
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToLong

@Composable
fun DashboardScreen(
  viewModel: DashboardViewModel,
  onSeeAllTransactions: () -> Unit,
  onOpenScanner: () -> Unit,
  onOpenBankImport: () -> Unit,
  onOpenAnalytics: () -> Unit,
  onOpenSubscriptions: () -> Unit,
  onOpenSettings: () -> Unit,
  contentPadding: PaddingValues,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val prefs = state.preferences
  val apriColors = LocalApriColors.current
  val isRussian = prefs.languageTag == "ru"
  var showAddAccountDialog by remember { mutableStateOf(false) }
  var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
  var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
  var pendingDelete by remember { mutableStateOf<TransactionEntity?>(null) }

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
    // Top Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.width(6.dp))
          Box(
            modifier = Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          HeaderCircleButton(
            icon = if (prefs.privacyMaskEnabled) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            contentDescription = stringResource(R.string.dashboard_privacy_toggle),
            onClick = viewModel::togglePrivacyMask,
          )
          HeaderCircleButton(
            icon = Icons.Rounded.Settings,
            contentDescription = stringResource(R.string.nav_settings),
            onClick = onOpenSettings,
          )
        }
      }
    }

    // Total Balance Obsidian Metal Hero Card
    item {
      ApriHeroCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(22.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.dashboard_total_balance),
              style = MaterialTheme.typography.labelLarge,
              color = Color.White.copy(alpha = 0.72f),
            )
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.12f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(12.dp),
              )
              Text(
                text = stringResource(R.string.dashboard_local_badge),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
              )
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          AnimatedBalanceText(
            amountMinor = state.totalBalanceBaseMinor,
            currencyCode = prefs.baseCurrencyCode,
            masked = prefs.privacyMaskEnabled,
            style = MaterialTheme.typography.displayMedium,
            color = Color.White,
          )
        }
      }
    }

    // Quick Action Bento Tiles (4-up)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        QuickActionTile(
          icon = Icons.Rounded.QrCodeScanner,
          label = stringResource(R.string.dashboard_action_scan),
          tint = MaterialTheme.colorScheme.primary,
          onClick = onOpenScanner,
          modifier = Modifier.weight(1f),
        )
        QuickActionTile(
          icon = Icons.Rounded.MoveToInbox,
          label = stringResource(R.string.dashboard_action_import),
          tint = apriColors.transfer,
          badgeCount = state.pendingCaptureCount,
          onClick = onOpenBankImport,
          modifier = Modifier.weight(1f),
        )
        QuickActionTile(
          icon = Icons.Rounded.Insights,
          label = stringResource(R.string.dashboard_action_insights),
          tint = apriColors.income,
          onClick = onOpenAnalytics,
          modifier = Modifier.weight(1f),
        )
        QuickActionTile(
          icon = Icons.Rounded.Subscriptions,
          label = stringResource(R.string.dashboard_action_subs),
          tint = Color(0xFF8B5CF6),
          onClick = onOpenSubscriptions,
          modifier = Modifier.weight(1f),
        )
      }
    }

    // Safe-to-Spend Today Card
    item {
      val safe = state.safeToSpend
      val animatedProgress by animateFloatAsState(
        targetValue = safe.progressFraction.coerceIn(0f, 1f),
        label = "safe_progress",
      )
      ApriCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
        Column(modifier = Modifier.padding(20.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.dashboard_safe_to_spend),
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
              Text(
                text = stringResource(R.string.dashboard_days_left, safe.remainingDaysInCycle),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                softWrap = false,
              )
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          AnimatedBalanceText(
            amountMinor = safe.remainingTodayMinor,
            currencyCode = prefs.baseCurrencyCode,
            masked = prefs.privacyMaskEnabled,
            style = MaterialTheme.typography.headlineMedium,
            color = if (safe.remainingTodayMinor >= 0L) {
              MaterialTheme.colorScheme.primary
            } else {
              apriColors.expense
            },
          )
          Spacer(modifier = Modifier.height(12.dp))
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(8.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(MaterialTheme.colorScheme.surfaceContainerHigh),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(
                  brush = Brush.horizontalGradient(
                    colors = if (safe.remainingTodayMinor >= 0L) {
                      listOf(apriColors.copperGradientStart, apriColors.copperGradientEnd)
                    } else {
                      listOf(apriColors.expense, apriColors.expense)
                    },
                  ),
                ),
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(
                R.string.dashboard_daily_limit,
                CurrencyFormatter.formatMinor(
                  safe.dailyAllowanceMinor,
                  prefs.baseCurrencyCode,
                  prefs.privacyMaskEnabled,
                ),
              ),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = stringResource(
                R.string.dashboard_spent_today,
                CurrencyFormatter.formatMinor(
                  safe.spentTodayMinor,
                  prefs.baseCurrencyCode,
                  prefs.privacyMaskEnabled,
                ),
              ),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // Accounts Row
    item {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.dashboard_accounts),
            style = MaterialTheme.typography.titleMedium,
          )
          TextButton(onClick = { showAddAccountDialog = true }) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.dashboard_add_account))
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          items(state.accounts, key = { it.id }) { account ->
            AccountCard(
              account = account,
              masked = prefs.privacyMaskEnabled,
              onClick = { editingAccount = account },
            )
          }
        }
      }
    }

    // Quick Templates
    item {
      Column {
        Text(
          text = stringResource(R.string.dashboard_quick_templates),
          style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (state.templates.isEmpty()) {
          Text(
            text = stringResource(R.string.dashboard_empty_templates),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.templates, key = { it.id }) { template ->
              AssistChip(
                onClick = { viewModel.logTemplate(template) },
                leadingIcon = {
                  Icon(
                    imageVector = CategoryIconMapper.iconFor(template.iconKey),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                },
                label = {
                  val amountText = CurrencyFormatter.formatMinor(
                    template.amountMinor,
                    template.currencyCode,
                    prefs.privacyMaskEnabled,
                  )
                  Text("${template.title} · $amountText")
                },
              )
            }
          }
        }
      }
    }

    // Recent Transactions Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.dashboard_recent_transactions),
          style = MaterialTheme.typography.titleMedium,
        )
        TextButton(onClick = onSeeAllTransactions) {
          Text(stringResource(R.string.dashboard_see_all))
        }
      }
    }

    if (state.recentTransactions.isEmpty()) {
      item {
        ApriCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
          Text(
            text = stringResource(R.string.dashboard_empty_transactions),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp),
          )
        }
      }
    } else {
      items(state.recentTransactions, key = { it.id }) { tx ->
        val category = tx.categoryId?.let { state.categories[it] }
        TransactionRow(
          transaction = tx,
          category = category,
          isRussian = isRussian,
          masked = prefs.privacyMaskEnabled,
          onClick = { editingTx = tx },
          onDelete = { pendingDelete = tx },
        )
      }
    }
  }

  if (showAddAccountDialog) {
    AddAccountDialog(
      defaultCurrency = prefs.baseCurrencyCode,
      isRussian = isRussian,
      onDismiss = { showAddAccountDialog = false },
      onConfirm = { name, type, currency, balance, includeSafe ->
        viewModel.createAccount(name, type, currency, balance, includeSafe)
        showAddAccountDialog = false
      },
    )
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

  editingAccount?.let { acc ->
    EditAccountDialog(
      account = acc,
      canDelete = state.accounts.size > 1,
      onDismiss = { editingAccount = null },
      onSave = { updated ->
        viewModel.updateAccount(updated)
        editingAccount = null
      },
      onDelete = {
        viewModel.deleteAccount(acc)
        editingAccount = null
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

@Composable
private fun HeaderCircleButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
) {
  val apriColors = LocalApriColors.current
  Surface(
    onClick = onClick,
    modifier = Modifier.size(40.dp),
    shape = CircleShape,
    color = apriColors.cardSurface,
    border = BorderStroke(1.dp, apriColors.cardBorder),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Composable
private fun QuickActionTile(
  icon: ImageVector,
  label: String,
  tint: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  badgeCount: Int = 0,
) {
  ApriCard(
    modifier = modifier,
    cornerRadius = 20.dp,
    onClick = onClick,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      BadgedBox(
        badge = {
          if (badgeCount > 0) {
            Badge { Text(badgeCount.toString()) }
          }
        },
      ) {
        ApriIconBadge(
          icon = icon,
          tint = tint,
          size = 42.dp,
          iconSize = 21.dp,
          cornerRadius = 14.dp,
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun AccountCard(
  account: AccountEntity,
  masked: Boolean,
  onClick: () -> Unit,
) {
  val accent = Color(account.colorHex)
  ApriCard(
    modifier = Modifier.width(172.dp),
    cornerRadius = 20.dp,
    onClick = onClick,
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ApriIconBadge(
          icon = CategoryIconMapper.iconFor(account.iconKey),
          tint = accent,
          size = 36.dp,
          iconSize = 18.dp,
          cornerRadius = 12.dp,
        )
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        ) {
          Text(
            text = account.currencyCode,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = account.name,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = CurrencyFormatter.formatMinor(
          amountMinor = account.balanceMinor,
          currencyCode = account.currencyCode,
          masked = masked,
        ),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun TransactionRow(
  transaction: TransactionEntity,
  category: CategoryEntity?,
  isRussian: Boolean,
  masked: Boolean,
  onClick: (() -> Unit)? = null,
  onDelete: (() -> Unit)? = null,
) {
  val title = when {
    transaction.merchant.isNotBlank() -> transaction.merchant
    category != null -> category.displayName(isRussian)
    transaction.type == TransactionType.TRANSFER -> stringResource(R.string.tx_type_transfer)
    else -> stringResource(R.string.app_name)
  }
  val subtitle = buildString {
    if (category != null && transaction.merchant.isNotBlank()) {
      append(category.displayName(isRussian))
      append(" · ")
    }
    append(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(transaction.timestamp)))
  }
  val apriColors = LocalApriColors.current
  val amountColor = when (transaction.type) {
    TransactionType.INCOME -> apriColors.income
    TransactionType.EXPENSE -> apriColors.expense
    TransactionType.TRANSFER -> apriColors.transfer
  }
  val signedAmount = when (transaction.type) {
    TransactionType.INCOME -> transaction.amountMinor
    TransactionType.EXPENSE -> -transaction.amountMinor
    TransactionType.TRANSFER -> transaction.amountMinor
  }

  ApriCard(
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 18.dp,
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ApriIconBadge(
        icon = if (transaction.type == TransactionType.TRANSFER) {
          Icons.Rounded.SwapHoriz
        } else {
          CategoryIconMapper.iconFor(category?.iconKey ?: "other")
        },
        tint = Color(category?.colorHex ?: 0xFF2563EB),
        size = 40.dp,
        iconSize = 20.dp,
        cornerRadius = 13.dp,
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = CurrencyFormatter.formatMinor(
          amountMinor = signedAmount,
          currencyCode = transaction.currencyCode,
          masked = masked,
          showPlusSign = transaction.type == TransactionType.INCOME,
        ),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = amountColor,
      )
      if (onDelete != null) {
        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = stringResource(R.string.action_delete),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun AddAccountDialog(
  defaultCurrency: String,
  isRussian: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (String, AccountType, String, String, Boolean) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var type by remember { mutableStateOf(AccountType.CARD) }
  var currency by remember { mutableStateOf(SupportedCurrency.fromCode(defaultCurrency)) }
  var balance by remember { mutableStateOf("") }
  var includeSafe by remember { mutableStateOf(true) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.add_account_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(stringResource(R.string.add_account_name)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text(
          text = stringResource(R.string.add_account_type),
          style = MaterialTheme.typography.labelLarge,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          AccountType.entries.forEach { option ->
            val labelRes = when (option) {
              AccountType.CARD -> R.string.account_type_card
              AccountType.CASH -> R.string.account_type_cash
              AccountType.SAVINGS -> R.string.account_type_savings
            }
            FilterChip(
              selected = type == option,
              onClick = { type = option },
              label = { Text(stringResource(labelRes)) },
            )
          }
        }
        Text(
          text = stringResource(R.string.add_account_currency),
          style = MaterialTheme.typography.labelLarge,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(SupportedCurrency.entries) { item ->
            FilterChip(
              selected = currency == item,
              onClick = { currency = item },
              label = { Text("${item.symbol} ${item.code}") },
            )
          }
        }
        OutlinedTextField(
          value = balance,
          onValueChange = { balance = it },
          label = { Text(stringResource(R.string.add_account_balance)) },
          placeholder = { Text("0.00") },
          suffix = { Text(currency.symbol) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { includeSafe = !includeSafe },
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.add_account_include_safe),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          Switch(checked = includeSafe, onCheckedChange = { includeSafe = it })
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = { onConfirm(name, type, currency.code, balance, includeSafe) },
        enabled = name.isNotBlank(),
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

@Composable
private fun EditAccountDialog(
  account: AccountEntity,
  canDelete: Boolean,
  onDismiss: () -> Unit,
  onSave: (AccountEntity) -> Unit,
  onDelete: () -> Unit,
) {
  var name by remember { mutableStateOf(account.name) }
  var balanceText by remember {
    mutableStateOf(String.format(java.util.Locale.US, "%.2f", account.balanceMinor / 100.0))
  }
  var includeSafe by remember { mutableStateOf(account.includeInSafeToSpend) }
  var confirmDelete by remember { mutableStateOf(false) }

  if (confirmDelete) {
    AlertDialog(
      onDismissRequest = { confirmDelete = false },
      title = { Text(stringResource(R.string.account_delete_title)) },
      text = { Text(stringResource(R.string.account_delete_message, account.name)) },
      confirmButton = {
        TextButton(onClick = onDelete) {
          Text(stringResource(R.string.action_delete), color = LocalApriColors.current.expense)
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmDelete = false }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
    return
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.account_edit_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(stringResource(R.string.add_account_name)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = balanceText,
          onValueChange = { balanceText = it },
          label = { Text(stringResource(R.string.add_account_balance)) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { includeSafe = !includeSafe },
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.add_account_include_safe),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          Switch(checked = includeSafe, onCheckedChange = { includeSafe = it })
        }
        if (canDelete) {
          TextButton(onClick = { confirmDelete = true }) {
            Text(stringResource(R.string.action_delete), color = LocalApriColors.current.expense)
          }
        }
      }
    },
    confirmButton = {
      val newBalMinor = ((balanceText.replace(",", ".").toDoubleOrNull() ?: (account.balanceMinor / 100.0)) * 100.0).roundToLong()
      TextButton(
        onClick = {
          onSave(
            account.copy(
              name = name.trim(),
              balanceMinor = newBalMinor,
              includeInSafeToSpend = includeSafe,
            ),
          )
        },
        enabled = name.isNotBlank(),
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
