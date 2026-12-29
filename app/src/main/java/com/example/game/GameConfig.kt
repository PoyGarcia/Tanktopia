package com.example.game

/**
 * Single source of truth for all Tanktopia game constants, catalog items, and balance values.
 */
object GameConfig {
  // Base pixel art canvas (landscape 16:9 virtual pixels, drawn with FilterQuality.None)
  const val LEGACY_BASE_WIDTH = 180f
  const val LEGACY_BASE_HEIGHT = 320f
  const val BASE_WIDTH = 640
  const val BASE_HEIGHT = 360

  // Tank swim bounds in 640x360 virtual canvas coordinates
  const val TANK_WATER_TOP_Y = 38f
  const val TANK_FLOOR_Y = 310f
  const val TANK_LEFT_X = 28f
  const val TANK_RIGHT_X = 612f
  const val DECOR_MIN_X = 48f
  const val DECOR_MAX_X = 592f

  // Naming rules
  const val NAME_MIN_LENGTH = 1
  const val NAME_MAX_LENGTH = 12

  val CUTE_FISH_NAMES = listOf(
    "Bubbles", "Finley", "Mochi", "Coral", "Pebble", "Splash", "Sunny", "Wiggles",
    "Pip", "Nori", "Gill", "Marigold", "Ziggy", "Dewdrop", "Boba", "Koi",
    "Peaches", "Fizz", "Lulu", "Ripples", "Milo", "Clover", "Pearl", "Yuzu",
  )

  const val MAX_FISH_IN_TANK = 10
  const val INITIAL_COINS = 500

  // Real-time care mechanics
  const val STAT_MIN = 0.0
  const val STAT_MAX = 100.0
  const val INITIAL_FULLNESS = 100.0
  const val INITIAL_CLEANLINESS = 100.0
  const val INITIAL_HAPPINESS = 60.0
  const val BASE_MAX_HAPPINESS = 70.0
  const val ABSOLUTE_MAX_HAPPINESS = 100.0

  const val FULLNESS_EMPTY_HOURS = 6.0
  const val FULLNESS_DECAY_PER_HOUR = 100.0 / FULLNESS_EMPTY_HOURS

  const val CLEANLINESS_EMPTY_HOURS = 8.0
  const val CLEANLINESS_DECAY_PER_HOUR = 100.0 / CLEANLINESS_EMPTY_HOURS

  const val HAPPINESS_NORMAL_DROP_PER_HOUR = 2.0
  const val HAPPINESS_STRESS_DROP_PER_HOUR = 3.0
  const val STRESS_THRESHOLD = 40.0
  const val SICK_HAPPINESS_THRESHOLD = 30.0

  const val FEED_HAPPINESS_BOOST = 5.0
  const val CLEAN_HAPPINESS_BOOST = 5.0
  const val CHECK_HAPPINESS_BOOST = 3.0

  const val HOUR_MS = 60L * 60L * 1000L
  const val DAY_MS = 24L * HOUR_MS
  const val FEED_COOLDOWN_MS = 3L * HOUR_MS
  const val FEED_MIN_INTERVAL_MS = FEED_COOLDOWN_MS
  const val CLEAN_COOLDOWN_MS = 3L * HOUR_MS
  const val CHECK_COOLDOWN_MS = 3L * HOUR_MS

  // Neglect warning & death rules
  const val NEGLECT_WARN_24H_MS = 24L * HOUR_MS
  const val NEGLECT_WARN_48H_MS = 48L * HOUR_MS
  const val NEGLECT_DEATH_MS = 72L * HOUR_MS
  const val NEGLECT_COIN_PENALTY = 50

  // Fish growth stages by age in days (50% -> 100%)
  val GROWTH_STAGE_DAYS = listOf(0, 3, 7, 14, 21, 28)
  val GROWTH_STAGE_SCALES = listOf(0.50f, 0.60f, 0.70f, 0.80f, 0.90f, 1.00f)
  const val GROWTH_COINS_REWARD = 30

  // Hidden secret reward
  const val SECRET_TAP_COUNT = 10
  const val SECRET_TAP_WINDOW_MS = 3_000L
  const val SECRET_REWARD_COINS = 200
  const val XP_SECRET_REWARD_XP = 100
  const val SECRET_COOLDOWN_MS = 7L * DAY_MS

  // First decor goal
  const val FIRST_DECOR_GOAL_COINS = 80
  const val FIRST_DECOR_GOAL_TEXT = "Buy your first decoration"

  enum class FishTier(val label: String) {
    STARTER("Starter"),
    MID("Mid"),
    RARE("Rare"),
  }

  // Fish species catalog (15 total: 5 starter, 5 mid, 5 rare)
  data class FishSpecies(
    val id: String,
    val displayName: String,
    val tier: FishTier,
    val price: Int,
    val spriteWidthPx: Int,
    val spriteHeightPx: Int,
    val swimSpeedMin: Float,
    val swimSpeedMax: Float,
    val tagline: String,
  ) {
    val isBasic: Boolean
      get() = tier == FishTier.STARTER
  }

  val FISH_SPECIES: List<FishSpecies> = listOf(
    // 5 Starters (first free, extras 100)
    FishSpecies("guppy", "Guppy", FishTier.STARTER, 100, 64, 48, 30f, 52f, "Bright fan-tailed friend"),
    FishSpecies("goldfish", "Goldfish", FishTier.STARTER, 100, 64, 48, 24f, 42f, "Classic sunny swimmer"),
    FishSpecies("molly", "Molly", FishTier.STARTER, 100, 64, 48, 28f, 46f, "Velvet midnight glide"),
    FishSpecies("platy", "Platy", FishTier.STARTER, 100, 64, 48, 30f, 48f, "Cheerful sunset stripes"),
    FishSpecies("zebra_danio", "Zebra Danio", FishTier.STARTER, 100, 64, 48, 42f, 62f, "Zippy striped dart"),
    // 5 Mid
    FishSpecies("betta", "Betta", FishTier.MID, 300, 64, 48, 20f, 34f, "Flowing royal fins"),
    FishSpecies("angelfish", "Angelfish", FishTier.MID, 500, 64, 48, 20f, 34f, "Graceful silver sail"),
    FishSpecies("pearl_gourami", "Pearl Gourami", FishTier.MID, 700, 64, 48, 22f, 36f, "Lace-speckled pearl beauty"),
    FishSpecies("ram_cichlid", "Ram Cichlid", FishTier.MID, 900, 64, 48, 26f, 42f, "Shimmering dwarf jewel"),
    FishSpecies("clownfish", "Clownfish", FishTier.MID, 1200, 64, 48, 28f, 44f, "Playful reef classic"),
    // 5 Rare
    FishSpecies("discus", "Discus", FishTier.RARE, 1500, 64, 48, 18f, 30f, "Jewel of the tank"),
    FishSpecies("koi", "Koi", FishTier.RARE, 2000, 64, 48, 22f, 36f, "Calm living pond art"),
    FishSpecies("flowerhorn", "Flowerhorn", FishTier.RARE, 2500, 64, 48, 22f, 38f, "Bold pearl-crowned champ"),
    FishSpecies("oscar", "Oscar", FishTier.RARE, 3500, 64, 48, 20f, 34f, "Velvet river monarch"),
    FishSpecies("arowana", "Arowana", FishTier.RARE, 5000, 64, 48, 24f, 38f, "Shimmering dragon fish"),
  )

  fun findSpecies(id: String): FishSpecies =
    FISH_SPECIES.firstOrNull { it.id == id } ?: FISH_SPECIES.first()

  // Display names for Phase 2 items referenced by Phase 1 personalities & rare requirements
  val PHASE2_ITEM_NAMES: Map<String, String> = mapOf(
    "daphnia" to "Daphnia",
    "royal_feast" to "Royal Feast",
    "pink_coral_sand" to "Pink Coral Sand",
    "anubias" to "Anubias",
    "blossom_moss_tree" to "Blossom Moss Tree",
    "spider_wood" to "Spider Wood",
    "golden_sand" to "Golden Sand",
    "dragon_stone" to "Dragon Stone",
    "hollow_log" to "Hollow Log",
    "coral_glow" to "Coral Glow",
    "aurora" to "Aurora",
    "clam_bubbler" to "Clam Bubbler",
    "smart_filter" to "Smart Filter",
  )

  fun isPhase2Item(itemId: String): Boolean =
    findShopItem(itemId) == null && PHASE2_ITEM_NAMES.containsKey(itemId)

  fun sanitizeName(raw: String): String =
    raw.trim().replace(Regex("\\s+"), " ")

  fun validateName(raw: String): NameValidation {
    val clean = sanitizeName(raw)
    return when {
      clean.length < NAME_MIN_LENGTH -> NameValidation.TooShort
      clean.length > NAME_MAX_LENGTH -> NameValidation.TooLong
      else -> NameValidation.Valid(clean)
    }
  }

  sealed interface NameValidation {
    data class Valid(val name: String) : NameValidation
    data object TooShort : NameValidation
    data object TooLong : NameValidation
  }

  fun randomCuteName(excluding: String? = null): String {
    val candidates = if (excluding == null) CUTE_FISH_NAMES else CUTE_FISH_NAMES.filterNot { it.equals(excluding, ignoreCase = true) }
    return candidates.random()
  }

  // ---- Phase 2: Rewards, Levels & Day/Night ----
  const val DAILY_LOGIN_COINS = 20
  const val DAILY_LOGIN_XP = 10
  const val FEED_REWARD_COINS = 10
  const val FEED_REWARD_XP = 5
  const val CLEAN_REWARD_COINS = 20
  const val CLEAN_REWARD_XP = 5
  const val CHECK_REWARD_COINS = 5
  const val CHECK_REWARD_XP = 3
  const val CHECK_EXTRA_FISH_COINS = 3

  const val XP_BASE = 30
  const val XP_PER_LEVEL = 10
  const val LEVEL_COIN_MULTIPLIER = 20
  const val MAX_LEVEL_REWARD = 20
  const val FISH_TAB_UNLOCK_LEVEL = 2
  const val MARKET_UNLOCK_LEVEL = 5

  const val DAWN_START_HOUR = 5
  const val DAY_START_HOUR = 7
  const val DUSK_START_HOUR = 17
  const val NIGHT_START_HOUR = 19

  fun xpForNextLevel(level: Int): Int = XP_BASE + XP_PER_LEVEL * level

  fun coinsForLevelUp(newLevel: Int): Int =
    if (newLevel in 2..MAX_LEVEL_REWARD) LEVEL_COIN_MULTIPLIER * newLevel else 0

  fun unlockForLevel(level: Int): String? = when (level) {
    FISH_TAB_UNLOCK_LEVEL -> "Fish tab unlocked — add new fish in Shop!"
    MARKET_UNLOCK_LEVEL -> "Fish Market unlocked — release fish for coins in Shop!"
    else -> null
  }

  fun nextUnlockHint(currentLevel: Int): String? = when {
    currentLevel < FISH_TAB_UNLOCK_LEVEL -> "Level $FISH_TAB_UNLOCK_LEVEL: add a new fish"
    currentLevel < MARKET_UNLOCK_LEVEL -> "Level $MARKET_UNLOCK_LEVEL: fish market"
    else -> null
  }

  // ---- Phase 3B: Market & Lucky Poop ----
  const val MARKET_MIN_DAYS_OWNED = 3
  const val MARKET_RELEASE_PRICE_FACTOR = 0.5

  const val LUCKY_POOP_MIN_HAPPINESS = 80.0
  const val LUCKY_POOP_MIN_COINS = 5
  const val LUCKY_POOP_MAX_COINS = 15
  const val LUCKY_POOP_MAX_PER_DAY = 2
  const val LUCKY_POOP_SPAWN_CHANCE = 0.04 // rare chance checked every 15s while app is open
  const val LUCKY_POOP_CHECK_INTERVAL_MS = 15_000L

  // ---- Phase 6: Personalities, Mood & Happy Bonus ----
  const val PERSONALITY_MOOD_DELTA = 5
  const val BRIGHT_MOOD_THRESHOLD = 80.0
  const val HAPPY_BONUS_MIN_MOOD = 80.0
  const val HAPPY_BONUS_COINS = 15

  fun fishReleasePrice(speciesId: String): Int =
    (findSpecies(speciesId).price * MARKET_RELEASE_PRICE_FACTOR).toInt()

  // ---- Phase 3A: Shop Catalog & Upgrades ----
  const val FOOD_PELLETS_ID = "pellets"
  const val FOOD_PACK_PORTIONS = 10
  const val MAX_EQUIPMENT_LEVEL = 3
  const val UPGRADE_L2_PRICE_FACTOR = 0.5
  const val UPGRADE_L3_PRICE_FACTOR = 1.0
  const val OXYGEN_UPGRADE_MAX_HAPPY_BONUS = 2
  const val FILTER_UPGRADE_PERCENT_BONUS = 5
  const val LIGHT_UPGRADE_PERCENT_BONUS = 5

  enum class ShopCategory(val label: String) {
    BACKDROP("Backdrops"),
    FOOD("Food"),
    OXYGEN("Oxygen"),
    FILTER("Filters"),
    LIGHT("Lights"),
    SAND("Sand"),
    PLANT("Plants"),
    DRIFTWOOD("Driftwood"),
    ROCK("Rocks"),
  }

  enum class ShopTab(val label: String) {
    FISH("Fish"),
    BACKDROPS("Backdrops"),
    FOOD("Food"),
    OXYGEN("Oxygen"),
    FILTERS("Filters"),
    LIGHTS("Lights"),
    SAND("Sand"),
    PLANTS("Plants"),
    DRIFTWOOD("Driftwood"),
    ROCKS("Rocks"),
  }

  data class ShopItem(
    val id: String,
    val name: String,
    val category: ShopCategory,
    val price: Int,
    val baseEffectValue: Int, // +happy (oxygen/decor/food), % slower (filter/light), 0 (backdrop)
    val defaultPosX: Float = 320f,
    val luckyPoopBonus: Int = 0,
  ) {
    val isUpgradeable: Boolean
      get() = category == ShopCategory.OXYGEN || category == ShopCategory.FILTER || category == ShopCategory.LIGHT

    val isDecor: Boolean
      get() = category == ShopCategory.SAND || category == ShopCategory.PLANT ||
        category == ShopCategory.DRIFTWOOD || category == ShopCategory.ROCK

    val isDraggableDecor: Boolean
      get() = category == ShopCategory.PLANT || category == ShopCategory.DRIFTWOOD || category == ShopCategory.ROCK

    val isPreviewable: Boolean
      get() = category != ShopCategory.FOOD
  }

  fun upgradeCost(item: ShopItem, currentLevel: Int): Int? = when {
    !item.isUpgradeable -> null
    currentLevel == 1 -> (item.price * UPGRADE_L2_PRICE_FACTOR).toInt()
    currentLevel == 2 -> (item.price * UPGRADE_L3_PRICE_FACTOR).toInt()
    else -> null
  }

  fun effectiveValue(item: ShopItem, level: Int): Int {
    val extraLevels = (level.coerceIn(1, MAX_EQUIPMENT_LEVEL) - 1)
    return when (item.category) {
      ShopCategory.OXYGEN -> item.baseEffectValue + extraLevels * OXYGEN_UPGRADE_MAX_HAPPY_BONUS
      ShopCategory.FILTER -> item.baseEffectValue + extraLevels * FILTER_UPGRADE_PERCENT_BONUS
      ShopCategory.LIGHT -> item.baseEffectValue + extraLevels * LIGHT_UPGRADE_PERCENT_BONUS
      else -> item.baseEffectValue
    }
  }

  fun effectLabel(item: ShopItem, level: Int = 1): String {
    val v = effectiveValue(item, level)
    return when (item.category) {
      ShopCategory.BACKDROP -> "Tank backdrop"
      ShopCategory.FOOD -> if (item.id == FOOD_PELLETS_ID) "Free & unlimited" else "10x · +$v happy/feed"
      ShopCategory.OXYGEN -> "+$v max happy"
      ShopCategory.FILTER -> "$v% slower dirt"
      ShopCategory.LIGHT -> "$v% slower night drop"
      ShopCategory.SAND, ShopCategory.PLANT, ShopCategory.DRIFTWOOD, ShopCategory.ROCK ->
        "+$v max happy"
    }
  }

  val BACKDROP_ITEMS = listOf(
    ShopItem("blue_lagoon", "Blue Lagoon", ShopCategory.BACKDROP, 80, 0),
    ShopItem("gravel_garden", "Gravel Garden", ShopCategory.BACKDROP, 150, 0),
    ShopItem("coral_reef", "Coral Reef", ShopCategory.BACKDROP, 300, 0),
    ShopItem("sunken_ship", "Sunken Ship", ShopCategory.BACKDROP, 500, 0),
    ShopItem("moonlit_pond", "Moonlit Pond", ShopCategory.BACKDROP, 800, 0),
  )

  val FOOD_ITEMS = listOf(
    ShopItem(FOOD_PELLETS_ID, "Pellets", ShopCategory.FOOD, 0, 0),
    ShopItem("flakes", "Flakes", ShopCategory.FOOD, 30, 5),
    ShopItem("brine_shrimp", "Brine Shrimp", ShopCategory.FOOD, 50, 10),
    ShopItem("bloodworms", "Bloodworms", ShopCategory.FOOD, 70, 15),
    ShopItem("gourmet_mix", "Gourmet Mix", ShopCategory.FOOD, 90, 20),
  )

  val OXYGEN_ITEMS = listOf(
    ShopItem("air_stone", "Air Stone", ShopCategory.OXYGEN, 120, 5),
    ShopItem("bubble_bar", "Bubble Bar", ShopCategory.OXYGEN, 350, 10),
    ShopItem("turbo_pump", "Turbo Pump", ShopCategory.OXYGEN, 700, 15),
  )

  val FILTER_ITEMS = listOf(
    ShopItem("sponge_filter", "Sponge", ShopCategory.FILTER, 150, 10),
    ShopItem("hangon_filter", "Hang-on", ShopCategory.FILTER, 400, 25),
    ShopItem("canister_filter", "Canister", ShopCategory.FILTER, 800, 40),
  )

  val LIGHT_ITEMS = listOf(
    ShopItem("led_strip", "LED Strip", ShopCategory.LIGHT, 100, 10),
    ShopItem("sunlight_lamp", "Sunlight Lamp", ShopCategory.LIGHT, 300, 20),
    ShopItem("moonlight_lamp", "Moonlight Lamp", ShopCategory.LIGHT, 500, 30),
  )

  // Decor items ordered cheapest first within each sub-category (+1, +2, +3 max happy & lucky poop bonus)
  val SAND_ITEMS = listOf(
    ShopItem("sand_white", "White Sand", ShopCategory.SAND, 80, 1, luckyPoopBonus = 1),
    ShopItem("sand_black", "Black Sand", ShopCategory.SAND, 200, 2, luckyPoopBonus = 2),
    ShopItem("sand_rainbow", "Rainbow Gravel", ShopCategory.SAND, 400, 3, luckyPoopBonus = 3),
  )

  val PLANT_ITEMS = listOf(
    ShopItem("plant_java_moss", "Java Moss", ShopCategory.PLANT, 100, 1, defaultPosX = 165f, luckyPoopBonus = 1),
    ShopItem("plant_amazon_sword", "Amazon Sword", ShopCategory.PLANT, 250, 2, defaultPosX = 165f, luckyPoopBonus = 2),
    ShopItem("plant_red_lotus", "Red Lotus", ShopCategory.PLANT, 500, 3, defaultPosX = 165f, luckyPoopBonus = 3),
  )

  val DRIFTWOOD_ITEMS = listOf(
    ShopItem("wood_small_branch", "Small Branch", ShopCategory.DRIFTWOOD, 150, 1, defaultPosX = 330f, luckyPoopBonus = 1),
    ShopItem("wood_twisted_root", "Twisted Root", ShopCategory.DRIFTWOOD, 350, 2, defaultPosX = 330f, luckyPoopBonus = 2),
    ShopItem("wood_bonsai", "Bonsai", ShopCategory.DRIFTWOOD, 600, 3, defaultPosX = 330f, luckyPoopBonus = 3),
  )

  val ROCK_ITEMS = listOf(
    ShopItem("rock_river_pebbles", "River Pebbles", ShopCategory.ROCK, 80, 1, defaultPosX = 485f, luckyPoopBonus = 1),
    ShopItem("rock_slate_stack", "Slate Stack", ShopCategory.ROCK, 220, 2, defaultPosX = 485f, luckyPoopBonus = 2),
    ShopItem("rock_crystal_cave", "Crystal Cave", ShopCategory.ROCK, 450, 3, defaultPosX = 485f, luckyPoopBonus = 3),
  )

  val DECOR_ITEMS = SAND_ITEMS + PLANT_ITEMS + DRIFTWOOD_ITEMS + ROCK_ITEMS

  val ALL_SHOP_ITEMS: List<ShopItem> =
    BACKDROP_ITEMS + FOOD_ITEMS + OXYGEN_ITEMS + FILTER_ITEMS + LIGHT_ITEMS + DECOR_ITEMS

  fun findShopItem(id: String?): ShopItem? =
    if (id == null) null else ALL_SHOP_ITEMS.firstOrNull { it.id == id }

  // Phase 4: First-time guide & daily reminder defaults
  const val GUIDE_STEP_COUNT = 4
  const val DEFAULT_REMINDER_HOUR = 18
  const val DEFAULT_REMINDER_MINUTE = 0
  const val REMINDER_CHANNEL_ID = "keep_fishing_daily_reminder"
  const val REMINDER_NOTIFICATION_ID = 4001
  const val REMINDER_ALARM_REQUEST_CODE = 4001
  const val REMINDER_WARN_24H_ALARM_REQUEST_CODE = 4011
  const val REMINDER_WARN_48H_ALARM_REQUEST_CODE = 4012
  const val ACTION_WARN_24H = "com.example.tanktopia.ACTION_WARN_24H"
  const val ACTION_WARN_48H = "com.example.tanktopia.ACTION_WARN_48H"
}
