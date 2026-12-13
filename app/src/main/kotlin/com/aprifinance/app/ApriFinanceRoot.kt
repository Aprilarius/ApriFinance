package com.aprifinance.app

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.core.os.LocaleListCompat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aprifinance.app.core.data.AppContainer
import com.aprifinance.app.core.ui.components.ApriFloatingNavDock
import com.aprifinance.app.core.ui.components.NavDockItem
import com.aprifinance.app.core.ui.theme.ApriFinanceTheme
import com.aprifinance.app.feature.addtransaction.AddTransactionViewModel
import com.aprifinance.app.feature.addtransaction.QuickAddTransactionSheet
import com.aprifinance.app.feature.analytics.AnalyticsScreen
import com.aprifinance.app.feature.analytics.AnalyticsViewModel
import com.aprifinance.app.feature.bankimport.BankImportScreen
import com.aprifinance.app.feature.bankimport.BankImportViewModel
import com.aprifinance.app.feature.common.AppViewModelFactory
import com.aprifinance.app.feature.dashboard.DashboardScreen
import com.aprifinance.app.feature.dashboard.DashboardViewModel
import com.aprifinance.app.feature.onboarding.OnboardingScreen
import com.aprifinance.app.feature.onboarding.OnboardingViewModel
import com.aprifinance.app.feature.planning.PlanningScreen
import com.aprifinance.app.feature.planning.PlanningViewModel
import com.aprifinance.app.feature.scanner.ReceiptScannerScreen
import com.aprifinance.app.feature.scanner.ReceiptScannerViewModel
import com.aprifinance.app.feature.security.AppLockScreen
import com.aprifinance.app.feature.settings.SettingsScreen
import com.aprifinance.app.feature.settings.SettingsViewModel
import com.aprifinance.app.feature.split.SplitScreen
import com.aprifinance.app.feature.split.SplitViewModel
import com.aprifinance.app.feature.subscriptions.SubscriptionsScreen
import com.aprifinance.app.feature.subscriptions.SubscriptionsViewModel
import com.aprifinance.app.feature.transactions.TransactionsScreen
import com.aprifinance.app.feature.transactions.TransactionsViewModel

private enum class MainTab(
  val labelRes: Int,
  val icon: ImageVector,
) {
  HOME(R.string.nav_dashboard, Icons.Rounded.Home),
  HISTORY(R.string.nav_transactions, Icons.AutoMirrored.Rounded.ReceiptLong),
  PLAN(R.string.nav_planning, Icons.Rounded.CalendarMonth),
  SPLIT(R.string.nav_split, Icons.Rounded.Group),
}

@Composable
fun ApriFinanceRoot(
  container: AppContainer,
  initialAction: String? = null,
  backgroundLockNonce: Int = 0,
  onActionConsumed: () -> Unit = {},
) {
  val prefs by container.preferencesRepository.userPreferences.collectAsStateWithLifecycle(
    initialValue = null,
  )

  val currentPrefs = prefs ?: return
  val context = LocalContext.current
  val lockActive = currentPrefs.appLockEnabled && currentPrefs.pinHash.isNotBlank()
  var isUnlocked by rememberSaveable { mutableStateOf(!lockActive) }

  LaunchedEffect(currentPrefs.languageTag) {
    val active = AppCompatDelegate.getApplicationLocales().toLanguageTags()
    if (!active.startsWith(currentPrefs.languageTag)) {
      AppCompatDelegate.setApplicationLocales(
        LocaleListCompat.forLanguageTags(currentPrefs.languageTag),
      )
    }
  }

  LaunchedEffect(backgroundLockNonce) {
    if (backgroundLockNonce > 0 && lockActive) {
      isUnlocked = false
    }
  }

  LaunchedEffect(lockActive, currentPrefs.privacyMaskEnabled) {
    val window = (context as? Activity)?.window ?: return@LaunchedEffect
    if (lockActive || currentPrefs.privacyMaskEnabled) {
      window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    } else {
      window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
  }

  ApriFinanceTheme(themeMode = currentPrefs.themeMode) {
    if (lockActive && !isUnlocked) {
      AppLockScreen(
        pinHash = currentPrefs.pinHash,
        biometricEnabled = currentPrefs.biometricEnabled,
        onUnlocked = { isUnlocked = true },
      )
    } else if (!currentPrefs.onboardingCompleted) {
      val onboardingVm: OnboardingViewModel = viewModel(
        factory = remember(container) {
          AppViewModelFactory(container) {
            OnboardingViewModel(it.financeRepository, it.preferencesRepository)
          }
        },
      )
      OnboardingScreen(viewModel = onboardingVm)
    } else {
      MainShell(
        container = container,
        initialAction = initialAction,
        onActionConsumed = onActionConsumed,
      )
    }
  }
}

@Composable
private fun MainShell(
  container: AppContainer,
  initialAction: String?,
  onActionConsumed: () -> Unit,
) {
  var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
  var showAddSheet by rememberSaveable { mutableStateOf(false) }
  var showScanner by rememberSaveable { mutableStateOf(false) }
  var showBankImport by rememberSaveable { mutableStateOf(false) }
  var showAnalytics by rememberSaveable { mutableStateOf(false) }
  var showSubscriptions by rememberSaveable { mutableStateOf(false) }
  var showSettings by rememberSaveable { mutableStateOf(false) }

  LaunchedEffect(initialAction) {
    when (initialAction) {
      MainActivity.ACTION_QUICK_ADD -> {
        showAddSheet = true
        onActionConsumed()
      }
      MainActivity.ACTION_OPEN_SCANNER -> {
        showScanner = true
        onActionConsumed()
      }
      MainActivity.ACTION_OPEN_SUBSCRIPTIONS -> {
        showSubscriptions = true
        onActionConsumed()
      }
    }
  }

  val dashboardVm: DashboardViewModel = viewModel(
    factory = remember(container) {
      AppViewModelFactory(container) {
        DashboardViewModel(it.financeRepository, it.preferencesRepository)
      }
    },
  )
  val transactionsVm: TransactionsViewModel = viewModel(
    factory = remember(container) {
      AppViewModelFactory(container) {
        TransactionsViewModel(it.financeRepository, it.preferencesRepository)
      }
    },
  )
  val settingsVm: SettingsViewModel = viewModel(
    factory = remember(container) {
      AppViewModelFactory(container) {
        SettingsViewModel(it.preferencesRepository, it.backupManager, it.financeRepository)
      }
    },
  )
  val addTxVm: AddTransactionViewModel = viewModel(
    factory = remember(container) {
      AppViewModelFactory(container) {
        AddTransactionViewModel(it.financeRepository, it.preferencesRepository)
      }
    },
  )
  val planningVm: PlanningViewModel = viewModel(
    factory = remember(container) {
      AppViewModelFactory(container) {
        PlanningViewModel(it.financeRepository, it.preferencesRepository)
      }
    },
  )
  val splitVm: SplitViewModel = viewModel(
    factory = remember(container) {
      AppViewModelFactory(container) {
        SplitViewModel(it.financeRepository, it.preferencesRepository)
      }
    },
  )
  val scannerVm: ReceiptScannerViewModel = viewModel(
    factory = remember(container) {
      AppViewModelFactory(container) {
        ReceiptScannerViewModel(it.financeRepository, it.preferencesRepository)
      }
    },
  )
  val bankImportVm: BankImportViewModel = viewModel(
    factory = remember(container) {
      AppViewModelFactory(container) {
        BankImportViewModel(it.financeRepository, it.preferencesRepository)
      }
    },
  )
  val analyticsVm: AnalyticsViewModel = viewModel(
    factory = remember(container) {
      AppViewModelFactory(container) {
        AnalyticsViewModel(it.financeRepository, it.preferencesRepository)
      }
    },
  )
  val subscriptionsVm: SubscriptionsViewModel = viewModel(
    factory = remember(container) {
      AppViewModelFactory(container) {
        SubscriptionsViewModel(it.financeRepository, it.preferencesRepository)
      }
    },
  )

  val dockTabs = MainTab.entries.map { tab ->
    NavDockItem(label = stringResource(tab.labelRes), icon = tab.icon)
  }

  Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
      AnimatedContent(
        targetState = selectedTab,
        transitionSpec = {
          (fadeIn(tween(200)) + scaleIn(initialScale = 0.985f, animationSpec = tween(200)))
            .togetherWith(fadeOut(tween(140)))
        },
        label = "mainTabTransition",
      ) { tab ->
        when (tab) {
          MainTab.HOME -> DashboardScreen(
            viewModel = dashboardVm,
            onSeeAllTransactions = { selectedTab = MainTab.HISTORY },
            onOpenScanner = { showScanner = true },
            onOpenBankImport = { showBankImport = true },
            onOpenAnalytics = { showAnalytics = true },
            onOpenSubscriptions = { showSubscriptions = true },
            onOpenSettings = { showSettings = true },
            contentPadding = innerPadding,
          )
          MainTab.HISTORY -> TransactionsScreen(
            viewModel = transactionsVm,
            contentPadding = innerPadding,
          )
          MainTab.PLAN -> PlanningScreen(
            viewModel = planningVm,
            subscriptionsViewModel = subscriptionsVm,
            contentPadding = innerPadding,
          )
          MainTab.SPLIT -> SplitScreen(
            viewModel = splitVm,
            contentPadding = innerPadding,
          )
        }
      }
    }

    ApriFloatingNavDock(
      tabs = dockTabs,
      selectedIndex = selectedTab.ordinal,
      onSelectTab = { index -> selectedTab = MainTab.entries[index] },
      onQuickAdd = { showAddSheet = true },
      quickAddDescription = stringResource(R.string.tx_add_title),
      modifier = Modifier.align(Alignment.BottomCenter),
    )
  }

  if (showAddSheet) {
    QuickAddTransactionSheet(
      viewModel = addTxVm,
      onDismiss = { showAddSheet = false },
    )
  }

  if (showScanner) {
    BackHandler { showScanner = false }
    ReceiptScannerScreen(
      viewModel = scannerVm,
      onClose = { showScanner = false },
    )
  }

  if (showBankImport) {
    BackHandler { showBankImport = false }
    BankImportScreen(
      viewModel = bankImportVm,
      onClose = { showBankImport = false },
    )
  }

  if (showAnalytics) {
    BackHandler { showAnalytics = false }
    AnalyticsScreen(
      viewModel = analyticsVm,
      onClose = { showAnalytics = false },
    )
  }

  if (showSettings) {
    BackHandler { showSettings = false }
    SettingsScreen(
      viewModel = settingsVm,
      onOpenBankImport = {
        showSettings = false
        showBankImport = true
      },
      onClose = { showSettings = false },
    )
  }

  if (showSubscriptions) {
    BackHandler { showSubscriptions = false }
    SubscriptionsScreen(
      viewModel = subscriptionsVm,
      onClose = { showSubscriptions = false },
    )
  }
}
