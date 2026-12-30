package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GameViewModel
import com.example.game.ReminderScheduler
import com.example.game.sprites.SpriteDecoder
import com.example.ui.FishInfoDialog
import com.example.ui.GamesScreen
import com.example.ui.GrowthPopupDialog
import com.example.ui.ImmersiveMode
import com.example.ui.LevelUpDialog
import com.example.ui.ReplacementFishPickerScreen
import com.example.ui.SettingsScreen
import com.example.ui.ShopScreen
import com.example.ui.StarterFlowScreen
import com.example.ui.TankScreen
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.KeepFishingTheme

class MainActivity : ComponentActivity() {
  private val viewModel: GameViewModel by viewModels()
  private var detachKeyboardListener: (() -> Unit)? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    SpriteDecoder.init(this)
    enableEdgeToEdge()
    ImmersiveMode.applyToWindow(window)
    detachKeyboardListener = ImmersiveMode.attachKeyboardRehideListener(window)
    ReminderScheduler.ensureChannel(this)

    setContent {
      KeepFishingTheme {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val lifecycleOwner = LocalLifecycleOwner.current
        val context = LocalContext.current

        var notificationsAllowed by remember {
          mutableStateOf(ReminderScheduler.hasNotificationPermission(context))
        }

        val notificationPermissionLauncher = rememberLauncherForActivityResult(
          contract = ActivityResultContracts.RequestPermission(),
        ) { granted ->
          notificationsAllowed = granted && ReminderScheduler.hasNotificationPermission(context)
          viewModel.onNotificationPermissionResult(granted = granted)
        }

        // Ask for notification permission after the very first feeding (never at first launch)
        LaunchedEffect(uiState.shouldRequestNotificationPermission) {
          if (uiState.shouldRequestNotificationPermission) {
            viewModel.consumeNotificationPermissionRequest()
            if (ReminderScheduler.hasNotificationPermission(context)) {
              notificationsAllowed = true
              viewModel.onNotificationPermissionResult(granted = true)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
              viewModel.onNotificationPermissionResult(granted = false)
            }
          }
        }

        // Recompute real-time care and notification permission state when resuming
        DisposableEffect(lifecycleOwner) {
          val observer = LifecycleEventObserver { _, event ->
            when (event) {
              Lifecycle.Event.ON_RESUME -> {
                notificationsAllowed = ReminderScheduler.hasNotificationPermission(context)
                viewModel.setAppForeground(true)
                viewModel.refreshCare()
              }
              Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> viewModel.setAppForeground(false)
              else -> Unit
            }
          }
          lifecycleOwner.lifecycle.addObserver(observer)
          onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        when {
          !uiState.isLoaded -> {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(AbyssDeep),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator(color = AquaPrimary)
            }
          }

          !uiState.playerState.onboardingComplete -> {
            StarterFlowScreen(
              onComplete = { playerName, speciesId, colorVariant, fishName ->
                viewModel.completeStarterSetup(playerName, speciesId, colorVariant, fishName)
              },
            )
          }

          uiState.isChoosingReplacementFish -> {
            ReplacementFishPickerScreen(
              playerName = uiState.playerState.playerName,
              onConfirmFish = { speciesId, colorVariant, name ->
                viewModel.completeReplacementFish(speciesId, colorVariant, name)
              },
            )
          }

          uiState.isShopOpen -> {
            ShopScreen(
              uiState = uiState,
              onSelectTab = { viewModel.selectShopTab(it) },
              onBuy = { viewModel.buyShopItem(it) },
              onUpgrade = { viewModel.upgradeShopItem(it) },
              onEquip = { viewModel.equipShopItem(it) },
              onPreview = { viewModel.startPreview(it) },
              onBuyNewFish = { speciesId, colorVariant, name -> viewModel.buyNewFish(speciesId, colorVariant, name) },
              onReleaseFish = { fishId -> viewModel.releaseFish(fishId) },
              onToggleDecorPlaced = { instanceId -> viewModel.toggleDecorPlaced(instanceId) },
              onSellItem = { itemId -> viewModel.sellShopItem(itemId) },
              onSellDecor = { instanceId -> viewModel.sellDecorItem(instanceId) },
              onSetFishMarketMode = { viewModel.setShopFishMarketMode(it) },
              onSetMarketItemsTab = { viewModel.setShopMarketItemsTab(it) },
              onOpenMarketItems = { viewModel.openMarketItems() },
              onBack = { viewModel.closeShop() },
            )
          }

          uiState.isGamesOpen -> {
            GamesScreen(
              uiState = uiState,
              onAwardCoins = { coins, cb -> viewModel.awardMiniGameCoins(coins, cb) },
              onPlaySfx = { sfx -> viewModel.playSfx(sfx) },
              onBack = { viewModel.closeGames() },
            )
          }

          uiState.isSettingsOpen -> {
            SettingsScreen(
              playerState = uiState.playerState,
              notificationsAllowed = notificationsAllowed,
              onToggleFishLabels = { viewModel.setShowFishLabels(it) },
              onToggleMusic = { viewModel.setMusicEnabled(it) },
              onToggleSound = { viewModel.setSoundEnabled(it) },
              onToggleReminder = { enabled ->
                if (enabled && !ReminderScheduler.hasNotificationPermission(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                  viewModel.setReminderEnabled(enabled)
                }
              },
              onChangeReminderTime = { hour, minute -> viewModel.setReminderTime(hour, minute) },
              onReplayGuide = { viewModel.replayGuide() },
              onNewGame = { viewModel.startNewGame() },
              onAboutPanelTapped = { viewModel.onAboutPanelTapped() },
              statusMessage = uiState.statusMessage,
              onDismissMessage = { viewModel.clearMessage() },
              onBack = { viewModel.closeSettings() },
            )
          }

          else -> {
            TankScreen(
              uiState = uiState,
              tankEffects = viewModel.tankEffects,
              floatingRewardsFlow = viewModel.floatingRewards,
              onFeedClick = { viewModel.onFeedClick() },
              onCleanClick = { viewModel.onCleanClick() },
              onCheckClick = { viewModel.onCheckClick() },
              onOpenShop = { viewModel.openShop() },
              onToggleLight = { viewModel.onToggleLight() },
              onGuideNext = { viewModel.advanceGuide() },
              onGuideBack = { viewModel.previousGuideStep() },
              onGuideSkip = { viewModel.completeGuide() },
              onOpenSettings = { viewModel.openSettings() },
              onOpenCamera = { viewModel.openPhotoMode() },
              onCloseCamera = { viewModel.closePhotoMode() },
              onOpenGames = { viewModel.openGames() },
              onFactBottleTapped = { viewModel.onFactBottleTapped() },
              onFactBottleExpired = { viewModel.onFactBottleExpired() },
              onDismissFactPopup = { viewModel.dismissFactPopup() },
              onFishTapped = { viewModel.openFishDialog(it) },
              onWaterTapped = { viewModel.onWaterTapped() },
              onXpBarTapped = { viewModel.onXpBarTapped() },
              onCollectPoop = { viewModel.collectLuckyPoop(it) },
              onDecorDragged = { id, x -> viewModel.updateDecorPosition(id, x) },
              onOxygenDragged = { x -> viewModel.updateOxygenPosition(x) },
              onExitPreview = { viewModel.exitPreview() },
              onBuyPreviewed = { viewModel.buyShopItem(it) },
              onOpenMarketItems = { viewModel.openMarketItems() },
              onSayGoodbye = { viewModel.onSayGoodbye() },
              onDismissSickDeathSummary = { viewModel.dismissSickDeathSummary() },
              onDismissMessage = { viewModel.clearMessage() },
            )

            uiState.selectedFishForDialog?.let { fish ->
              FishInfoDialog(
                fish = fish,
                playerState = uiState.playerState,
                ownedItems = uiState.ownedItems,
                effectiveNowMs = uiState.effectiveNowMs,
                onFishPictureTapped = { viewModel.onFishPictureTapped() },
                onDismiss = { viewModel.closeFishDialog() },
                placedDecor = uiState.placedDecor,
              )
            }

            uiState.pendingLevelUp?.let { info ->
              LevelUpDialog(
                playerName = uiState.playerState.playerName,
                info = info,
                onDismiss = { viewModel.dismissLevelUpDialog() },
              )
            }

            uiState.pendingGrowths.firstOrNull()?.let { event ->
              if (uiState.pendingLevelUp == null && !uiState.playerState.allFishDead) {
                GrowthPopupDialog(
                  event = event,
                  onDismiss = { viewModel.dismissGrowthDialog() },
                )
              }
            }
          }
        }
      }
    }
  }

  override fun onResume() {
    super.onResume()
    ImmersiveMode.applyToWindow(window)
  }

  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    if (hasFocus) {
      ImmersiveMode.applyToWindow(window)
    }
  }

  override fun onDestroy() {
    detachKeyboardListener?.invoke()
    detachKeyboardListener = null
    super.onDestroy()
  }
}
