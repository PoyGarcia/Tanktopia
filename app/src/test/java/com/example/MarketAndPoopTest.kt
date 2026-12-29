package com.example

import com.example.game.GameConfig
import com.example.game.LuckyPoopEngine
import com.example.game.LuckyPoopItem
import com.example.game.MarketEngine
import com.example.game.data.FishEntity
import com.example.game.data.OwnedItemEntity
import com.example.game.data.PlayerStateEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone
import kotlin.random.Random

class MarketAndPoopTest {
  private val utc = TimeZone.getTimeZone("UTC")
  private val baseMs = 1_700_000_000_000L

  private fun playerState(
    level: Int = 10,
    coins: Int = 500,
    happiness: Double = 85.0,
    luckyPoopCountToday: Int = 0,
    luckyPoopDayKey: Long = 0L,
    sandId: String? = null,
    plantId: String? = null,
    driftwoodId: String? = null,
    rockId: String? = null,
  ) = PlayerStateEntity(
    id = 1,
    playerName = "Ampy",
    onboardingComplete = true,
    createdAtEpochMs = baseMs,
    level = level,
    coins = coins,
    fullness = 90.0,
    cleanliness = 90.0,
    happiness = happiness,
    luckyPoopCountToday = luckyPoopCountToday,
    luckyPoopDayKey = luckyPoopDayKey,
    equippedSandId = sandId,
    equippedPlantId = plantId,
    equippedDriftwoodId = driftwoodId,
    equippedRockId = rockId,
    lastTickEpochMs = baseMs,
    lastKnownWallEpochMs = baseMs,
  )

  private fun fish(
    id: Long,
    speciesId: String,
    name: String = "Bubbles",
    addedAtMs: Long = baseMs,
  ) = FishEntity(
    id = id,
    speciesId = speciesId,
    name = name,
    addedAtEpochMs = addedAtMs,
    posX = 90f,
    posY = 150f,
    facingRight = true,
  )

  // ---- Fish Tab Purchase Rules ----

  @Test
  fun fishTabLockedBelowLevel5AndUnlockedAtLevel5() {
    val l4 = playerState(level = 4, coins = 500)
    assertFalse(MarketEngine.isFishTabUnlocked(l4))
    assertEquals(MarketEngine.BuyFishCheck.LockedByLevel, MarketEngine.checkBuyFish(l4, 1, "guppy"))

    val failBuy = MarketEngine.buyFish(l4, 1, "guppy", "Finley", baseMs)
    assertFalse(failBuy.success)
    assertNull(failBuy.newFish)
    assertEquals(500, failBuy.updatedState.coins)

    val l5 = playerState(level = 5, coins = 500)
    assertTrue(MarketEngine.isFishTabUnlocked(l5))
    assertEquals(MarketEngine.BuyFishCheck.Allowed, MarketEngine.checkBuyFish(l5, 1, "guppy"))
  }

  @Test
  fun fishTabEnforcesMax5LimitCoinFloorAndValidName() {
    val state = playerState(level = 5, coins = 1200)

    // Max 5 fish cap
    assertEquals(MarketEngine.BuyFishCheck.TankFull, MarketEngine.checkBuyFish(state, 5, "guppy"))
    val fullResult = MarketEngine.buyFish(state, 5, "guppy", "Pip", baseMs)
    assertFalse(fullResult.success)
    assertEquals(1200, fullResult.updatedState.coins)

    // Invalid names rejected
    val emptyName = MarketEngine.buyFish(state, 1, "guppy", "   ", baseMs)
    assertFalse(emptyName.success)
    assertEquals(1200, emptyName.updatedState.coins)

    val tooLongName = MarketEngine.buyFish(state, 1, "guppy", "ThirteenChars", baseMs)
    assertFalse(tooLongName.success)
    assertEquals(1200, tooLongName.updatedState.coins)

    // Exact coin floor (cannot go below 0)
    val shortCoins = playerState(level = 5, coins = 149)
    assertEquals(
      MarketEngine.BuyFishCheck.NotEnoughCoins(150),
      MarketEngine.checkBuyFish(shortCoins, 1, "betta"),
    )
    val failPremium = MarketEngine.buyFish(shortCoins, 1, "betta", "Royal", baseMs)
    assertFalse(failPremium.success)
    assertEquals(149, failPremium.updatedState.coins)

    // Trims valid name and deducts exact price
    val ok = MarketEngine.buyFish(playerState(level = 5, coins = 150), 2, "betta", "  Mochi  ", baseMs)
    assertTrue(ok.success)
    assertEquals(0, ok.updatedState.coins)
    assertNotNull(ok.newFish)
    assertEquals("Mochi", ok.newFish!!.name)
    assertEquals("betta", ok.newFish!!.speciesId)
  }

  @Test
  fun catalogPricesMatchSpec() {
    val basicIds = listOf("guppy", "goldfish", "molly", "platy", "zebra_danio")
    basicIds.forEach { id ->
      assertEquals(50, GameConfig.findSpecies(id).price)
      assertEquals(25, GameConfig.fishReleasePrice(id))
    }
    assertEquals(150, GameConfig.findSpecies("betta").price)
    assertEquals(75, GameConfig.fishReleasePrice("betta"))
    assertEquals(300, GameConfig.findSpecies("angelfish").price)
    assertEquals(150, GameConfig.fishReleasePrice("angelfish"))
    assertEquals(500, GameConfig.findSpecies("clownfish").price)
    assertEquals(250, GameConfig.fishReleasePrice("clownfish"))
    assertEquals(750, GameConfig.findSpecies("discus").price)
    assertEquals(375, GameConfig.fishReleasePrice("discus"))
    assertEquals(1000, GameConfig.findSpecies("arowana").price)
    assertEquals(500, GameConfig.fishReleasePrice("arowana"))
  }

  // ---- Market Release Rules ----

  @Test
  fun marketLockedBelowLevel10() {
    val f1 = fish(1, "guppy", "Pip", baseMs)
    val f2 = fish(2, "betta", "Mochi", baseMs)
    val after3Days = baseMs + 3 * GameConfig.DAY_MS

    val l9 = playerState(level = 9, coins = 100)
    assertFalse(MarketEngine.isMarketUnlocked(l9))
    assertEquals(
      MarketEngine.ReleaseCheck.LockedByLevel,
      MarketEngine.checkReleaseFish(l9, listOf(f1, f2), f2, after3Days),
    )
    val blocked = MarketEngine.releaseFish(l9, listOf(f1, f2), f2, after3Days)
    assertFalse(blocked.success)
    assertEquals(100, blocked.updatedState.coins)

    val l10 = playerState(level = 10, coins = 100)
    assertTrue(MarketEngine.isMarketUnlocked(l10))
    assertEquals(
      MarketEngine.ReleaseCheck.Allowed(75),
      MarketEngine.checkReleaseFish(l10, listOf(f1, f2), f2, after3Days),
    )
  }

  @Test
  fun marketCannotReleaseLastFish() {
    val onlyFish = fish(1, "arowana", "Dragon", baseMs)
    val after5Days = baseMs + 5 * GameConfig.DAY_MS
    val state = playerState(level = 12, coins = 200)

    assertEquals(
      MarketEngine.ReleaseCheck.LastFish,
      MarketEngine.checkReleaseFish(state, listOf(onlyFish), onlyFish, after5Days),
    )
    val result = MarketEngine.releaseFish(state, listOf(onlyFish), onlyFish, after5Days)
    assertFalse(result.success)
    assertEquals(0, result.coinsEarned)
    assertEquals(200, result.updatedState.coins)
  }

  @Test
  fun marketRequires3DaysInTankAndRefunds50Percent() {
    val oldFish = fish(1, "guppy", "Pip", baseMs)
    val youngFish = fish(2, "clownfish", "Coral", baseMs)
    val state = playerState(level = 10, coins = 40)

    // 2 days 23 hours 59 min -> still TooYoung
    val justBefore = baseMs + (3 * GameConfig.DAY_MS) - 60_000L
    val checkEarly = MarketEngine.checkReleaseFish(state, listOf(oldFish, youngFish), youngFish, justBefore)
    assertTrue(checkEarly is MarketEngine.ReleaseCheck.TooYoung)
    assertFalse(MarketEngine.releaseFish(state, listOf(oldFish, youngFish), youngFish, justBefore).success)

    // Exactly 3 days -> Allowed for 50% of 500 = 250 coins
    val atThreeDays = baseMs + 3 * GameConfig.DAY_MS
    val release = MarketEngine.releaseFish(state, listOf(oldFish, youngFish), youngFish, atThreeDays)
    assertTrue(release.success)
    assertEquals(250, release.coinsEarned)
    assertEquals(290, release.updatedState.coins)
    assertTrue(release.message.contains("Coral"))
  }

  @Test
  fun marketDebugSkip3DaysUnlocksYoungFish() {
    val f1 = fish(1, "guppy", "Pip", baseMs)
    val f2 = fish(2, "goldfish", "Sunny", baseMs)
    val state = playerState(level = 10, coins = 0)

    val beforeSkip = MarketEngine.checkReleaseFish(state, listOf(f1, f2), f2, baseMs)
    assertTrue(beforeSkip is MarketEngine.ReleaseCheck.TooYoung)

    val afterSkip = baseMs + GameConfig.MARKET_MIN_DAYS_OWNED * GameConfig.DAY_MS
    val release = MarketEngine.releaseFish(state, listOf(f1, f2), f2, afterSkip)
    assertTrue(release.success)
    assertEquals(25, release.coinsEarned)
    assertEquals(25, release.updatedState.coins)
  }

  // ---- Lucky Poop Rules ----

  @Test
  fun luckyPoopDecorBonusSumsEquippedOwnedDecorByTier() {
    val none = playerState()
    assertEquals(0, LuckyPoopEngine.decorBonus(none, emptyMap()))

    // Equipped but NOT owned should not grant bonus
    val unowned = playerState(sandId = "sand_white", rockId = "rock_crystal_cave")
    assertEquals(0, LuckyPoopEngine.decorBonus(unowned, emptyMap()))

    // Mixed tiers: tier 1 (1) + tier 2 (2) + tier 3 (3) = 6
    val mixed = playerState(
      sandId = "sand_white",
      plantId = "plant_amazon_sword",
      rockId = "rock_crystal_cave",
    )
    val mixedOwned = mapOf(
      "sand_white" to OwnedItemEntity("sand_white", "SAND"),
      "plant_amazon_sword" to OwnedItemEntity("plant_amazon_sword", "PLANT"),
      "rock_crystal_cave" to OwnedItemEntity("rock_crystal_cave", "ROCK"),
    )
    assertEquals(6, LuckyPoopEngine.decorBonus(mixed, mixedOwned))

    // All 4 slots tier 3: 3 + 3 + 3 + 3 = 12
    val maxDecor = playerState(
      sandId = "sand_rainbow",
      plantId = "plant_red_lotus",
      driftwoodId = "wood_bonsai",
      rockId = "rock_crystal_cave",
    )
    val maxOwned = mapOf(
      "sand_rainbow" to OwnedItemEntity("sand_rainbow", "SAND"),
      "plant_red_lotus" to OwnedItemEntity("plant_red_lotus", "PLANT"),
      "wood_bonsai" to OwnedItemEntity("wood_bonsai", "DRIFTWOOD"),
      "rock_crystal_cave" to OwnedItemEntity("rock_crystal_cave", "ROCK"),
    )
    assertEquals(12, LuckyPoopEngine.decorBonus(maxDecor, maxOwned))
  }

  @Test
  fun luckyPoopRollCoinsStaysWithinSpecBounds() {
    val state = playerState(sandId = "sand_white", plantId = "plant_red_lotus")
    val owned = mapOf(
      "sand_white" to OwnedItemEntity("sand_white", "SAND"),
      "plant_red_lotus" to OwnedItemEntity("plant_red_lotus", "PLANT"),
    )
    val bonus = 1 + 3
    val rng = Random(42)
    repeat(100) {
      val value = LuckyPoopEngine.rollCoins(state, owned, rng)
      assertTrue("Expected $value in ${5 + bonus}..${15 + bonus}", value in (5 + bonus)..(15 + bonus))
    }
  }

  @Test
  fun luckyPoopRespectsHappinessDailyLimitClockGuardDebugSpawnAndDayReset() {
    val day1 = baseMs
    val day2 = baseMs + GameConfig.DAY_MS

    // Below 80 happiness cannot spawn naturally
    val lowHappy = playerState(happiness = 79.9)
    assertFalse(LuckyPoopEngine.canSpawnNaturally(lowHappy, day1, 0, clockMovedBack = false, utc))

    // Clock moved back blocks natural spawn
    val happy = playerState(happiness = 80.0, coins = 10)
    assertFalse(LuckyPoopEngine.canSpawnNaturally(happy, day1, 0, clockMovedBack = true, utc))

    // 80+ happiness allows up to 2 per day (including uncollected active natural poops)
    assertTrue(LuckyPoopEngine.canSpawnNaturally(happy, day1, 0, clockMovedBack = false, utc))
    assertTrue(LuckyPoopEngine.canSpawnNaturally(happy, day1, 1, clockMovedBack = false, utc))
    assertFalse(LuckyPoopEngine.canSpawnNaturally(happy, day1, 2, clockMovedBack = false, utc))

    // Collecting natural poop #1 and #2 increments daily count and awards coins
    val after1 = LuckyPoopEngine.collectPoop(happy, LuckyPoopItem(1, 50f, 240f, coins = 9, isDebugSpawned = false), day1, utc)
    assertEquals(19, after1.coins)
    assertEquals(1, LuckyPoopEngine.countToday(after1, day1, utc))
    assertFalse(LuckyPoopEngine.canSpawnNaturally(after1, day1, 1, clockMovedBack = false, utc))

    val after2 = LuckyPoopEngine.collectPoop(after1, LuckyPoopItem(2, 80f, 240f, coins = 11, isDebugSpawned = false), day1, utc)
    assertEquals(30, after2.coins)
    assertEquals(2, LuckyPoopEngine.countToday(after2, day1, utc))
    assertFalse(LuckyPoopEngine.canSpawnNaturally(after2, day1, 0, clockMovedBack = false, utc))

    // Debug-spawned poop gives coins but NEVER counts toward daily limit
    val afterDebug = LuckyPoopEngine.collectPoop(happy, LuckyPoopItem(3, 70f, 240f, coins = 15, isDebugSpawned = true), day1, utc)
    assertEquals(25, afterDebug.coins)
    assertEquals(0, LuckyPoopEngine.countToday(afterDebug, day1, utc))
    assertTrue(LuckyPoopEngine.canSpawnNaturally(afterDebug, day1, 0, clockMovedBack = false, utc))

    // Next day resets natural limit
    assertEquals(0, LuckyPoopEngine.countToday(after2, day2, utc))
    assertTrue(LuckyPoopEngine.canSpawnNaturally(after2, day2, 0, clockMovedBack = false, utc))
  }
}
