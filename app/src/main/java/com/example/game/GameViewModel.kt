package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.game.data.FishEntity
import com.example.game.data.GameRepository
import com.example.game.data.KeepFishingDatabase
import com.example.game.data.OwnedItemEntity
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

data class GameUiState(
  val isLoaded: Boolean = false,
  val playerState: PlayerStateEntity = PlayerStateEntity(),
  val fishList: List<FishEntity> = emptyList(),
  val ownedItems: Map<String, OwnedItemEntity> = emptyMap(),
  val luckyPoops: List<LuckyPoopItem> = emptyList(),
  val luckyPoopCountToday: Int = 0,
  val maxHappiness: Double = GameConfig.BASE_MAX_HAPPINESS,
  val fishMoods: Map<Long, Double> = emptyMap(),
  val averageMood: Double = GameConfig.INITIAL_HAPPINESS,
  val isSick: Boolean = false,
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
  val isChoosingReplacementFish: Boolean = false,
  val selectedFishForDialog: FishEntity? = null,
  val isSettingsOpen: Boolean = false,
  val isShopOpen: Boolean = false,
  val activeShopTab: GameConfig.ShopTab = GameConfig.ShopTab.FISH,
  val previewItemId: String? = null,
  val isGuideVisible: Boolean = false,
  val guideStep: Int = 0,
  val shouldRequestNotificationPermission: Boolean = false,
  val statusMessage: String? = null,
  val statusMessageId: Long = 0L,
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
  private var isAppForeground = true
  private val audioManager = TankAudioManager()
  private val waterTapTimestamps = ArrayDeque<Long>()
  private val xpBarTapTimestamps = ArrayDeque<Long>()

  override fun onCleared() {
    audioManager.release()
    super.onCleared()
  }

  init {
    viewModelScope.launch {
      val initialState = repository.getPlayerState()
      val initialFish = repository.getFishList()
      val initialOwned = repository.getOwnedItems().associateBy { it.itemId }
      if (initialState == null || !initialState.onboardingComplete) {
        _uiState.update {
          it.copy(
            isLoaded = true,
            playerState = initialState ?: PlayerStateEntity(),
            fishList = initialFish,
            ownedItems = initialOwned,
            effectiveNowMs = System.currentTimeMillis(),
          )
        }
      } else {
        applyAndPublishTick(initialState, initialFish, initialOwned, checkDailyLogin = true, recordOpened = true)
        if (!initialState.guideCompleted) {
          _uiState.update { it.copy(isGuideVisible = true, guideStep = 0) }
        }
        if (initialState.reminderEnabled) {
          ReminderScheduler.scheduleNext(getApplication(), initialState.reminderHour, initialState.reminderMinute)
        }
      }
      startCareTicker()
      startLuckyPoopTicker()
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
          publishState(updated, fresh.fishList, fresh.ownedItems, now, fresh.clockMovedBack)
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

  private fun startCareTicker() {
    viewModelScope.launch {
      while (true) {
        delay(15_000L)
        if (!isAppForeground) continue
        refreshCare()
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
        if (current.isShopOpen || current.isSettingsOpen || current.previewItemId != null) continue

        val activeNatural = current.luckyPoops.count { !it.isDebugSpawned }
        val allowed = LuckyPoopEngine.canSpawnNaturallyForFish(
          state = current.playerState,
          ownedItems = current.ownedItems,
          fishList = current.fishList,
          effectiveNowMs = current.effectiveNowMs,
          activeNaturalPoopCount = activeNatural,
          clockMovedBack = current.clockMovedBack,
        )
        if (allowed && current.luckyPoops.size < 2 && Random.nextDouble() < GameConfig.LUCKY_POOP_SPAWN_CHANCE) {
          val happyFish = LuckyPoopEngine.eligibleHappyFish(current.playerState, current.ownedItems, current.fishList)
          val chosen = happyFish.randomOrNull()
          spawnPoopInternal(
            state = current.playerState,
            ownedItems = current.ownedItems,
            sourceFish = chosen,
          )
        }
      }
    }
  }

  private fun spawnPoopInternal(
    state: PlayerStateEntity,
    ownedItems: Map<String, OwnedItemEntity>,
    sourceFish: FishEntity? = null,
  ) {
    val coins = LuckyPoopEngine.rollCoins(state, ownedItems)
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
      applyAndPublishTick(current.playerState, current.fishList, current.ownedItems, checkDailyLogin = true, recordOpened = true)
    }
  }

  private suspend fun applyAndPublishTick(
    state: PlayerStateEntity,
    fishList: List<FishEntity>,
    ownedItems: Map<String, OwnedItemEntity>,
    persist: Boolean = true,
    checkDailyLogin: Boolean = false,
    recordOpened: Boolean = false,
  ) {
    val wallNow = System.currentTimeMillis()
    val result = CareEngine.tick(state, wallNow, ownedItems = ownedItems)
    // Run 72-hour neglect check BEFORE overwriting lastOpenedEpochMs with wallNow.
    var updated = CareEngine.applyNeglectCheck(
      state = result.updatedState,
      fishList = fishList,
      wallNowMs = wallNow,
      clockMovedBack = result.clockMovedBack,
    )
    if (recordOpened && !updated.allFishDead) {
      updated = ReminderEngine.recordAppOpened(updated, wallNow)
      if (fishList.isNotEmpty()) {
        ReminderScheduler.scheduleNeglectWarnings(getApplication(), wallNow, wallNow)
      }
    } else if (updated.allFishDead) {
      ReminderScheduler.cancelNeglectWarnings(getApplication())
    }
    var pendingLevelUp = _uiState.value.pendingLevelUp
    var updatedFishList = fishList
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
      ownedItems = ownedItems,
      wallNow = wallNow,
      clockMovedBack = result.clockMovedBack,
      pendingLevelUp = pendingLevelUp,
      pendingGrowths = allGrowths,
    )
  }

  private fun publishState(
    state: PlayerStateEntity,
    fishList: List<FishEntity>,
    ownedItems: Map<String, OwnedItemEntity>,
    wallNow: Long,
    clockMovedBack: Boolean,
    pendingLevelUp: ProgressionEngine.LevelUpInfo? = _uiState.value.pendingLevelUp,
    pendingGrowths: List<GrowthPopupEvent> = _uiState.value.pendingGrowths,
  ) {
    val effectiveNow = CareEngine.effectiveNowMs(state, wallNow)
    val maxHappy = CareEngine.maxHappinessForState(state, ownedItems)
    val moods = PersonalityEngine.moodsByFishId(state, ownedItems, fishList)
    val avgMood = PersonalityEngine.averageMood(state, ownedItems, fishList)
    val selectedId = _uiState.value.selectedFishForDialog?.id
    val updatedSelected = selectedId?.let { id -> fishList.firstOrNull { it.id == id } }

    audioManager.configure(musicOn = state.musicEnabled, soundOn = state.soundEnabled)

    _uiState.update {
      it.copy(
        isLoaded = true,
        playerState = state,
        fishList = fishList,
        ownedItems = ownedItems,
        maxHappiness = maxHappy,
        fishMoods = moods,
        averageMood = avgMood,
        isSick = if (fishList.isNotEmpty()) moods.values.all { m -> m < GameConfig.SICK_HAPPINESS_THRESHOLD } else state.happiness < GameConfig.SICK_HAPPINESS_THRESHOLD,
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
        selectedFishForDialog = updatedSelected,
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
      applyAndPublishTick(baseState, fishList, emptyMap(), persist = true, checkDailyLogin = true, recordOpened = true)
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
      publishState(updatedState, fishList, current.ownedItems, wallNow, clockMovedBack = false)
    }
  }

  fun dismissGrowthDialog() {
    _uiState.update { current ->
      current.copy(pendingGrowths = if (current.pendingGrowths.size > 1) current.pendingGrowths.drop(1) else emptyList())
    }
  }

  fun onFeedClick() {
    viewModelScope.launch {
      val wallNow = System.currentTimeMillis()
      val current = _uiState.value
      if (current.playerState.allFishDead || current.fishList.isEmpty()) return@launch
      val ticked = CareEngine.tick(current.playerState, wallNow, ownedItems = current.ownedItems)
      val outcome = CareEngine.feed(
        state = ticked.updatedState,
        wallNowMs = wallNow,
        clockMovedBack = ticked.clockMovedBack,
        ownedItems = current.ownedItems,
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
      repository.savePlayerState(stateWithFeedFlag)
      val mergedLevel = mergeLevelUps(current.pendingLevelUp, outcome.levelUp)
      publishState(stateWithFeedFlag, current.fishList, updatedOwned, wallNow, ticked.clockMovedBack, mergedLevel)
      _tankEffects.tryEmit(TankEffectEvent.Pellets(effectSeq++, outcome.usedFoodId))
      audioManager.playSfx(TankAudioManager.Sfx.FEED)
      if (outcome.levelUp != null) audioManager.playSfx(TankAudioManager.Sfx.LEVEL_UP)

      val reactions = PersonalityEngine.reactionsForFood(current.fishList, outcome.usedFoodId)
      if (reactions.isNotEmpty()) {
        _tankEffects.tryEmit(TankEffectEvent.FishReactions(effectSeq++, reactions))
      }

      // Trigger notification permission prompt only after the very first feeding (not first launch)
      if (wasFirstFeed && !current.playerState.notificationPermissionAsked) {
        _uiState.update { it.copy(shouldRequestNotificationPermission = true) }
      }

      if (outcome.boostApplied) {
        emitFloatingReward(outcome.coinsEarned, outcome.xpEarned)
        if (outcome.switchedToPellets) {
          showMessage(getApplication<Application>().getString(R.string.toast_food_ran_out, outcome.usedFoodName))
        } else {
          showMessage(
            getApplication<Application>().getString(
              R.string.toast_fed_reward,
              outcome.coinsEarned,
              outcome.xpEarned,
              outcome.happinessDelta.roundToInt(),
            ),
          )
        }
      } else if (outcome.switchedToPellets) {
        showMessage(getApplication<Application>().getString(R.string.toast_food_ran_out, outcome.usedFoodName))
      } else {
        val waitText = CareEngine.formatShortDuration(outcome.nextAvailableInMs)
        showMessage(getApplication<Application>().getString(R.string.toast_fed_cooldown, waitText))
      }
    }
  }

  fun onCleanClick() {
    viewModelScope.launch {
      val wallNow = System.currentTimeMillis()
      val current = _uiState.value
      if (current.playerState.allFishDead || current.fishList.isEmpty()) return@launch
      val ticked = CareEngine.tick(current.playerState, wallNow, ownedItems = current.ownedItems)
      val outcome = CareEngine.clean(
        state = ticked.updatedState,
        wallNowMs = wallNow,
        clockMovedBack = ticked.clockMovedBack,
        ownedItems = current.ownedItems,
      )
      repository.savePlayerState(outcome.updatedState)
      val mergedLevel = mergeLevelUps(current.pendingLevelUp, outcome.levelUp)
      publishState(outcome.updatedState, current.fishList, current.ownedItems, wallNow, ticked.clockMovedBack, mergedLevel)
      _tankEffects.tryEmit(TankEffectEvent.CleanSparkles(effectSeq++))
      audioManager.playSfx(TankAudioManager.Sfx.CLEAN)
      if (outcome.levelUp != null) audioManager.playSfx(TankAudioManager.Sfx.LEVEL_UP)

      if (outcome.boostApplied) {
        emitFloatingReward(outcome.coinsEarned, outcome.xpEarned)
        showMessage(
          getApplication<Application>().getString(
            R.string.toast_cleaned_reward,
            outcome.coinsEarned,
            outcome.xpEarned,
            outcome.happinessDelta.roundToInt(),
          ),
        )
      } else {
        val waitText = CareEngine.formatShortDuration(outcome.nextAvailableInMs)
        showMessage(getApplication<Application>().getString(R.string.toast_cleaned_no_boost, waitText))
      }
    }
  }

  fun onCheckClick() {
    viewModelScope.launch {
      val wallNow = System.currentTimeMillis()
      val current = _uiState.value
      if (current.playerState.allFishDead || current.fishList.isEmpty()) return@launch
      val ticked = CareEngine.tick(current.playerState, wallNow, ownedItems = current.ownedItems)
      val outcome = CareEngine.check(
        state = ticked.updatedState,
        wallNowMs = wallNow,
        clockMovedBack = ticked.clockMovedBack,
        fishList = current.fishList,
        ownedItems = current.ownedItems,
      )
      repository.savePlayerState(outcome.updatedState)
      val mergedLevel = mergeLevelUps(current.pendingLevelUp, outcome.levelUp)
      publishState(outcome.updatedState, current.fishList, current.ownedItems, wallNow, ticked.clockMovedBack, mergedLevel)
      _tankEffects.tryEmit(TankEffectEvent.CheckHearts(effectSeq++))
      audioManager.playSfx(if (outcome.happyBonusAwarded) TankAudioManager.Sfx.COIN else TankAudioManager.Sfx.HEART)
      if (outcome.levelUp != null) audioManager.playSfx(TankAudioManager.Sfx.LEVEL_UP)

      if (outcome.boostApplied) {
        val label = if (outcome.happyBonusAwarded) {
          getApplication<Application>().getString(R.string.happy_bonus_label)
        } else {
          null
        }
        emitFloatingReward(outcome.coinsEarned, outcome.xpEarned, label = label)
        if (outcome.happyBonusAwarded) {
          showMessage(
            getApplication<Application>().getString(
              R.string.toast_checked_happy_bonus,
              outcome.coinsEarned,
              outcome.xpEarned,
              outcome.happyBonusCoins,
            ),
          )
        } else {
          showMessage(
            getApplication<Application>().getString(
              R.string.toast_checked_reward,
              outcome.coinsEarned,
              outcome.xpEarned,
              outcome.happinessDelta.roundToInt(),
            ),
          )
        }
      } else {
        val waitText = CareEngine.formatShortDuration(outcome.nextAvailableInMs)
        showMessage(getApplication<Application>().getString(R.string.toast_checked_wait_duration, waitText))
      }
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
      publishState(updated, current.fishList, current.ownedItems, System.currentTimeMillis(), current.clockMovedBack)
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

  fun startPreview(itemId: String) {
    _uiState.update { it.copy(isShopOpen = false, previewItemId = itemId) }
  }

  fun exitPreview() {
    _uiState.update { it.copy(previewItemId = null, isShopOpen = true) }
  }

  fun buyShopItem(itemId: String) {
    viewModelScope.launch {
      val current = _uiState.value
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
        wallNow = System.currentTimeMillis(),
        clockMovedBack = current.clockMovedBack,
      )
      audioManager.playSfx(TankAudioManager.Sfx.BUBBLE)
      emitItemEquipReactions(current.fishList, updated, current.ownedItems, itemId)
      val name = GameConfig.findShopItem(itemId)?.name ?: "item"
      showMessage("Equipped $name")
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

  fun updateDecorPosition(itemId: String, newPosX: Float) {
    val clamped = newPosX.coerceIn(GameConfig.DECOR_MIN_X, GameConfig.DECOR_MAX_X)
    _uiState.update { current ->
      val existing = current.ownedItems[itemId] ?: return@update current
      val updatedMap = current.ownedItems.toMutableMap().apply {
        put(itemId, existing.copy(posX = clamped))
      }
      current.copy(ownedItems = updatedMap)
    }
    viewModelScope.launch {
      repository.updateOwnedItemPosition(itemId, clamped)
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
      )
      if (!res.success || res.newFish == null) {
        showMessage(res.message)
        return@launch
      }
      repository.savePlayerState(res.updatedState)
      repository.insertFish(res.newFish)
      val updatedFish = repository.getFishList()
      publishState(res.updatedState, updatedFish, current.ownedItems, System.currentTimeMillis(), current.clockMovedBack)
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
      publishState(res.updatedState, updatedFish, current.ownedItems, wallNow, current.clockMovedBack)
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
      publishState(updatedState, current.fishList, current.ownedItems, wallNow, current.clockMovedBack)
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
      waterTapTimestamps.clear()
      xpBarTapTimestamps.clear()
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
      publishState(updated, current.fishList, current.ownedItems, System.currentTimeMillis(), current.clockMovedBack)
    }
  }

  fun setMusicEnabled(enabled: Boolean) {
    viewModelScope.launch {
      val current = _uiState.value
      val updated = current.playerState.copy(musicEnabled = enabled)
      repository.savePlayerState(updated)
      publishState(updated, current.fishList, current.ownedItems, System.currentTimeMillis(), current.clockMovedBack)
    }
  }

  fun setSoundEnabled(enabled: Boolean) {
    viewModelScope.launch {
      val current = _uiState.value
      val updated = current.playerState.copy(soundEnabled = enabled)
      repository.savePlayerState(updated)
      publishState(updated, current.fishList, current.ownedItems, System.currentTimeMillis(), current.clockMovedBack)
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

  fun completeGuide() {
    _uiState.update { it.copy(isGuideVisible = false, guideStep = 0) }
    viewModelScope.launch {
      val current = _uiState.value
      if (!current.playerState.guideCompleted) {
        val updated = current.playerState.copy(guideCompleted = true)
        repository.savePlayerState(updated)
        publishState(updated, current.fishList, current.ownedItems, System.currentTimeMillis(), current.clockMovedBack)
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
        publishState(updated, current.fishList, current.ownedItems, System.currentTimeMillis(), current.clockMovedBack)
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
        publishState(updated, current.fishList, current.ownedItems, System.currentTimeMillis(), current.clockMovedBack)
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
      publishState(updated, current.fishList, current.ownedItems, System.currentTimeMillis(), current.clockMovedBack)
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
      publishState(updated, current.fishList, current.ownedItems, System.currentTimeMillis(), current.clockMovedBack)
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
