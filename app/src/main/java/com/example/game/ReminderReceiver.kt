package com.example.game

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.game.data.KeepFishingDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Fires once a day at the scheduled reminder time. Checks whether the game was already
 * opened today (or already reminded today), sends at most one gentle notification,
 * and always reschedules tomorrow's alarm when reminders remain enabled.
 */
class ReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val pendingResult = goAsync()
    val appContext = context.applicationContext
    val action = intent.action
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val dao = KeepFishingDatabase.getInstance(appContext).gameDao()
        val state = dao.getPlayerState() ?: return@launch
        val fishList = dao.getFishList()
        val nowMs = System.currentTimeMillis()
        if (!state.onboardingComplete || fishList.isEmpty() || state.allFishDead) return@launch

        when (action) {
          GameConfig.ACTION_WARN_24H -> {
            val awayMs = nowMs - state.lastOpenedEpochMs
            if (state.lastOpenedEpochMs > 0L && awayMs >= GameConfig.NEGLECT_WARN_24H_MS && !state.warning24Sent) {
              val body = ReminderEngine.buildNeglectWarningMessage(24)
              if (ReminderScheduler.showNotification(appContext, body)) {
                dao.upsertPlayerState(state.copy(warning24Sent = true))
              }
            }
          }
          GameConfig.ACTION_WARN_48H -> {
            val awayMs = nowMs - state.lastOpenedEpochMs
            if (state.lastOpenedEpochMs > 0L && awayMs >= GameConfig.NEGLECT_WARN_48H_MS && !state.warning48Sent) {
              val body = ReminderEngine.buildNeglectWarningMessage(48)
              if (ReminderScheduler.showNotification(appContext, body)) {
                dao.upsertPlayerState(state.copy(warning48Sent = true))
              }
            }
          }
          else -> {
            val decision = ReminderEngine.shouldSendReminder(
              state = state,
              hasFish = fishList.isNotEmpty(),
              nowMs = nowMs,
            )
            if (decision.shouldSend) {
              val todayKey = CareEngine.localDayKey(nowMs)
              val message = ReminderEngine.buildReminderMessage(
                fishNames = fishList.map { it.name },
                dayKey = todayKey,
              )
              val posted = ReminderScheduler.showNotification(appContext, message)
              if (posted) {
                dao.upsertPlayerState(ReminderEngine.recordReminderSent(state, nowMs))
              }
            }
            if (state.reminderEnabled) {
              ReminderScheduler.scheduleNext(appContext, state.reminderHour, state.reminderMinute, nowMs)
            }
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
