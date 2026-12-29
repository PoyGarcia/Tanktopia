package com.example.game

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.game.data.KeepFishingDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Restores the daily reminder alarm after phone reboot, app update, or clock/timezone changes.
 */
class BootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    if (
      action != Intent.ACTION_BOOT_COMPLETED &&
      action != Intent.ACTION_TIME_CHANGED &&
      action != Intent.ACTION_TIMEZONE_CHANGED &&
      action != Intent.ACTION_MY_PACKAGE_REPLACED
    ) {
      return
    }
    val pendingResult = goAsync()
    val appContext = context.applicationContext
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val dao = KeepFishingDatabase.getInstance(appContext).gameDao()
        val state = dao.getPlayerState() ?: return@launch
        val hasLivingFish = dao.getFishList().isNotEmpty() && !state.allFishDead
        if (state.reminderEnabled && hasLivingFish) {
          ReminderScheduler.scheduleNext(
            context = appContext,
            hour = state.reminderHour,
            minute = state.reminderMinute,
          )
        }
        if (state.onboardingComplete && hasLivingFish && state.lastOpenedEpochMs > 0L) {
          ReminderScheduler.scheduleNeglectWarnings(appContext, state.lastOpenedEpochMs)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
