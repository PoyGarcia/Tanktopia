package com.example.game

import com.example.game.data.FishEntity
import com.example.game.data.OwnedItemEntity
import com.example.game.data.PlacedDecorEntity
import com.example.game.data.PlayerStateEntity
import java.util.TimeZone
import kotlin.random.Random

/** Active Lucky Poop item sitting on the tank floor (never spawned while closed). */
data class LuckyPoopItem(
  val id: Long,
  val posX: Float,
  val posY: Float,
  val coins: Int,
  val isDebugSpawned: Boolean = false,
  val sourceFishId: Long? = null,
)

object MarketEngine {

  data class FishRequirement(
    val label: String,
    val met: Boolean,
    val comingSoon: Boolean = false,
  )

  sealed interface BuyFishCheck {
    data object Allowed : BuyFishCheck
    data object LockedByLevel : BuyFishCheck
    data object TankFull : BuyFishCheck
    data class RequirementsNotMet(val unmet: List<FishRequirement>) : BuyFishCheck
    data class NotEnoughCoins(val price: Int) : BuyFishCheck
  }

  sealed interface ReleaseCheck {
    data class Allowed(val refundCoins: Int) : ReleaseCheck
    data object LockedByLevel : ReleaseCheck
    data object LastFish : ReleaseCheck
    data class TooYoung(val daysOwned: Int, val remainingMs: Long) : ReleaseCheck
  }

  data class BuyFishResult(
    val success: Boolean,
    val updatedState: PlayerStateEntity,
    val newFish: FishEntity?,
    val message: String,
  )

  data class ReleaseFishResult(
    val success: Boolean,
    val updatedState: PlayerStateEntity,
    val coinsEarned: Int,
    val message: String,
  )

  fun isFishTabUnlocked(state: PlayerStateEntity): Boolean =
    state.level >= GameConfig.FISH_TAB_UNLOCK_LEVEL

  fun isMarketUnlocked(state: PlayerStateEntity): Boolean =
    state.level >= GameConfig.MARKET_UNLOCK_LEVEL

  fun requirementsFor(
    speciesId: String,
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    placedDecor: List<PlacedDecorEntity> = emptyList(),
  ): List<FishRequirement> {
    val ownedPlants = placedDecor.count { it.category == GameConfig.ShopCategory.PLANT.name }
    val ownedRocks = placedDecor.count { it.category == GameConfig.ShopCategory.ROCK.name }
    val ownedDriftwood = placedDecor.count { it.category == GameConfig.ShopCategory.DRIFTWOOD.name }
    val maxFilterLevel = ownedItems.entries.maxOfOrNull { (id, item) ->
      if (GameConfig.findShopItem(id)?.category == GameConfig.ShopCategory.FILTER) item.level else 0
    } ?: 0
    val ownsMoonlitPond = ownedItems.containsKey("moonlit_pond")
    val goldenSandEntity = ownedItems["golden_sand"]
    val clamBubblerEntity = ownedItems["clam_bubbler"]
    val smartFilterEntity = ownedItems["smart_filter"]

    return when (speciesId) {
      "discus" -> listOf(
        FishRequirement("Level 4", state.level >= 4),
        FishRequirement("Any filter at Lv.2", maxFilterLevel >= 2),
      )
      "koi" -> listOf(
        FishRequirement("Level 6", state.level >= 6),
        FishRequirement("Own Moonlit Pond", ownsMoonlitPond),
        FishRequirement("Own 3 plants ($ownedPlants/3)", ownedPlants >= 3),
      )
      "flowerhorn" -> listOf(
        FishRequirement("Level 8", state.level >= 8),
        FishRequirement("Own 2 rocks ($ownedRocks/2)", ownedRocks >= 2),
        FishRequirement("Own 2 driftwood ($ownedDriftwood/2)", ownedDriftwood >= 2),
      )
      "oscar" -> listOf(
        FishRequirement("Level 10", state.level >= 10),
        FishRequirement("Own Golden Sand", goldenSandEntity != null),
        FishRequirement("Any filter at Lv.3", maxFilterLevel >= 3),
      )
      "arowana" -> listOf(
        FishRequirement("Level 12", state.level >= 12),
        FishRequirement("Clam Bubbler at Lv.3", (clamBubblerEntity?.level ?: 0) >= 3),
        FishRequirement("Smart Filter at Lv.3", (smartFilterEntity?.level ?: 0) >= 3),
      )
      else -> emptyList()
    }
  }

  fun checkBuyFish(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    fishCount: Int,
    speciesId: String,
    placedDecor: List<PlacedDecorEntity> = emptyList(),
  ): BuyFishCheck {
    if (!isFishTabUnlocked(state)) return BuyFishCheck.LockedByLevel
    if (fishCount >= GameConfig.MAX_FISH_IN_TANK) return BuyFishCheck.TankFull
    val unmet = requirementsFor(speciesId, state, ownedItems, placedDecor).filter { !it.met }
    if (unmet.isNotEmpty()) return BuyFishCheck.RequirementsNotMet(unmet)
    val species = GameConfig.findSpecies(speciesId)
    if (state.coins < species.price) return BuyFishCheck.NotEnoughCoins(species.price)
    return BuyFishCheck.Allowed
  }

  fun buyFish(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    fishCount: Int,
    speciesId: String,
    colorVariant: Int,
    fishNameRaw: String,
    effectiveNowMs: Long,
    spawnPosX: Float = 90f,
    spawnPosY: Float = 155f,
    placedDecor: List<PlacedDecorEntity> = emptyList(),
  ): BuyFishResult {
    val validation = GameConfig.validateName(fishNameRaw)
    if (validation !is GameConfig.NameValidation.Valid) {
      return BuyFishResult(false, state, null, "Enter a valid name (1–12 characters)")
    }
    val species = GameConfig.findSpecies(speciesId)
    return when (val check = checkBuyFish(state, ownedItems, fishCount, speciesId, placedDecor)) {
      BuyFishCheck.LockedByLevel ->
        BuyFishResult(false, state, null, "Fish tab unlocks at Level ${GameConfig.FISH_TAB_UNLOCK_LEVEL}")
      BuyFishCheck.TankFull ->
        BuyFishResult(false, state, null, "Tank is full (${GameConfig.MAX_FISH_IN_TANK} max)")
      is BuyFishCheck.RequirementsNotMet ->
        BuyFishResult(false, state, null, "Requirements not met: ${check.unmet.first().label}")
      is BuyFishCheck.NotEnoughCoins ->
        BuyFishResult(false, state, null, "Need ${check.price} coins")
      BuyFishCheck.Allowed -> {
        val fish = FishEntity(
          speciesId = species.id,
          name = validation.name,
          addedAtEpochMs = effectiveNowMs,
          posX = spawnPosX,
          posY = spawnPosY,
          facingRight = true,
          colorVariant = colorVariant.coerceIn(0, 2),
        )
        BuyFishResult(
          success = true,
          updatedState = state.copy(coins = (state.coins - species.price).coerceAtLeast(0)),
          newFish = fish,
          message = "Welcome ${validation.name} (${species.displayName})!",
        )
      }
    }
  }

  fun checkReleaseFish(
    state: PlayerStateEntity,
    fishList: List<FishEntity>,
    fish: FishEntity,
    effectiveNowMs: Long,
  ): ReleaseCheck {
    if (!isMarketUnlocked(state)) return ReleaseCheck.LockedByLevel
    if (fishList.size <= 1) return ReleaseCheck.LastFish
    val ownedMs = (effectiveNowMs - fish.addedAtEpochMs).coerceAtLeast(0L)
    val daysOwned = (ownedMs / GameConfig.DAY_MS).toInt()
    val requiredMs = GameConfig.MARKET_MIN_DAYS_OWNED * GameConfig.DAY_MS
    if (ownedMs < requiredMs) {
      return ReleaseCheck.TooYoung(
        daysOwned = daysOwned,
        remainingMs = requiredMs - ownedMs,
      )
    }
    return ReleaseCheck.Allowed(refundCoins = GameConfig.fishSellPrice(fish.speciesId, daysOwned))
  }

  fun releaseFish(
    state: PlayerStateEntity,
    fishList: List<FishEntity>,
    fish: FishEntity,
    effectiveNowMs: Long,
  ): ReleaseFishResult = when (val check = checkReleaseFish(state, fishList, fish, effectiveNowMs)) {
    ReleaseCheck.LockedByLevel ->
      ReleaseFishResult(false, state, 0, "Market unlocks at Level ${GameConfig.MARKET_UNLOCK_LEVEL}")
    ReleaseCheck.LastFish ->
      ReleaseFishResult(false, state, 0, "You can't release your last fish!")
    is ReleaseCheck.TooYoung ->
      ReleaseFishResult(
        false,
        state,
        0,
        "Wait ${CareEngine.formatShortDuration(check.remainingMs)} (3 days needed)",
      )
    is ReleaseCheck.Allowed ->
      ReleaseFishResult(
        success = true,
        updatedState = state.copy(coins = state.coins + check.refundCoins),
        coinsEarned = check.refundCoins,
        message = "Released ${fish.name} for ${check.refundCoins} coins",
      )
  }
}

object LuckyPoopEngine {

  /** Bonus coins from equipped sand + best placed plant, driftwood, and rock. */
  fun decorBonus(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    placedDecor: List<PlacedDecorEntity> = emptyList(),
  ): Int {
    val sandBonus = state.equippedSandId?.let { id ->
      if (ownedItems.containsKey(id)) GameConfig.findShopItem(id)?.luckyPoopBonus ?: 0 else 0
    } ?: 0
    val bestPlaced = placedDecor
      .filter { it.isPlaced }
      .groupBy { it.category }
      .values
      .sumOf { list -> list.maxOfOrNull { GameConfig.findShopItem(it.itemId)?.luckyPoopBonus ?: 0 } ?: 0 }
    return sandBonus + bestPlaced
  }

  fun countToday(
    state: PlayerStateEntity,
    effectiveNowMs: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): Int {
    val todayKey = CareEngine.localDayKey(effectiveNowMs, timeZone)
    return if (todayKey > state.luckyPoopDayKey) 0 else state.luckyPoopCountToday
  }

  fun canSpawnNaturally(
    state: PlayerStateEntity,
    effectiveNowMs: Long,
    activeNaturalPoopCount: Int,
    clockMovedBack: Boolean,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): Boolean {
    if (clockMovedBack) return false
    if (state.happiness < GameConfig.LUCKY_POOP_MIN_HAPPINESS) return false
    val usedToday = countToday(state, effectiveNowMs, timeZone)
    return (usedToday + activeNaturalPoopCount) < GameConfig.LUCKY_POOP_MAX_PER_DAY
  }

  /** Returns fish whose individual mood (tank happiness + likes/dislikes) is 80 or higher. */
  fun eligibleHappyFish(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    fishList: List<FishEntity>,
    placedDecor: List<PlacedDecorEntity> = emptyList(),
  ): List<FishEntity> = fishList.filter { fish ->
    PersonalityEngine.moodForFish(state, ownedItems, fish, placedDecor) >= GameConfig.LUCKY_POOP_MIN_HAPPINESS
  }

  /** Per-fish natural Lucky Poop check using individual fish mood (80+). */
  fun canSpawnNaturallyForFish(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    fishList: List<FishEntity>,
    effectiveNowMs: Long,
    activeNaturalPoopCount: Int,
    clockMovedBack: Boolean,
    timeZone: TimeZone = TimeZone.getDefault(),
    placedDecor: List<PlacedDecorEntity> = emptyList(),
  ): Boolean {
    if (clockMovedBack) return false
    val usedToday = countToday(state, effectiveNowMs, timeZone)
    if ((usedToday + activeNaturalPoopCount) >= GameConfig.LUCKY_POOP_MAX_PER_DAY) return false
    return eligibleHappyFish(state, ownedItems, fishList, placedDecor).isNotEmpty()
  }

  fun rollCoins(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    random: Random = Random.Default,
    placedDecor: List<PlacedDecorEntity> = emptyList(),
  ): Int = GameConfig.LUCKY_POOP_FIXED_COINS

  fun collectPoop(
    state: PlayerStateEntity,
    poop: LuckyPoopItem,
    effectiveNowMs: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): PlayerStateEntity {
    val updatedCoins = state.coins + poop.coins
    if (poop.isDebugSpawned) {
      // Debug-spawned poops never count toward the daily limit.
      return state.copy(coins = updatedCoins)
    }
    val todayKey = CareEngine.localDayKey(effectiveNowMs, timeZone)
    val countToday = if (todayKey > state.luckyPoopDayKey) 0 else state.luckyPoopCountToday
    return state.copy(
      coins = updatedCoins,
      luckyPoopCountToday = countToday + 1,
      luckyPoopDayKey = maxOf(state.luckyPoopDayKey, todayKey),
    )
  }
}
