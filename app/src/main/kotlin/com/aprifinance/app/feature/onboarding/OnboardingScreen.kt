package com.aprifinance.app.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aprifinance.app.R
import com.aprifinance.app.core.model.SupportedCurrency

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(viewModel: OnboardingViewModel) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val isRussian = state.languageTag == "ru"
  val defaultAccountName = stringResource(R.string.onboarding_account_name_default)

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .padding(24.dp),
    ) {
      Column(
        modifier = Modifier
          .weight(1f)
          .verticalScroll(rememberScrollState()),
      ) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.AccountBalanceWallet,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
          LinearProgressIndicator(
            progress = { if (state.step == 0) 0.5f else 1f },
            modifier = Modifier
              .fillMaxWidth(0.45f)
              .height(6.dp)
              .clip(RoundedCornerShape(3.dp)),
          )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
          text = stringResource(R.string.onboarding_title),
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = stringResource(R.string.onboarding_subtitle),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(32.dp))

        AnimatedContent(targetState = state.step, label = "onboarding_step") { step ->
          if (step == 0) {
            Column {
              Text(
                text = stringResource(R.string.onboarding_step_language),
                style = MaterialTheme.typography.titleMedium,
              )
              Spacer(modifier = Modifier.height(12.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilterChip(
                  selected = state.languageTag == "ru",
                  onClick = { viewModel.selectLanguage("ru") },
                  label = { Text(stringResource(R.string.settings_language_ru)) },
                )
                FilterChip(
                  selected = state.languageTag == "en",
                  onClick = { viewModel.selectLanguage("en") },
                  label = { Text(stringResource(R.string.settings_language_en)) },
                )
              }

              Spacer(modifier = Modifier.height(28.dp))
              Text(
                text = stringResource(R.string.onboarding_step_currency),
                style = MaterialTheme.typography.titleMedium,
              )
              Spacer(modifier = Modifier.height(12.dp))
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                SupportedCurrency.entries.forEach { currency ->
                  FilterChip(
                    selected = state.selectedCurrency == currency,
                    onClick = { viewModel.selectCurrency(currency) },
                    label = {
                      Text("${currency.symbol} ${currency.code} · ${currency.displayName(isRussian)}")
                    },
                  )
                }
              }
            }
          } else {
            Column {
              Text(
                text = stringResource(R.string.onboarding_step_account),
                style = MaterialTheme.typography.titleMedium,
              )
              Spacer(modifier = Modifier.height(16.dp))
              OutlinedTextField(
                value = state.accountName,
                onValueChange = viewModel::updateAccountName,
                label = { Text(stringResource(R.string.onboarding_account_name_label)) },
                placeholder = { Text(defaultAccountName) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
              Spacer(modifier = Modifier.height(16.dp))
              OutlinedTextField(
                value = state.initialBalanceText,
                onValueChange = viewModel::updateInitialBalance,
                label = { Text(stringResource(R.string.onboarding_balance_label)) },
                placeholder = { Text("0.00") },
                suffix = { Text(state.selectedCurrency.symbol) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (state.step == 1) {
          OutlinedButton(
            onClick = viewModel::previousStep,
            modifier = Modifier
              .weight(1f)
              .height(52.dp),
          ) {
            Text(stringResource(R.string.onboarding_back))
          }
        }
        Button(
          onClick = {
            if (state.step == 0) {
              viewModel.nextStep()
            } else {
              viewModel.finishOnboarding(defaultAccountName)
            }
          },
          enabled = !state.isSubmitting,
          modifier = Modifier
            .weight(1.5f)
            .height(52.dp),
        ) {
          Text(
            text = if (state.step == 0) {
              stringResource(R.string.onboarding_next)
            } else {
              stringResource(R.string.onboarding_finish)
            },
          )
        }
      }
    }
  }
}
