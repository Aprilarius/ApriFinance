package com.aprifinance.app.feature.analytics

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aprifinance.app.R
import com.aprifinance.app.core.ai.AiSource
import com.aprifinance.app.core.model.CurrencyFormatter
import com.aprifinance.app.core.ui.components.ApriCard
import com.aprifinance.app.core.ui.components.ApriHeroCard
import com.aprifinance.app.core.ui.theme.LocalApriColors
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
  viewModel: AnalyticsViewModel,
  onClose: () -> Unit,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val prefs = state.preferences
  val snapshot = state.snapshot

  LaunchedEffect(snapshot.totalExpense30dMinor, snapshot.totalIncome30dMinor) {
    if (state.aiInsight == null && !state.isGeneratingAi) {
      viewModel.refreshAiInsight()
    }
  }

  Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Scaffold(
      topBar = {
        TopAppBar(
          title = { Text(stringResource(R.string.analytics_title)) },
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
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // On-Device AI Summary Card
        item {
          ApriHeroCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                  )
                  Text(
                    text = stringResource(R.string.analytics_ai_card_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                  )
                }
                IconButton(onClick = viewModel::refreshAiInsight, enabled = !state.isGeneratingAi) {
                  if (state.isGeneratingAi) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(18.dp),
                      strokeWidth = 2.dp,
                      color = Color.White,
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Rounded.Refresh,
                      contentDescription = stringResource(R.string.analytics_refresh),
                      tint = Color.White,
                    )
                  }
                }
              }

              state.aiInsight?.let { insight ->
                Text(
                  text = insight.text,
                  style = MaterialTheme.typography.bodyLarge,
                  color = Color.White.copy(alpha = 0.92f),
                )
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                  Text(
                    text = if (insight.source == AiSource.GEMINI_NANO) {
                      stringResource(R.string.analytics_source_gemini)
                    } else {
                      stringResource(R.string.analytics_source_local)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                  )
                }
              }
            }
          }
        }

        // 30d Income & Expense KPIs
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            ApriCard(
              modifier = Modifier.weight(1f),
              cornerRadius = 20.dp,
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Text(
                  text = stringResource(R.string.analytics_income_30d),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = CurrencyFormatter.formatMinor(
                    snapshot.totalIncome30dMinor,
                    prefs.baseCurrencyCode,
                    prefs.privacyMaskEnabled,
                  ),
                  style = MaterialTheme.typography.titleLarge,
                  color = LocalApriColors.current.income,
                )
              }
            }
            ApriCard(
              modifier = Modifier.weight(1f),
              cornerRadius = 20.dp,
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Text(
                  text = stringResource(R.string.analytics_expense_30d),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = CurrencyFormatter.formatMinor(
                    snapshot.totalExpense30dMinor,
                    prefs.baseCurrencyCode,
                    prefs.privacyMaskEnabled,
                  ),
                  style = MaterialTheme.typography.titleLarge,
                  color = LocalApriColors.current.expense,
                )
              }
            }
          }
        }

        // Category Breakdown
        if (snapshot.categoryBreakdown.isNotEmpty()) {
          item {
            ApriCard(
              modifier = Modifier.fillMaxWidth(),
              cornerRadius = 22.dp,
            ) {
              Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                  text = stringResource(R.string.analytics_categories_title),
                  style = MaterialTheme.typography.titleMedium,
                )
                snapshot.categoryBreakdown.take(6).forEach { cat ->
                  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(cat.categoryName, style = MaterialTheme.typography.bodyMedium)
                      Text(
                        text = CurrencyFormatter.formatMinor(
                          cat.totalMinor,
                          prefs.baseCurrencyCode,
                          prefs.privacyMaskEnabled,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                      )
                    }
                    LinearProgressIndicator(
                      progress = { cat.sharePercent.coerceIn(0f, 1f) },
                      color = Color(cat.colorHex),
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    )
                  }
                }
              }
            }
          }
        }

        // Hidden Leaks & Anomalies
        if (snapshot.anomalies.isNotEmpty()) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)),
            ) {
              Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                  text = stringResource(R.string.analytics_anomalies_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
                snapshot.anomalies.forEach { anomaly ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = anomaly.merchant,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                      )
                      Text(
                        text = "${anomaly.categoryName} · ${String.format(java.util.Locale.US, "%.1f", anomaly.multiplier)}×",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                      )
                    }
                    Text(
                      text = CurrencyFormatter.formatMinor(
                        anomaly.amountMinor,
                        prefs.baseCurrencyCode,
                        prefs.privacyMaskEnabled,
                      ),
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                  }
                }
              }
            }
          }
        }

        if (snapshot.hiddenLeaks.isNotEmpty()) {
          item {
            ApriCard(
              modifier = Modifier.fillMaxWidth(),
              cornerRadius = 20.dp,
            ) {
              Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.analytics_leaks_title), style = MaterialTheme.typography.titleMedium)
                snapshot.hiddenLeaks.forEach { leak ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(leak.merchant, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                      Text(
                        text = stringResource(
                          R.string.analytics_leak_detail,
                          leak.occurrencesCount,
                          CurrencyFormatter.formatMinor(leak.averageMinor, prefs.baseCurrencyCode, prefs.privacyMaskEnabled),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    Text(
                      text = CurrencyFormatter.formatMinor(leak.totalMinor, prefs.baseCurrencyCode, prefs.privacyMaskEnabled),
                      style = MaterialTheme.typography.labelLarge,
                      color = LocalApriColors.current.expense,
                    )
                  }
                }
              }
            }
          }
        }

        // Interactive "What If?" Simulator
        item {
          ApriCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
          ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text(
                text = stringResource(R.string.whatif_title),
                style = MaterialTheme.typography.titleLarge,
              )

              if (state.goals.isNotEmpty()) {
                Text(stringResource(R.string.whatif_goal_label), style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  items(state.goals, key = { it.id }) { goal ->
                    FilterChip(
                      selected = state.selectedGoalId == goal.id,
                      onClick = { viewModel.selectGoal(goal.id) },
                      label = { Text(goal.title) },
                    )
                  }
                }
              }

              val (cutMax, incomeMax) = when (prefs.baseCurrencyCode.uppercase()) {
                "KZT" -> 200_000f to 500_000f
                "RUB", "TRY", "UAH" -> 50_000f to 100_000f
                else -> 1_000f to 2_000f
              }
              val cutStep = if (cutMax > 5_000f) 500L else 10L
              val cutValue = (state.expenseCutMinor / 100L).toFloat().coerceIn(0f, cutMax)
              val incomeValue = (state.extraIncomeMinor / 100L).toFloat().coerceIn(0f, incomeMax)

              Text(
                text = stringResource(
                  R.string.whatif_cut_expense,
                  CurrencyFormatter.formatMinor(state.expenseCutMinor, prefs.baseCurrencyCode, prefs.privacyMaskEnabled),
                ),
                style = MaterialTheme.typography.bodyMedium,
              )
              Slider(
                value = cutValue,
                onValueChange = { viewModel.updateExpenseCut(((it.roundToLong() / cutStep) * cutStep) * 100L) },
                valueRange = 0f..cutMax,
              )

              Text(
                text = stringResource(
                  R.string.whatif_extra_income,
                  CurrencyFormatter.formatMinor(state.extraIncomeMinor, prefs.baseCurrencyCode, prefs.privacyMaskEnabled),
                ),
                style = MaterialTheme.typography.bodyMedium,
              )
              Slider(
                value = incomeValue,
                onValueChange = { viewModel.updateExtraIncome(((it.roundToLong() / cutStep) * cutStep) * 100L) },
                valueRange = 0f..incomeMax,
              )

              val sim = state.whatIfResult
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = stringResource(
                    R.string.whatif_yearly_extra,
                    CurrencyFormatter.formatMinor(sim.yearlyExtraSavedMinor, prefs.baseCurrencyCode, prefs.privacyMaskEnabled),
                  ),
                  style = MaterialTheme.typography.titleMedium,
                  color = LocalApriColors.current.income,
                )
                Text(
                  text = stringResource(
                    R.string.whatif_daily_boost,
                    CurrencyFormatter.formatMinor(sim.newDailySafeBoostMinor, prefs.baseCurrencyCode, prefs.privacyMaskEnabled),
                  ),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
                if (sim.monthsSaved > 0) {
                  Text(
                    text = stringResource(R.string.whatif_months_saved, sim.monthsSaved),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
