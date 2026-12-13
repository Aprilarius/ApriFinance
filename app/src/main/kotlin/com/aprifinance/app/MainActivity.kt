package com.aprifinance.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.aprifinance.app.feature.widget.WidgetUpdater

class MainActivity : AppCompatActivity() {
  private var widgetAction by mutableStateOf<String?>(null)
  private var backgroundLockNonce by mutableIntStateOf(0)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    widgetAction = intent?.getStringExtra(EXTRA_WIDGET_ACTION)
    val container = (application as ApriFinanceApp).container
    setContent {
      ApriFinanceRoot(
        container = container,
        initialAction = widgetAction,
        backgroundLockNonce = backgroundLockNonce,
        onActionConsumed = { widgetAction = null },
      )
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    widgetAction = intent.getStringExtra(EXTRA_WIDGET_ACTION)
  }

  override fun onStop() {
    super.onStop()
    if (!isChangingConfigurations) {
      backgroundLockNonce++
    }
    WidgetUpdater.refreshAll(this)
  }

  companion object {
    const val EXTRA_WIDGET_ACTION = "widget_action"
    const val ACTION_QUICK_ADD = "quick_add"
    const val ACTION_OPEN_SCANNER = "open_scanner"
    const val ACTION_OPEN_SUBSCRIPTIONS = "open_subscriptions"
  }
}
