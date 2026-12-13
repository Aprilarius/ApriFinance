package com.aprifinance.app.feature.planning

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aprifinance.app.R
import com.aprifinance.app.core.data.local.entity.AccountEntity
import com.aprifinance.app.core.data.local.entity.CategoryEntity
import com.aprifinance.app.core.data.local.entity.GoalEntity
import com.aprifinance.app.core.data.local.entity.RecurringRuleEntity
import com.aprifinance.app.core.domain.CashFlowPoint
import com.aprifinance.app.core.model.CurrencyFormatter
import com.aprifinance.app.core.model.RecurrencePeriod
import com.aprifinance.app.core.model.SupportedCurrency
import com.aprifinance.app.core.model.TransactionType
import com.aprifinance.app.core.ui.components.ApriCard
import com.aprifinance.app.core.ui.components.ApriSegmentedBar
import com.aprifinance.app.core.ui.theme.LocalApriColors
import com.aprifinance.app.feature.subscriptions.SubscriptionsContent
import com.aprifinance.app.feature.subscriptions.SubscriptionsViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.max

private enum class PlanningSubTab {
  CASH_FLOW,
  GOALS,
  SUBSCRIPTIONS,
}

@Composable
fun PlanningScreen(
  viewModel: PlanningViewModel,
  subscriptionsViewModel: SubscriptionsViewModel,
  contentPadding: PaddingValues,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val prefs = state.preferences
  var subTab by rememberSaveable { mutableStateOf(PlanningSubTab.CASH_FLOW) }
  var showAddGoal by remember { mutableStateOf(false) }
  var topUpGoal by remember { mutableStateOf<GoalEntity?>(null) }
  var showAddRule by remember { mutableStateOf(false) }

  if (subTab == PlanningSubTab.SUBSCRIPTIONS) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(top = contentPadding.calculateTopPadding() + 8.dp),
    ) {
      Text(
        text = stringResource(R.string.planning_title),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 16.dp),
      )
      Spacer(modifier = Modifier.height(16.dp))
      ApriSegmentedBar(
        options = listOf(
          stringResource(R.string.planning_tab_cashflow),
          stringResource(R.string.planning_tab_goals),
          stringResource(R.string.planning_tab_subscriptions),
        ),
        selectedIndex = subTab.ordinal,
        onSelected = { idx -> subTab = PlanningSubTab.entries[idx] },
        modifier = Modifier.padding(horizontal = 16.dp),
      )
      Spacer(modifier = Modifier.height(8.dp))
      SubscriptionsContent(
        viewModel = subscriptionsViewModel,
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
      )
    }
    return
  }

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
      Text(
        text = stringResource(R.string.planning_title),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
      )
    }

    item {
      ApriSegmentedBar(
        options = listOf(
          stringResource(R.string.planning_tab_cashflow),
          stringResource(R.string.planning_tab_goals),
          stringResource(R.string.planning_tab_subscriptions),
        ),
        selectedIndex = subTab.ordinal,
        onSelected = { idx -> subTab = PlanningSubTab.entries[idx] },
      )
    }

    when (subTab) {
      PlanningSubTab.CASH_FLOW -> {
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(30, 60, 90).forEach { horizon ->
              FilterChip(
                selected = state.selectedHorizonDays == horizon,
                onClick = { viewModel.selectHorizon(horizon) },
                label = { Text(stringResource(R.string.planning_horizon_days, horizon)) },
              )
            }
          }
        }

        val overdraftDate = state.forecast.firstOverdraftDate
        if (state.forecast.hasOverdraftRisk && overdraftDate != null) {
          item {
            val formattedDate = overdraftDate.format(
              DateTimeFormatter.ofPattern("dd MMM"),
            )
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
              ),
            ) {
              Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.WarningAmber,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onErrorContainer,
                )
                Column {
                  Text(
                    text = stringResource(R.string.planning_overdraft_warning, formattedDate),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                  )
                  Text(
                    text = stringResource(R.string.planning_overdraft_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                  )
                }
              }
            }
          }
        }

        item {
          ApriCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              CashFlowChart(
                points = state.forecast.points,
                hasOverdraftRisk = state.forecast.hasOverdraftRisk,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(170.dp),
              )
              if (state.recurringRules.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = stringResource(R.string.planning_no_events),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            KpiCard(
              title = stringResource(R.string.planning_ending_balance),
              value = CurrencyFormatter.formatMinor(
                state.forecast.endingBalanceMinor,
                prefs.baseCurrencyCode,
                prefs.privacyMaskEnabled,
              ),
              isNegative = state.forecast.endingBalanceMinor < 0L,
              modifier = Modifier.weight(1f),
            )
            KpiCard(
              title = stringResource(R.string.planning_lowest_balance),
              value = CurrencyFormatter.formatMinor(
                state.forecast.lowestBalanceMinor,
                prefs.baseCurrencyCode,
                prefs.privacyMaskEnabled,
              ),
              isNegative = state.forecast.lowestBalanceMinor < 0L,
              modifier = Modifier.weight(1f),
            )
          }
        }

        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = stringResource(R.string.planning_safe_breakdown),
                style = MaterialTheme.typography.titleMedium,
              )
              BreakdownRow(
                label = stringResource(R.string.planning_liquid_balance),
                value = CurrencyFormatter.formatMinor(
                  state.liquidBalanceBaseMinor,
                  prefs.baseCurrencyCode,
                  prefs.privacyMaskEnabled,
                ),
              )
              BreakdownRow(
                label = stringResource(R.string.planning_reserved_obligations),
                value = CurrencyFormatter.formatMinor(
                  state.reservedObligationsMinor,
                  prefs.baseCurrencyCode,
                  prefs.privacyMaskEnabled,
                ),
              )
              BreakdownRow(
                label = stringResource(R.string.planning_reserved_goals),
                value = CurrencyFormatter.formatMinor(
                  state.reservedGoalsMinor,
                  prefs.baseCurrencyCode,
                  prefs.privacyMaskEnabled,
                ),
              )
              HorizontalDivider()
              BreakdownRow(
                label = stringResource(R.string.dashboard_safe_to_spend),
                value = CurrencyFormatter.formatMinor(
                  state.safeToSpend.remainingTodayMinor,
                  prefs.baseCurrencyCode,
                  prefs.privacyMaskEnabled,
                ),
                highlight = true,
              )
            }
          }
        }
      }

      PlanningSubTab.GOALS -> {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.planning_tab_goals),
              style = MaterialTheme.typography.titleLarge,
            )
            FilledTonalButton(onClick = { showAddGoal = true }) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.goals_add))
            }
          }
        }

        if (state.goals.isEmpty()) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
              ),
            ) {
              Text(
                text = stringResource(R.string.goals_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp),
              )
            }
          }
        } else {
          items(state.goals, key = { it.id }) { goal ->
            GoalCard(
              goal = goal,
              masked = prefs.privacyMaskEnabled,
              onTopUp = { topUpGoal = goal },
              onDelete = { viewModel.deleteGoal(goal) },
            )
          }
        }
      }

      PlanningSubTab.SUBSCRIPTIONS -> {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.planning_tab_subscriptions),
              style = MaterialTheme.typography.titleLarge,
            )
            FilledTonalButton(onClick = { showAddRule = true }) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.subs_add))
            }
          }
        }

        if (state.recurringRules.isEmpty()) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
              ),
            ) {
              Text(
                text = stringResource(R.string.subs_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp),
              )
            }
          }
        } else {
          items(state.recurringRules, key = { it.id }) { rule ->
            RecurringRuleCard(
              rule = rule,
              masked = prefs.privacyMaskEnabled,
              onPayNow = { viewModel.markRecurringPaid(rule) },
              onDelete = { viewModel.deleteRecurringRule(rule) },
            )
          }
        }
      }
    }
  }

  if (showAddGoal) {
    AddGoalDialog(
      defaultCurrency = prefs.baseCurrencyCode,
      onDismiss = { showAddGoal = false },
      onConfirm = { title, target, currency, deadlineMonths, roundUpMinor, incomePct ->
        viewModel.createGoal(title, target, currency, deadlineMonths, roundUpMinor, incomePct)
        showAddGoal = false
      },
    )
  }

  topUpGoal?.let { goal ->
    ContributeGoalDialog(
      goal = goal,
      onDismiss = { topUpGoal = null },
      onConfirm = { amountText ->
        viewModel.contributeToGoal(goal.id, amountText)
        topUpGoal = null
      },
    )
  }

  if (showAddRule) {
    AddRecurringRuleDialog(
      accounts = state.accounts,
      categories = state.categories,
      isRussian = prefs.languageTag == "ru",
      onDismiss = { showAddRule = false },
      onConfirm = { title, type, amount, accountId, categoryId, period, dueInDays ->
        viewModel.createRecurringRule(title, type, amount, accountId, categoryId, period, dueInDays)
        showAddRule = false
      },
    )
  }
}

@Composable
private fun CashFlowChart(
  points: List<CashFlowPoint>,
  hasOverdraftRisk: Boolean,
  modifier: Modifier = Modifier,
) {
  val lineColor = if (hasOverdraftRisk) LocalApriColors.current.expense else MaterialTheme.colorScheme.primary
  val zeroLineColor = MaterialTheme.colorScheme.outline

  Canvas(modifier = modifier) {
    if (points.size < 2) return@Canvas
    val minBal = minOf(0L, points.minOf { it.projectedBalanceMinor })
    val maxBal = max(1L, points.maxOf { it.projectedBalanceMinor })
    val range = (maxBal - minBal).coerceAtLeast(1L).toFloat()

    val w = size.width
    val h = size.height
    val stepX = w / (points.size - 1).coerceAtLeast(1)

    fun yFor(value: Long): Float {
      val normalized = (value - minBal).toFloat() / range
      return h - (normalized * (h * 0.86f)) - (h * 0.07f)
    }

    val zeroY = yFor(0L)
    drawLine(
      color = zeroLineColor,
      start = Offset(0f, zeroY),
      end = Offset(w, zeroY),
      strokeWidth = 2f,
      pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)),
    )

    val linePath = Path()
    val fillPath = Path()
    points.forEachIndexed { idx, pt ->
      val x = idx * stepX
      val y = yFor(pt.projectedBalanceMinor)
      if (idx == 0) {
        linePath.moveTo(x, y)
        fillPath.moveTo(x, h)
        fillPath.lineTo(x, y)
      } else {
        linePath.lineTo(x, y)
        fillPath.lineTo(x, y)
      }
    }
    fillPath.lineTo((points.size - 1) * stepX, h)
    fillPath.close()

    drawPath(
      path = fillPath,
      brush = Brush.verticalGradient(
        colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
      ),
    )
    drawPath(
      path = linePath,
      color = lineColor,
      style = Stroke(width = 5f, cap = StrokeCap.Round),
    )
  }
}

@Composable
private fun KpiCard(
  title: String,
  value: String,
  isNegative: Boolean,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = if (isNegative) LocalApriColors.current.expense else MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun BreakdownRow(
  label: String,
  value: String,
  highlight: Boolean = false,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = if (highlight) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
      fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
      color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalCard(
  goal: GoalEntity,
  masked: Boolean,
  onTopUp: () -> Unit,
  onDelete: () -> Unit,
) {
  val progress = if (goal.targetAmountMinor > 0L) {
    (goal.currentAmountMinor.toFloat() / goal.targetAmountMinor.toFloat()).coerceIn(0f, 1f)
  } else {
    0f
  }
  val pct = (progress * 100f).toInt()

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ),
  ) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = goal.title,
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = "$pct%",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = stringResource(R.string.action_delete),
            modifier = Modifier.size(18.dp),
          )
        }
      }

      LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp)
          .clip(RoundedCornerShape(4.dp)),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val currentText = CurrencyFormatter.formatMinor(goal.currentAmountMinor, goal.currencyCode, masked)
        val targetText = CurrencyFormatter.formatMinor(goal.targetAmountMinor, goal.currencyCode, masked)
        Text(
          text = "$currentText / $targetText",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onTopUp) {
          Text(stringResource(R.string.goals_top_up))
        }
      }

      if (goal.roundUpStepMinor > 0L || goal.incomePercentRule > 0) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (goal.roundUpStepMinor > 0L) {
            val stepText = CurrencyFormatter.formatMinor(goal.roundUpStepMinor, goal.currencyCode, false)
            AssistChip(
              onClick = {},
              label = { Text(stringResource(R.string.goals_badge_roundup, stepText)) },
            )
          }
          if (goal.incomePercentRule > 0) {
            AssistChip(
              onClick = {},
              label = { Text(stringResource(R.string.goals_badge_income, goal.incomePercentRule)) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun RecurringRuleCard(
  rule: RecurringRuleEntity,
  masked: Boolean,
  onPayNow: () -> Unit,
  onDelete: () -> Unit,
) {
  val today = LocalDate.now()
  val dueDate = LocalDate.ofEpochDay(rule.nextDueEpochDay)
  val daysUntil = ChronoUnit.DAYS.between(today, dueDate).toInt()
  val dueBadge = when {
    daysUntil < 0 -> stringResource(R.string.subs_overdue)
    daysUntil == 0 -> stringResource(R.string.subs_due_today)
    else -> stringResource(R.string.subs_due_in_days, daysUntil)
  }
  val periodText = when (rule.periodUnit) {
    RecurrencePeriod.DAILY -> stringResource(R.string.subs_period_daily)
    RecurrencePeriod.WEEKLY -> stringResource(R.string.subs_period_weekly)
    RecurrencePeriod.MONTHLY -> stringResource(R.string.subs_period_monthly)
    RecurrencePeriod.QUARTERLY -> stringResource(R.string.subs_period_quarterly)
    RecurrencePeriod.YEARLY -> stringResource(R.string.subs_period_yearly)
  }

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = rule.title, style = MaterialTheme.typography.titleMedium)
        Text(
          text = "$periodText · $dueBadge",
          style = MaterialTheme.typography.bodyMedium,
          color = if (daysUntil <= 0) LocalApriColors.current.expense else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = CurrencyFormatter.formatMinor(
            amountMinor = if (rule.type == TransactionType.EXPENSE) -rule.amountMinor else rule.amountMinor,
            currencyCode = rule.currencyCode,
            masked = masked,
            showPlusSign = rule.type == TransactionType.INCOME,
          ),
          style = MaterialTheme.typography.labelLarge,
          color = if (rule.type == TransactionType.INCOME) LocalApriColors.current.income else LocalApriColors.current.expense,
        )
      }
      Button(onClick = onPayNow) {
        Text(stringResource(R.string.subs_pay_now))
      }
      IconButton(onClick = onDelete) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = stringResource(R.string.action_delete),
        )
      }
    }
  }
}

@Composable
private fun AddGoalDialog(
  defaultCurrency: String,
  onDismiss: () -> Unit,
  onConfirm: (String, String, String, Int?, Long, Int) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var target by remember { mutableStateOf("") }
  var currency by remember { mutableStateOf(SupportedCurrency.fromCode(defaultCurrency)) }
  var deadlineMonths by remember { mutableStateOf<Int?>(6) }
  var roundUpStep by remember { mutableLongStateOf(100L) }
  var incomePct by remember { mutableIntStateOf(0) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.goals_add)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(stringResource(R.string.goals_title_label)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = target,
          onValueChange = { target = it },
          label = { Text(stringResource(R.string.goals_target_label)) },
          suffix = { Text(currency.symbol) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(R.string.goals_deadline_months), style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          item {
            FilterChip(
              selected = deadlineMonths == null,
              onClick = { deadlineMonths = null },
              label = { Text(stringResource(R.string.goals_no_deadline)) },
            )
          }
          items(listOf(3, 6, 12, 24)) { months ->
            FilterChip(
              selected = deadlineMonths == months,
              onClick = { deadlineMonths = months },
              label = { Text("$months") },
            )
          }
        }
        Text(stringResource(R.string.goals_roundup_label), style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          item {
            FilterChip(
              selected = roundUpStep == 0L,
              onClick = { roundUpStep = 0L },
              label = { Text(stringResource(R.string.goals_roundup_off)) },
            )
          }
          items(listOf(100L, 500L, 1000L)) { step ->
            FilterChip(
              selected = roundUpStep == step,
              onClick = { roundUpStep = step },
              label = { Text("${step / 100} ${currency.symbol}") },
            )
          }
        }
        Text(stringResource(R.string.goals_income_pct_label), style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(listOf(0, 5, 10, 20)) { pct ->
            FilterChip(
              selected = incomePct == pct,
              onClick = { incomePct = pct },
              label = { Text("$pct%") },
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = { onConfirm(title, target, currency.code, deadlineMonths, roundUpStep, incomePct) },
        enabled = title.isNotBlank() && target.isNotBlank(),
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
private fun ContributeGoalDialog(
  goal: GoalEntity,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var amount by remember { mutableStateOf("") }
  val symbol = SupportedCurrency.fromCode(goal.currencyCode).symbol
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.goals_top_up_title)) },
    text = {
      OutlinedTextField(
        value = amount,
        onValueChange = { amount = it },
        label = { Text(stringResource(R.string.goals_top_up_amount)) },
        suffix = { Text(symbol) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    },
    confirmButton = {
      TextButton(onClick = { onConfirm(amount) }, enabled = amount.isNotBlank()) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}

@Composable
private fun AddRecurringRuleDialog(
  accounts: List<AccountEntity>,
  categories: List<CategoryEntity>,
  isRussian: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (String, TransactionType, String, Long, Long?, RecurrencePeriod, Int) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var type by remember { mutableStateOf(TransactionType.EXPENSE) }
  var amount by remember { mutableStateOf("") }
  var selectedAccountId by remember { mutableLongStateOf(accounts.firstOrNull()?.id ?: 0L) }
  var period by remember { mutableStateOf(RecurrencePeriod.MONTHLY) }
  var dueInDaysText by remember { mutableStateOf("1") }
  val matchingCategory = categories.firstOrNull { it.type == type }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.subs_add)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = type == TransactionType.EXPENSE,
            onClick = { type = TransactionType.EXPENSE },
            label = { Text(stringResource(R.string.tx_type_expense)) },
          )
          FilterChip(
            selected = type == TransactionType.INCOME,
            onClick = { type = TransactionType.INCOME },
            label = { Text(stringResource(R.string.tx_type_income)) },
          )
        }
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(stringResource(R.string.subs_title_label)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = amount,
          onValueChange = { amount = it },
          label = { Text(stringResource(R.string.subs_amount_label)) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(R.string.tx_account), style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(accounts, key = { it.id }) { acc ->
            FilterChip(
              selected = selectedAccountId == acc.id,
              onClick = { selectedAccountId = acc.id },
              label = { Text(acc.name) },
            )
          }
        }
        Text(stringResource(R.string.subs_period_label), style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(RecurrencePeriod.entries) { item ->
            val labelRes = when (item) {
              RecurrencePeriod.DAILY -> R.string.subs_period_daily
              RecurrencePeriod.WEEKLY -> R.string.subs_period_weekly
              RecurrencePeriod.MONTHLY -> R.string.subs_period_monthly
              RecurrencePeriod.QUARTERLY -> R.string.subs_period_quarterly
              RecurrencePeriod.YEARLY -> R.string.subs_period_yearly
            }
            FilterChip(
              selected = period == item,
              onClick = { period = item },
              label = { Text(stringResource(labelRes)) },
            )
          }
        }
        OutlinedTextField(
          value = dueInDaysText,
          onValueChange = { dueInDaysText = it.filter { ch -> ch.isDigit() } },
          label = { Text(stringResource(R.string.subs_first_due_days)) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          onConfirm(
            title,
            type,
            amount,
            selectedAccountId,
            matchingCategory?.id,
            period,
            dueInDaysText.toIntOrNull() ?: 1,
          )
        },
        enabled = title.isNotBlank() && amount.isNotBlank() && selectedAccountId > 0L,
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}
