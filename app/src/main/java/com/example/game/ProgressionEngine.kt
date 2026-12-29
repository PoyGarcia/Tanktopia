package com.example.game

import com.example.game.data.FishEntity
import com.example.game.data.PlayerStateEntity
import java.util.TimeZone

/**
 * Pure Kotlin progression, level-up, and reward calculator.
 */
object ProgressionEngine {

  data class LevelUpInfo(
    val previousLevel: Int,
    val newLevel: Int,
    val coinsRewarded: Int,
    val unlocks: List<String>,
  )

  data class RewardResult(
    val updatedState: PlayerStateEntity,
    val coinsEarned: Int,
    val xpEarned: Int,
    val levelUp: LevelUpInfo?,
  )

  /**
   * Grants [coins] and [xp], advancing levels whenever XP meets 30 + 10 * L.
   * Awards 20 * newLevel coins for each level reached up to level 20.
   */
  fun grantReward(
    state: PlayerStateEntity,
    coins: Int,
    xp: Int,
  ): RewardResult {
    var level = state.level.coerceAtLeast(1)
    var currentXp = (state.xp + xp).coerceAtLeast(0)
    var totalLevelCoins = 0
    val unlocks = mutableListOf<String>()
    val startLevel = level

    while (currentXp >= GameConfig.xpForNextLevel(level)) {
      currentXp -= GameConfig.xpForNextLevel(level)
      level += 1
      totalLevelCoins += GameConfig.coinsForLevelUp(level)
      GameConfig.unlockForLevel(level)?.let { unlocks.add(it) }
    }

    val levelUpInfo = if (level > startLevel) {
      LevelUpInfo(
        previousLevel = startLevel,
        newLevel = level,
        coinsRewarded = totalLevelCoins,
        unlocks = unlocks,
      )
    } else {
      null
    }

    val totalCoinsAdded = coins + totalLevelCoins
    return RewardResult(
      updatedState = state.copy(
        coins = state.coins + totalCoinsAdded,
        xp = currentXp,
        level = level,
      ),
      coinsEarned = coins,
      xpEarned = xp,
      levelUp = levelUpInfo,
    )
  }

  /**
   * Counts extra fish (beyond the first/oldest fish) that have lived in the tank >= 24h.
   */
  fun extraMatureFishCount(fishList: List<FishEntity>, effectiveNowMs: Long): Int {
    if (fishList.size <= 1) return 0
    val sorted = fishList.sortedBy { it.addedAtEpochMs }
    return sorted.drop(1).count { fish ->
      (effectiveNowMs - fish.addedAtEpochMs) >= GameConfig.DAY_MS
    }
  }

  /**
   * Total Check coin reward = base 5 + 3 per extra mature fish (>= 24h in tank).
   */
  fun checkCoinsForFish(fishList: List<FishEntity>, effectiveNowMs: Long): Int =
    GameConfig.CHECK_REWARD_COINS +
      extraMatureFishCount(fishList, effectiveNowMs) * GameConfig.CHECK_EXTRA_FISH_COINS

  /**
   * Claims the daily login reward (20 coins / 10 XP) if today is a new local day
   * and the phone clock has not moved backward.
   */
  fun tryClaimDailyLogin(
    state: PlayerStateEntity,
    effectiveNowMs: Long,
    clockMovedBack: Boolean,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): RewardResult? {
    if (!state.onboardingComplete || clockMovedBack) return null
    val todayKey = CareEngine.localDayKey(effectiveNowMs, timeZone)
    if (todayKey <= state.lastDailyLoginDayKey) return null

    val marked = state.copy(lastDailyLoginDayKey = todayKey)
    return grantReward(
      state = marked,
      coins = GameConfig.DAILY_LOGIN_COINS,
      xp = GameConfig.DAILY_LOGIN_XP,
    )
  }
}
