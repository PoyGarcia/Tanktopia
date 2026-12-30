package com.example.game

import com.example.game.data.FishEntity
import com.example.game.data.OwnedItemEntity
import com.example.game.data.PlacedDecorEntity
import com.example.game.data.PlayerStateEntity
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * Pure Kotlin real-time care & cooldown calculator.
 * Uses minute-level sub-stepping so happiness stress-rate transitions
 * (when fullness or cleanliness crosses 40) and night-light reductions stay exact.
 */
object CareEngine {

  data class CareTickResult(
    val updatedState: PlayerStateEntity,
    val clockMovedBack: Boolean,
    val updatedFish: List<FishEntity> = emptyList(),
  )

  data class SickDeathResult(
    val updatedState: PlayerStateEntity,
    val survivingFish: List<FishEntity>,
    val diedFish: List<FishEntity>,
    val coinsLost: Int,
  )

  data class ActionOutcome(
    val updatedState: PlayerStateEntity,
    val boostApplied: Boolean,
    val rewardApplied: Boolean = boostApplied,
    val happyBoostApplied: Boolean = boostApplied,
    val happinessDelta: Double,
    val coinsEarned: Int,
    val xpEarned: Int,
    val levelUp: ProgressionEngine.LevelUpInfo?,
    val nextAvailableInMs: Long,
    val nextHappyAvailableInMs: Long = 0L,
    val updatedOwnedFood: OwnedItemEntity? = null,
    val usedFoodId: String = GameConfig.FOOD_PELLETS_ID,
    val usedFoodName: String = "Pellets",
    val switchedToPellets: Boolean = false,
    val happyBonusAwarded: Boolean = false,
    val happyBonusCoins: Int = 0,
  )

  /** Converts an effective epoch millis to a local calendar day key (YYYYMMDD integer-like Long). */
  fun localDayKey(epochMs: Long, timeZone: TimeZone = TimeZone.getDefault()): Long {
    val cal = Calendar.getInstance(timeZone)
    cal.timeInMillis = epochMs
    val y = cal.get(Calendar.YEAR).toLong()
    val m = (cal.get(Calendar.MONTH) + 1).toLong()
    val d = cal.get(Calendar.DAY_OF_MONTH).toLong()
    return y * 10000L + m * 100L + d
  }

  /** Milliseconds until the next local midnight (minimum 1000ms to prevent tight loops). */
  fun msUntilNextLocalMidnight(nowMs: Long, timeZone: TimeZone = TimeZone.getDefault()): Long {
    val cal = Calendar.getInstance(timeZone)
    cal.timeInMillis = nowMs
    cal.add(Calendar.DAY_OF_YEAR, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return (cal.timeInMillis - nowMs).coerceAtLeast(1_000L)
  }

  fun maxHappinessForState(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity> = emptyMap(),
    placedDecor: List<PlacedDecorEntity> = emptyList(),
  ): Double = ShopEngine.maxHappiness(state, ownedItems, placedDecor)

  fun effectiveNowMs(state: PlayerStateEntity, wallNowMs: Long): Long =
    wallNowMs + state.debugTimeOffsetMs

  fun isClockMovedBack(state: PlayerStateEntity, wallNowMs: Long): Boolean =
    state.lastKnownWallEpochMs > 0L && wallNowMs < state.lastKnownWallEpochMs

  fun tick(
    state: PlayerStateEntity,
    wallNowMs: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
    ownedItems: Map<String, OwnedItemEntity> = emptyMap(),
    placedDecor: List<PlacedDecorEntity> = emptyList(),
    fishList: List<FishEntity> = emptyList(),
  ): CareTickResult {
    if (!state.onboardingComplete) {
      return CareTickResult(state, clockMovedBack = false, updatedFish = fishList)
    }

    if (isClockMovedBack(state, wallNowMs)) {
      return CareTickResult(state, clockMovedBack = true, updatedFish = fishList)
    }

    val effectiveNow = effectiveNowMs(state, wallNowMs)
    val lastTick = if (state.lastTickEpochMs > 0L) state.lastTickEpochMs else effectiveNow
    val elapsedMs = max(0L, effectiveNow - lastTick)

    val maxHappy = maxHappinessForState(state, ownedItems, placedDecor)
    val dirtMultiplier = ShopEngine.filterDirtMultiplier(state, ownedItems)
    val nightLightMultiplier = ShopEngine.lightNightDropMultiplier(state, ownedItems)

    var fullness = state.fullness.coerceIn(GameConfig.STAT_MIN, GameConfig.STAT_MAX)
    var cleanliness = state.cleanliness.coerceIn(GameConfig.STAT_MIN, GameConfig.STAT_MAX)
    var happiness = state.happiness.coerceIn(GameConfig.STAT_MIN, maxHappy)

    // Track continuous sickness time per fish while fullness < 30 AND cleanliness < species limit
    val sickAccumMs = LongArray(fishList.size) { i -> fishList[i].sickConditionMs.coerceAtLeast(0L) }
    val sickFlag = BooleanArray(fishList.size) { i -> fishList[i].isSick }
    val sickLimits = DoubleArray(fishList.size) { i -> GameConfig.sicknessCleanlinessLimit(fishList[i].speciesId) }

    if (elapsedMs > 0L) {
      val totalHours = elapsedMs.toDouble() / GameConfig.HOUR_MS.toDouble()
      val steps = ceil(totalHours * 60.0).toInt().coerceIn(1, 10_000)
      val dtHours = totalHours / steps.toDouble()
      val dtMs = elapsedMs.toDouble() / steps.toDouble()
      val dtMsLong = (elapsedMs / steps.toLong()).coerceAtLeast(1L)
      var remainderMs = elapsedMs - (dtMsLong * steps.toLong())

      for (i in 0 until steps) {
        val stressed =
          fullness < GameConfig.STRESS_THRESHOLD || cleanliness < GameConfig.STRESS_THRESHOLD
        val baseDropRate = if (stressed) {
          GameConfig.HAPPINESS_STRESS_DROP_PER_HOUR
        } else {
          GameConfig.HAPPINESS_NORMAL_DROP_PER_HOUR
        }
        val stepEpochMs = (lastTick + (i + 0.5) * dtMs).toLong()
        val isNightStep = DayNightEngine.phaseForHour(DayNightEngine.fractionalHour(stepEpochMs, timeZone)) == DayPhase.NIGHT
        val effectiveDropRate = if (isNightStep) baseDropRate * nightLightMultiplier else baseDropRate

        fullness = max(GameConfig.STAT_MIN, fullness - GameConfig.FULLNESS_DECAY_PER_HOUR * dtHours)
        cleanliness = max(GameConfig.STAT_MIN, cleanliness - GameConfig.CLEANLINESS_DECAY_PER_HOUR * dirtMultiplier * dtHours)
        happiness = max(GameConfig.STAT_MIN, happiness - effectiveDropRate * dtHours)

        val stepLenMs = if (remainderMs > 0L) {
          remainderMs -= 1L
          dtMsLong + 1L
        } else {
          dtMsLong
        }

        if (!state.allFishDead) {
          for (f in fishList.indices) {
            if (sickFlag[f]) continue
            if (fullness < GameConfig.SICK_FULLNESS_THRESHOLD && cleanliness < sickLimits[f]) {
              sickAccumMs[f] += stepLenMs
              if (sickAccumMs[f] >= GameConfig.SICK_CONDITION_MS) {
                sickFlag[f] = true
                sickAccumMs[f] = GameConfig.SICK_CONDITION_MS
              }
            } else {
              sickAccumMs[f] = 0L
            }
          }
        }
      }
    }

    val updatedFish = fishList.mapIndexed { i, fish ->
      if (sickFlag[i] != fish.isSick || sickAccumMs[i] != fish.sickConditionMs) {
        fish.copy(isSick = sickFlag[i], sickConditionMs = sickAccumMs[i])
      } else {
        fish
      }
    }

    // Reset daily feed counter when the local day advances.
    val todayKey = localDayKey(effectiveNow, timeZone)
    val feedCountToday = if (todayKey > state.feedDayKey) 0 else state.feedCountToday
    val feedDayKey = max(state.feedDayKey, todayKey)

    return CareTickResult(
      updatedState = state.copy(
        fullness = fullness,
        cleanliness = cleanliness,
        happiness = happiness.coerceIn(GameConfig.STAT_MIN, maxHappy),
        lastTickEpochMs = effectiveNow,
        lastKnownWallEpochMs = max(state.lastKnownWallEpochMs, wallNowMs),
        feedCountToday = feedCountToday,
        feedDayKey = feedDayKey,
      ),
      clockMovedBack = false,
      updatedFish = updatedFish,
    )
  }

  /**
   * Predicts the earliest wall-clock epoch ms when any currently healthy fish will reach
   * 12 continuous hours of (fullness < 30 AND cleanliness < species limit), assuming the app stays closed.
   */
  fun predictEarliestSickEpochMs(
    state: PlayerStateEntity,
    fishList: List<FishEntity>,
    ownedItems: Map<String, OwnedItemEntity>,
    nowMs: Long,
  ): Long? {
    if (!state.onboardingComplete || state.allFishDead || fishList.isEmpty()) return null
    val healthy = fishList.filter { !it.isSick }
    if (healthy.isEmpty()) return null

    val dirtMultiplier = ShopEngine.filterDirtMultiplier(state, ownedItems)
    var fullness = state.fullness.coerceIn(GameConfig.STAT_MIN, GameConfig.STAT_MAX)
    var cleanliness = state.cleanliness.coerceIn(GameConfig.STAT_MIN, GameConfig.STAT_MAX)
    val accum = LongArray(healthy.size) { i -> healthy[i].sickConditionMs.coerceAtLeast(0L) }
    val limits = DoubleArray(healthy.size) { i -> GameConfig.sicknessCleanlinessLimit(healthy[i].speciesId) }

    val stepMs = 5L * GameConfig.MINUTE_MS
    val dtHours = stepMs.toDouble() / GameConfig.HOUR_MS.toDouble()
    val maxSteps = (GameConfig.NEGLECT_DEATH_MS / stepMs).toInt()

    for (step in 1..maxSteps) {
      fullness = max(GameConfig.STAT_MIN, fullness - GameConfig.FULLNESS_DECAY_PER_HOUR * dtHours)
      cleanliness = max(GameConfig.STAT_MIN, cleanliness - GameConfig.CLEANLINESS_DECAY_PER_HOUR * dirtMultiplier * dtHours)
      for (i in healthy.indices) {
        if (fullness < GameConfig.SICK_FULLNESS_THRESHOLD && cleanliness < limits[i]) {
          accum[i] += stepMs
          if (accum[i] >= GameConfig.SICK_CONDITION_MS) {
            return nowMs + step * stepMs
          }
        } else {
          accum[i] = 0L
        }
      }
    }
    return null
  }

  /** Remaining ms until Feed coin/XP reward is next available (35m). */
  fun feedCooldownMs(
    state: PlayerStateEntity,
    effectiveNowMs: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): Long {
    if (state.lastFeedRewardEpochMs <= 0L) return 0L
    val nextAt = state.lastFeedRewardEpochMs + GameConfig.FEED_COOLDOWN_MS
    return max(0L, nextAt - effectiveNowMs)
  }

  /** Remaining ms until Feed happiness boost is next available (3h). */
  fun feedHappyCooldownMs(state: PlayerStateEntity, effectiveNowMs: Long): Long {
    if (state.lastFeedHappyEpochMs <= 0L) return 0L
    return max(0L, state.lastFeedHappyEpochMs + GameConfig.CARE_HAPPINESS_COOLDOWN_MS - effectiveNowMs)
  }

  /** Remaining ms until Clean coin/XP reward is next available (1h). */
  fun cleanCooldownMs(state: PlayerStateEntity, effectiveNowMs: Long): Long {
    if (state.lastCleanRewardEpochMs <= 0L) return 0L
    val nextAt = state.lastCleanRewardEpochMs + GameConfig.CLEAN_COOLDOWN_MS
    return max(0L, nextAt - effectiveNowMs)
  }

  /** Remaining ms until Clean happiness boost is next available (3h). */
  fun cleanHappyCooldownMs(state: PlayerStateEntity, effectiveNowMs: Long): Long {
    if (state.lastCleanHappyEpochMs <= 0L) return 0L
    return max(0L, state.lastCleanHappyEpochMs + GameConfig.CARE_HAPPINESS_COOLDOWN_MS - effectiveNowMs)
  }

  /** Remaining ms until Check coin/XP reward is next available (1h). */
  fun checkCooldownMs(
    state: PlayerStateEntity,
    effectiveNowMs: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): Long {
    if (state.lastCheckRewardEpochMs <= 0L) return 0L
    val nextAt = state.lastCheckRewardEpochMs + GameConfig.CHECK_COOLDOWN_MS
    return max(0L, nextAt - effectiveNowMs)
  }

  /** Remaining ms until Check happiness boost is next available (3h). */
  fun checkHappyCooldownMs(state: PlayerStateEntity, effectiveNowMs: Long): Long {
    if (state.lastCheckHappyEpochMs <= 0L) return 0L
    return max(0L, state.lastCheckHappyEpochMs + GameConfig.CARE_HAPPINESS_COOLDOWN_MS - effectiveNowMs)
  }

  fun feed(
    state: PlayerStateEntity,
    wallNowMs: Long,
    clockMovedBack: Boolean,
    timeZone: TimeZone = TimeZone.getDefault(),
    ownedItems: Map<String, OwnedItemEntity> = emptyMap(),
    placedDecor: List<PlacedDecorEntity> = emptyList(),
  ): ActionOutcome {
    val effectiveNow = effectiveNowMs(state, wallNowMs)
    val todayKey = localDayKey(effectiveNow, timeZone)
    val countToday = if (todayKey > state.feedDayKey) 0 else state.feedCountToday
    val rewardCooldown = if (clockMovedBack) Long.MAX_VALUE else feedCooldownMs(state, effectiveNow, timeZone)
    val happyCooldown = if (clockMovedBack) Long.MAX_VALUE else feedHappyCooldownMs(state, effectiveNow)
    val maxHappy = maxHappinessForState(state, ownedItems, placedDecor)

    val foodRes = ShopEngine.consumeSelectedFood(state, ownedItems)
    val rewardReady = rewardCooldown == 0L
    val happyReady = happyCooldown == 0L

    var newHappy = state.happiness
    var happyDelta = 0.0
    var updated = foodRes.updatedState.copy(
      fullness = GameConfig.STAT_MAX,
      lastFedFoodId = foodRes.usedFoodId,
    )

    if (happyReady) {
      val totalBoost = GameConfig.FEED_HAPPINESS_BOOST + foodRes.extraHappiness
      newHappy = min(maxHappy, state.happiness + totalBoost)
      happyDelta = newHappy - state.happiness
      updated = updated.copy(
        happiness = newHappy,
        lastFeedHappyEpochMs = effectiveNow,
      )
    }

    if (rewardReady) {
      val baseState = updated.copy(
        feedCountToday = countToday + 1,
        feedDayKey = max(state.feedDayKey, todayKey),
        lastFeedRewardEpochMs = effectiveNow,
      )
      val reward = ProgressionEngine.grantReward(
        state = baseState,
        coins = GameConfig.FEED_REWARD_COINS,
        xp = GameConfig.FEED_REWARD_XP,
      )
      return ActionOutcome(
        updatedState = reward.updatedState,
        boostApplied = true,
        rewardApplied = true,
        happyBoostApplied = happyReady,
        happinessDelta = happyDelta,
        coinsEarned = reward.coinsEarned,
        xpEarned = reward.xpEarned,
        levelUp = reward.levelUp,
        nextAvailableInMs = GameConfig.FEED_COOLDOWN_MS,
        nextHappyAvailableInMs = if (happyReady) GameConfig.CARE_HAPPINESS_COOLDOWN_MS else happyCooldown,
        updatedOwnedFood = foodRes.updatedOwnedItem,
        usedFoodId = foodRes.usedFoodId,
        usedFoodName = foodRes.usedFoodName,
        switchedToPellets = foodRes.ranOutSwitchedToPellets,
      )
    }

    // Cooldown active: still restore fullness and consume 1 portion of selected food,
    // plus apply 3h happiness boost if its own timer is ready.
    return ActionOutcome(
      updatedState = updated,
      boostApplied = happyReady,
      rewardApplied = false,
      happyBoostApplied = happyReady,
      happinessDelta = happyDelta,
      coinsEarned = 0,
      xpEarned = 0,
      levelUp = null,
      nextAvailableInMs = if (clockMovedBack) 0L else rewardCooldown,
      nextHappyAvailableInMs = if (happyReady) GameConfig.CARE_HAPPINESS_COOLDOWN_MS else if (clockMovedBack) 0L else happyCooldown,
      updatedOwnedFood = foodRes.updatedOwnedItem,
      usedFoodId = foodRes.usedFoodId,
      usedFoodName = foodRes.usedFoodName,
      switchedToPellets = foodRes.ranOutSwitchedToPellets,
    )
  }

  fun clean(
    state: PlayerStateEntity,
    wallNowMs: Long,
    clockMovedBack: Boolean,
    ownedItems: Map<String, OwnedItemEntity> = emptyMap(),
    placedDecor: List<PlacedDecorEntity> = emptyList(),
  ): ActionOutcome {
    val effectiveNow = effectiveNowMs(state, wallNowMs)
    val rewardCooldown = if (clockMovedBack) Long.MAX_VALUE else cleanCooldownMs(state, effectiveNow)
    val happyCooldown = if (clockMovedBack) Long.MAX_VALUE else cleanHappyCooldownMs(state, effectiveNow)
    val maxHappy = maxHappinessForState(state, ownedItems, placedDecor)
    val rewardReady = rewardCooldown == 0L
    val happyReady = happyCooldown == 0L

    var happyDelta = 0.0
    var updated = state.copy(cleanliness = GameConfig.STAT_MAX)

    if (happyReady) {
      val newHappy = min(maxHappy, state.happiness + GameConfig.CLEAN_HAPPINESS_BOOST)
      happyDelta = newHappy - state.happiness
      updated = updated.copy(
        happiness = newHappy,
        lastCleanHappyEpochMs = effectiveNow,
      )
    }

    if (rewardReady) {
      val baseState = updated.copy(lastCleanRewardEpochMs = effectiveNow)
      val reward = ProgressionEngine.grantReward(
        state = baseState,
        coins = GameConfig.CLEAN_REWARD_COINS,
        xp = GameConfig.CLEAN_REWARD_XP,
      )
      return ActionOutcome(
        updatedState = reward.updatedState,
        boostApplied = true,
        rewardApplied = true,
        happyBoostApplied = happyReady,
        happinessDelta = happyDelta,
        coinsEarned = reward.coinsEarned,
        xpEarned = reward.xpEarned,
        levelUp = reward.levelUp,
        nextAvailableInMs = GameConfig.CLEAN_COOLDOWN_MS,
        nextHappyAvailableInMs = if (happyReady) GameConfig.CARE_HAPPINESS_COOLDOWN_MS else happyCooldown,
      )
    }

    return ActionOutcome(
      updatedState = updated,
      boostApplied = happyReady,
      rewardApplied = false,
      happyBoostApplied = happyReady,
      happinessDelta = happyDelta,
      coinsEarned = 0,
      xpEarned = 0,
      levelUp = null,
      nextAvailableInMs = if (clockMovedBack) 0L else rewardCooldown,
      nextHappyAvailableInMs = if (happyReady) GameConfig.CARE_HAPPINESS_COOLDOWN_MS else if (clockMovedBack) 0L else happyCooldown,
    )
  }

  fun check(
    state: PlayerStateEntity,
    wallNowMs: Long,
    clockMovedBack: Boolean,
    fishList: List<FishEntity> = emptyList(),
    timeZone: TimeZone = TimeZone.getDefault(),
    ownedItems: Map<String, OwnedItemEntity> = emptyMap(),
    placedDecor: List<PlacedDecorEntity> = emptyList(),
  ): ActionOutcome {
    val effectiveNow = effectiveNowMs(state, wallNowMs)
    val todayKey = localDayKey(effectiveNow, timeZone)
    val rewardCooldown = if (clockMovedBack) Long.MAX_VALUE else checkCooldownMs(state, effectiveNow, timeZone)
    val happyCooldown = if (clockMovedBack) Long.MAX_VALUE else checkHappyCooldownMs(state, effectiveNow)
    val maxHappy = maxHappinessForState(state, ownedItems, placedDecor)
    val rewardReady = rewardCooldown == 0L
    val happyReady = happyCooldown == 0L

    var happyDelta = 0.0
    var updated = state

    if (happyReady) {
      val newHappy = min(maxHappy, state.happiness + GameConfig.CHECK_HAPPINESS_BOOST)
      happyDelta = newHappy - state.happiness
      updated = updated.copy(
        happiness = newHappy,
        lastCheckHappyEpochMs = effectiveNow,
      )
    }

    if (rewardReady) {
      // Happy Bonus stays once per local calendar day when average mood is already 80+
      val avgMoodBeforeCheck = if (fishList.isNotEmpty()) {
        PersonalityEngine.averageMood(state, ownedItems, fishList, placedDecor)
      } else {
        state.happiness
      }
      val canClaimHappyBonusToday = todayKey > state.lastHappyBonusDayKey
      val happyBonusAwarded = canClaimHappyBonusToday &&
        fishList.isNotEmpty() &&
        avgMoodBeforeCheck >= GameConfig.HAPPY_BONUS_MIN_MOOD
      val happyBonusCoins = if (happyBonusAwarded) GameConfig.HAPPY_BONUS_COINS else 0

      val coins = ProgressionEngine.checkCoinsForFish(fishList, effectiveNow) + happyBonusCoins
      val baseState = updated.copy(
        lastCheckDayKey = max(state.lastCheckDayKey, todayKey),
        lastCheckRewardEpochMs = effectiveNow,
        lastHappyBonusDayKey = if (happyBonusAwarded) max(state.lastHappyBonusDayKey, todayKey) else state.lastHappyBonusDayKey,
      )
      val reward = ProgressionEngine.grantReward(
        state = baseState,
        coins = coins,
        xp = GameConfig.CHECK_REWARD_XP,
      )
      return ActionOutcome(
        updatedState = reward.updatedState,
        boostApplied = true,
        rewardApplied = true,
        happyBoostApplied = happyReady,
        happinessDelta = happyDelta,
        coinsEarned = reward.coinsEarned,
        xpEarned = reward.xpEarned,
        levelUp = reward.levelUp,
        nextAvailableInMs = GameConfig.CHECK_COOLDOWN_MS,
        nextHappyAvailableInMs = if (happyReady) GameConfig.CARE_HAPPINESS_COOLDOWN_MS else happyCooldown,
        happyBonusAwarded = happyBonusAwarded,
        happyBonusCoins = happyBonusCoins,
      )
    }

    return ActionOutcome(
      updatedState = updated,
      boostApplied = happyReady,
      rewardApplied = false,
      happyBoostApplied = happyReady,
      happinessDelta = happyDelta,
      coinsEarned = 0,
      xpEarned = 0,
      levelUp = null,
      nextAvailableInMs = if (clockMovedBack) 0L else rewardCooldown,
      nextHappyAvailableInMs = if (happyReady) GameConfig.CARE_HAPPINESS_COOLDOWN_MS else if (clockMovedBack) 0L else happyCooldown,
    )
  }

  /**
   * Checks whether the player stayed away >= 72 hours.
   * Each dead fish costs 150 coins (coins never go below 0).
   */
  fun applyNeglectCheck(
    state: PlayerStateEntity,
    fishList: List<FishEntity>,
    wallNowMs: Long,
    clockMovedBack: Boolean,
  ): PlayerStateEntity {
    if (!state.onboardingComplete || fishList.isEmpty()) return state
    if (state.allFishDead) return state
    if (state.lastOpenedEpochMs <= 0L) {
      return state.copy(lastOpenedEpochMs = wallNowMs)
    }
    if (clockMovedBack) return state
    val awayMs = max(0L, wallNowMs - state.lastOpenedEpochMs)
    if (awayMs >= GameConfig.NEGLECT_DEATH_MS) {
      val totalPenalty = fishList.size * GameConfig.NEGLECT_COIN_PENALTY_PER_FISH
      val actualLost = min(state.coins, totalPenalty)
      val coinsAfterPenalty = if (!state.neglectPenaltyApplied) {
        (state.coins - totalPenalty).coerceAtLeast(0)
      } else {
        state.coins
      }
      return state.copy(
        allFishDead = true,
        neglectPenaltyApplied = true,
        coins = coinsAfterPenalty,
        lastDeathCoinsLost = if (!state.neglectPenaltyApplied) actualLost else state.lastDeathCoinsLost,
        lastDeadFishCount = fishList.size,
      )
    }
    return state
  }

  /**
   * Checks whether any sick fish has remained untreated for >= 48 hours since the player first saw it sick.
   * Each fish that dies costs 150 coins (coins never go below 0).
   */
  fun applySickDeathCheck(
    state: PlayerStateEntity,
    fishList: List<FishEntity>,
    effectiveNowMs: Long,
    clockMovedBack: Boolean,
  ): SickDeathResult {
    if (!state.onboardingComplete || state.allFishDead || clockMovedBack || fishList.isEmpty()) {
      return SickDeathResult(state, fishList, emptyList(), 0)
    }
    val died = mutableListOf<FishEntity>()
    val alive = mutableListOf<FishEntity>()
    fishList.forEach { fish ->
      if (fish.isSick && fish.sickSeenAtEpochMs > 0L && (effectiveNowMs - fish.sickSeenAtEpochMs) >= GameConfig.SICK_DEATH_UNTREATED_MS) {
        died.add(fish)
      } else {
        alive.add(fish)
      }
    }
    if (died.isEmpty()) {
      return SickDeathResult(state, fishList, emptyList(), 0)
    }
    val rawPenalty = died.size * GameConfig.NEGLECT_COIN_PENALTY_PER_FISH
    val coinsLost = min(state.coins, rawPenalty)
    val newCoins = (state.coins - rawPenalty).coerceAtLeast(0)
    val updatedState = if (alive.isEmpty()) {
      state.copy(
        coins = newCoins,
        allFishDead = true,
        neglectPenaltyApplied = true,
        lastDeathCoinsLost = coinsLost,
        lastDeadFishCount = died.size,
      )
    } else {
      state.copy(
        coins = newCoins,
        lastDeathCoinsLost = coinsLost,
        lastDeadFishCount = died.size,
      )
    }
    return SickDeathResult(updatedState, alive, died, coinsLost)
  }

  fun daysInTank(addedAtEpochMs: Long, effectiveNowMs: Long): Int =
    max(0L, (effectiveNowMs - addedAtEpochMs) / GameConfig.DAY_MS).toInt()

  fun growthStageForDays(days: Int): Int {
    var stage = 0
    for (i in GameConfig.GROWTH_STAGE_DAYS.indices) {
      if (days >= GameConfig.GROWTH_STAGE_DAYS[i]) {
        stage = i
      }
    }
    return stage
  }

  fun growthScaleForStage(stage: Int): Float =
    GameConfig.GROWTH_STAGE_SCALES[stage.coerceIn(0, GameConfig.GROWTH_STAGE_SCALES.lastIndex)]

  fun growthScaleForAge(addedAtEpochMs: Long, effectiveNowMs: Long): Float =
    growthScaleForStage(growthStageForDays(daysInTank(addedAtEpochMs, effectiveNowMs)))

  fun growthPercentLabel(stage: Int): Int =
    (growthScaleForStage(stage) * 100f).toInt()

  fun formatShortDuration(ms: Long): String {
    if (ms <= 0L) return "now"
    val totalMinutes = (ms + 59_999L) / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
      hours >= 24L -> "${hours / 24L}d ${hours % 24L}h"
      hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
      hours > 0L -> "${hours}h"
      else -> "${minutes}m"
    }
  }
}
