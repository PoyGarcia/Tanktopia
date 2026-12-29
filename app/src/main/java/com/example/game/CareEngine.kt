package com.example.game

import com.example.game.data.FishEntity
import com.example.game.data.OwnedItemEntity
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
  )

  data class ActionOutcome(
    val updatedState: PlayerStateEntity,
    val boostApplied: Boolean,
    val happinessDelta: Double,
    val coinsEarned: Int,
    val xpEarned: Int,
    val levelUp: ProgressionEngine.LevelUpInfo?,
    val nextAvailableInMs: Long,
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

  fun maxHappinessForState(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity> = emptyMap(),
  ): Double = ShopEngine.maxHappiness(state, ownedItems)

  fun effectiveNowMs(state: PlayerStateEntity, wallNowMs: Long): Long =
    wallNowMs + state.debugTimeOffsetMs

  fun isClockMovedBack(state: PlayerStateEntity, wallNowMs: Long): Boolean =
    state.lastKnownWallEpochMs > 0L && wallNowMs < state.lastKnownWallEpochMs

  fun tick(
    state: PlayerStateEntity,
    wallNowMs: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
    ownedItems: Map<String, OwnedItemEntity> = emptyMap(),
  ): CareTickResult {
    if (!state.onboardingComplete) {
      return CareTickResult(state, clockMovedBack = false)
    }

    if (isClockMovedBack(state, wallNowMs)) {
      return CareTickResult(state, clockMovedBack = true)
    }

    val effectiveNow = effectiveNowMs(state, wallNowMs)
    val lastTick = if (state.lastTickEpochMs > 0L) state.lastTickEpochMs else effectiveNow
    val elapsedMs = max(0L, effectiveNow - lastTick)

    val maxHappy = maxHappinessForState(state, ownedItems)
    val dirtMultiplier = ShopEngine.filterDirtMultiplier(state, ownedItems)
    val nightLightMultiplier = ShopEngine.lightNightDropMultiplier(state, ownedItems)

    var fullness = state.fullness.coerceIn(GameConfig.STAT_MIN, GameConfig.STAT_MAX)
    var cleanliness = state.cleanliness.coerceIn(GameConfig.STAT_MIN, GameConfig.STAT_MAX)
    var happiness = state.happiness.coerceIn(GameConfig.STAT_MIN, maxHappy)

    if (elapsedMs > 0L) {
      val totalHours = elapsedMs.toDouble() / GameConfig.HOUR_MS.toDouble()
      val steps = ceil(totalHours * 60.0).toInt().coerceIn(1, 5000)
      val dtHours = totalHours / steps.toDouble()
      val dtMs = elapsedMs.toDouble() / steps.toDouble()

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
    )
  }

  /** Remaining ms until Feed reward/happiness boost is next available (0 = ready now). */
  fun feedCooldownMs(
    state: PlayerStateEntity,
    effectiveNowMs: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): Long {
    if (state.lastFeedRewardEpochMs <= 0L) return 0L
    val nextAt = state.lastFeedRewardEpochMs + GameConfig.FEED_COOLDOWN_MS
    return max(0L, nextAt - effectiveNowMs)
  }

  /** Remaining ms until Clean reward/happiness boost is next available (0 = ready now). */
  fun cleanCooldownMs(state: PlayerStateEntity, effectiveNowMs: Long): Long {
    if (state.lastCleanRewardEpochMs <= 0L) return 0L
    val nextAt = state.lastCleanRewardEpochMs + GameConfig.CLEAN_COOLDOWN_MS
    return max(0L, nextAt - effectiveNowMs)
  }

  /** Remaining ms until Check reward/happiness boost is next available (0 = ready now). */
  fun checkCooldownMs(
    state: PlayerStateEntity,
    effectiveNowMs: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): Long {
    if (state.lastCheckRewardEpochMs <= 0L) return 0L
    val nextAt = state.lastCheckRewardEpochMs + GameConfig.CHECK_COOLDOWN_MS
    return max(0L, nextAt - effectiveNowMs)
  }

  fun feed(
    state: PlayerStateEntity,
    wallNowMs: Long,
    clockMovedBack: Boolean,
    timeZone: TimeZone = TimeZone.getDefault(),
    ownedItems: Map<String, OwnedItemEntity> = emptyMap(),
  ): ActionOutcome {
    val effectiveNow = effectiveNowMs(state, wallNowMs)
    val todayKey = localDayKey(effectiveNow, timeZone)
    val countToday = if (todayKey > state.feedDayKey) 0 else state.feedCountToday
    val cooldown = if (clockMovedBack) Long.MAX_VALUE else feedCooldownMs(state, effectiveNow, timeZone)
    val maxHappy = maxHappinessForState(state, ownedItems)

    val foodRes = ShopEngine.consumeSelectedFood(state, ownedItems)

    if (cooldown == 0L) {
      val totalBoost = GameConfig.FEED_HAPPINESS_BOOST + foodRes.extraHappiness
      val newHappy = min(maxHappy, state.happiness + totalBoost)
      val delta = newHappy - state.happiness
      val baseState = foodRes.updatedState.copy(
        fullness = GameConfig.STAT_MAX,
        happiness = newHappy,
        feedCountToday = countToday + 1,
        feedDayKey = max(state.feedDayKey, todayKey),
        lastFeedRewardEpochMs = effectiveNow,
        lastFedFoodId = foodRes.usedFoodId,
      )
      val reward = ProgressionEngine.grantReward(
        state = baseState,
        coins = GameConfig.FEED_REWARD_COINS,
        xp = GameConfig.FEED_REWARD_XP,
      )
      return ActionOutcome(
        updatedState = reward.updatedState,
        boostApplied = true,
        happinessDelta = delta,
        coinsEarned = reward.coinsEarned,
        xpEarned = reward.xpEarned,
        levelUp = reward.levelUp,
        nextAvailableInMs = GameConfig.FEED_COOLDOWN_MS,
        updatedOwnedFood = foodRes.updatedOwnedItem,
        usedFoodId = foodRes.usedFoodId,
        usedFoodName = foodRes.usedFoodName,
        switchedToPellets = foodRes.ranOutSwitchedToPellets,
      )
    }

    // Cooldown active: still restore fullness and consume 1 portion of selected food,
    // matching falling food art, with no coins, XP, or happiness boost.
    return ActionOutcome(
      updatedState = foodRes.updatedState.copy(
        fullness = GameConfig.STAT_MAX,
        lastFedFoodId = foodRes.usedFoodId,
      ),
      boostApplied = false,
      happinessDelta = 0.0,
      coinsEarned = 0,
      xpEarned = 0,
      levelUp = null,
      nextAvailableInMs = if (clockMovedBack) 0L else cooldown,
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
  ): ActionOutcome {
    val effectiveNow = effectiveNowMs(state, wallNowMs)
    val cooldown = if (clockMovedBack) Long.MAX_VALUE else cleanCooldownMs(state, effectiveNow)
    val maxHappy = maxHappinessForState(state, ownedItems)

    if (cooldown == 0L) {
      val newHappy = min(maxHappy, state.happiness + GameConfig.CLEAN_HAPPINESS_BOOST)
      val delta = newHappy - state.happiness
      val baseState = state.copy(
        cleanliness = GameConfig.STAT_MAX,
        happiness = newHappy,
        lastCleanRewardEpochMs = effectiveNow,
      )
      val reward = ProgressionEngine.grantReward(
        state = baseState,
        coins = GameConfig.CLEAN_REWARD_COINS,
        xp = GameConfig.CLEAN_REWARD_XP,
      )
      return ActionOutcome(
        updatedState = reward.updatedState,
        boostApplied = true,
        happinessDelta = delta,
        coinsEarned = reward.coinsEarned,
        xpEarned = reward.xpEarned,
        levelUp = reward.levelUp,
        nextAvailableInMs = GameConfig.CLEAN_COOLDOWN_MS,
      )
    }

    return ActionOutcome(
      updatedState = state.copy(cleanliness = GameConfig.STAT_MAX),
      boostApplied = false,
      happinessDelta = 0.0,
      coinsEarned = 0,
      xpEarned = 0,
      levelUp = null,
      nextAvailableInMs = if (clockMovedBack) 0L else cooldown,
    )
  }

  fun check(
    state: PlayerStateEntity,
    wallNowMs: Long,
    clockMovedBack: Boolean,
    fishList: List<FishEntity> = emptyList(),
    timeZone: TimeZone = TimeZone.getDefault(),
    ownedItems: Map<String, OwnedItemEntity> = emptyMap(),
  ): ActionOutcome {
    val effectiveNow = effectiveNowMs(state, wallNowMs)
    val todayKey = localDayKey(effectiveNow, timeZone)
    val cooldown = if (clockMovedBack) Long.MAX_VALUE else checkCooldownMs(state, effectiveNow, timeZone)
    val maxHappy = maxHappinessForState(state, ownedItems)

    if (cooldown == 0L) {
      // Happy Bonus stays once per local calendar day when average mood is already 80+
      val avgMoodBeforeCheck = if (fishList.isNotEmpty()) {
        PersonalityEngine.averageMood(state, ownedItems, fishList)
      } else {
        state.happiness
      }
      val canClaimHappyBonusToday = todayKey > state.lastHappyBonusDayKey
      val happyBonusAwarded = canClaimHappyBonusToday &&
        fishList.isNotEmpty() &&
        avgMoodBeforeCheck >= GameConfig.HAPPY_BONUS_MIN_MOOD
      val happyBonusCoins = if (happyBonusAwarded) GameConfig.HAPPY_BONUS_COINS else 0

      val newHappy = min(maxHappy, state.happiness + GameConfig.CHECK_HAPPINESS_BOOST)
      val delta = newHappy - state.happiness
      val coins = ProgressionEngine.checkCoinsForFish(fishList, effectiveNow) + happyBonusCoins
      val baseState = state.copy(
        happiness = newHappy,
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
        happinessDelta = delta,
        coinsEarned = reward.coinsEarned,
        xpEarned = reward.xpEarned,
        levelUp = reward.levelUp,
        nextAvailableInMs = GameConfig.CHECK_COOLDOWN_MS,
        happyBonusAwarded = happyBonusAwarded,
        happyBonusCoins = happyBonusCoins,
      )
    }

    return ActionOutcome(
      updatedState = state,
      boostApplied = false,
      happinessDelta = 0.0,
      coinsEarned = 0,
      xpEarned = 0,
      levelUp = null,
      nextAvailableInMs = if (clockMovedBack) 0L else cooldown,
    )
  }

  /**
   * Checks whether the player stayed away >= 72 hours.
   * For migrated existing saves (lastOpenedEpochMs == 0L), initializes it to [wallNowMs]
   * so the 72-hour clock starts at the first launch after this update.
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
      val coinsAfterPenalty = if (!state.neglectPenaltyApplied) {
        (state.coins - GameConfig.NEGLECT_COIN_PENALTY).coerceAtLeast(0)
      } else {
        state.coins
      }
      return state.copy(
        allFishDead = true,
        neglectPenaltyApplied = true,
        coins = coinsAfterPenalty,
      )
    }
    return state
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

  fun msUntilNextLocalMidnight(epochMs: Long, timeZone: TimeZone = TimeZone.getDefault()): Long {
    val cal = Calendar.getInstance(timeZone)
    cal.timeInMillis = epochMs
    cal.add(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return max(0L, cal.timeInMillis - epochMs)
  }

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
