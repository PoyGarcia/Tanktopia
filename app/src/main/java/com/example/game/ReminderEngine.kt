package com.example.game

import com.example.game.data.PlayerStateEntity
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Pure-Kotlin daily reminder decision rules, message builder, and scheduling math.
 * Free of Android framework dependencies so every rule is fast and deterministic in JVM tests.
 */
object ReminderEngine {

  enum class SkipReason {
    DISABLED,
    NO_FISH,
    ALREADY_OPENED_TODAY,
    ALREADY_SENT_TODAY,
    NEGLECT_WARNING_ACTIVE,
  }

  data class ReminderDecision(
    val shouldSend: Boolean,
    val reason: SkipReason?,
  )

  fun shouldSendReminder(
    state: PlayerStateEntity,
    hasFish: Boolean,
    nowMs: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): ReminderDecision {
    if (!state.reminderEnabled) return ReminderDecision(false, SkipReason.DISABLED)
    if (!hasFish || state.allFishDead) return ReminderDecision(false, SkipReason.NO_FISH)
    if (state.lastOpenedEpochMs > 0L && (nowMs - state.lastOpenedEpochMs) >= GameConfig.NEGLECT_WARN_24H_MS) {
      return ReminderDecision(false, SkipReason.NEGLECT_WARNING_ACTIVE)
    }
    val todayKey = CareEngine.localDayKey(nowMs, timeZone)
    if (state.lastOpenedDayKey >= todayKey) {
      return ReminderDecision(false, SkipReason.ALREADY_OPENED_TODAY)
    }
    if (state.lastReminderSentDayKey >= todayKey) {
      return ReminderDecision(false, SkipReason.ALREADY_SENT_TODAY)
    }
    return ReminderDecision(true, null)
  }

  fun nextTriggerEpochMs(
    hour: Int,
    minute: Int,
    nowMs: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): Long {
    val safeHour = hour.coerceIn(0, 23)
    val safeMinute = minute.coerceIn(0, 59)
    val cal = Calendar.getInstance(timeZone).apply {
      timeInMillis = nowMs
      set(Calendar.HOUR_OF_DAY, safeHour)
      set(Calendar.MINUTE, safeMinute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      if (timeInMillis <= nowMs) {
        add(Calendar.DAY_OF_YEAR, 1)
      }
    }
    return cal.timeInMillis
  }

  fun buildReminderMessage(
    fishNames: List<String>,
    dayKey: Long = 0L,
  ): String {
    val cleanNames = fishNames.map { it.trim() }.filter { it.isNotEmpty() }
    if (cleanNames.isEmpty()) return "Your aquarium would like a visit."
    val safeDay = dayKey.coerceAtLeast(0L)
    val name = cleanNames[(safeDay % cleanNames.size).toInt()]
    return when ((safeDay % 3L).toInt()) {
      0 -> "$name would like a visit."
      1 -> "$name is swimming by to say hi!"
      else -> "Stop by and say hello to $name."
    }
  }

  fun buildNeglectWarningMessage(hoursAway: Int): String = when {
    hoursAway >= 48 -> "Urgent! It's been 48 hours. Visit Tanktopia today or your fish won't make it past 72 hours."
    else -> "Your fish miss you! Check in within 48 hours to keep them safe (72h away is fatal)."
  }

  fun buildSickNotificationMessage(sickFishNames: List<String>): String {
    val clean = sickFishNames.map { it.trim() }.filter { it.isNotEmpty() }
    return when (clean.size) {
      0 -> "A fish in your tank is sick! Give them Medicine in Tanktopia."
      1 -> "${clean[0]} is sick! Visit Tanktopia and use Medicine to cure them."
      else -> "${clean.size} of your fish are sick! Visit Tanktopia and use Medicine to cure them."
    }
  }

  fun recordAppOpened(
    state: PlayerStateEntity,
    nowMs: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): PlayerStateEntity {
    val todayKey = CareEngine.localDayKey(nowMs, timeZone)
    return state.copy(
      lastOpenedDayKey = maxOf(state.lastOpenedDayKey, todayKey),
      lastOpenedEpochMs = nowMs,
      warning24Sent = false,
      warning48Sent = false,
    )
  }

  fun recordReminderSent(
    state: PlayerStateEntity,
    nowMs: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): PlayerStateEntity {
    val todayKey = CareEngine.localDayKey(nowMs, timeZone)
    return if (todayKey > state.lastReminderSentDayKey) {
      state.copy(lastReminderSentDayKey = todayKey)
    } else {
      state
    }
  }

  fun formatReminderTime(hour: Int, minute: Int): String =
    String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
}
