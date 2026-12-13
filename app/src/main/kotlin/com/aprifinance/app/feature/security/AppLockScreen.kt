package com.aprifinance.app.feature.security

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.aprifinance.app.R
import com.aprifinance.app.core.security.PinHashUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_PIN_ATTEMPTS = 5
private const val LOCKOUT_SECONDS = 15

@Composable
fun AppLockScreen(
  pinHash: String,
  biometricEnabled: Boolean,
  onUnlocked: () -> Unit,
) {
  val context = LocalContext.current
  val activity = context as? FragmentActivity
  val coroutineScope = rememberCoroutineScope()
  var pinInput by remember { mutableStateOf("") }
  var hasError by remember { mutableStateOf(false) }
  var isVerifying by remember { mutableStateOf(false) }
  var failedAttempts by remember { mutableIntStateOf(0) }
  var lockoutSecondsRemaining by remember { mutableIntStateOf(0) }

  LaunchedEffect(lockoutSecondsRemaining) {
    if (lockoutSecondsRemaining > 0) {
      delay(1_000L)
      lockoutSecondsRemaining--
    }
  }

  val canUseBiometric = remember(context, biometricEnabled) {
    if (!biometricEnabled || activity == null) {
      false
    } else {
      val manager = BiometricManager.from(context)
      manager.canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
          BiometricManager.Authenticators.BIOMETRIC_WEAK,
      ) == BiometricManager.BIOMETRIC_SUCCESS
    }
  }

  val promptTitle = stringResource(R.string.lock_biometric_title)
  val promptSubtitle = stringResource(R.string.lock_biometric_subtitle)
  val promptCancel = stringResource(R.string.action_cancel)

  fun launchBiometric() {
    if (!canUseBiometric || activity == null) return
    try {
      val executor = ContextCompat.getMainExecutor(context)
      val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
          override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            onUnlocked()
          }
        },
      )
      val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(promptTitle)
        .setSubtitle(promptSubtitle)
        .setNegativeButtonText(promptCancel)
        .build()
      prompt.authenticate(info)
    } catch (_: Throwable) {
    }
  }

  LaunchedEffect(canUseBiometric) {
    if (canUseBiometric) {
      launchBiometric()
    }
  }

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(modifier = Modifier.height(32.dp))
        Icon(
          imageVector = Icons.Rounded.Lock,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(44.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = stringResource(R.string.lock_enter_pin),
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
        )
        if (lockoutSecondsRemaining > 0) {
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.lock_too_many_attempts, lockoutSecondsRemaining),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
          )
        } else if (hasError) {
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.lock_wrong_pin),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
          )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          repeat(4) { idx ->
            val filled = idx < pinInput.length
            Box(
              modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(
                  if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                ),
            )
          }
        }
      }

      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        val rows = listOf(
          listOf("1", "2", "3"),
          listOf("4", "5", "6"),
          listOf("7", "8", "9"),
          listOf(if (canUseBiometric) "BIO" else "", "0", "DEL"),
        )
        rows.forEach { row ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            row.forEach { key ->
              if (key.isEmpty()) {
                Spacer(modifier = Modifier.weight(1f))
              } else {
                FilledTonalButton(
                  onClick = {
                    if (isVerifying || lockoutSecondsRemaining > 0) return@FilledTonalButton
                    when (key) {
                      "BIO" -> launchBiometric()
                      "DEL" -> {
                        hasError = false
                        pinInput = pinInput.dropLast(1)
                      }
                      else -> {
                        if (pinInput.length < 4) {
                          val next = pinInput + key
                          pinInput = next
                          hasError = false
                          if (next.length == 4) {
                            isVerifying = true
                            coroutineScope.launch {
                              val valid = withContext(Dispatchers.Default) {
                                PinHashUtil.verifyPin(next, pinHash)
                              }
                              isVerifying = false
                              if (valid) {
                                failedAttempts = 0
                                onUnlocked()
                              } else {
                                failedAttempts++
                                hasError = true
                                pinInput = ""
                                if (failedAttempts >= MAX_PIN_ATTEMPTS) {
                                  failedAttempts = 0
                                  lockoutSecondsRemaining = LOCKOUT_SECONDS
                                }
                              }
                            }
                          }
                        }
                      }
                    }
                  },
                  enabled = !isVerifying && lockoutSecondsRemaining == 0,
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier
                    .weight(1f)
                    .height(58.dp),
                ) {
                  when (key) {
                    "BIO" -> Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                    "DEL" -> Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = null)
                    else -> Text(
                      text = key,
                      style = MaterialTheme.typography.titleLarge,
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
}
