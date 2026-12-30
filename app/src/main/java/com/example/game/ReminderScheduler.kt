package com.example.game

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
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
import com.example.MainActivity
import com.example.R

/**
 * Handles NotificationChannel creation, AlarmManager scheduling (inexact/battery-friendly,
 * zero special exact-alarm permissions required), and displaying gentle local notifications.
 */
object ReminderScheduler {

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(NotificationManager::class.java) ?: return
      val existing = manager.getNotificationChannel(GameConfig.REMINDER_CHANNEL_ID)
      if (existing == null) {
        val channel = NotificationChannel(
          GameConfig.REMINDER_CHANNEL_ID,
          context.getString(R.string.reminder_channel_name),
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
          description = context.getString(R.string.reminder_channel_desc)
          enableVibration(false)
        }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return false
    }
    return NotificationManagerCompat.from(context).areNotificationsEnabled()
  }

  fun scheduleNext(
    context: Context,
    hour: Int,
    minute: Int,
    nowMs: Long = System.currentTimeMillis(),
  ) {
    ensureChannel(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val triggerAtMs = ReminderEngine.nextTriggerEpochMs(hour, minute, nowMs)
    val pendingIntent = alarmPendingIntent(context)
    alarmManager.cancel(pendingIntent)
    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
  }

  fun scheduleNeglectWarnings(
    context: Context,
    lastOpenedEpochMs: Long,
    nowMs: Long = System.currentTimeMillis(),
  ) {
    if (lastOpenedEpochMs <= 0L) return
    ensureChannel(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pi24 = warningPendingIntent(context, GameConfig.ACTION_WARN_24H, GameConfig.REMINDER_WARN_24H_ALARM_REQUEST_CODE)
    val pi48 = warningPendingIntent(context, GameConfig.ACTION_WARN_48H, GameConfig.REMINDER_WARN_48H_ALARM_REQUEST_CODE)
    alarmManager.cancel(pi24)
    alarmManager.cancel(pi48)

    val at24 = lastOpenedEpochMs + GameConfig.NEGLECT_WARN_24H_MS
    val at48 = lastOpenedEpochMs + GameConfig.NEGLECT_WARN_48H_MS
    if (at24 > nowMs) {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at24, pi24)
    }
    if (at48 > nowMs) {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at48, pi48)
    }
  }

  fun cancelNeglectWarnings(context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    alarmManager.cancel(warningPendingIntent(context, GameConfig.ACTION_WARN_24H, GameConfig.REMINDER_WARN_24H_ALARM_REQUEST_CODE))
    alarmManager.cancel(warningPendingIntent(context, GameConfig.ACTION_WARN_48H, GameConfig.REMINDER_WARN_48H_ALARM_REQUEST_CODE))
  }

  fun scheduleSickAlert(
    context: Context,
    triggerAtMs: Long,
    nowMs: Long = System.currentTimeMillis(),
  ) {
    ensureChannel(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pi = warningPendingIntent(context, GameConfig.ACTION_SICK_ALERT, GameConfig.REMINDER_SICK_ALARM_REQUEST_CODE)
    alarmManager.cancel(pi)
    if (triggerAtMs > nowMs) {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
    }
  }

  fun cancelSickAlert(context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    alarmManager.cancel(warningPendingIntent(context, GameConfig.ACTION_SICK_ALERT, GameConfig.REMINDER_SICK_ALARM_REQUEST_CODE))
  }

  fun cancel(context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    alarmManager.cancel(alarmPendingIntent(context))
    cancelNeglectWarnings(context)
    cancelSickAlert(context)
  }

  fun cancelAllNotifications(context: Context) {
    NotificationManagerCompat.from(context).cancelAll()
  }

  @SuppressLint("MissingPermission")
  fun showNotification(
    context: Context,
    body: String,
  ): Boolean {
    if (!hasNotificationPermission(context)) return false
    ensureChannel(context)
    val tapIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentIntent = PendingIntent.getActivity(
      context,
      GameConfig.REMINDER_NOTIFICATION_ID,
      tapIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val notification = NotificationCompat.Builder(context, GameConfig.REMINDER_CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_fish)
      .setContentTitle(context.getString(R.string.reminder_notification_title))
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setContentIntent(contentIntent)
      .setAutoCancel(true)
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .build()

    NotificationManagerCompat.from(context).notify(
      GameConfig.REMINDER_NOTIFICATION_ID,
      notification,
    )
    return true
  }

  @SuppressLint("MissingPermission")
  fun showSickNotification(
    context: Context,
    body: String,
  ): Boolean {
    if (!hasNotificationPermission(context)) return false
    ensureChannel(context)
    val tapIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentIntent = PendingIntent.getActivity(
      context,
      GameConfig.SICK_NOTIFICATION_ID,
      tapIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val notification = NotificationCompat.Builder(context, GameConfig.REMINDER_CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_fish)
      .setContentTitle(context.getString(R.string.sick_notification_title))
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setContentIntent(contentIntent)
      .setAutoCancel(true)
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .build()

    NotificationManagerCompat.from(context).notify(
      GameConfig.SICK_NOTIFICATION_ID,
      notification,
    )
    return true
  }

  private fun alarmPendingIntent(context: Context): PendingIntent {
    val intent = Intent(context, ReminderReceiver::class.java)
    return PendingIntent.getBroadcast(
      context,
      GameConfig.REMINDER_ALARM_REQUEST_CODE,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun warningPendingIntent(
    context: Context,
    action: String,
    requestCode: Int,
  ): PendingIntent {
    val intent = Intent(context, ReminderReceiver::class.java).apply {
      this.action = action
    }
    return PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}
