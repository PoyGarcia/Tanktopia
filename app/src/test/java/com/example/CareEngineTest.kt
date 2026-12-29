package com.example

import com.example.game.CareEngine
import com.example.game.GameConfig
import com.example.game.data.PlayerStateEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class CareEngineTest {
  private val utc = TimeZone.getTimeZone("UTC")
  private val startMs = 1_700_000_000_000L // fixed baseline

  private fun freshState() = PlayerStateEntity(
    id = 1,
    playerName = "Ampy",
    onboardingComplete = true,
    createdAtEpochMs = startMs,
    fullness = 100.0,
    cleanliness = 100.0,
    happiness = 60.0,
    lastTickEpochMs = startMs,
    lastKnownWallEpochMs = startMs,
    feedDayKey = CareEngine.localDayKey(startMs, utc),
  )

  @Test
  fun nameValidationTrimsAndBounds() {
    assertEquals("Bubbles", GameConfig.sanitizeName("   Bubbles  "))
    assertEquals("Sea Pup", GameConfig.sanitizeName("  Sea   Pup "))
    assertTrue(GameConfig.validateName("   ") is GameConfig.NameValidation.TooShort)
    assertTrue(GameConfig.validateName("123456789012") is GameConfig.NameValidation.Valid)
    assertTrue(GameConfig.validateName("1234567890123") is GameConfig.NameValidation.TooLong)
  }

  @Test
  fun fullnessReachesZeroIn24HoursAndCleanlinessIn96Hours() {
    val s = freshState()
    val after24h = CareEngine.tick(s, startMs + 24L * GameConfig.HOUR_MS, utc).updatedState
    assertEquals(0.0, after24h.fullness, 0.05)
    assertEquals(75.0, after24h.cleanliness, 0.1)

    val after96h = CareEngine.tick(s, startMs + 96L * GameConfig.HOUR_MS, utc).updatedState
    assertEquals(0.0, after96h.cleanliness, 0.05)
  }

  @Test
  fun happinessDropsSlowlyWhenHealthyAndFastWhenStressed() {
    val s = freshState()
    // 10h elapsed: fullness drops from 100 -> 58.3 (>40), cleanliness ~89.6 (>40), happiness 60 -> 55
    val after10h = CareEngine.tick(s, startMs + 10L * GameConfig.HOUR_MS, utc).updatedState
    assertEquals(55.0, after10h.happiness, 0.15)

    // Starting stressed (fullness = 30): 4h drops 12 happiness (3/hr)
    val stressed = s.copy(fullness = 30.0, happiness = 60.0)
    val after4hStressed = CareEngine.tick(stressed, startMs + 4L * GameConfig.HOUR_MS, utc).updatedState
    assertEquals(48.0, after4hStressed.happiness, 0.15)
  }

  @Test
  fun careBoostsRespectCooldownsAndCapAt70() {
    val s = freshState().copy(fullness = 50.0, cleanliness = 50.0, happiness = 58.0)

    val f1 = CareEngine.feed(s, startMs, clockMovedBack = false, timeZone = utc)
    assertTrue(f1.boostApplied)
    assertEquals(100.0, f1.updatedState.fullness, 0.01)
    assertEquals(68.0, f1.updatedState.happiness, 0.01)

    // Immediate second feed restores fullness only (4h cooldown active)
    val f2 = CareEngine.feed(f1.updatedState.copy(fullness = 80.0), startMs + 1000L, clockMovedBack = false, timeZone = utc)
    assertFalse(f2.boostApplied)
    assertEquals(100.0, f2.updatedState.fullness, 0.01)
    assertEquals(68.0, f2.updatedState.happiness, 0.01)

    // Check caps at 70
    val chk = CareEngine.check(f2.updatedState, startMs + 2000L, clockMovedBack = false, timeZone = utc)
    assertTrue(chk.boostApplied)
    assertEquals(70.0, chk.updatedState.happiness, 0.01)

    // Second check same day does not boost
    val chk2 = CareEngine.check(chk.updatedState, startMs + 3000L, clockMovedBack = false, timeZone = utc)
    assertFalse(chk2.boostApplied)
  }

  @Test
  fun backwardClockFreezesDecayAndRewards() {
    val s = freshState()
    val tickBack = CareEngine.tick(s, startMs - 3600_000L, utc)
    assertTrue(tickBack.clockMovedBack)
    assertEquals(s.fullness, tickBack.updatedState.fullness, 0.0)
    assertEquals(s.happiness, tickBack.updatedState.happiness, 0.0)

    val chk = CareEngine.check(tickBack.updatedState, startMs - 3600_000L, clockMovedBack = true, timeZone = utc)
    assertFalse(chk.boostApplied)
  }
}
