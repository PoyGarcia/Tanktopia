package com.example

import com.example.game.CareEngine
import com.example.game.FishReaction
import com.example.game.GameConfig
import com.example.game.LuckyPoopEngine
import com.example.game.PersonalityEngine
import com.example.game.data.FishEntity
import com.example.game.data.OwnedItemEntity
import com.example.game.data.PlayerStateEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PersonalityAndMoodTest {
  private val utc = TimeZone.getTimeZone("UTC")

  private fun utcMillis(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int = 0): Long =
    Calendar.getInstance(utc).apply {
      clear()
      set(year, monthZeroBased, day, hour, minute, 0)
    }.timeInMillis

  private fun fish(id: Long, speciesId: String, name: String = speciesId, addedAt: Long = 0L) =
    FishEntity(id = id, speciesId = speciesId, name = name, addedAtEpochMs = addedAt, posX = 320f, posY = 180f)

  @Test
  fun allTenSpeciesMatchExactPersonalityTable() {
    val expected = listOf(
      Triple("guppy", "flakes", setOf("bloodworms")) to Triple("plant_java_moss", "led_strip", "moonlight_lamp"),
      Triple("goldfish", "pellets", setOf("brine_shrimp")) to Triple("rock_river_pebbles", "sunlight_lamp", "moonlight_lamp"),
      Triple("molly", "flakes", setOf("bloodworms")) to Triple("sand_white", "sunlight_lamp", "led_strip"),
      Triple("platy", "pellets", setOf("gourmet_mix")) to Triple("sand_rainbow", "led_strip", "sunlight_lamp"),
      Triple("zebra_danio", "brine_shrimp", setOf("pellets")) to Triple("rock_slate_stack", "sunlight_lamp", "moonlight_lamp"),
      Triple("betta", "bloodworms", setOf("pellets")) to Triple("plant_red_lotus", "moonlight_lamp", "sunlight_lamp"),
      Triple("angelfish", "brine_shrimp", setOf("pellets")) to Triple("plant_amazon_sword", "moonlight_lamp", "led_strip"),
      Triple("clownfish", "gourmet_mix", setOf("pellets")) to Triple("rock_crystal_cave", "led_strip", "moonlight_lamp"),
      Triple("discus", "gourmet_mix", setOf("flakes")) to Triple("wood_twisted_root", "moonlight_lamp", "sunlight_lamp"),
      Triple("arowana", "bloodworms", setOf("pellets", "flakes", "brine_shrimp", "gourmet_mix")) to Triple("wood_bonsai", "moonlight_lamp", "led_strip"),
    )

    assertEquals(10, PersonalityEngine.PERSONALITIES.size)
    expected.forEach { (foodPart, envPart) ->
      val (speciesId, lovedFood, hatedFoods) = foodPart
      val (lovedDecor, lovedLight, hatedLight) = envPart
      val p = PersonalityEngine.personalityFor(speciesId)
      assertEquals("lovedFood for $speciesId", lovedFood, p.lovedFoodId)
      assertEquals("hatedFoods for $speciesId", hatedFoods, p.hatedFoodIds)
      assertEquals("lovedDecor for $speciesId", lovedDecor, p.lovedDecorId)
      assertEquals("lovedLight for $speciesId", lovedLight, p.lovedLightId)
      assertEquals("hatedLight for $speciesId", hatedLight, p.hatedLightId)
    }
  }

  @Test
  fun arowanaHatesEveryFoodExceptBloodworms() {
    assertEquals(FishReaction.LOVE, PersonalityEngine.foodReaction("arowana", "bloodworms"))
    assertEquals(FishReaction.GRUMPY, PersonalityEngine.foodReaction("arowana", "pellets"))
    assertEquals(FishReaction.GRUMPY, PersonalityEngine.foodReaction("arowana", "flakes"))
    assertEquals(FishReaction.GRUMPY, PersonalityEngine.foodReaction("arowana", "brine_shrimp"))
    assertEquals(FishReaction.GRUMPY, PersonalityEngine.foodReaction("arowana", "gourmet_mix"))
  }

  @Test
  fun moodCombinesHappinessWithActiveLikesAndDislikesAndClamps() {
    val owned = mapOf(
      "plant_java_moss" to OwnedItemEntity("plant_java_moss", GameConfig.ShopCategory.PLANT.name),
      "led_strip" to OwnedItemEntity("led_strip", GameConfig.ShopCategory.LIGHT.name),
      "moonlight_lamp" to OwnedItemEntity("moonlight_lamp", GameConfig.ShopCategory.LIGHT.name),
    )

    // Guppy with all 3 likes active: 60 + 5 (flakes) + 5 (java moss) + 5 (led strip ON) = 75
    val lovedState = PlayerStateEntity(
      onboardingComplete = true,
      happiness = 60.0,
      lastFedFoodId = "flakes",
      equippedPlantId = "plant_java_moss",
      equippedLightId = "led_strip",
      lightOn = true,
    )
    assertEquals(75.0, PersonalityEngine.moodForSpecies(lovedState, owned, "guppy"), 0.001)

    // Turn light OFF -> loses +5 light bonus (back to 70)
    val lightOff = lovedState.copy(lightOn = false)
    assertEquals(70.0, PersonalityEngine.moodForSpecies(lightOff, owned, "guppy"), 0.001)

    // Unowned decor does not count even if ID is referenced
    val unownedDecor = lovedState.copy(equippedPlantId = "plant_red_lotus")
    assertEquals(70.0, PersonalityEngine.moodForSpecies(unownedDecor, owned, "guppy"), 0.001)

    // Hated food (-5) + hated active light (-5): 60 - 5 - 5 = 50
    val hatedState = PlayerStateEntity(
      onboardingComplete = true,
      happiness = 60.0,
      lastFedFoodId = "bloodworms",
      equippedLightId = "moonlight_lamp",
      lightOn = true,
    )
    assertEquals(50.0, PersonalityEngine.moodForSpecies(hatedState, owned, "guppy"), 0.001)

    // Hated light OFF gives 0 delta: 60 - 5 = 55
    assertEquals(55.0, PersonalityEngine.moodForSpecies(hatedState.copy(lightOn = false), owned, "guppy"), 0.001)

    // Clamping to [0, 100]
    assertEquals(100.0, PersonalityEngine.moodForSpecies(lovedState.copy(happiness = 98.0), owned, "guppy"), 0.001)
    assertEquals(0.0, PersonalityEngine.moodForSpecies(hatedState.copy(happiness = 3.0), owned, "guppy"), 0.001)
  }

  @Test
  fun feedingHatedFoodStillRestoresFullnessAndRecordsLastFedFood() {
    val now = utcMillis(2026, Calendar.DECEMBER, 28, 12, 0)
    val owned = mapOf(
      "bloodworms" to OwnedItemEntity("bloodworms", GameConfig.ShopCategory.FOOD.name, quantity = 5),
    )
    val state = PlayerStateEntity(
      onboardingComplete = true,
      fullness = 20.0,
      happiness = 50.0,
      selectedFoodId = "bloodworms",
    )

    val outcome = CareEngine.feed(state, now, clockMovedBack = false, timeZone = utc, ownedItems = owned)
    assertEquals(100.0, outcome.updatedState.fullness, 0.001)
    assertEquals("bloodworms", outcome.updatedState.lastFedFoodId)
    assertEquals("bloodworms", outcome.usedFoodId)
    assertEquals(FishReaction.GRUMPY, PersonalityEngine.foodReaction("guppy", outcome.updatedState.lastFedFoodId))
    assertEquals(FishReaction.LOVE, PersonalityEngine.foodReaction("arowana", outcome.updatedState.lastFedFoodId))
    assertNull(PersonalityEngine.foodReaction("clownfish", outcome.updatedState.lastFedFoodId))
  }

  @Test
  fun luckyPoopUsesIndividualFishMood() {
    val now = utcMillis(2026, Calendar.DECEMBER, 28, 14, 0)
    val owned = mapOf(
      "plant_java_moss" to OwnedItemEntity("plant_java_moss", GameConfig.ShopCategory.PLANT.name),
      "led_strip" to OwnedItemEntity("led_strip", GameConfig.ShopCategory.LIGHT.name),
    )
    // Tank happiness is only 70, but Guppy loves flakes (+5), Java Moss (+5), and LED Strip (+5) -> mood 85!
    // Arowana hates flakes (-5) and LED Strip (-5) -> mood 60!
    val state = PlayerStateEntity(
      onboardingComplete = true,
      happiness = 70.0,
      lastFedFoodId = "flakes",
      equippedPlantId = "plant_java_moss",
      equippedLightId = "led_strip",
      lightOn = true,
    )
    val guppy = fish(1L, "guppy", "Bubbles")
    val arowana = fish(2L, "arowana", "Dragon")

    val eligible = LuckyPoopEngine.eligibleHappyFish(state, owned, listOf(guppy, arowana))
    assertEquals(listOf(guppy), eligible)
    assertTrue(
      LuckyPoopEngine.canSpawnNaturallyForFish(
        state = state,
        ownedItems = owned,
        fishList = listOf(guppy, arowana),
        effectiveNowMs = now,
        activeNaturalPoopCount = 0,
        clockMovedBack = false,
        timeZone = utc,
      ),
    )
    assertFalse(
      LuckyPoopEngine.canSpawnNaturallyForFish(
        state = state,
        ownedItems = owned,
        fishList = listOf(arowana),
        effectiveNowMs = now,
        activeNaturalPoopCount = 0,
        clockMovedBack = false,
        timeZone = utc,
      ),
    )
  }

  @Test
  fun happyBonusAwards15CoinsOnlyWhenAverageMoodWasAlready80OrHigher() {
    val now = utcMillis(2026, Calendar.DECEMBER, 28, 12, 0)
    val owned = mapOf(
      "plant_java_moss" to OwnedItemEntity("plant_java_moss", GameConfig.ShopCategory.PLANT.name),
      "led_strip" to OwnedItemEntity("led_strip", GameConfig.ShopCategory.LIGHT.name),
    )
    val guppy = fish(1L, "guppy", "Sunny", addedAt = now - 2 * GameConfig.DAY_MS)
    val arowana = fish(2L, "arowana", "Spark", addedAt = now - 2 * GameConfig.DAY_MS)
    val fishList = listOf(guppy, arowana)

    // Case 1: Tank happiness 78 with no food/decor/light -> avg mood 78 (< 80 even though check boosts to 83)
    val belowState = PlayerStateEntity(onboardingComplete = true, happiness = 78.0)
    val belowOutcome = CareEngine.check(belowState, now, clockMovedBack = false, fishList = fishList, timeZone = utc, ownedItems = owned)
    assertFalse(belowOutcome.happyBonusAwarded)
    assertEquals(0, belowOutcome.happyBonusCoins)
    assertEquals(5 + 3, belowOutcome.coinsEarned) // base 5 + 1 extra fish * 3

    // Case 2: Tank happiness 80 with neutral fish -> avg mood 80 -> Happy Bonus +15!
    val atThreshold = PlayerStateEntity(onboardingComplete = true, happiness = 80.0)
    val thresholdOutcome = CareEngine.check(atThreshold, now, clockMovedBack = false, fishList = fishList, timeZone = utc, ownedItems = owned)
    assertTrue(thresholdOutcome.happyBonusAwarded)
    assertEquals(15, thresholdOutcome.happyBonusCoins)
    assertEquals(5 + 3 + 15, thresholdOutcome.coinsEarned)

    // Case 3: Tank happiness 70, ONLY Guppy with all 3 likes (85) vs Arowana neutral (70) -> avg 77.5 -> NO bonus
    val mixed = PlayerStateEntity(
      onboardingComplete = true,
      happiness = 70.0,
      equippedPlantId = "plant_java_moss",
      equippedLightId = "led_strip",
      lightOn = true,
    )
    // Guppy: 70 + 5 + 5 = 80, Arowana: 70 - 5 = 65 -> avg 72.5
    assertEquals(72.5, PersonalityEngine.averageMood(mixed, owned, fishList), 0.001)
    val mixedOutcome = CareEngine.check(mixed, now, clockMovedBack = false, fishList = fishList, timeZone = utc, ownedItems = owned)
    assertFalse(mixedOutcome.happyBonusAwarded)
    assertEquals(0, mixedOutcome.happyBonusCoins)
  }
}
