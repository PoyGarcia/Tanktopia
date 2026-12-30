package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.game.data.FishEntity
import com.example.game.data.GameRepository
import com.example.game.data.KeepFishingDatabase
import com.example.game.data.OwnedItemEntity
import com.example.game.data.PlacedDecorEntity
import com.example.game.data.PlayerStateEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

data class FactBottleState(
  val id: Long,
  val fromLeft: Boolean,
  val yVirtual: Float,
)

sealed interface TankEffectEvent {
  data class Pellets(val id: Long, val foodId: String = GameConfig.FOOD_PELLETS_ID) : TankEffectEvent
  data class CleanSparkles(val id: Long) : TankEffectEvent
  data class CheckHearts(val id: Long) : TankEffectEvent
  data class FishReactions(val id: Long, val reactions: Map<Long, FishReaction>) : TankEffectEvent
}

data class FloatingRewardEvent(
  val id: Long,
  val coins: Int,
  val xp: Int,
  val label: String? = null,
)

data class GrowthPopupEvent(
  val fishId: Long,
  val fishName: String,
  val speciesId: String,
  val colorVariant: Int = 0,
  val newStage: Int,
  val sizePercent: Int,
  val coinsEarned: Int,
)

data class SickDeathSummary(
  val diedFishNames: List<String>,
  val coinsLost: Int,
)

data class GameUiState(
  val isLoaded: Boolean = false,
  val playerState: PlayerStateEntity = PlayerStateEntity(),
  val fishList: List<FishEntity> = emptyList(),
  val ownedItems: Map<String, OwnedItemEntity> = emptyMap(),
  val placedDecor: List<PlacedDecorEntity> = emptyList(),
  val luckyPoops: List<LuckyPoopItem> = emptyList(),
  val luckyPoopCountToday: Int = 0,
  val maxHappiness: Double = GameConfig.BASE_MAX_HAPPINESS,
  val fishMoods: Map<Long, Double> = emptyMap(),
  val averageMood: Double = GameConfig.INITIAL_HAPPINESS,
  val isSick: Boolean = false,
  val sickFishCount: Int = 0,
  val medicineSelected: Boolean = false,
  val hasOwnedLight: Boolean = false,
  val lightEffectivelyOn: Boolean = false,
  val selectedFoodPortions: Int = -1,
  val clockMovedBack: Boolean = false,
  val effectiveNowMs: Long = 0L,
  val xpForNextLevel: Int = GameConfig.xpForNextLevel(1),
  val feedCooldownMs: Long = 0L,
  val cleanCooldownMs: Long = 0L,
  val checkCooldownMs: Long = 0L,
  val pendingLevelUp: ProgressionEngine.LevelUpInfo? = null,
  val pendingGrowths: List<GrowthPopupEvent> = emptyList(),
  val pendingSickDeathSummary: SickDeathSummary? = null,
  val isChoosingReplacementFish: Boolean = false,
  val selectedFishForDialog: FishEntity? = null,
  val isSettingsOpen: Boolean = false,
  val isShopOpen: Boolean = false,
  val activeShopTab: GameConfig.ShopTab = GameConfig.ShopTab.FISH,
  val shopFishMarketMode: Boolean = false,
  val shopMarketItemsTab: Boolean = false,
  val previewItemId: String? = null,
  val isGuideVisible: Boolean = false,
  val guideStep: Int = 0,
  val shouldRequestNotificationPermission: Boolean = false,
  val statusMessage: String? = null,
  val statusMessageId: Long = 0L,
  val isPhotoMode: Boolean = false,
  val isGamesOpen: Boolean = false,
  val miniGameCoinsToday: Int = 0,
  val miniGameCoinsRemaining: Int = GameConfig.MINIGAME_DAILY_COIN_LIMIT,
  val unlockedFactIds: Set<String> = emptySet(),
  val activeFactBottle: FactBottleState? = null,
  val activeFactPopup: FishFacts.Entry? = null,
  val activeFactWasNew: Boolean = false,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
  private val repository: GameRepository by lazy {
    val db = KeepFishingDatabase.getInstance(application)
    GameRepository(db.gameDao())
  }

  private val _uiState = MutableStateFlow(GameUiState())
  val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

  private val _tankEffects = MutableSharedFlow<TankEffectEvent>(extraBufferCapacity = 8)
  val tankEffects: SharedFlow<TankEffectEvent> = _tankEffects.asSharedFlow()

  private val _floatingRewards = MutableSharedFlow<FloatingRewardEvent>(extraBufferCapacity = 8)
  val floatingRewards: SharedFlow<FloatingRewardEvent> = _floatingRewards.asSharedFlow()

  private var messageSeq = 1L
  private var effectSeq = 1L
  private var rewardSeq = 1L
  private var poopSeq = 1L
  private var bottleSeq = 1L
  private var isAppForeground = true
  private val audioManager = TankAudioManager()
  private val waterTapTimestamps = ArrayDeque<Long>()
  private val xpBarTapTimestamps = ArrayDeque<Long>()
  private val fishPicTapTimestamps = ArrayDeque<Long>()
  private val aboutTapTimestamps = ArrayDeque<Long>()

  override fun onCleared() {
    audioManager.release()
    super.onCleared()
  }

  init {
    viewModelScope.launch {
      val initialState = repository.getPlayerState()
      val initialFish = repository.getFishList()
      val initialOwned = repository.getOwnedItems().associateBy { it.itemId }
      val initialDecor = repository.getPlacedDecor()
      if (initialState == null || !initialState.onboardingComplete) {
        _uiState.update {
          it.copy(
            isLoaded = true,
            playerState = initialState ?: PlayerStateEntity(),
            fishList = initialFish,
            ownedItems = initialOwned,
            placedDecor = initialDecor,
            effectiveNowMs = System.currentTimeMillis(),
          )
        }
      } else {
        applyAndPublishTick(initialState, initialFish, initialOwned, initialDecor, checkDailyLogin = true, recordOpened = true)
        if (!initialState.guideCompleted) {
          _uiState.update { it.copy(isGuideVisible = true, guideStep = 0) }
        }
        if (initialState.reminderEnabled) {
          ReminderScheduler.scheduleNext(getApplication(), initialState.reminderHour, initialState.reminderMinute)
        }
      }
      startCareTicker()
      startMidnightWatcher()
      startLuckyPoopTicker()
      startFactBottleTicker()
    }
  }

  fun setAppForeground(foreground: Boolean) {
    isAppForeground = foreground
    audioManager.setForeground(foreground)
  }

  fun onWaterTapped() {
    audioManager.playSfx(TankAudioManager.Sfx.BUBBLE)
    val current = _uiState.value
    if (!current.isLoaded || !current.playerState.onboardingComplete || current.playerState.allFishDead) return

    val now = System.currentTimeMillis()
    val cutoff = now - GameConfig.SECRET_TAP_WINDOW_MS
    while (waterTapTimestamps.isNotEmpty() && waterTapTimestamps.first() < cutoff) {
      waterTapTimestamps.removeFirst()
    }
    waterTapTimestamps.addLast(now)
    if (waterTapTimestamps.size >= GameConfig.SECRET_TAP_COUNT) {
      waterTapTimestamps.clear()
      val lastClaim = current.playerState.lastSecretClaimEpochMs
      if (lastClaim <= 0L || (now - lastClaim) >= GameConfig.SECRET_COOLDOWN_MS) {
        viewModelScope.launch {
          val fresh = _uiState.value
          if (fresh.playerState.allFishDead) return@launch
          val freshLastClaim = fresh.playerState.lastSecretClaimEpochMs
          if (freshLastClaim > 0L && (now - freshLastClaim) < GameConfig.SECRET_COOLDOWN_MS) return@launch
          val updated = fresh.playerState.copy(
            coins = fresh.playerState.coins + GameConfig.SECRET_REWARD_COINS,
            lastSecretClaimEpochMs = now,
          )
          repository.savePlayerState(updated)
          publishState(updated, fresh.fishList, fresh.ownedItems, fresh.placedDecor, now, fresh.clockMovedBack)
          _tankEffects.tryEmit(TankEffectEvent.CleanSparkles(effectSeq++))
          audioManager.playSfx(TankAudioManager.Sfx.LEVEL_UP)
          emitFloatingReward(coins = GameConfig.SECRET_REWARD_COINS, xp = 0, label = getApplication<Application>().getString(R.string.toast_secret_found))
          showMessage(getApplication<Application>().getString(R.string.toast_secret_found))
        }
      }
    }
  }

  fun onXpBarTapped() {
    val current = _uiState.value
    if (!current.isLoaded || !current.playerState.onboardingComplete || current.playerState.allFishDead) return

    val now = System.currentTimeMillis()
    val cutoff = now - GameConfig.SECRET_TAP_WINDOW_MS
    while (xpBarTapTimestamps.isNotEmpty() && xpBarTapTimestamps.first() < cutoff) {
      xpBarTapTimestamps.removeFirst()
    }
    xpBarTapTimestamps.addLast(now)
    if (xpBarTapTimestamps.size >= GameConfig.SECRET_TAP_COUNT) {
      xpBarTapTimestamps.clear()
      val lastClaim = current.playerState.lastXpSecretClaimEpochMs
      if (lastClaim > 0L && (now - lastClaim) < GameConfig.SECRET_COOLDOWN_MS) return

      viewModelScope.launch {
        val fresh = _uiState.value
        if (!fresh.playerState.onboardingComplete || fresh.playerState.allFishDead) return@launch
        val freshLastClaim = fresh.playerState.lastXpSecretClaimEpochMs
        if (freshLastClaim > 0L && (now - freshLastClaim) < GameConfig.SECRET_COOLDOWN_MS) return@launch

        val marked = fresh.playerState.copy(lastXpSecretClaimEpochMs = now)
        val reward = ProgressionEngine.grantReward(
          state = marked,
          coins = 0,
          xp = GameConfig.XP_SECRET_REWARD_XP,
        )
        repository.savePlayerState(reward.updatedState)
        publishState(
          state = reward.updatedState,
          fishList = fresh.fishList,
          ownedItems = fresh.ownedItems,
          placedDecor = fresh.placedDecor,
          wallNow = now,
          clockMovedBack = fresh.clockMovedBack,
          pendingLevelUp = mergeLevelUps(fresh.pendingLevelUp, reward.levelUp),
        )
        val message = getApplication<Application>().getString(R.string.toast_secret_xp_found)
        _tankEffects.tryEmit(TankEffectEvent.CleanSparkles(effectSeq++))
        audioManager.playSfx(TankAudioManager.Sfx.LEVEL_UP)
        emitFloatingReward(coins = 0, xp = GameConfig.XP_SECRET_REWARD_XP, label = message)
        showMessage(message)
      }
    }
  }

  fun onFishPictureTapped() {
    val current = _uiState.value
    if (!current.isLoaded || !current.playerState.onboardingComplete || current.playerState.allFishDead) return

    val now = System.currentTimeMillis()
    val cutoff = now - GameConfig.SECRET_TAP_WINDOW_MS
    while (fishPicTapTimestamps.isNotEmpty() && fishPicTapTimestamps.first() < cutoff) {
      fishPicTapTimestamps.removeFirst()
    }
    fishPicTapTimestamps.addLast(now)
    if (fishPicTapTimestamps.size >= GameConfig.SECRET_TAP_COUNT) {
      fishPicTapTimestamps.clear()
      val lastClaim = current.playerState.lastFishPicSecretClaimEpochMs
      if (lastClaim > 0L && (now - lastClaim) < GameConfig.SECRET_COOLDOWN_MS) return

      viewModelScope.launch {
        val fresh = _uiState.value
        if (!fresh.playerState.onboardingComplete || fresh.playerState.allFishDead) return@launch
        val freshLastClaim = fresh.playerState.lastFishPicSecretClaimEpochMs
        if (freshLastClaim > 0L && (now - freshLastClaim) < GameConfig.SECRET_COOLDOWN_MS) return@launch

        val updated = fresh.playerState.copy(
          coins = fresh.playerState.coins + GameConfig.FISH_PIC_SECRET_REWARD_COINS,
          lastFishPicSecretClaimEpochMs = now,
        )
        repository.savePlayerState(updated)
        publishState(updated, fresh.fishList, fresh.ownedItems, fresh.placedDecor, now, fresh.clockMovedBack)
        val message = "${getApplication<Application>().getString(R.string.toast_secret_found)} +${GameConfig.FISH_PIC_SECRET_REWARD_COINS} coins"
        _tankEffects.tryEmit(TankEffectEvent.CleanSparkles(effectSeq++))
        audioManager.playSfx(TankAudioManager.Sfx.LEVEL_UP)
        emitFloatingReward(coins = GameConfig.FISH_PIC_SECRET_REWARD_COINS, xp = 0, label = getApplication<Application>().getString(R.string.toast_secret_found))
        showMessage(message)
      }
    }
  }

  fun onAboutPanelTapped() {
    val current = _uiState.value
    if (!current.isLoaded || !current.playerState.onboardingComplete) return

    val now = System.currentTimeMillis()
    val cutoff = now - GameConfig.SECRET_TAP_WINDOW_MS
    while (aboutTapTimestamps.isNotEmpty() && aboutTapTimestamps.first() < cutoff) {
      aboutTapTimestamps.removeFirst()
    }
    aboutTapTimestamps.addLast(now)
    if (aboutTapTimestamps.size >= GameConfig.SECRET_TAP_COUNT) {
      aboutTapTimestamps.clear()
      val lastClaim = current.playerState.lastAboutSecretClaimEpochMs
      if (lastClaim > 0L && (now - lastClaim) < GameConfig.SECRET_COOLDOWN_MS) return

      viewModelScope.launch {
        val fresh = _uiState.value
        if (!fresh.playerState.onboardingComplete) return@launch
        val freshLastClaim = fresh.playerState.lastAboutSecretClaimEpochMs
        if (freshLastClaim > 0L && (now - freshLastClaim) < GameConfig.SECRET_COOLDOWN_MS) return@launch

        val marked = fresh.playerState.copy(lastAboutSecretClaimEpochMs = now)
        val reward = ProgressionEngine.grantReward(
          state = marked,
          coins = GameConfig.ABOUT_SECRET_REWARD_COINS,
          xp = GameConfig.ABOUT_SECRET_REWARD_XP,
        )
        repository.savePlayerState(reward.updatedState)
        publishState(
          state = reward.updatedState,
          fishList = fresh.fishList,
          ownedItems = fresh.ownedItems,
          placedDecor = fresh.placedDecor,
          wallNow = now,
          clockMovedBack = fresh.clockMovedBack,
          pendingLevelUp = mergeLevelUps(fresh.pendingLevelUp, reward.levelUp),
        )
        val message = "${getApplication<Application>().getString(R.string.toast_secret_found)} +${GameConfig.ABOUT_SECRET_REWARD_COINS} coins, +${GameConfig.ABOUT_SECRET_REWARD_XP} XP"
        audioManager.playSfx(TankAudioManager.Sfx.LEVEL_UP)
        emitFloatingReward(
          coins = GameConfig.ABOUT_SECRET_REWARD_COINS,
          xp = GameConfig.ABOUT_SECRET_REWARD_XP,
          label = getApplication<Application>().getString(R.string.toast_secret_found),
        )
        showMessage(message)
      }
    }
  }

  private fun startCareTicker() {
    viewModelScope.launch {
      while (true) {
        delay(15_000L)
        if (!isAppForeground) continue
        refreshCare()
      }
    }
  }

  /** Fires immediately right after local midnight while the app is open so Daily Login & mini-game caps reset right away. */
  private fun startMidnightWatcher() {
    viewModelScope.launch {
      while (true) {
        val now = System.currentTimeMillis()
        val waitMs = CareEngine.msUntilNextLocalMidnight(now) + 250L
        delay(waitMs)
        if (isAppForeground) {
          refreshCare()
        }
      }
    }
  }

  /** Foreground-only ticker — spawns a floating fact bottle about every 5 minutes while the tank is open. */
  private fun startFactBottleTicker() {
    viewModelScope.launch {
      var elapsedActiveMs = 0L
      val tickMs = 5_000L
      while (true) {
        delay(tickMs)
        if (!isAppForeground) continue
        val current = _uiState.value
        if (!current.isLoaded || !current.playerState.onboardingComplete || current.playerState.allFishDead) continue
        if (current.isShopOpen || current.isSettingsOpen || current.isGamesOpen || current.isPhotoMode || current.previewItemId != null) continue
        if (current.activeFactBottle != null || current.activeFactPopup != null) continue

        elapsedActiveMs += tickMs
        if (elapsedActiveMs >= GameConfig.FACT_BOTTLE_INTERVAL_MS) {
          elapsedActiveMs = 0L
          val fromLeft = Random.nextBoolean()
          val yV = 128f + Random.nextFloat() * 88f
          _uiState.update {
            it.copy(
              activeFactBottle = FactBottleState(
                id = bottleSeq++,
                fromLeft = fromLeft,
                yVirtual = yV,
              ),
            )
          }
        }
      }
    }
  }

  /** Foreground-only ticker — never spawns lucky poops while the app is closed. */
  private fun startLuckyPoopTicker() {
    viewModelScope.launch {
      while (true) {
        delay(GameConfig.LUCKY_POOP_CHECK_INTERVAL_MS)
        if (!isAppForeground) continue
        val current = _uiState.value
        if (!current.isLoaded || !current.playerState.onboardingComplete || current.playerState.allFishDead) continue
        if (current.isShopOpen || current.isSettingsOpen || current.isGamesOpen || current.isPhotoMode || current.previewItemId != null) continue

        val activeNatural = current.luckyPoops.count { !it.isDebugSpawned }
        val allowed = LuckyPoopEngine.canSpawnNaturallyForFish(
          state = current.playerState,
          ownedItems = current.ownedItems,
          fishList = current.fishList,
          effectiveNowMs = current.effectiveNowMs,
          activeNaturalPoopCount = activeNatural,
          clockMovedBack = current.clockMovedBack,
          placedDecor = current.placedDecor,
        )
        if (allowed && current.luckyPoops.size < 2 && Random.nextDouble() < GameConfig.LUCKY_POOP_SPAWN_CHANCE) {
          val happyFish = LuckyPoopEngine.eligibleHappyFish(current.playerState, current.ownedItems, current.fishList, current.placedDecor)
          val chosen = happyFish.randomOrNull()
          spawnPoopInternal(
            state = current.playerState,
            ownedItems = current.ownedItems,
            placedDecor = current.placedDecor,
            sourceFish = chosen,
          )
        }
      }
    }
  }

  private fun spawnPoopInternal(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    placedDecor: List<PlacedDecorEntity> = emptyList(),
    sourceFish: FishEntity? = null,
  ) {
    val coins = LuckyPoopEngine.rollCoins(state, ownedItems, placedDecor = placedDecor)
    val x = sourceFish?.posX?.coerceIn(68f, GameConfig.BASE_WIDTH - 68f)
      ?: (68f + Random.nextFloat() * (GameConfig.BASE_WIDTH - 136f))
    val y = GameConfig.TANK_FLOOR_Y - 10f
    val item = LuckyPoopItem(
      id = poopSeq++,
      posX = x,
      posY = y,
      coins = coins,
      sourceFishId = sourceFish?.id,
    )
    _uiState.update { it.copy(luckyPoops = it.luckyPoops + item) }
  }

  fun refreshCare() {
    viewModelScope.launch {
      val current = _uiState.value
      if (!current.isLoaded || !current.playerState.onboardingComplete) return@launch
      applyAndPublishTick(current.playerState, current.fishList, current.ownedItems, current.placedDecor, checkDailyLogin = true, recordOpened = true)
    }
  }

  private suspend fun applyAndPublishTick(
    state: PlayerStateEntity,
    fishList: List<FishEntity>,
    ownedItems: Map<String, OwnedItemEntity>,
    placedDecor: List<PlacedDecorEntity> = _uiState.value.placedDecor,
    persist: Boolean = true,
    checkDailyLogin: Boolean = false,
    recordOpened: Boolean = false,
  ) {
    val wallNow = System.currentTimeMillis()
    var effectiveOwned = ownedItems
    var baseState = state

    // One-time v1.1 Phase 2 migration: remove Rainbow Gravel & refund 400 coins once
    if (!baseState.rainbowGravelRefunded) {
      val hadRainbow = effectiveOwned.containsKey(GameConfig.RAINBOW_GRAVEL_ID)
      if (hadRainbow) {
        repository.deleteOwnedItem(GameConfig.RAINBOW_GRAVEL_ID)
        effectiveOwned = effectiveOwned.toMutableMap().apply { remove(GameConfig.RAINBOW_GRAVEL_ID) }
        baseState = baseState.copy(
          coins = baseState.coins + GameConfig.RAINBOW_GRAVEL_REFUND,
          equippedSandId = if (baseState.equippedSandId == GameConfig.RAINBOW_GRAVEL_ID) null else baseState.equippedSandId,
          rainbowGravelRefunded = true,
        )
        showMessage(getApplication<Application>().getString(R.string.toast_rainbow_gravel_refunded))
        emitFloatingReward(coins = GameConfig.RAINBOW_GRAVEL_REFUND, xp = 0, label = "Refund")
      } else {
        baseState = baseState.copy(
          equippedSandId = if (baseState.equippedSandId == GameConfig.RAINBOW_GRAVEL_ID) null else baseState.equippedSandId,
          rainbowGravelRefunded = true,
        )
      }
      if (persist) repository.savePlayerState(baseState)
    }

    // One-time cleanup for existing saves owning >1 oxygen device or >1 filter:
    // keep the most expensive one with its upgrades, remove extras, refund full coins paid.
    val gearCleanup = ShopEngine.cleanupDuplicateGear(baseState, effectiveOwned)
    if (gearCleanup.removedItemIds.isNotEmpty()) {
      effectiveOwned = gearCleanup.updatedOwnedItems
      val cleanupMaxHappy = CareEngine.maxHappinessForState(gearCleanup.updatedState, effectiveOwned, placedDecor)
      baseState = if (gearCleanup.updatedState.happiness > cleanupMaxHappy) {
        gearCleanup.updatedState.copy(happiness = cleanupMaxHappy)
      } else {
        gearCleanup.updatedState
      }
      if (persist) {
        repository.applyDuplicateGearCleanup(baseState, gearCleanup.removedItemIds)
      }
      showMessage(getApplication<Application>().getString(R.string.toast_extra_gear_refunded, gearCleanup.refundCoins))
      emitFloatingReward(coins = gearCleanup.refundCoins, xp = 0, label = "Refund")
    }

    val result = CareEngine.tick(
      state = baseState,
      wallNowMs = wallNow,
      ownedItems = effectiveOwned,
      placedDecor = placedDecor,
      fishList = fishList,
    )
    var updatedFishList = result.updatedFish
    val effectiveNowForSick = CareEngine.effectiveNowMs(result.updatedState, wallNow)

    // When player is viewing the app, start the 48h untreated countdown the FIRST time they see a sick fish.
    if (!result.clockMovedBack && !result.updatedState.allFishDead && updatedFishList.isNotEmpty()) {
      val newlySeenSick = mutableListOf<String>()
      updatedFishList = updatedFishList.map { fish ->
        if (fish.isSick && isAppForeground && fish.sickSeenAtEpochMs <= 0L) {
          newlySeenSick.add(fish.name)
          fish.copy(sickSeenAtEpochMs = effectiveNowForSick)
        } else {
          fish
        }
      }
      if (newlySeenSick.isNotEmpty()) {
        val unnotified = updatedFishList.filter { it.isSick && !it.sickNotified }
        if (unnotified.isNotEmpty()) {
          val body = ReminderEngine.buildSickNotificationMessage(unnotified.map { it.name })
          val posted = ReminderScheduler.showSickNotification(getApplication(), body)
          if (posted) {
            updatedFishList = updatedFishList.map { f -> if (f.isSick && !f.sickNotified) f.copy(sickNotified = true) else f }
          }
        }
        showMessage(
          if (newlySeenSick.size == 1) {
            getApplication<Application>().getString(R.string.toast_fish_sick_single, newlySeenSick[0])
          } else {
            getApplication<Application>().getString(R.string.toast_fish_sick_multi, newlySeenSick.size)
          },
        )
      }
      if (persist) {
        updatedFishList.forEachIndexed { idx, fish ->
          if (fish != fishList[idx]) {
            repository.updateFish(fish)
          }
        }
      }
    }

    // Run 72-hour neglect check BEFORE overwriting lastOpenedEpochMs with wallNow.
    var updated = CareEngine.applyNeglectCheck(
      state = result.updatedState,
      fishList = updatedFishList,
      wallNowMs = wallNow,
      clockMovedBack = result.clockMovedBack,
    )

    // Run 48-hour untreated sickness death check.
    var pendingSickDeathSummary = _uiState.value.pendingSickDeathSummary
    val sickDeath = CareEngine.applySickDeathCheck(
      state = updated,
      fishList = updatedFishList,
      effectiveNowMs = effectiveNowForSick,
      clockMovedBack = result.clockMovedBack,
    )
    if (sickDeath.diedFish.isNotEmpty()) {
      sickDeath.diedFish.forEach { dead -> repository.deleteFish(dead.id) }
      updated = sickDeath.updatedState
      updatedFishList = sickDeath.survivingFish
      if (sickDeath.survivingFish.isNotEmpty()) {
        pendingSickDeathSummary = SickDeathSummary(
          diedFishNames = sickDeath.diedFish.map { it.name },
          coinsLost = sickDeath.coinsLost,
        )
      }
    }

    if (recordOpened && !updated.allFishDead) {
      updated = ReminderEngine.recordAppOpened(updated, wallNow)
      if (updatedFishList.isNotEmpty()) {
        ReminderScheduler.scheduleNeglectWarnings(getApplication(), wallNow, wallNow)
      }
    } else if (updated.allFishDead) {
      ReminderScheduler.cancelNeglectWarnings(getApplication())
    }
    scheduleOrCancelSickAlert(updated, updatedFishList, effectiveOwned, wallNow)
    var pendingLevelUp = _uiState.value.pendingLevelUp
    val newGrowthEvents = mutableListOf<GrowthPopupEvent>()

    // One-time v1.1 migration: sync existing fish growth stage by age with NO coins or popups
    if (!updated.growthV11Synced) {
      if (!result.clockMovedBack || fishList.isEmpty()) {
        if (!updated.allFishDead && fishList.isNotEmpty()) {
          val effectiveNow = CareEngine.effectiveNowMs(updated, wallNow)
          updatedFishList = fishList.map { fish ->
            val ageDays = CareEngine.daysInTank(fish.addedAtEpochMs, effectiveNow)
            val targetStage = CareEngine.growthStageForDays(ageDays)
            if (targetStage > fish.lastGrowthStage) {
              val synced = fish.copy(lastGrowthStage = targetStage)
              repository.updateFish(synced)
              synced
            } else {
              fish
            }
          }
        }
        updated = updated.copy(growthV11Synced = true)
      }
    } else if (!updated.allFishDead && !result.clockMovedBack && fishList.isNotEmpty()) {
      // Check fish growth stages by age when fish are alive
      val effectiveNow = CareEngine.effectiveNowMs(updated, wallNow)
      var growthCoinsTotal = 0
      updatedFishList = fishList.map { fish ->
        val ageDays = CareEngine.daysInTank(fish.addedAtEpochMs, effectiveNow)
        val targetStage = CareEngine.growthStageForDays(ageDays)
        if (targetStage > fish.lastGrowthStage) {
          val stagesGained = targetStage - fish.lastGrowthStage
          val coinsEarned = stagesGained * GameConfig.GROWTH_COINS_REWARD
          growthCoinsTotal += coinsEarned
          val grown = fish.copy(lastGrowthStage = targetStage)
          repository.updateFish(grown)
          newGrowthEvents.add(
            GrowthPopupEvent(
              fishId = grown.id,
              fishName = grown.name,
              speciesId = grown.speciesId,
              colorVariant = grown.colorVariant,
              newStage = targetStage,
              sizePercent = CareEngine.growthPercentLabel(targetStage),
              coinsEarned = coinsEarned,
            ),
          )
          grown
        } else {
          fish
        }
      }
      if (growthCoinsTotal > 0) {
        updated = updated.copy(coins = updated.coins + growthCoinsTotal)
      }
    }

    if (checkDailyLogin && !result.clockMovedBack && !updated.allFishDead) {
      val effectiveNow = CareEngine.effectiveNowMs(updated, wallNow)
      val loginReward = ProgressionEngine.tryClaimDailyLogin(updated, effectiveNow, clockMovedBack = false)
      if (loginReward != null) {
        updated = loginReward.updatedState
        if (loginReward.levelUp != null) {
          pendingLevelUp = mergeLevelUps(pendingLevelUp, loginReward.levelUp)
        }
        emitFloatingReward(loginReward.coinsEarned, loginReward.xpEarned, label = "Daily login")
        showMessage(
          getApplication<Application>().getString(
            R.string.reward_daily_login,
            loginReward.coinsEarned,
            loginReward.xpEarned,
          ),
        )
      }
    }

    if (persist && updated != state) {
      repository.savePlayerState(updated)
    }
    val allGrowths = if (newGrowthEvents.isNotEmpty()) {
      _uiState.value.pendingGrowths + newGrowthEvents
    } else {
      _uiState.value.pendingGrowths
    }
    if (newGrowthEvents.isNotEmpty()) {
      audioManager.playSfx(TankAudioManager.Sfx.LEVEL_UP)
    }
    publishState(
      state = updated,
      fishList = updatedFishList,
      ownedItems = effectiveOwned,
      placedDecor = placedDecor,
      wallNow = wallNow,
      clockMovedBack = result.clockMovedBack,
      pendingLevelUp = pendingLevelUp,
      pendingGrowths = allGrowths,
      pendingSickDeathSummary = pendingSickDeathSummary,
    )
  }

  private fun scheduleOrCancelSickAlert(
    state: PlayerStateEntity,
    fishList: List<FishEntity>,
    ownedItems: Map<String, OwnedItemEntity>,
    wallNow: Long,
  ) {
    val app = getApplication<Application>()
    if (!state.onboardingComplete || state.allFishDead || fishList.isEmpty()) {
      ReminderScheduler.cancelSickAlert(app)
      return
    }
    val nextSickAt = CareEngine.predictEarliestSickEpochMs(state, fishList, ownedItems, wallNow)
    if (nextSickAt != null) {
      ReminderScheduler.scheduleSickAlert(app, nextSickAt, wallNow)
    } else {
      ReminderScheduler.cancelSickAlert(app)
    }
  }

  private fun publishState(
    state: PlayerStateEntity,
    fishList: List<FishEntity>,
    ownedItems: Map<String, OwnedItemEntity>,
    placedDecor: List<PlacedDecorEntity> = _uiState.value.placedDecor,
    wallNow: Long,
    clockMovedBack: Boolean,
    pendingLevelUp: ProgressionEngine.LevelUpInfo? = _uiState.value.pendingLevelUp,
    pendingGrowths: List<GrowthPopupEvent> = _uiState.value.pendingGrowths,
    pendingSickDeathSummary: SickDeathSummary? = _uiState.value.pendingSickDeathSummary,
  ) {
    val effectiveNow = CareEngine.effectiveNowMs(state, wallNow)
    val maxHappy = CareEngine.maxHappinessForState(state, ownedItems, placedDecor)
    val moods = PersonalityEngine.moodsByFishId(state, ownedItems, fishList, placedDecor)
    val avgMood = PersonalityEngine.averageMood(state, ownedItems, fishList, placedDecor)
    val selectedId = _uiState.value.selectedFishForDialog?.id
    val updatedSelected = selectedId?.let { id -> fishList.firstOrNull { it.id == id } }
    val sickCount = fishList.count { it.isSick }

    audioManager.configure(musicOn = state.musicEnabled, soundOn = state.soundEnabled)

    _uiState.update {
      it.copy(
        isLoaded = true,
        playerState = state,
        fishList = fishList,
        ownedItems = ownedItems,
        placedDecor = placedDecor,
        maxHappiness = maxHappy,
        fishMoods = moods,
        averageMood = avgMood,
        isSick = sickCount > 0,
        sickFishCount = sickCount,
        medicineSelected = state.selectedFoodId == GameConfig.MEDICINE_ID,
        luckyPoopCountToday = LuckyPoopEngine.countToday(state, effectiveNow),
        hasOwnedLight = ShopEngine.hasOwnedLight(ownedItems),
        lightEffectivelyOn = ShopEngine.isLightEffectivelyOn(state, ownedItems),
        selectedFoodPortions = ShopEngine.selectedFoodPortions(state, ownedItems),
        clockMovedBack = clockMovedBack,
        effectiveNowMs = effectiveNow,
        xpForNextLevel = GameConfig.xpForNextLevel(state.level.coerceAtLeast(1)),
        feedCooldownMs = CareEngine.feedCooldownMs(state, effectiveNow),
        cleanCooldownMs = CareEngine.cleanCooldownMs(state, effectiveNow),
        checkCooldownMs = CareEngine.checkCooldownMs(state, effectiveNow),
        pendingLevelUp = pendingLevelUp,
        pendingGrowths = pendingGrowths,
        pendingSickDeathSummary = pendingSickDeathSummary,
        selectedFishForDialog = updatedSelected,
        miniGameCoinsToday = MiniGameEngine.earnedToday(state, effectiveNow),
        miniGameCoinsRemaining = MiniGameEngine.remainingToday(state, effectiveNow),
        unlockedFactIds = FishFacts.parseUnlockedIds(state.unlockedFactIdsCsv),
      )
    }
  }

  fun completeStarterSetup(
    playerNameRaw: String,
    speciesId: String,
    colorVariant: Int,
    fishNameRaw: String,
  ) {
    val playerName = GameConfig.sanitizeName(playerNameRaw)
    val fishName = GameConfig.sanitizeName(fishNameRaw)
    val species = GameConfig.findSpecies(speciesId)
    if (playerName.isEmpty() || fishName.isEmpty() || !species.isBasic) return

    viewModelScope.launch {
      val wallNow = System.currentTimeMillis()
      val baseState = PlayerStateEntity(
        id = 1,
        playerName = playerName,
        onboardingComplete = true,
        createdAtEpochMs = wallNow,
        coins = GameConfig.INITIAL_COINS,
        fullness = GameConfig.INITIAL_FULLNESS,
        cleanliness = GameConfig.INITIAL_CLEANLINESS,
        happiness = GameConfig.INITIAL_HAPPINESS,
        lastTickEpochMs = wallNow,
        lastKnownWallEpochMs = wallNow,
        lastOpenedEpochMs = wallNow,
        lightOn = true,
        showFishLabels = true,
        growthV11Synced = true,
        rainbowGravelRefunded = true,
      )
      val starterFish = FishEntity(
        speciesId = species.id,
        name = fishName,
        addedAtEpochMs = wallNow,
        posX = GameConfig.BASE_WIDTH * 0.5f,
        posY = (GameConfig.TANK_WATER_TOP_Y + GameConfig.TANK_FLOOR_Y) * 0.5f,
        facingRight = true,
        lastGrowthStage = 0,
        colorVariant = colorVariant.coerceIn(0, 2),
      )
      repository.savePlayerState(baseState)
      repository.insertFish(starterFish)
      val fishList = repository.fishList.first()
      applyAndPublishTick(baseState, fishList, emptyMap(), emptyList(), persist = true, checkDailyLogin = true, recordOpened = true)
      _uiState.update { it.copy(isGuideVisible = true, guideStep = 0) }
    }
  }

  fun onSayGoodbye() {
    viewModelScope.launch {
      val current = _uiState.value
      current.fishList.forEach { repository.deleteFish(it.id) }
      val cleared = current.playerState.copy(
        allFishDead = false,
        neglectPenaltyApplied = false,
        warning24Sent = false,
        warning48Sent = false,
      )
      repository.savePlayerState(cleared)
      ReminderScheduler.cancelNeglectWarnings(getApplication())
      _uiState.update {
        it.copy(
          playerState = cleared,
          fishList = emptyList(),
          luckyPoops = emptyList(),
          pendingGrowths = emptyList(),
          selectedFishForDialog = null,
          isChoosingReplacementFish = true,
        )
      }
    }
  }

  fun completeReplacementFish(speciesId: String, colorVariant: Int, fishNameRaw: String) {
    val fishName = GameConfig.sanitizeName(fishNameRaw)
    val species = GameConfig.findSpecies(speciesId)
    if (fishName.isEmpty() || !species.isBasic) return

    viewModelScope.launch {
      val current = _uiState.value
      val wallNow = System.currentTimeMillis()
      val updatedState = current.playerState.copy(
        allFishDead = false,
        neglectPenaltyApplied = false,
        warning24Sent = false,
        warning48Sent = false,
        fullness = GameConfig.INITIAL_FULLNESS,
        cleanliness = GameConfig.INITIAL_CLEANLINESS,
        happiness = GameConfig.INITIAL_HAPPINESS,
        lastTickEpochMs = wallNow,
        lastKnownWallEpochMs = maxOf(current.playerState.lastKnownWallEpochMs, wallNow),
        lastOpenedEpochMs = wallNow,
      )
      val newFish = FishEntity(
        speciesId = species.id,
        name = fishName,
        addedAtEpochMs = wallNow,
        posX = GameConfig.BASE_WIDTH * 0.5f,
        posY = (GameConfig.TANK_WATER_TOP_Y + GameConfig.TANK_FLOOR_Y) * 0.5f,
        facingRight = true,
        lastGrowthStage = 0,
        colorVariant = colorVariant.coerceIn(0, 2),
      )
      repository.savePlayerState(updatedState)
      repository.insertFish(newFish)
      val fishList = repository.getFishList()
      ReminderScheduler.scheduleNeglectWarnings(getApplication(), wallNow, wallNow)
      _uiState.update { it.copy(isChoosingReplacementFish = false) }
      publishState(updatedState, fishList, current.ownedItems, current.placedDecor, wallNow, clockMovedBack = false)
    }
  }

  fun dismissGrowthDialog() {
    _uiState.update { current ->
      current.copy(pendingGrowths = if (current.pendingGrowths.size > 1) current.pendingGrowths.drop(1) else emptyList())
    }
  }

  fun dismissSickDeathSummary() {
    _uiState.update { it.copy(pendingSickDeathSummary = null) }
  }

  fun onFeedClick() {
    viewModelScope.launch {
      val wallNow = System.currentTimeMillis()
      val current = _uiState.value
      if (current.playerState.allFishDead || current.fishList.isEmpty()) return@launch

      // Handle Medicine separately: cures all sick fish, does NOT feed or grant rewards, switches back to previous food.
      if (current.playerState.selectedFoodId == GameConfig.MEDICINE_ID) {
        val medQty = current.ownedItems[GameConfig.MEDICINE_ID]?.quantity ?: 0
        if (medQty <= 0) {
          val fallback = ShopEngine.resolveReturnFoodId(current.playerState.previousFoodId, current.ownedItems)
          val fixedState = current.playerState.copy(selectedFoodId = fallback)
          repository.savePlayerState(fixedState)
          publishState(fixedState, current.fishList, current.ownedItems, current.placedDecor, wallNow, current.clockMovedBack)
          showMessage(getApplication<Application>().getString(R.string.toast_medicine_empty))
          return@launch
        }
        val sickFish = current.fishList.filter { it.isSick }
        if (sickFish.isEmpty()) {
          showMessage(getApplication<Application>().getString(R.string.toast_medicine_no_sick))
          return@launch
        }
        val (newState, newMedOwned) = ShopEngine.consumeMedicineDose(current.playerState, current.ownedItems)
        val updatedOwned = current.ownedItems.toMutableMap()
        newMedOwned?.let {
          repository.saveOwnedItem(it)
          updatedOwned[it.itemId] = it
        }
        val curedFishList = current.fishList.map { fish ->
          if (fish.isSick || fish.sickConditionMs > 0L || fish.sickSeenAtEpochMs > 0L || fish.sickNotified) {
            val cured = fish.copy(isSick = false, sickConditionMs = 0L, sickSeenAtEpochMs = 0L, sickNotified = false)
            repository.updateFish(cured)
            cured
          } else {
            fish
          }
        }
        repository.savePlayerState(newState)
        scheduleOrCancelSickAlert(newState, curedFishList, updatedOwned, wallNow)
        publishState(newState, curedFishList, updatedOwned, current.placedDecor, wallNow, current.clockMovedBack)
        _tankEffects.tryEmit(TankEffectEvent.Pellets(effectSeq++, GameConfig.MEDICINE_ID))
        _tankEffects.tryEmit(TankEffectEvent.CleanSparkles(effectSeq++))
        audioManager.playSfx(TankAudioManager.Sfx.HEART)
        showMessage(getApplication<Application>().getString(R.string.toast_medicine_used, sickFish.size))
        return@launch
      }

      val ticked = CareEngine.tick(
        state = current.playerState,
        wallNowMs = wallNow,
        ownedItems = current.ownedItems,
        placedDecor = current.placedDecor,
        fishList = current.fishList,
      )
      val outcome = CareEngine.feed(
        state = ticked.updatedState,
        wallNowMs = wallNow,
        clockMovedBack = ticked.clockMovedBack,
        ownedItems = current.ownedItems,
        placedDecor = current.placedDecor,
      )
      val updatedOwned = current.ownedItems.toMutableMap()
      outcome.updatedOwnedFood?.let { food ->
        repository.saveOwnedItem(food)
        updatedOwned[food.itemId] = food
      }
      val wasFirstFeed = !current.playerState.hasFedOnce
      val stateWithFeedFlag = if (wasFirstFeed) {
        outcome.updatedState.copy(hasFedOnce = true)
      } else {
        outcome.updatedState
      }
      // Reset sickConditionMs on healthy fish since fullness is now 100
      val resetFishList = ticked.updatedFish.mapIndexed { idx, fish ->
        if (!fish.isSick && fish.sickConditionMs != 0L) {
          val reset = fish.copy(sickConditionMs = 0L)
          repository.updateFish(reset)
          reset
        } else {
          if (fish != current.fishList[idx]) repository.updateFish(fish)
          fish
        }
      }
      repository.savePlayerState(stateWithFeedFlag)
      scheduleOrCancelSickAlert(stateWithFeedFlag, resetFishList, updatedOwned, wallNow)
      val mergedLevel = mergeLevelUps(current.pendingLevelUp, outcome.levelUp)
      publishState(stateWithFeedFlag, resetFishList, updatedOwned, current.placedDecor, wallNow, ticked.clockMovedBack, mergedLevel)
      _tankEffects.tryEmit(TankEffectEvent.Pellets(effectSeq++, outcome.usedFoodId))
      audioManager.playSfx(TankAudioManager.Sfx.FEED)
      if (outcome.levelUp != null) audioManager.playSfx(TankAudioManager.Sfx.LEVEL_UP)

      val reactions = PersonalityEngine.reactionsForFood(resetFishList, outcome.usedFoodId)
      if (reactions.isNotEmpty()) {
        _tankEffects.tryEmit(TankEffectEvent.FishReactions(effectSeq++, reactions))
      }

      // Trigger notification permission prompt only after the very first feeding (not first launch)
      if (wasFirstFeed && !current.playerState.notificationPermissionAsked) {
        _uiState.update { it.copy(shouldRequestNotificationPermission = true) }
      }

      val app = getApplication<Application>()
      if (outcome.rewardApplied) {
        emitFloatingReward(outcome.coinsEarned, outcome.xpEarned)
      }
      val baseMsg = when {
        outcome.switchedToPellets -> app.getString(R.string.toast_food_ran_out, outcome.usedFoodName)
        outcome.rewardApplied && outcome.happyBoostApplied -> app.getString(
          R.string.toast_fed_reward,
          outcome.coinsEarned,
          outcome.xpEarned,
          outcome.happinessDelta.roundToInt(),
        )
        outcome.rewardApplied -> app.getString(
          R.string.toast_fed_reward_no_happy,
          outcome.coinsEarned,
          outcome.xpEarned,
        )
        outcome.happyBoostApplied -> app.getString(
          R.string.toast_fed_boost,
          outcome.happinessDelta.roundToInt(),
        )
        else -> app.getString(
          R.string.toast_fed_cooldown,
          CareEngine.formatShortDuration(outcome.nextAvailableInMs),
        )
      }
      showMessage(baseMsg)
    }
  }

  fun onCleanClick() {
    viewModelScope.launch {
      val wallNow = System.currentTimeMillis()
      val current = _uiState.value
      if (current.playerState.allFishDead || current.fishList.isEmpty()) return@launch
      val ticked = CareEngine.tick(
        state = current.playerState,
        wallNowMs = wallNow,
        ownedItems = current.ownedItems,
        placedDecor = current.placedDecor,
        fishList = current.fishList,
      )
      val outcome = CareEngine.clean(
        state = ticked.updatedState,
        wallNowMs = wallNow,
        clockMovedBack = ticked.clockMovedBack,
        ownedItems = current.ownedItems,
        placedDecor = current.placedDecor,
      )
      val resetFishList = ticked.updatedFish.mapIndexed { idx, fish ->
        if (!fish.isSick && fish.sickConditionMs != 0L) {
          val reset = fish.copy(sickConditionMs = 0L)
          repository.updateFish(reset)
          reset
        } else {
          if (fish != current.fishList[idx]) repository.updateFish(fish)
          fish
        }
      }
      repository.savePlayerState(outcome.updatedState)
      scheduleOrCancelSickAlert(outcome.updatedState, resetFishList, current.ownedItems, wallNow)
      val mergedLevel = mergeLevelUps(current.pendingLevelUp, outcome.levelUp)
      publishState(outcome.updatedState, resetFishList, current.ownedItems, current.placedDecor, wallNow, ticked.clockMovedBack, mergedLevel)
      _tankEffects.tryEmit(TankEffectEvent.CleanSparkles(effectSeq++))
      audioManager.playSfx(TankAudioManager.Sfx.CLEAN)
      if (outcome.levelUp != null) audioManager.playSfx(TankAudioManager.Sfx.LEVEL_UP)

      val app = getApplication<Application>()
      if (outcome.rewardApplied) {
        emitFloatingReward(outcome.coinsEarned, outcome.xpEarned)
      }
      val msg = when {
        outcome.rewardApplied && outcome.happyBoostApplied -> app.getString(
          R.string.toast_cleaned_reward,
          outcome.coinsEarned,
          outcome.xpEarned,
          outcome.happinessDelta.roundToInt(),
        )
        outcome.rewardApplied -> app.getString(
          R.string.toast_cleaned_reward_no_happy,
          outcome.coinsEarned,
          outcome.xpEarned,
        )
        outcome.happyBoostApplied -> app.getString(
          R.string.toast_cleaned_boost,
          outcome.happinessDelta.roundToInt(),
        )
        else -> app.getString(
          R.string.toast_cleaned_no_boost,
          CareEngine.formatShortDuration(outcome.nextAvailableInMs),
        )
      }
      showMessage(msg)
    }
  }

  fun onCheckClick() {
    viewModelScope.launch {
      val wallNow = System.currentTimeMillis()
      val current = _uiState.value
      if (current.playerState.allFishDead || current.fishList.isEmpty()) return@launch
      val ticked = CareEngine.tick(
        state = current.playerState,
        wallNowMs = wallNow,
        ownedItems = current.ownedItems,
        placedDecor = current.placedDecor,
        fishList = current.fishList,
      )
      val outcome = CareEngine.check(
        state = ticked.updatedState,
        wallNowMs = wallNow,
        clockMovedBack = ticked.clockMovedBack,
        fishList = ticked.updatedFish,
        ownedItems = current.ownedItems,
        placedDecor = current.placedDecor,
      )
      repository.savePlayerState(outcome.updatedState)
      val mergedLevel = mergeLevelUps(current.pendingLevelUp, outcome.levelUp)
      publishState(outcome.updatedState, ticked.updatedFish, current.ownedItems, current.placedDecor, wallNow, ticked.clockMovedBack, mergedLevel)
      _tankEffects.tryEmit(TankEffectEvent.CheckHearts(effectSeq++))
      audioManager.playSfx(if (outcome.happyBonusAwarded) TankAudioManager.Sfx.COIN else TankAudioManager.Sfx.HEART)
      if (outcome.levelUp != null) audioManager.playSfx(TankAudioManager.Sfx.LEVEL_UP)

      val app = getApplication<Application>()
      if (outcome.rewardApplied) {
        val label = if (outcome.happyBonusAwarded) app.getString(R.string.happy_bonus_label) else null
        emitFloatingReward(outcome.coinsEarned, outcome.xpEarned, label = label)
      }
      val msg = when {
        outcome.rewardApplied && outcome.happyBonusAwarded -> app.getString(
          R.string.toast_checked_happy_bonus,
          outcome.coinsEarned,
          outcome.xpEarned,
          outcome.happyBonusCoins,
        )
        outcome.rewardApplied && outcome.happyBoostApplied -> app.getString(
          R.string.toast_checked_reward,
          outcome.coinsEarned,
          outcome.xpEarned,
          outcome.happinessDelta.roundToInt(),
        )
        outcome.rewardApplied -> app.getString(
          R.string.toast_checked_reward_no_happy,
          outcome.coinsEarned,
          outcome.xpEarned,
        )
        outcome.happyBoostApplied -> app.getString(
          R.string.toast_checked_boost,
          outcome.happinessDelta.roundToInt(),
        )
        else -> app.getString(
          R.string.toast_checked_wait_duration,
          CareEngine.formatShortDuration(outcome.nextAvailableInMs),
        )
      }
      showMessage(msg)
    }
  }

  fun onToggleLight() {
    viewModelScope.launch {
      val current = _uiState.value
      if (!ShopEngine.hasOwnedLight(current.ownedItems)) {
        showMessage(getApplication<Application>().getString(R.string.toast_light_needed))
        return@launch
      }
      val updated = current.playerState.copy(lightOn = !current.playerState.lightOn)
      repository.savePlayerState(updated)
      publishState(updated, current.fishList, current.ownedItems, current.placedDecor, System.currentTimeMillis(), current.clockMovedBack)
      audioManager.playSfx(TankAudioManager.Sfx.BUBBLE)
      if (updated.lightOn) {
        val reactions = PersonalityEngine.reactionsForLight(current.fishList, updated.equippedLightId, true)
        if (reactions.isNotEmpty()) {
          _tankEffects.tryEmit(TankEffectEvent.FishReactions(effectSeq++, reactions))
          playReactionSound(reactions.values)
        }
      }
    }
  }

  // ---- Phase 3A: Shop, Upgrades, Preview & Decor dragging ----

  fun openShop(tab: GameConfig.ShopTab = _uiState.value.activeShopTab) {
    _uiState.update { it.copy(isShopOpen = true, activeShopTab = tab, previewItemId = null) }
  }

  fun closeShop() {
    _uiState.update { it.copy(isShopOpen = false, previewItemId = null) }
  }

  fun selectShopTab(tab: GameConfig.ShopTab) {
    _uiState.update { it.copy(activeShopTab = tab) }
  }

  fun setShopFishMarketMode(isMarketMode: Boolean) {
    _uiState.update { current ->
      val openItemsByDefault = isMarketMode && !MarketEngine.isMarketUnlocked(current.playerState)
      current.copy(
        shopFishMarketMode = isMarketMode,
        shopMarketItemsTab = if (openItemsByDefault) true else current.shopMarketItemsTab,
      )
    }
  }

  fun setShopMarketItemsTab(isItemsTab: Boolean) {
    _uiState.update { it.copy(shopMarketItemsTab = isItemsTab) }
  }

  fun openMarketItems() {
    _uiState.update {
      it.copy(
        isShopOpen = true,
        previewItemId = null,
        activeShopTab = GameConfig.ShopTab.FISH,
        shopFishMarketMode = true,
        shopMarketItemsTab = true,
      )
    }
  }

  fun startPreview(itemId: String) {
    _uiState.update { it.copy(isShopOpen = false, previewItemId = itemId) }
  }

  fun exitPreview() {
    _uiState.update { it.copy(previewItemId = null, isShopOpen = true) }
  }

  fun buyShopItem(itemId: String) {
    viewModelScope.launch {
      val current = _uiState.value
      val shopItem = GameConfig.findShopItem(itemId)
      if (shopItem == null) {
        showMessage("Item not found")
        return@launch
      }
      if (shopItem.isDraggableDecor) {
        val res = ShopEngine.buyDecorInstance(current.playerState, current.placedDecor, itemId)
        if (!res.success || res.newDecor == null) {
          showMessage(res.message)
          return@launch
        }
        repository.insertPlacedDecor(res.newDecor)
        repository.savePlayerState(res.updatedState)
        val updatedDecor = repository.getPlacedDecor()
        publishState(
          state = res.updatedState,
          fishList = current.fishList,
          ownedItems = current.ownedItems,
          placedDecor = updatedDecor,
          wallNow = System.currentTimeMillis(),
          clockMovedBack = current.clockMovedBack,
        )
        if (current.previewItemId == itemId) {
          _uiState.update { it.copy(previewItemId = null) }
        }
        audioManager.playSfx(TankAudioManager.Sfx.BUY)
        emitItemEquipReactions(current.fishList, res.updatedState, current.ownedItems, itemId)
        showMessage(res.message)
        return@launch
      }

      val result = ShopEngine.buyItem(current.playerState, current.ownedItems, itemId)
      if (!result.success) {
        showMessage(result.message)
        return@launch
      }
      val updatedOwned = current.ownedItems.toMutableMap()
      result.updatedOwnedItem?.let {
        repository.saveOwnedItem(it)
        updatedOwned[it.itemId] = it
      }
      repository.savePlayerState(result.updatedState)
      publishState(
        state = result.updatedState,
        fishList = current.fishList,
        ownedItems = updatedOwned,
        placedDecor = current.placedDecor,
        wallNow = System.currentTimeMillis(),
        clockMovedBack = current.clockMovedBack,
      )
      // If buying while previewing this item, exit preview back cleanly
      if (current.previewItemId == itemId) {
        _uiState.update { it.copy(previewItemId = null) }
      }
      audioManager.playSfx(TankAudioManager.Sfx.BUY)
      emitItemEquipReactions(current.fishList, result.updatedState, updatedOwned, itemId)
      showMessage(result.message)
    }
  }

  fun upgradeShopItem(itemId: String) {
    viewModelScope.launch {
      val current = _uiState.value
      val result = ShopEngine.upgradeItem(current.playerState, current.ownedItems, itemId)
      if (!result.success) {
        showMessage(result.message)
        return@launch
      }
      val updatedOwned = current.ownedItems.toMutableMap()
      result.updatedOwnedItem?.let {
        repository.saveOwnedItem(it)
        updatedOwned[it.itemId] = it
      }
      repository.savePlayerState(result.updatedState)
      publishState(
        state = result.updatedState,
        fishList = current.fishList,
        ownedItems = updatedOwned,
        placedDecor = current.placedDecor,
        wallNow = System.currentTimeMillis(),
        clockMovedBack = current.clockMovedBack,
      )
      audioManager.playSfx(TankAudioManager.Sfx.BUY)
      showMessage(result.message)
    }
  }

  fun equipShopItem(itemId: String) {
    viewModelScope.launch {
      val current = _uiState.value
      val updated = ShopEngine.equipItem(current.playerState, current.ownedItems, itemId) ?: return@launch
      repository.savePlayerState(updated)
      publishState(
        state = updated,
        fishList = current.fishList,
        ownedItems = current.ownedItems,
        placedDecor = current.placedDecor,
        wallNow = System.currentTimeMillis(),
        clockMovedBack = current.clockMovedBack,
      )
      audioManager.playSfx(TankAudioManager.Sfx.BUBBLE)
      emitItemEquipReactions(current.fishList, updated, current.ownedItems, itemId)
      val name = GameConfig.findShopItem(itemId)?.name ?: "item"
      showMessage("Equipped $name")
    }
  }

  fun toggleDecorPlaced(instanceId: Long) {
    viewModelScope.launch {
      val current = _uiState.value
      val target = current.placedDecor.firstOrNull { it.id == instanceId } ?: return@launch
      val newPlaced = !target.isPlaced
      if (newPlaced) {
        val cat = runCatching { GameConfig.ShopCategory.valueOf(target.category) }.getOrNull() ?: return@launch
        val limit = GameConfig.maxDecorOwned(cat)
        val alreadyPlaced = current.placedDecor.count { it.category == target.category && it.isPlaced }
        if (alreadyPlaced >= limit) {
          showMessage("Remove one placed ${cat.label.lowercase()} first (max $limit).")
          return@launch
        }
      }
      repository.updatePlacedDecorPlaced(instanceId, newPlaced)
      val updatedList = current.placedDecor.map { if (it.id == instanceId) it.copy(isPlaced = newPlaced) else it }
      publishState(
        state = current.playerState,
        fishList = current.fishList,
        ownedItems = current.ownedItems,
        placedDecor = updatedList,
        wallNow = System.currentTimeMillis(),
        clockMovedBack = current.clockMovedBack,
      )
      audioManager.playSfx(TankAudioManager.Sfx.BUBBLE)
      if (newPlaced) {
        emitItemEquipReactions(current.fishList, current.playerState, current.ownedItems, target.itemId)
      }
    }
  }

  fun sellShopItem(itemId: String) {
    viewModelScope.launch {
      val current = _uiState.value
      val shopItem = GameConfig.findShopItem(itemId)
      val allowEarlySell = shopItem != null && ShopEngine.isSingleOwnedCategory(shopItem.category)
      if (!allowEarlySell && !MarketEngine.isMarketUnlocked(current.playerState)) {
        showMessage("Market unlocks at Level ${GameConfig.MARKET_UNLOCK_LEVEL}")
        return@launch
      }
      val res = ShopEngine.sellNonDecorItem(current.playerState, current.ownedItems, itemId)
      if (!res.success) {
        showMessage(res.message)
        return@launch
      }
      repository.deleteOwnedItem(itemId)
      repository.savePlayerState(res.updatedState)
      val updatedOwned = current.ownedItems.toMutableMap().apply { remove(itemId) }
      // Clamp happiness if max happiness dropped after selling an item
      val newMax = CareEngine.maxHappinessForState(res.updatedState, updatedOwned, current.placedDecor)
      val clampedState = if (res.updatedState.happiness > newMax) {
        res.updatedState.copy(happiness = newMax).also { repository.savePlayerState(it) }
      } else {
        res.updatedState
      }
      publishState(
        state = clampedState,
        fishList = current.fishList,
        ownedItems = updatedOwned,
        placedDecor = current.placedDecor,
        wallNow = System.currentTimeMillis(),
        clockMovedBack = current.clockMovedBack,
      )
      audioManager.playSfx(TankAudioManager.Sfx.COIN)
      emitFloatingReward(coins = res.refundCoins, xp = 0, label = "Sold")
      showMessage(res.message)
    }
  }

  fun sellDecorItem(instanceId: Long) {
    viewModelScope.launch {
      val current = _uiState.value
      if (!MarketEngine.isMarketUnlocked(current.playerState)) {
        showMessage("Market unlocks at Level ${GameConfig.MARKET_UNLOCK_LEVEL}")
        return@launch
      }
      val target = current.placedDecor.firstOrNull { it.id == instanceId } ?: return@launch
      val res = ShopEngine.sellDecorInstance(current.playerState, target)
      if (!res.success) {
        showMessage(res.message)
        return@launch
      }
      repository.deletePlacedDecor(instanceId)
      val updatedDecor = current.placedDecor.filterNot { it.id == instanceId }
      val newMax = CareEngine.maxHappinessForState(res.updatedState, current.ownedItems, updatedDecor)
      val clampedState = if (res.updatedState.happiness > newMax) {
        res.updatedState.copy(happiness = newMax)
      } else {
        res.updatedState
      }
      repository.savePlayerState(clampedState)
      publishState(
        state = clampedState,
        fishList = current.fishList,
        ownedItems = current.ownedItems,
        placedDecor = updatedDecor,
        wallNow = System.currentTimeMillis(),
        clockMovedBack = current.clockMovedBack,
      )
      audioManager.playSfx(TankAudioManager.Sfx.COIN)
      emitFloatingReward(coins = res.refundCoins, xp = 0, label = "Sold")
      showMessage(res.message)
    }
  }

  private fun emitItemEquipReactions(
    fishList: List<FishEntity>,
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    itemId: String,
  ) {
    val item = GameConfig.findShopItem(itemId) ?: return
    val reactions = when {
      item.isDecor -> PersonalityEngine.reactionsForDecor(fishList, itemId)
      item.category == GameConfig.ShopCategory.LIGHT && ShopEngine.isLightEffectivelyOn(state, ownedItems) ->
        PersonalityEngine.reactionsForLight(fishList, itemId, true)
      else -> emptyMap()
    }
    if (reactions.isNotEmpty()) {
      _tankEffects.tryEmit(TankEffectEvent.FishReactions(effectSeq++, reactions))
    }
  }

  private fun playReactionSound(reactions: Collection<FishReaction>) {
    when {
      reactions.any { it == FishReaction.LOVE } -> audioManager.playSfx(TankAudioManager.Sfx.HEART)
      reactions.any { it == FishReaction.GRUMPY } -> audioManager.playSfx(TankAudioManager.Sfx.GRUMPY)
    }
  }

  fun updateDecorPosition(instanceId: Long, newPosX: Float) {
    val clamped = newPosX.coerceIn(GameConfig.DECOR_MIN_X, GameConfig.DECOR_MAX_X)
    _uiState.update { current ->
      val updatedList = current.placedDecor.map { if (it.id == instanceId) it.copy(posX = clamped) else it }
      current.copy(placedDecor = updatedList)
    }
    viewModelScope.launch {
      repository.updatePlacedDecorPosition(instanceId, clamped)
    }
  }

  fun updateOxygenPosition(newPosX: Float) {
    val clamped = newPosX.coerceIn(GameConfig.OXYGEN_MIN_X, GameConfig.OXYGEN_MAX_X)
    _uiState.update { current ->
      current.copy(playerState = current.playerState.copy(oxygenPosX = clamped))
    }
    viewModelScope.launch {
      repository.updateOxygenPosition(clamped)
    }
  }

  // ---- Phase 3B: Buy Fish, Market Release, Lucky Poop ----

  fun buyNewFish(speciesId: String, colorVariant: Int, fishNameRaw: String) {
    viewModelScope.launch {
      val current = _uiState.value
      val effectiveNow = CareEngine.effectiveNowMs(current.playerState, System.currentTimeMillis())
      val spawnX = 76f + Random.nextFloat() * (GameConfig.BASE_WIDTH - 152f)
      val spawnY = GameConfig.TANK_WATER_TOP_Y + 48f + Random.nextFloat() * (GameConfig.TANK_FLOOR_Y - GameConfig.TANK_WATER_TOP_Y - 106f)
      val res = MarketEngine.buyFish(
        state = current.playerState,
        ownedItems = current.ownedItems,
        fishCount = current.fishList.size,
        speciesId = speciesId,
        colorVariant = colorVariant,
        fishNameRaw = fishNameRaw,
        effectiveNowMs = effectiveNow,
        spawnPosX = spawnX,
        spawnPosY = spawnY,
        placedDecor = current.placedDecor,
      )
      if (!res.success || res.newFish == null) {
        showMessage(res.message)
        return@launch
      }
      repository.savePlayerState(res.updatedState)
      repository.insertFish(res.newFish)
      val updatedFish = repository.getFishList()
      publishState(res.updatedState, updatedFish, current.ownedItems, current.placedDecor, System.currentTimeMillis(), current.clockMovedBack)
      audioManager.playSfx(TankAudioManager.Sfx.BUY)
      showMessage(res.message)
    }
  }

  fun releaseFish(fishId: Long) {
    viewModelScope.launch {
      val current = _uiState.value
      val fish = current.fishList.firstOrNull { it.id == fishId } ?: return@launch
      val wallNow = System.currentTimeMillis()
      val effectiveNow = CareEngine.effectiveNowMs(current.playerState, wallNow)
      val res = MarketEngine.releaseFish(current.playerState, current.fishList, fish, effectiveNow)
      if (!res.success) {
        showMessage(res.message)
        return@launch
      }
      repository.deleteFish(fish.id)
      repository.savePlayerState(res.updatedState)
      val updatedFish = repository.getFishList()
      publishState(res.updatedState, updatedFish, current.ownedItems, current.placedDecor, wallNow, current.clockMovedBack)
      audioManager.playSfx(TankAudioManager.Sfx.COIN)
      emitFloatingReward(coins = res.coinsEarned, xp = 0, label = "Market")
      showMessage(res.message)
    }
  }

  fun collectLuckyPoop(poopId: Long) {
    viewModelScope.launch {
      val current = _uiState.value
      if (current.playerState.allFishDead) return@launch
      val poop = current.luckyPoops.firstOrNull { it.id == poopId } ?: return@launch
      val wallNow = System.currentTimeMillis()
      val effectiveNow = CareEngine.effectiveNowMs(current.playerState, wallNow)
      val updatedState = LuckyPoopEngine.collectPoop(current.playerState, poop, effectiveNow)
      repository.savePlayerState(updatedState)
      _uiState.update { it.copy(luckyPoops = it.luckyPoops.filterNot { p -> p.id == poopId }) }
      publishState(updatedState, current.fishList, current.ownedItems, current.placedDecor, wallNow, current.clockMovedBack)
      _tankEffects.tryEmit(TankEffectEvent.CleanSparkles(effectSeq++))
      audioManager.playSfx(TankAudioManager.Sfx.COIN)
      emitFloatingReward(coins = poop.coins, xp = 0, label = "Lucky Poop")
      showMessage(getApplication<Application>().getString(R.string.toast_lucky_poop, poop.coins))
    }
  }

  // ---- Dialogs & Settings ----

  fun dismissLevelUpDialog() {
    _uiState.update { it.copy(pendingLevelUp = null) }
  }

  fun openFishDialog(fish: FishEntity) {
    _uiState.update { it.copy(selectedFishForDialog = fish) }
  }

  fun closeFishDialog() {
    _uiState.update { it.copy(selectedFishForDialog = null) }
  }

  fun openSettings() {
    _uiState.update { it.copy(isSettingsOpen = true) }
  }

  fun closeSettings() {
    _uiState.update { it.copy(isSettingsOpen = false) }
  }

  fun openPhotoMode() {
    _uiState.update {
      it.copy(
        isPhotoMode = true,
        selectedFishForDialog = null,
        statusMessage = null,
        isGuideVisible = false,
      )
    }
  }

  fun closePhotoMode() {
    _uiState.update { it.copy(isPhotoMode = false) }
  }

  fun openGames() {
    _uiState.update { it.copy(isGamesOpen = true, selectedFishForDialog = null) }
  }

  fun closeGames() {
    _uiState.update { it.copy(isGamesOpen = false) }
  }

  fun onFactBottleTapped() {
    val current = _uiState.value
    if (current.activeFactBottle == null) return
    val unlocked = FishFacts.parseUnlockedIds(current.playerState.unlockedFactIdsCsv)
    val chosen = FishFacts.pickNextFact(unlocked)
    val isNew = chosen.speciesId !in unlocked
    val newUnlocked = unlocked + chosen.speciesId
    val updatedState = if (isNew) {
      current.playerState.copy(unlockedFactIdsCsv = FishFacts.encodeUnlockedIds(newUnlocked))
    } else {
      current.playerState
    }
    _uiState.update {
      it.copy(
        activeFactBottle = null,
        activeFactPopup = chosen,
        activeFactWasNew = isNew,
        unlockedFactIds = newUnlocked,
        playerState = updatedState,
      )
    }
    audioManager.playSfx(TankAudioManager.Sfx.BUBBLE)
    if (isNew) {
      viewModelScope.launch {
        repository.savePlayerState(updatedState)
      }
    }
  }

  fun onFactBottleExpired() {
    _uiState.update { it.copy(activeFactBottle = null) }
  }

  fun dismissFactPopup() {
    _uiState.update { it.copy(activeFactPopup = null, activeFactWasNew = false) }
  }

  fun awardMiniGameCoins(
    requestedCoins: Int,
    onResult: (MiniGameEngine.MiniGameRewardResult) -> Unit = {},
  ) {
    viewModelScope.launch {
      val current = _uiState.value
      val wallNow = System.currentTimeMillis()
      val effectiveNow = CareEngine.effectiveNowMs(current.playerState, wallNow)
      val result = MiniGameEngine.grantCoins(
        state = current.playerState,
        requestedCoins = requestedCoins,
        effectiveNowMs = effectiveNow,
        clockMovedBack = current.clockMovedBack,
      )
      if (result.updatedState != current.playerState) {
        repository.savePlayerState(result.updatedState)
      }
      publishState(
        state = result.updatedState,
        fishList = current.fishList,
        ownedItems = current.ownedItems,
        placedDecor = current.placedDecor,
        wallNow = wallNow,
        clockMovedBack = current.clockMovedBack,
      )
      if (result.grantedCoins > 0) {
        audioManager.playSfx(TankAudioManager.Sfx.COIN)
      }
      onResult(result)
    }
  }

  fun playSfx(sfx: TankAudioManager.Sfx) {
    audioManager.playSfx(sfx)
  }

  fun startNewGame() {
    viewModelScope.launch {
      val app = getApplication<Application>()
      ReminderScheduler.cancel(app)
      ReminderScheduler.cancelAllNotifications(app)
      repository.resetAllData()
      messageSeq = 1L
      effectSeq = 1L
      rewardSeq = 1L
      poopSeq = 1L
      bottleSeq = 1L
      waterTapTimestamps.clear()
      xpBarTapTimestamps.clear()
      fishPicTapTimestamps.clear()
      aboutTapTimestamps.clear()
      _uiState.value = GameUiState(
        isLoaded = true,
        playerState = PlayerStateEntity(),
        effectiveNowMs = System.currentTimeMillis(),
      )
    }
  }

  fun setShowFishLabels(show: Boolean) {
    viewModelScope.launch {
      val current = _uiState.value
      val updated = current.playerState.copy(showFishLabels = show)
      repository.savePlayerState(updated)
      publishState(updated, current.fishList, current.ownedItems, current.placedDecor, System.currentTimeMillis(), current.clockMovedBack)
    }
  }

  fun setMusicEnabled(enabled: Boolean) {
    viewModelScope.launch {
      val current = _uiState.value
      val updated = current.playerState.copy(musicEnabled = enabled)
      repository.savePlayerState(updated)
      publishState(updated, current.fishList, current.ownedItems, current.placedDecor, System.currentTimeMillis(), current.clockMovedBack)
    }
  }

  fun setSoundEnabled(enabled: Boolean) {
    viewModelScope.launch {
      val current = _uiState.value
      val updated = current.playerState.copy(soundEnabled = enabled)
      repository.savePlayerState(updated)
      publishState(updated, current.fishList, current.ownedItems, current.placedDecor, System.currentTimeMillis(), current.clockMovedBack)
      if (enabled) audioManager.playSfx(TankAudioManager.Sfx.BUBBLE)
    }
  }

  // ---- Phase 4: First-Time Guide & Daily Reminder ----

  fun advanceGuide() {
    val current = _uiState.value
    if (current.guideStep + 1 < GameConfig.GUIDE_STEP_COUNT) {
      _uiState.update { it.copy(guideStep = it.guideStep + 1) }
    } else {
      completeGuide()
    }
  }

  fun previousGuideStep() {
    _uiState.update { current ->
      if (current.guideStep > 0) current.copy(guideStep = current.guideStep - 1) else current
    }
  }

  fun completeGuide() {
    _uiState.update { it.copy(isGuideVisible = false, guideStep = 0) }
    viewModelScope.launch {
      val current = _uiState.value
      if (!current.playerState.guideCompleted) {
        val updated = current.playerState.copy(guideCompleted = true)
        repository.savePlayerState(updated)
        publishState(updated, current.fishList, current.ownedItems, current.placedDecor, System.currentTimeMillis(), current.clockMovedBack)
      }
    }
  }

  fun replayGuide() {
    _uiState.update { it.copy(isSettingsOpen = false, isShopOpen = false, isGuideVisible = true, guideStep = 0) }
  }

  fun consumeNotificationPermissionRequest() {
    _uiState.update { it.copy(shouldRequestNotificationPermission = false) }
  }

  fun onNotificationPermissionResult(granted: Boolean) {
    viewModelScope.launch {
      val current = _uiState.value
      val app = getApplication<Application>()
      if (granted) {
        val updated = current.playerState.copy(
          notificationPermissionAsked = true,
          reminderEnabled = true,
        )
        repository.savePlayerState(updated)
        publishState(updated, current.fishList, current.ownedItems, current.placedDecor, System.currentTimeMillis(), current.clockMovedBack)
        ReminderScheduler.scheduleNext(app, updated.reminderHour, updated.reminderMinute)
        val timeText = ReminderEngine.formatReminderTime(updated.reminderHour, updated.reminderMinute)
        showMessage(app.getString(R.string.toast_reminder_enabled, timeText))
      } else {
        val updated = current.playerState.copy(
          notificationPermissionAsked = true,
          reminderEnabled = false,
        )
        repository.savePlayerState(updated)
        ReminderScheduler.cancel(app)
        publishState(updated, current.fishList, current.ownedItems, current.placedDecor, System.currentTimeMillis(), current.clockMovedBack)
        showMessage(app.getString(R.string.toast_notifications_denied))
      }
    }
  }

  fun setReminderEnabled(enabled: Boolean) {
    viewModelScope.launch {
      val current = _uiState.value
      val app = getApplication<Application>()
      val updated = current.playerState.copy(
        reminderEnabled = enabled,
        notificationPermissionAsked = true,
      )
      repository.savePlayerState(updated)
      publishState(updated, current.fishList, current.ownedItems, current.placedDecor, System.currentTimeMillis(), current.clockMovedBack)
      if (enabled) {
        ReminderScheduler.scheduleNext(app, updated.reminderHour, updated.reminderMinute)
        val timeText = ReminderEngine.formatReminderTime(updated.reminderHour, updated.reminderMinute)
        showMessage(app.getString(R.string.toast_reminder_enabled, timeText))
      } else {
        ReminderScheduler.cancel(app)
        showMessage(app.getString(R.string.toast_reminder_disabled))
      }
    }
  }

  fun setReminderTime(hour: Int, minute: Int) {
    viewModelScope.launch {
      val current = _uiState.value
      val app = getApplication<Application>()
      val safeHour = hour.coerceIn(0, 23)
      val safeMinute = minute.coerceIn(0, 59)
      val updated = current.playerState.copy(
        reminderHour = safeHour,
        reminderMinute = safeMinute,
      )
      repository.savePlayerState(updated)
      publishState(updated, current.fishList, current.ownedItems, current.placedDecor, System.currentTimeMillis(), current.clockMovedBack)
      if (updated.reminderEnabled) {
        ReminderScheduler.scheduleNext(app, safeHour, safeMinute)
        val timeText = ReminderEngine.formatReminderTime(safeHour, safeMinute)
        showMessage(app.getString(R.string.toast_reminder_enabled, timeText))
      }
    }
  }

  fun clearMessage() {
    _uiState.update { it.copy(statusMessage = null) }
  }

  private fun emitFloatingReward(coins: Int, xp: Int, label: String? = null) {
    if (coins <= 0 && xp <= 0) return
    _floatingRewards.tryEmit(FloatingRewardEvent(rewardSeq++, coins, xp, label))
  }

  private fun mergeLevelUps(
    existing: ProgressionEngine.LevelUpInfo?,
    incoming: ProgressionEngine.LevelUpInfo?,
  ): ProgressionEngine.LevelUpInfo? {
    if (incoming == null) return existing
    if (existing == null) return incoming
    return ProgressionEngine.LevelUpInfo(
      previousLevel = existing.previousLevel,
      newLevel = maxOf(existing.newLevel, incoming.newLevel),
      coinsRewarded = existing.coinsRewarded + incoming.coinsRewarded,
      unlocks = (existing.unlocks + incoming.unlocks).distinct(),
    )
  }

  private fun showMessage(message: String) {
    _uiState.update { it.copy(statusMessage = message, statusMessageId = messageSeq++) }
  }
}
