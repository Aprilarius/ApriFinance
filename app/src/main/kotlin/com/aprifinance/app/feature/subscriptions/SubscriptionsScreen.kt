package com.aprifinance.app.feature.subscriptions

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.aprifinance.app.core.data.local.entity.AccountEntity
import com.aprifinance.app.core.data.local.entity.RecurringRuleEntity
import com.aprifinance.app.core.data.preferences.UserPreferences
import com.aprifinance.app.core.model.CurrencyFormatter
import com.aprifinance.app.core.model.RecurrencePeriod
import com.aprifinance.app.core.notifications.SubscriptionNotificationHelper
import com.aprifinance.app.core.notifications.SubscriptionReminderEvaluator
import com.aprifinance.app.core.ui.components.AnimatedBalanceText
import com.aprifinance.app.core.ui.components.ApriCard
import com.aprifinance.app.core.ui.components.ApriHeroCard
import com.aprifinance.app.core.ui.components.ApriIconBadge
import com.aprifinance.app.core.ui.components.ApriSegmentedBar
import com.aprifinance.app.core.ui.theme.CategoryIconMapper
import com.aprifinance.app.core.ui.theme.LocalApriColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsScreen(
  viewModel: SubscriptionsViewModel,
  onClose: () -> Unit,
) {
  var showReminderSettings by remember { mutableStateOf(false) }
  var showAddDialog by remember { mutableStateOf(false) }
  val state by viewModel.uiState.collectAsStateWithLifecycle()

  Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = stringResource(R.string.subs_screen_title),
              fontWeight = FontWeight.Bold,
            )
          },
          navigationIcon = {
            IconButton(onClick = onClose) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_cancel),
              )
            }
          },
          actions = {
            IconButton(onClick = { showReminderSettings = true }) {
              Icon(
                imageVector = if (state.preferences.subscriptionRemindersEnabled) {
                  Icons.Rounded.NotificationsActive
                } else {
                  Icons.Rounded.NotificationsOff
                },
                contentDescription = stringResource(R.string.subs_reminders_global_title),
              )
            }
            IconButton(onClick = { showAddDialog = true }) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.subs_add),
              )
            }
          },
        )
      },
    ) { innerPadding ->
      SubscriptionsContent(
        viewModel = viewModel,
        contentPadding = innerPadding,
        bottomExtraPadding = 32.dp,
        externalShowAdd = showAddDialog,
        onExternalAddDismissed = { showAddDialog = false },
        externalShowReminderSettings = showReminderSettings,
        onExternalReminderSettingsDismissed = { showReminderSettings = false },
      )
    }
  }
}

@Composable
fun SubscriptionsContent(
  viewModel: SubscriptionsViewModel,
  contentPadding: PaddingValues,
  bottomExtraPadding: androidx.compose.ui.unit.Dp = 108.dp,
  externalShowAdd: Boolean = false,
  onExternalAddDismissed: () -> Unit = {},
  externalShowReminderSettings: Boolean = false,
  onExternalReminderSettingsDismissed: () -> Unit = {},
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val prefs = state.preferences
  val apriColors = LocalApriColors.current
  val context = LocalContext.current

  var filterIdx by rememberSaveable { mutableIntStateOf(0) }
  var editingRule by remember { mutableStateOf<RecurringRuleEntity?>(null) }
  var showEditor by remember { mutableStateOf(false) }
  var showGlobalReminders by remember { mutableStateOf(false) }
  var pendingDelete by remember { mutableStateOf<RecurringRuleEntity?>(null) }

  val filteredRules = when (filterIdx) {
    0 -> state.allRules.filter { it.isActive }
    1 -> state.allRules.filter { !it.isActive }
    else -> state.allRules
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      top = contentPadding.calculateTopPadding() + 8.dp,
      bottom = contentPadding.calculateBottomPadding() + bottomExtraPadding,
      start = 16.dp,
      end = 16.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Obsidian Metal Hero Card
    item {
      ApriHeroCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.subs_monthly_spend),
              style = MaterialTheme.typography.labelLarge,
              color = Color.White.copy(alpha = 0.74f),
            )
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.14f))
                .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
              Text(
                text = stringResource(R.string.subs_active_count, state.activeCount),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
              )
            }
          }

          AnimatedBalanceText(
            amountMinor = state.monthlyTotalBaseMinor,
            currencyCode = prefs.baseCurrencyCode,
            masked = prefs.privacyMaskEnabled,
            style = MaterialTheme.typography.displaySmall,
            color = Color.White,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(
                R.string.subs_yearly_spend,
                CurrencyFormatter.formatMinor(
                  state.yearlyTotalBaseMinor,
                  prefs.baseCurrencyCode,
                  prefs.privacyMaskEnabled,
                ),
              ),
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White.copy(alpha = 0.8f),
            )
            state.nextUpcoming?.let { next ->
              val days = (next.nextDueEpochDay - LocalDate.now().toEpochDay()).toInt()
              val dueLabel = when {
                days <= 0 -> stringResource(R.string.subs_due_today)
                days == 1 -> stringResource(R.string.subs_due_tomorrow)
                else -> stringResource(R.string.subs_due_in_days, days)
              }
              Text(
                text = "${next.title} · $dueLabel",
                style = MaterialTheme.typography.labelMedium,
                color = apriColors.heroGlow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    // Quick Action Bar (Add + Global Notifications)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = {
            editingRule = null
            showEditor = true
          },
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.subs_add), maxLines = 1, softWrap = false)
        }
        FilledTonalButton(
          onClick = { showGlobalReminders = true },
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = if (prefs.subscriptionRemindersEnabled) {
              Icons.Rounded.NotificationsActive
            } else {
              Icons.Rounded.NotificationsOff
            },
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.subs_reminders_btn), maxLines = 1, softWrap = false)
        }
      }
    }

    // Filter Bar
    item {
      ApriSegmentedBar(
        options = listOf(
          stringResource(R.string.subs_filter_active),
          stringResource(R.string.subs_filter_paused),
          stringResource(R.string.history_filter_all),
        ),
        selectedIndex = filterIdx,
        onSelected = { filterIdx = it },
      )
    }

    if (filteredRules.isEmpty()) {
      item {
        ApriCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            ApriIconBadge(
              icon = Icons.Rounded.Subscriptions,
              tint = MaterialTheme.colorScheme.primary,
              size = 52.dp,
              iconSize = 26.dp,
              cornerRadius = 16.dp,
            )
            Text(
              text = stringResource(R.string.subs_empty_new),
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(filteredRules, key = { it.id }) { rule ->
        SubscriptionCard(
          rule = rule,
          accountName = state.accounts.firstOrNull { it.id == rule.accountId }?.name,
          prefs = prefs,
          onMarkPaid = { viewModel.markPaid(rule) },
          onToggleActive = { viewModel.toggleActive(rule) },
          onEdit = {
            editingRule = rule
            showEditor = true
          },
          onDelete = { pendingDelete = rule },
        )
      }
    }
  }

  if (showEditor || externalShowAdd) {
    SubscriptionEditorDialog(
      existing = if (externalShowAdd) null else editingRule,
      accounts = state.accounts,
      prefs = prefs,
      onDismiss = {
        showEditor = false
        editingRule = null
        onExternalAddDismissed()
      },
      onSave = { title, amountMinor, accountId, period, dueDay, mode, customDays, iconKey, colorHex, isTrial, note ->
        viewModel.saveSubscription(
          existing = if (externalShowAdd) null else editingRule,
          title = title,
          amountMinor = amountMinor,
          accountId = accountId,
          periodUnit = period,
          nextDueEpochDay = dueDay,
          reminderMode = mode,
          customReminderDays = customDays,
          iconKey = iconKey,
          colorHex = colorHex,
          isTrial = isTrial,
          note = note,
        )
        showEditor = false
        editingRule = null
        onExternalAddDismissed()
      },
    )
  }

  if (showGlobalReminders || externalShowReminderSettings) {
    GlobalReminderSettingsDialog(
      prefs = prefs,
      onDismiss = {
        showGlobalReminders = false
        onExternalReminderSettingsDismissed()
      },
      onSave = { enabled, days, hour ->
        viewModel.updateGlobalReminders(context, enabled, days, hour)
        showGlobalReminders = false
        onExternalReminderSettingsDismissed()
      },
      onSendTest = { viewModel.sendTestNotification(context) },
    )
  }

  pendingDelete?.let { rule ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      title = { Text(stringResource(R.string.subs_delete_title)) },
      text = { Text(stringResource(R.string.subs_delete_message, rule.title)) },
      confirmButton = {
        TextButton(
          onClick = {
            viewModel.deleteSubscription(rule)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubscriptionCard(
  rule: RecurringRuleEntity,
  accountName: String?,
  prefs: UserPreferences,
  onMarkPaid: () -> Unit,
  onToggleActive: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val apriColors = LocalApriColors.current
  val todayDay = LocalDate.now().toEpochDay()
  val daysLeft = (rule.nextDueEpochDay - todayDay).toInt()
  val dueDateFormatted = LocalDate.ofEpochDay(rule.nextDueEpochDay)
    .format(DateTimeFormatter.ofPattern("dd MMM"))

  val urgencyColor = when {
    !rule.isActive -> MaterialTheme.colorScheme.onSurfaceVariant
    daysLeft <= 1 -> apriColors.expense
    daysLeft <= 3 -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.onSurfaceVariant
  }
  val dueBadgeText = when {
    !rule.isActive -> stringResource(R.string.subs_paused_badge)
    daysLeft < 0 -> stringResource(R.string.subs_overdue)
    daysLeft == 0 -> stringResource(R.string.subs_due_today)
    daysLeft == 1 -> stringResource(R.string.subs_due_tomorrow)
    else -> stringResource(R.string.subs_due_in_days, daysLeft)
  }

  val effectiveOffsets = SubscriptionReminderEvaluator.effectiveReminderDays(rule, prefs)
  val reminderLabel = if (effectiveOffsets.isEmpty()) {
    stringResource(R.string.subs_reminders_off_short)
  } else {
    effectiveOffsets.sortedDescending().joinToString("·") {
      if (it == 0) "0д" else "${it}д"
    }
  }

  ApriCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ApriIconBadge(
          icon = CategoryIconMapper.iconFor(rule.iconKey),
          tint = Color(rule.colorHex),
          size = 44.dp,
          iconSize = 22.dp,
          cornerRadius = 14.dp,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = rule.title,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (rule.isTrial) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(apriColors.transfer.copy(alpha = 0.14f))
                  .padding(horizontal = 6.dp, vertical = 2.dp),
              ) {
                Text(
                  text = "Trial",
                  style = MaterialTheme.typography.labelMedium,
                  color = apriColors.transfer,
                )
              }
            }
          }
          val periodText = periodLabel(rule.periodUnit)
          val subLine = buildString {
            append(periodText)
            if (!accountName.isNullOrBlank()) {
              append(" · ")
              append(accountName)
            }
          }
          Text(
            text = subLine,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = CurrencyFormatter.formatMinor(
              rule.amountMinor,
              rule.currencyCode,
              prefs.privacyMaskEnabled,
            ),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "$dueDateFormatted · $dueBadgeText",
            style = MaterialTheme.typography.labelMedium,
            color = urgencyColor,
          )
        }
      }

      if (rule.note.isNotBlank()) {
        Text(
          text = rule.note,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 8.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = if (effectiveOffsets.isEmpty()) {
              Icons.Rounded.NotificationsOff
            } else {
              Icons.Rounded.NotificationsActive
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = reminderLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
          if (rule.isActive) {
            FilledTonalButton(
              onClick = onMarkPaid,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
              Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(stringResource(R.string.subs_mark_paid), style = MaterialTheme.typography.labelMedium)
            }
          }
          IconButton(onClick = onToggleActive, modifier = Modifier.size(34.dp)) {
            Icon(
              imageVector = if (rule.isActive) Icons.Rounded.PauseCircleOutline else Icons.Rounded.PlayCircleOutline,
              contentDescription = stringResource(if (rule.isActive) R.string.subs_pause else R.string.subs_resume),
              modifier = Modifier.size(19.dp),
            )
          }
          IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
            Icon(
              imageVector = Icons.Rounded.Edit,
              contentDescription = stringResource(R.string.subs_edit),
              modifier = Modifier.size(18.dp),
            )
          }
          IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = stringResource(R.string.action_delete),
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun periodLabel(period: RecurrencePeriod): String = when (period) {
  RecurrencePeriod.DAILY -> stringResource(R.string.subs_period_daily)
  RecurrencePeriod.WEEKLY -> stringResource(R.string.subs_period_weekly)
  RecurrencePeriod.MONTHLY -> stringResource(R.string.subs_period_monthly)
  RecurrencePeriod.QUARTERLY -> stringResource(R.string.subs_period_quarterly)
  RecurrencePeriod.YEARLY -> stringResource(R.string.subs_period_yearly)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SubscriptionEditorDialog(
  existing: RecurringRuleEntity?,
  accounts: List<AccountEntity>,
  prefs: UserPreferences,
  onDismiss: () -> Unit,
  onSave: (
    title: String,
    amountMinor: Long,
    accountId: Long,
    period: RecurrencePeriod,
    dueDay: Long,
    mode: String,
    customDays: Set<Int>,
    iconKey: String,
    colorHex: Long,
    isTrial: Boolean,
    note: String,
  ) -> Unit,
) {
  var title by remember { mutableStateOf(existing?.title ?: "") }
  var amountText by remember {
    mutableStateOf(
      if (existing != null) String.format(java.util.Locale.US, "%.2f", existing.amountMinor / 100.0) else "",
    )
  }
  var selectedAccountId by remember { mutableLongStateOf(existing?.accountId ?: accounts.firstOrNull()?.id ?: 0L) }
  var period by remember { mutableStateOf(existing?.periodUnit ?: RecurrencePeriod.MONTHLY) }
  var nextDueEpochDay by remember {
    mutableLongStateOf(existing?.nextDueEpochDay ?: LocalDate.now().plusDays(7).toEpochDay())
  }
  var reminderMode by remember { mutableStateOf(existing?.reminderMode ?: "DEFAULT") }
  var customDays by remember {
    mutableStateOf(
      SubscriptionReminderEvaluator.parseReminderDays(existing?.customReminderDaysCsv ?: "7,3,1"),
    )
  }
  var iconKey by remember { mutableStateOf(existing?.iconKey ?: "subscriptions") }
  var colorHex by remember { mutableLongStateOf(existing?.colorHex ?: 0xFFD45A1AL) }
  var isTrial by remember { mutableStateOf(existing?.isTrial ?: false) }
  var note by remember { mutableStateOf(existing?.note ?: "") }
  var showDatePicker by remember { mutableStateOf(false) }

  val dueDateStr = LocalDate.ofEpochDay(nextDueEpochDay).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(stringResource(if (existing == null) R.string.subs_add else R.string.subs_edit))
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (existing == null) {
          Text(stringResource(R.string.subs_presets_label), style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SubscriptionPresets.all) { preset ->
              FilterChip(
                selected = title.equals(preset.title, ignoreCase = true),
                onClick = {
                  title = preset.title
                  iconKey = preset.iconKey
                  colorHex = preset.colorHex
                  period = preset.defaultPeriod
                },
                label = { Text(preset.title) },
              )
            }
          }
        }

        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(stringResource(R.string.subs_name_hint)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it },
          label = { Text(stringResource(R.string.subs_amount_hint)) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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

        Text(stringResource(R.string.subs_period_label), style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          val periods = listOf(
            RecurrencePeriod.WEEKLY,
            RecurrencePeriod.MONTHLY,
            RecurrencePeriod.QUARTERLY,
            RecurrencePeriod.YEARLY,
          )
          items(periods) { item ->
            FilterChip(
              selected = period == item,
              onClick = { period = item },
              label = { Text(periodLabel(item)) },
            )
          }
        }

        OutlinedButton(
          onClick = { showDatePicker = true },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.subs_next_due_date, dueDateStr))
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(stringResource(R.string.subs_trial_label), style = MaterialTheme.typography.bodyMedium)
          Switch(checked = isTrial, onCheckedChange = { isTrial = it })
        }

        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text(stringResource(R.string.subs_note_hint)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Text(stringResource(R.string.subs_reminders_individual_title), style = MaterialTheme.typography.labelLarge)
        val modes = listOf("DEFAULT", "CUSTOM", "OFF")
        ApriSegmentedBar(
          options = listOf(
            stringResource(R.string.subs_reminder_mode_default),
            stringResource(R.string.subs_reminder_mode_custom),
            stringResource(R.string.subs_reminder_mode_off),
          ),
          selectedIndex = modes.indexOf(reminderMode).coerceAtLeast(0),
          onSelected = { idx -> reminderMode = modes[idx] },
        )

        if (reminderMode == "CUSTOM") {
          ReminderOffsetChips(
            selectedOffsets = customDays,
            onToggle = { offset ->
              customDays = if (offset in customDays) customDays - offset else customDays + offset
            },
          )
        } else if (reminderMode == "DEFAULT") {
          val defaultText = if (prefs.defaultSubscriptionReminderDays.isEmpty()) {
            stringResource(R.string.subs_reminders_off_short)
          } else {
            prefs.defaultSubscriptionReminderDays.sortedDescending().joinToString(", ") {
              if (it == 0) "0d" else "${it}d"
            }
          }
          Text(
            text = stringResource(R.string.subs_reminder_inherits, defaultText),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    confirmButton = {
      val amountVal = amountText.replace(",", ".").toDoubleOrNull() ?: 0.0
      TextButton(
        onClick = {
          onSave(
            title,
            (amountVal * 100.0).roundToLong(),
            selectedAccountId,
            period,
            nextDueEpochDay,
            reminderMode,
            customDays,
            iconKey,
            colorHex,
            isTrial,
            note,
          )
        },
        enabled = title.isNotBlank() && amountVal > 0.0 && selectedAccountId > 0L,
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )

  if (showDatePicker) {
    val initialMillis = LocalDate.ofEpochDay(nextDueEpochDay)
      .atStartOfDay(ZoneOffset.UTC)
      .toInstant()
      .toEpochMilli()
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              nextDueEpochDay = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
            }
            showDatePicker = false
          },
        ) {
          Text(stringResource(R.string.action_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderOffsetChips(
  selectedOffsets: Set<Int>,
  onToggle: (Int) -> Unit,
) {
  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    SubscriptionReminderEvaluator.SUPPORTED_OFFSETS.forEach { offset ->
      val label = when (offset) {
        7 -> stringResource(R.string.subs_remind_7d)
        3 -> stringResource(R.string.subs_remind_3d)
        1 -> stringResource(R.string.subs_remind_1d)
        else -> stringResource(R.string.subs_remind_0d)
      }
      FilterChip(
        selected = offset in selectedOffsets,
        onClick = { onToggle(offset) },
        label = { Text(label) },
      )
    }
  }
}

@Composable
private fun GlobalReminderSettingsDialog(
  prefs: UserPreferences,
  onDismiss: () -> Unit,
  onSave: (enabled: Boolean, days: Set<Int>, hour: Int) -> Unit,
  onSendTest: () -> Boolean,
) {
  val context = LocalContext.current
  var enabled by remember { mutableStateOf(prefs.subscriptionRemindersEnabled) }
  var days by remember { mutableStateOf(prefs.defaultSubscriptionReminderDays) }
  var hour by remember { mutableIntStateOf(prefs.subscriptionReminderHour) }
  var testStatus by remember { mutableStateOf<String?>(null) }
  val testSentMsg = stringResource(R.string.subs_test_notif_sent)
  val permissionDeniedMsg = stringResource(R.string.subs_notif_permission_needed)

  val notifPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      enabled = true
    } else {
      testStatus = permissionDeniedMsg
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.subs_reminders_global_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.subs_reminders_master_switch),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
          )
          Switch(
            checked = enabled,
            onCheckedChange = { checked ->
              if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !SubscriptionNotificationHelper.hasNotificationPermission(context)
              ) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              } else {
                enabled = checked
              }
            },
          )
        }

        if (enabled) {
          Text(
            text = stringResource(R.string.subs_reminders_default_days_label),
            style = MaterialTheme.typography.labelLarge,
          )
          ReminderOffsetChips(
            selectedOffsets = days,
            onToggle = { offset ->
              days = if (offset in days) days - offset else days + offset
            },
          )

          Text(
            text = stringResource(R.string.subs_reminders_hour_label),
            style = MaterialTheme.typography.labelLarge,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf(8, 10, 12, 18, 20)) { h ->
              FilterChip(
                selected = hour == h,
                onClick = { hour = h },
                label = { Text(String.format(java.util.Locale.US, "%02d:00", h)) },
              )
            }
          }

          OutlinedButton(
            onClick = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !SubscriptionNotificationHelper.hasNotificationPermission(context)
              ) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              } else {
                val ok = onSendTest()
                testStatus = if (ok) testSentMsg else permissionDeniedMsg
              }
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.subs_test_notif_btn))
          }
          testStatus?.let { msg ->
            Text(
              text = msg,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = { onSave(enabled, days, hour) }) {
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
