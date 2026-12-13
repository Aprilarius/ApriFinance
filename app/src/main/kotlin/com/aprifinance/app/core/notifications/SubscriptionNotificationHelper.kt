package com.aprifinance.app.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.aprifinance.app.MainActivity
import com.aprifinance.app.R
import com.aprifinance.app.core.data.local.entity.RecurringRuleEntity
import com.aprifinance.app.core.model.CurrencyFormatter

object SubscriptionNotificationHelper {
  const val CHANNEL_ID = "apri_subscriptions"

  fun ensureChannel(context: Context) {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    val existing = manager.getNotificationChannel(CHANNEL_ID)
    if (existing != null) return

    val channel = NotificationChannel(
      CHANNEL_ID,
      context.getString(R.string.subs_notif_channel_name),
      NotificationManager.IMPORTANCE_DEFAULT,
    ).apply {
      description = context.getString(R.string.subs_notif_channel_desc)
    }
    manager.createNotificationChannel(channel)
  }

  fun hasNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
  }

  fun showSubscriptionReminder(
    context: Context,
    rule: RecurringRuleEntity,
    daysUntilDue: Int,
    accountName: String?,
  ): Boolean {
    if (!hasNotificationPermission(context)) return false
    ensureChannel(context)

    val notificationId = 70_000 + rule.id.toInt().coerceAtLeast(1)
    val amountText = CurrencyFormatter.formatMinor(rule.amountMinor, rule.currencyCode)
    val title = when (daysUntilDue) {
      0 -> context.getString(R.string.subs_notif_title_today, rule.title)
      1 -> context.getString(R.string.subs_notif_title_tomorrow, rule.title)
      else -> context.getString(R.string.subs_notif_title_days, rule.title, daysUntilDue)
    }
    val body = if (!accountName.isNullOrBlank()) {
      context.getString(R.string.subs_notif_body_with_account, amountText, accountName)
    } else {
      context.getString(R.string.subs_notif_body, amountText)
    }

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      putExtra(MainActivity.EXTRA_WIDGET_ACTION, MainActivity.ACTION_OPEN_SUBSCRIPTIONS)
    }
    val openPendingIntent = PendingIntent.getActivity(
      context,
      notificationId,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val markPaidIntent = Intent(context, SubscriptionPaidReceiver::class.java).apply {
      putExtra(SubscriptionPaidReceiver.EXTRA_RULE_ID, rule.id)
      putExtra(SubscriptionPaidReceiver.EXTRA_NOTIFICATION_ID, notificationId)
    }
    val markPaidPendingIntent = PendingIntent.getBroadcast(
      context,
      notificationId + 10_000,
      markPaidIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_aprifinance)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setAutoCancel(true)
      .setContentIntent(openPendingIntent)
      .addAction(
        0,
        context.getString(R.string.subs_action_mark_paid),
        markPaidPendingIntent,
      )
      .build()

    return try {
      NotificationManagerCompat.from(context).notify(notificationId, notification)
      true
    } catch (_: SecurityException) {
      false
    }
  }
}
