package com.example.game

import com.example.game.data.FishEntity
import com.example.game.data.OwnedItemEntity
import com.example.game.data.PlacedDecorEntity
import com.example.game.data.PlayerStateEntity

enum class FishReaction {
  LOVE,
  GRUMPY,
}

/**
 * Pure Kotlin personality and individual fish mood calculator.
 *
 * Each fish has:
 *   mood = clamp(0..100, tankHappiness + foodDelta + decorDelta + lightDelta)
 * where:
 *   - foodDelta: +5 if last fed food is loved, -5 if hated (Arowana hates every food except Bloodworms)
 *   - decorDelta: +5 if loved decor is owned & placed in the tank
 *   - lightDelta: +5 if loved light is owned, equipped & ON; -5 if hated light is owned, equipped & ON
 */
object PersonalityEngine {

  data class FishPersonality(
    val speciesId: String,
    val lovedFoodId: String,
    val hatedFoodIds: Set<String>,
    val hatedFoodLabel: String,
    val lovedDecorId: String,
    val lovedLightId: String,
    val hatedLightId: String,
  )

  data class MoodBreakdown(
    val totalMood: Double,
    val baseHappiness: Double,
    val foodDelta: Int,
    val decorDelta: Int,
    val lightDelta: Int,
    val foodReaction: FishReaction?,
    val decorReaction: FishReaction?,
    val lightReaction: FishReaction?,
  ) {
    val isBrightAndLively: Boolean
      get() = totalMood >= GameConfig.BRIGHT_MOOD_THRESHOLD

    val isSickAndSlow: Boolean
      get() = totalMood < GameConfig.SICK_HAPPINESS_THRESHOLD
  }

  private val ALL_FOOD_IDS: Set<String> =
    GameConfig.FOOD_ITEMS.map { it.id }.filterNot { it == GameConfig.MEDICINE_ID }.toSet()

  val PERSONALITIES: Map<String, FishPersonality> = mapOf(
    "guppy" to FishPersonality(
      speciesId = "guppy",
      lovedFoodId = "flakes",
      hatedFoodIds = setOf("bloodworms"),
      hatedFoodLabel = "Bloodworms",
      lovedDecorId = "plant_java_moss",
      lovedLightId = "led_strip",
      hatedLightId = "moonlight_lamp",
    ),
    "goldfish" to FishPersonality(
      speciesId = "goldfish",
      lovedFoodId = GameConfig.FOOD_PELLETS_ID,
      hatedFoodIds = setOf("brine_shrimp"),
      hatedFoodLabel = "Brine Shrimp",
      lovedDecorId = "rock_river_pebbles",
      lovedLightId = "led_strip",
      hatedLightId = "aurora",
    ),
    "molly" to FishPersonality(
      speciesId = "molly",
      lovedFoodId = "flakes",
      hatedFoodIds = setOf("royal_feast"),
      hatedFoodLabel = "Royal Feast",
      lovedDecorId = "sand_white",
      lovedLightId = "led_strip",
      hatedLightId = "sunlight_lamp",
    ),
    "platy" to FishPersonality(
      speciesId = "platy",
      lovedFoodId = GameConfig.FOOD_PELLETS_ID,
      hatedFoodIds = setOf("gourmet_mix"),
      hatedFoodLabel = "Gourmet Mix",
      lovedDecorId = "wood_small_branch",
      lovedLightId = "led_strip",
      hatedLightId = "sunlight_lamp",
    ),
    "zebra_danio" to FishPersonality(
      speciesId = "zebra_danio",
      lovedFoodId = "flakes",
      hatedFoodIds = setOf("bloodworms"),
      hatedFoodLabel = "Bloodworms",
      lovedDecorId = "rock_river_pebbles",
      lovedLightId = "led_strip",
      hatedLightId = "moonlight_lamp",
    ),
    "betta" to FishPersonality(
      speciesId = "betta",
      lovedFoodId = "bloodworms",
      hatedFoodIds = setOf(GameConfig.FOOD_PELLETS_ID),
      hatedFoodLabel = "Pellets",
      lovedDecorId = "plant_red_lotus",
      lovedLightId = "moonlight_lamp",
      hatedLightId = "sunlight_lamp",
    ),
    "angelfish" to FishPersonality(
      speciesId = "angelfish",
      lovedFoodId = "brine_shrimp",
      hatedFoodIds = setOf("flakes"),
      hatedFoodLabel = "Flakes",
      lovedDecorId = "plant_amazon_sword",
      lovedLightId = "moonlight_lamp",
      hatedLightId = "coral_glow",
    ),
    "pearl_gourami" to FishPersonality(
      speciesId = "pearl_gourami",
      lovedFoodId = "flakes",
      hatedFoodIds = setOf("bloodworms"),
      hatedFoodLabel = "Bloodworms",
      lovedDecorId = "blossom_moss_tree",
      lovedLightId = "coral_glow",
      hatedLightId = "sunlight_lamp",
    ),
    "ram_cichlid" to FishPersonality(
      speciesId = "ram_cichlid",
      lovedFoodId = "daphnia",
      hatedFoodIds = setOf(GameConfig.FOOD_PELLETS_ID),
      hatedFoodLabel = "Pellets",
      lovedDecorId = "spider_wood",
      lovedLightId = "aurora",
      hatedLightId = "led_strip",
    ),
    "clownfish" to FishPersonality(
      speciesId = "clownfish",
      lovedFoodId = "gourmet_mix",
      hatedFoodIds = setOf(GameConfig.FOOD_PELLETS_ID),
      hatedFoodLabel = "Pellets",
      lovedDecorId = "rock_crystal_cave",
      lovedLightId = "coral_glow",
      hatedLightId = "moonlight_lamp",
    ),
    "discus" to FishPersonality(
      speciesId = "discus",
      lovedFoodId = "royal_feast",
      hatedFoodIds = setOf("flakes"),
      hatedFoodLabel = "Flakes",
      lovedDecorId = "wood_twisted_root",
      lovedLightId = "moonlight_lamp",
      hatedLightId = "sunlight_lamp",
    ),
    "koi" to FishPersonality(
      speciesId = "koi",
      lovedFoodId = "gourmet_mix",
      hatedFoodIds = setOf("brine_shrimp"),
      hatedFoodLabel = "Brine Shrimp",
      lovedDecorId = "golden_sand",
      lovedLightId = "sunlight_lamp",
      hatedLightId = "aurora",
    ),
    "flowerhorn" to FishPersonality(
      speciesId = "flowerhorn",
      lovedFoodId = "royal_feast",
      hatedFoodIds = setOf("flakes"),
      hatedFoodLabel = "Flakes",
      lovedDecorId = "dragon_stone",
      lovedLightId = "aurora",
      hatedLightId = "led_strip",
    ),
    "oscar" to FishPersonality(
      speciesId = "oscar",
      lovedFoodId = "bloodworms",
      hatedFoodIds = setOf("flakes"),
      hatedFoodLabel = "Flakes",
      lovedDecorId = "hollow_log",
      lovedLightId = "led_strip",
      hatedLightId = "aurora",
    ),
    "arowana" to FishPersonality(
      speciesId = "arowana",
      lovedFoodId = "bloodworms",
      hatedFoodIds = ALL_FOOD_IDS - "bloodworms",
      hatedFoodLabel = "All other foods",
      lovedDecorId = "wood_bonsai",
      lovedLightId = "moonlight_lamp",
      hatedLightId = "led_strip",
    ),
  )

  fun personalityFor(speciesId: String): FishPersonality =
    PERSONALITIES[speciesId] ?: PERSONALITIES.getValue("guppy")

  fun itemDisplayName(itemId: String): String =
    GameConfig.findShopItem(itemId)?.name
      ?: GameConfig.PHASE2_ITEM_NAMES[itemId]
      ?: itemId

  fun foodReaction(speciesId: String, foodId: String?): FishReaction? {
    if (foodId == null) return null
    val p = personalityFor(speciesId)
    return when {
      foodId == p.lovedFoodId -> FishReaction.LOVE
      foodId in p.hatedFoodIds -> FishReaction.GRUMPY
      else -> null
    }
  }

  fun decorReaction(speciesId: String, decorId: String?): FishReaction? {
    if (decorId == null) return null
    return if (personalityFor(speciesId).lovedDecorId == decorId) FishReaction.LOVE else null
  }

  fun lightReaction(speciesId: String, lightId: String?, lightOn: Boolean): FishReaction? {
    if (!lightOn || lightId == null) return null
    val p = personalityFor(speciesId)
    return when (lightId) {
      p.lovedLightId -> FishReaction.LOVE
      p.hatedLightId -> FishReaction.GRUMPY
      else -> null
    }
  }

  private fun isDecorPlaced(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    decorId: String,
    placedDecor: List<PlacedDecorEntity> = emptyList(),
  ): Boolean {
    if (state.equippedSandId == decorId && ownedItems.containsKey(decorId)) return true
    if (placedDecor.any { it.isPlaced && it.itemId == decorId }) return true
    return false
  }

  fun moodBreakdown(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    speciesId: String,
    placedDecor: List<PlacedDecorEntity> = emptyList(),
  ): MoodBreakdown {
    val p = personalityFor(speciesId)

    val foodReact = foodReaction(speciesId, state.lastFedFoodId)
    val foodDelta = when (foodReact) {
      FishReaction.LOVE -> GameConfig.PERSONALITY_MOOD_DELTA
      FishReaction.GRUMPY -> -GameConfig.PERSONALITY_MOOD_DELTA
      null -> 0
    }

    val decorPlaced = isDecorPlaced(state, ownedItems, p.lovedDecorId, placedDecor)
    val decorDelta = if (decorPlaced) GameConfig.PERSONALITY_MOOD_DELTA else 0
    val decorReact = if (decorPlaced) FishReaction.LOVE else null

    val lightOn = ShopEngine.isLightEffectivelyOn(state, ownedItems)
    val lightReact = lightReaction(speciesId, state.equippedLightId, lightOn)
    val lightDelta = when (lightReact) {
      FishReaction.LOVE -> GameConfig.PERSONALITY_MOOD_DELTA
      FishReaction.GRUMPY -> -GameConfig.PERSONALITY_MOOD_DELTA
      null -> 0
    }

    val total = (state.happiness + foodDelta + decorDelta + lightDelta)
      .coerceIn(GameConfig.STAT_MIN, GameConfig.STAT_MAX)

    return MoodBreakdown(
      totalMood = total,
      baseHappiness = state.happiness,
      foodDelta = foodDelta,
      decorDelta = decorDelta,
      lightDelta = lightDelta,
      foodReaction = foodReact,
      decorReaction = decorReact,
      lightReaction = lightReact,
    )
  }

  fun moodForSpecies(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    speciesId: String,
    placedDecor: List<PlacedDecorEntity> = emptyList(),
  ): Double = moodBreakdown(state, ownedItems, speciesId, placedDecor).totalMood

  fun moodForFish(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    fish: FishEntity,
    placedDecor: List<PlacedDecorEntity> = emptyList(),
  ): Double = moodForSpecies(state, ownedItems, fish.speciesId, placedDecor)

  fun moodsByFishId(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    fishList: List<FishEntity>,
    placedDecor: List<PlacedDecorEntity> = emptyList(),
  ): Map<Long, Double> = fishList.associate { it.id to moodForFish(state, ownedItems, it, placedDecor) }

  fun averageMood(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    fishList: List<FishEntity>,
    placedDecor: List<PlacedDecorEntity> = emptyList(),
  ): Double {
    if (fishList.isEmpty()) return state.happiness.coerceIn(GameConfig.STAT_MIN, GameConfig.STAT_MAX)
    return fishList.sumOf { moodForFish(state, ownedItems, it, placedDecor) } / fishList.size.toDouble()
  }

  fun reactionsForFood(fishList: List<FishEntity>, foodId: String): Map<Long, FishReaction> =
    buildMap {
      fishList.forEach { fish ->
        foodReaction(fish.speciesId, foodId)?.let { put(fish.id, it) }
      }
    }

  fun reactionsForLight(
    fishList: List<FishEntity>,
    lightId: String?,
    lightOn: Boolean,
  ): Map<Long, FishReaction> = buildMap {
    fishList.forEach { fish ->
      lightReaction(fish.speciesId, lightId, lightOn)?.let { put(fish.id, it) }
    }
  }

  fun reactionsForDecor(fishList: List<FishEntity>, decorId: String): Map<Long, FishReaction> =
    buildMap {
      fishList.forEach { fish ->
        decorReaction(fish.speciesId, decorId)?.let { put(fish.id, it) }
      }
    }
}
