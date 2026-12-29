package com.example

import com.example.game.CareEngine
import com.example.game.GameConfig
import com.example.game.ReminderEngine
import com.example.game.data.PlayerStateEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ReminderEngineTest {
  private val utc = TimeZone.getTimeZone("UTC")

  private fun utcMillis(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long =
    Calendar.getInstance(utc).apply {
      clear()
      set(year, monthZeroBased, day, hour, minute, 0)
    }.timeInMillis

  private fun state(
    reminderEnabled: Boolean = true,
    hour: Int = GameConfig.DEFAULT_REMINDER_HOUR,
    minute: Int = GameConfig.DEFAULT_REMINDER_MINUTE,
    lastOpenedDayKey: Long = 0L,
    lastReminderSentDayKey: Long = 0L,
  ) = PlayerStateEntity(
    id = 1,
    playerName = "Ampy",
    onboardingComplete = true,
    reminderEnabled = reminderEnabled,
    reminderHour = hour,
    reminderMinute = minute,
    lastOpenedDayKey = lastOpenedDayKey,
    lastReminderSentDayKey = lastReminderSentDayKey,
  )

  @Test
  fun defaultReminderTimeIs1800() {
    val defaultState = PlayerStateEntity()
    assertEquals(18, defaultState.reminderHour)
    assertEquals(0, defaultState.reminderMinute)
    assertEquals("18:00", ReminderEngine.formatReminderTime(defaultState.reminderHour, defaultState.reminderMinute))
    assertEquals("08:05", ReminderEngine.formatReminderTime(8, 5))
  }

  @Test
  fun skipsWhenDisabledOrNoFish() {
    val now = utcMillis(2026, Calendar.DECEMBER, 27, 18, 0)

    val disabled = ReminderEngine.shouldSendReminder(state(reminderEnabled = false), hasFish = true, now, utc)
    assertFalse(disabled.shouldSend)
    assertEquals(ReminderEngine.SkipReason.DISABLED, disabled.reason)

    val noFish = ReminderEngine.shouldSendReminder(state(reminderEnabled = true), hasFish = false, now, utc)
    assertFalse(noFish.shouldSend)
    assertEquals(ReminderEngine.SkipReason.NO_FISH, noFish.reason)
  }

  @Test
  fun skipsIfAlreadyOpenedTodayOrAlreadySentToday() {
    val yesterday = utcMillis(2026, Calendar.DECEMBER, 26, 12, 0)
    val todayMorning = utcMillis(2026, Calendar.DECEMBER, 27, 9, 0)
    val todayReminder = utcMillis(2026, Calendar.DECEMBER, 27, 18, 0)
    val tomorrowReminder = utcMillis(2026, Calendar.DECEMBER, 28, 18, 0)

    val yesterdayKey = CareEngine.localDayKey(yesterday, utc)
    val todayKey = CareEngine.localDayKey(todayMorning, utc)

    // Opened yesterday -> allowed today
    val base = state(lastOpenedDayKey = yesterdayKey)
    val allowedToday = ReminderEngine.shouldSendReminder(base, hasFish = true, todayReminder, utc)
    assertTrue(allowedToday.shouldSend)
    assertNull(allowedToday.reason)

    // Opened today -> skipped today
    val openedToday = ReminderEngine.recordAppOpened(base, todayMorning, utc)
    assertEquals(todayKey, openedToday.lastOpenedDayKey)
    val skipOpened = ReminderEngine.shouldSendReminder(openedToday, hasFish = true, todayReminder, utc)
    assertFalse(skipOpened.shouldSend)
    assertEquals(ReminderEngine.SkipReason.ALREADY_OPENED_TODAY, skipOpened.reason)

    // Allowed again tomorrow if not opened tomorrow
    val allowedTomorrow = ReminderEngine.shouldSendReminder(openedToday, hasFish = true, tomorrowReminder, utc)
    assertTrue(allowedTomorrow.shouldSend)

    // Sent today -> skipped if triggered a second time same day
    val sentToday = ReminderEngine.recordReminderSent(base, todayReminder, utc)
    assertEquals(todayKey, sentToday.lastReminderSentDayKey)
    val skipSent = ReminderEngine.shouldSendReminder(sentToday, hasFish = true, todayReminder + 60_000L, utc)
    assertFalse(skipSent.shouldSend)
    assertEquals(ReminderEngine.SkipReason.ALREADY_SENT_TODAY, skipSent.reason)

    // Allowed again tomorrow
    val allowedAfterSent = ReminderEngine.shouldSendReminder(sentToday, hasFish = true, tomorrowReminder, utc)
    assertTrue(allowedAfterSent.shouldSend)
  }

  @Test
  fun recordAppOpenedAndSentNeverMoveBackward() {
    val day2 = utcMillis(2026, Calendar.DECEMBER, 28, 10, 0)
    val day1 = utcMillis(2026, Calendar.DECEMBER, 27, 10, 0)
    val day2Key = CareEngine.localDayKey(day2, utc)

    val s = state(lastOpenedDayKey = day2Key, lastReminderSentDayKey = day2Key)
    assertEquals(day2Key, ReminderEngine.recordAppOpened(s, day1, utc).lastOpenedDayKey)
    assertEquals(day2Key, ReminderEngine.recordReminderSent(s, day1, utc).lastReminderSentDayKey)
  }

  @Test
  fun nextTriggerSchedulesTodayBeforeTargetAndTomorrowAtOrAfterTarget() {
    val beforeTarget = utcMillis(2026, Calendar.DECEMBER, 27, 17, 30)
    val expectedToday = utcMillis(2026, Calendar.DECEMBER, 27, 18, 0)
    assertEquals(expectedToday, ReminderEngine.nextTriggerEpochMs(18, 0, beforeTarget, utc))

    val exactTarget = utcMillis(2026, Calendar.DECEMBER, 27, 18, 0)
    val expectedTomorrow = utcMillis(2026, Calendar.DECEMBER, 28, 18, 0)
    assertEquals(expectedTomorrow, ReminderEngine.nextTriggerEpochMs(18, 0, exactTarget, utc))

    val afterTarget = utcMillis(2026, Calendar.DECEMBER, 27, 22, 15)
    assertEquals(expectedTomorrow, ReminderEngine.nextTriggerEpochMs(18, 0, afterTarget, utc))
  }

  @Test
  fun buildReminderMessageIncludesFishNameAndRotatesSafely() {
    assertEquals("Your aquarium would like a visit.", ReminderEngine.buildReminderMessage(emptyList(), 0))
    assertEquals("Bubbles would like a visit.", ReminderEngine.buildReminderMessage(listOf("Bubbles"), 0))
    assertEquals("Mochi is swimming by to say hi!", ReminderEngine.buildReminderMessage(listOf("Bubbles", "Mochi"), 1))
    assertEquals("Stop by and say hello to Bubbles.", ReminderEngine.buildReminderMessage(listOf("Bubbles", "Mochi"), 2))
  }
}
