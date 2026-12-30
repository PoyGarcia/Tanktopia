package com.example.game

import com.example.game.data.PlayerStateEntity
import java.util.TimeZone

/**
 * Pure Kotlin helper enforcing the shared 50-coin daily mini-game cap (resets at local midnight, no XP).
 */
object MiniGameEngine {

  data class MiniGameRewardResult(
    val updatedState: PlayerStateEntity,
    val requestedCoins: Int,
    val grantedCoins: Int,
    val earnedTodayAfter: Int,
    val remainingTodayAfter: Int,
    val capReached: Boolean,
  )

  fun earnedToday(
    state: PlayerStateEntity,
    effectiveNowMs: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): Int {
    val todayKey = CareEngine.localDayKey(effectiveNowMs, timeZone)
    return if (todayKey > state.miniGameDayKey) 0 else state.miniGameCoinsToday.coerceAtLeast(0)
  }

  fun remainingToday(
    state: PlayerStateEntity,
    effectiveNowMs: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): Int = (GameConfig.MINIGAME_DAILY_COIN_LIMIT - earnedToday(state, effectiveNowMs, timeZone)).coerceAtLeast(0)

  fun bubblePopCoinsForCount(poppedCount: Int): Int {
    if (poppedCount <= 0) return 0
    return (poppedCount / GameConfig.BUBBLE_POP_BUBBLES_PER_COIN)
      .coerceAtMost(GameConfig.BUBBLE_POP_MAX_COINS_PER_ROUND)
  }

  fun grantCoins(
    state: PlayerStateEntity,
    requestedCoins: Int,
    effectiveNowMs: Long,
    clockMovedBack: Boolean,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): MiniGameRewardResult {
    val safeRequest = requestedCoins.coerceAtLeast(0)
    if (clockMovedBack) {
      val currentUsed = state.miniGameCoinsToday.coerceAtLeast(0)
      return MiniGameRewardResult(
        updatedState = state,
        requestedCoins = safeRequest,
        grantedCoins = 0,
        earnedTodayAfter = currentUsed,
        remainingTodayAfter = (GameConfig.MINIGAME_DAILY_COIN_LIMIT - currentUsed).coerceAtLeast(0),
        capReached = false,
      )
    }
    val todayKey = CareEngine.localDayKey(effectiveNowMs, timeZone)
    val usedToday = if (todayKey > state.miniGameDayKey) 0 else state.miniGameCoinsToday.coerceAtLeast(0)
    val remaining = (GameConfig.MINIGAME_DAILY_COIN_LIMIT - usedToday).coerceAtLeast(0)
    val granted = safeRequest.coerceAtMost(remaining)
    val newUsed = usedToday + granted
    val newRemaining = (GameConfig.MINIGAME_DAILY_COIN_LIMIT - newUsed).coerceAtLeast(0)
    val updated = state.copy(
      coins = state.coins + granted,
      miniGameCoinsToday = newUsed,
      miniGameDayKey = maxOf(state.miniGameDayKey, todayKey),
    )
    return MiniGameRewardResult(
      updatedState = updated,
      requestedCoins = safeRequest,
      grantedCoins = granted,
      earnedTodayAfter = newUsed,
      remainingTodayAfter = newRemaining,
      capReached = newRemaining == 0,
    )
  }
}
