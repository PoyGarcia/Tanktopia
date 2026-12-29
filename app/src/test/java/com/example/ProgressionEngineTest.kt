package com.example

import com.example.game.CareEngine
import com.example.game.DayNightEngine
import com.example.game.DayPhase
import com.example.game.GameConfig
import com.example.game.ProgressionEngine
import com.example.game.data.FishEntity
import com.example.game.data.PlayerStateEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class ProgressionEngineTest {
  private val utc = TimeZone.getTimeZone("UTC")
  private val startMs = 1_700_000_000_000L // fixed UTC baseline

  private fun baseState() = PlayerStateEntity(
    id = 1,
    playerName = "Ampy",
    onboardingComplete = true,
    createdAtEpochMs = startMs,
    coins = 0,
    xp = 0,
    level = 1,
    fullness = 50.0,
    cleanliness = 50.0,
    happiness = 50.0,
    lastTickEpochMs = startMs,
    lastKnownWallEpochMs = startMs,
    feedDayKey = CareEngine.localDayKey(startMs, utc),
  )

  @Test
  fun dailyLoginRewardsOncePerDayAndBlocksBackwardClock() {
    val s = baseState()

    val blocked = ProgressionEngine.tryClaimDailyLogin(s, startMs, clockMovedBack = true, utc)
    assertNull(blocked)

    val first = ProgressionEngine.tryClaimDailyLogin(s, startMs, clockMovedBack = false, utc)
    assertNotNull(first)
    assertEquals(20, first!!.coinsEarned)
    assertEquals(10, first.xpEarned)
    assertEquals(20, first.updatedState.coins)
    assertEquals(10, first.updatedState.xp)

    // Same day again: no second reward
    val second = ProgressionEngine.tryClaimDailyLogin(first.updatedState, startMs + 3600_000L, clockMovedBack = false, utc)
    assertNull(second)

    // Next day: rewards again
    val nextDay = ProgressionEngine.tryClaimDailyLogin(
      first.updatedState,
      startMs + 25L * GameConfig.HOUR_MS,
      clockMovedBack = false,
      utc,
    )
    assertNotNull(nextDay)
    assertEquals(40, nextDay!!.updatedState.coins)
  }

  @Test
  fun feedAndCleanAndCheckRewardsEnforceCooldowns() {
    val s = baseState()

    // Feed 1 -> 10 coins / 10 XP / +10 happy
    val f1 = CareEngine.feed(s, startMs, clockMovedBack = false, utc)
    assertTrue(f1.boostApplied)
    assertEquals(10, f1.coinsEarned)
    assertEquals(10, f1.xpEarned)
    assertEquals(10, f1.updatedState.coins)
    assertEquals(60.0, f1.updatedState.happiness, 0.01)

    // Immediate Feed 2 -> restores fullness only, 0 coins/XP/happy
    val f2 = CareEngine.feed(f1.updatedState.copy(fullness = 40.0), startMs + 60_000L, clockMovedBack = false, utc)
    assertFalse(f2.boostApplied)
    assertEquals(0, f2.coinsEarned)
    assertEquals(0, f2.xpEarned)
    assertEquals(100.0, f2.updatedState.fullness, 0.01)
    assertEquals(60.0, f2.updatedState.happiness, 0.01)

    // Clean 1 -> 30 coins / 20 XP / +10 happy
    val c1 = CareEngine.clean(f2.updatedState, startMs, clockMovedBack = false)
    assertTrue(c1.boostApplied)
    assertEquals(30, c1.coinsEarned)
    assertEquals(20, c1.xpEarned)
    assertEquals(40, c1.updatedState.coins)
    assertEquals(70.0, c1.updatedState.happiness, 0.01)

    // Clean again after 24h (still inside 48h cooldown) -> no reward
    val c2 = CareEngine.clean(c1.updatedState.copy(cleanliness = 30.0), startMs + 24L * GameConfig.HOUR_MS, clockMovedBack = false)
    assertFalse(c2.boostApplied)
    assertEquals(0, c2.coinsEarned)
    assertEquals(100.0, c2.updatedState.cleanliness, 0.01)

    // Clean after 48h -> reward available again
    val c3 = CareEngine.clean(c1.updatedState, startMs + 48L * GameConfig.HOUR_MS, clockMovedBack = false)
    assertTrue(c3.boostApplied)
    assertEquals(30, c3.coinsEarned)
  }

  @Test
  fun checkGivesExtra3CoinsPerExtraMatureFish() {
    val fish = listOf(
      FishEntity(1, "guppy", "Starter", addedAtEpochMs = startMs, 90f, 150f),
      FishEntity(2, "goldfish", "OldExtra", addedAtEpochMs = startMs + 1000L, 60f, 140f),
      FishEntity(3, "molly", "OldExtra2", addedAtEpochMs = startMs + 2000L, 120f, 160f),
      FishEntity(4, "platy", "NewExtra", addedAtEpochMs = startMs + 20L * GameConfig.HOUR_MS, 100f, 170f),
    )
    val now = startMs + 26L * GameConfig.HOUR_MS
    assertEquals(2, ProgressionEngine.extraMatureFishCount(fish, now))
    assertEquals(11, ProgressionEngine.checkCoinsForFish(fish, now)) // 5 + 2 * 3

    val outcome = CareEngine.check(baseState(), now, clockMovedBack = false, fishList = fish, timeZone = utc)
    assertEquals(11, outcome.coinsEarned)
    assertEquals(5, outcome.xpEarned)
  }

  @Test
  fun xpCurveAndMultiLevelUpAwardsExactCoinsAndUnlocks() {
    // L1 -> L2 needs 40 XP (+40 coins), L2 -> L3 needs 50 XP (+60 coins)
    assertEquals(40, GameConfig.xpForNextLevel(1))
    assertEquals(50, GameConfig.xpForNextLevel(2))
    assertEquals(80, GameConfig.xpForNextLevel(5))

    val res = ProgressionEngine.grantReward(baseState(), coins = 0, xp = 100)
    assertEquals(3, res.updatedState.level)
    assertEquals(10, res.updatedState.xp) // 100 - 40 - 50
    assertEquals(100, res.updatedState.coins) // 40 + 60
    assertNotNull(res.levelUp)
    assertEquals(1, res.levelUp!!.previousLevel)
    assertEquals(3, res.levelUp!!.newLevel)
    assertEquals(100, res.levelUp!!.coinsRewarded)

    // Level 5 & Level 10 unlock hints and coin cap at 20
    assertEquals("Level 5: add a new fish", GameConfig.nextUnlockHint(4))
    assertEquals("Level 10: fish market", GameConfig.nextUnlockHint(5))
    assertEquals("Level 10: fish market", GameConfig.nextUnlockHint(9))
    assertNull(GameConfig.nextUnlockHint(10))

    assertEquals(400, GameConfig.coinsForLevelUp(20))
    assertEquals(0, GameConfig.coinsForLevelUp(21))

    // Verify unlock message included when jumping from L4 to L5
    val toL5 = ProgressionEngine.grantReward(baseState().copy(level = 4, xp = 60), coins = 0, xp = 10)
    assertEquals(5, toL5.updatedState.level)
    assertEquals(1, toL5.levelUp!!.unlocks.size)
  }

  @Test
  fun dayNightPhasesMatchSpecHours() {
    assertEquals(DayPhase.DAWN, DayNightEngine.phaseForHour(5.0f))
    assertEquals(DayPhase.DAWN, DayNightEngine.phaseForHour(6.9f))
    assertEquals(DayPhase.DAY, DayNightEngine.phaseForHour(7.0f))
    assertEquals(DayPhase.DAY, DayNightEngine.phaseForHour(16.9f))
    assertEquals(DayPhase.DUSK, DayNightEngine.phaseForHour(17.0f))
    assertEquals(DayPhase.DUSK, DayNightEngine.phaseForHour(18.9f))
    assertEquals(DayPhase.NIGHT, DayNightEngine.phaseForHour(19.0f))
    assertEquals(DayPhase.NIGHT, DayNightEngine.phaseForHour(23.5f))
    assertEquals(DayPhase.NIGHT, DayNightEngine.phaseForHour(4.9f))
  }
}
