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
          GameConfig.ACTION_SICK_ALERT -> {
            val ownedMap = dao.getOwnedItems().associateBy { it.itemId }
            val decor = dao.getPlacedDecor()
            val ticked = CareEngine.tick(
              state = state,
              wallNowMs = nowMs,
              ownedItems = ownedMap,
              placedDecor = decor,
              fishList = fishList,
            )
            if (!ticked.clockMovedBack) {
              val updatedFish = ticked.updatedFish
              val newlySickNotYetNotified = updatedFish.filter { it.isSick && !it.sickNotified }
              // Persist updated sickness progress without setting sickSeenAtEpochMs (starts only when player sees it)
              updatedFish.forEachIndexed { idx, fish ->
                if (fish != fishList[idx]) {
                  dao.updateFish(fish)
                }
              }
              dao.upsertPlayerState(ticked.updatedState)
              if (newlySickNotYetNotified.isNotEmpty()) {
                val body = ReminderEngine.buildSickNotificationMessage(newlySickNotYetNotified.map { it.name })
                val posted = ReminderScheduler.showSickNotification(appContext, body)
                if (posted) {
                  newlySickNotYetNotified.forEach { sickFish ->
                    dao.updateFish(sickFish.copy(sickNotified = true))
                  }
                }
              }
              val nextSickAt = CareEngine.predictEarliestSickEpochMs(
                state = ticked.updatedState,
                fishList = updatedFish,
                ownedItems = ownedMap,
                nowMs = nowMs,
              )
              if (nextSickAt != null) {
                ReminderScheduler.scheduleSickAlert(appContext, nextSickAt, nowMs)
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
