package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.CareEngine
import com.example.game.DayNightEngine
import com.example.ui.art.CoinArt
import com.example.game.FloatingRewardEvent
import com.example.game.GameConfig
import com.example.game.GameUiState
import com.example.game.TankEffectEvent
import com.example.game.data.FishEntity
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.CoralLight
import com.example.ui.theme.CoralMain
import com.example.ui.theme.CreamIconInk
import com.example.ui.theme.DeepTealDark
import com.example.ui.theme.DeepTealPanel
import com.example.ui.theme.DeepTealStroke
import com.example.ui.theme.FredokaFont
import com.example.ui.theme.LiquidCleanliness
import com.example.ui.theme.LiquidCleanlinessTop
import com.example.ui.theme.LiquidFullness
import com.example.ui.theme.LiquidFullnessTop
import com.example.ui.theme.LiquidHappiness
import com.example.ui.theme.LiquidHappinessTop
import com.example.ui.theme.NunitoFont
import com.example.ui.theme.SandCream
import com.example.ui.theme.SandMuted
import com.example.ui.theme.SeafoamCard
import com.example.ui.theme.SeafoamCardMuted
import com.example.ui.theme.SeafoamStroke
import com.example.ui.theme.SeafoamTextDark
import com.example.ui.theme.SeafoamTextMuted
import com.example.ui.theme.ShellOutline
import com.example.ui.theme.SickCoral
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SunnyYellowLight
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private class ActiveFloatingReward(
  val event: FloatingRewardEvent,
  val progress: Animatable<Float, *>,
)

private enum class TankRailTab {
  FEED,
  CLEAN,
  CHECK,
  SHOP,
  LIGHT,
  SETTINGS,
}

@Composable
fun TankScreen(
  uiState: GameUiState,
  tankEffects: SharedFlow<TankEffectEvent>,
  floatingRewardsFlow: SharedFlow<FloatingRewardEvent>,
  onFeedClick: () -> Unit,
  onCleanClick: () -> Unit,
  onCheckClick: () -> Unit,
  onOpenShop: () -> Unit,
  onToggleLight: () -> Unit,
  onGuideNext: () -> Unit,
  onGuideSkip: () -> Unit,
  onOpenSettings: () -> Unit,
  onFishTapped: (FishEntity) -> Unit,
  onWaterTapped: () -> Unit = {},
  onXpBarTapped: () -> Unit = {},
  onCollectPoop: (Long) -> Unit,
  onDecorDragged: (itemId: String, newPosX: Float) -> Unit,
  onExitPreview: () -> Unit,
  onBuyPreviewed: (String) -> Unit,
  onSayGoodbye: () -> Unit = {},
  onDismissMessage: () -> Unit,
) {
  val player = uiState.playerState
  val previewItem = remember(uiState.previewItemId) { GameConfig.findShopItem(uiState.previewItemId) }
  val isPreviewMode = previewItem != null

  BackHandler(enabled = isPreviewMode) { onExitPreview() }

  val loadout = remember(player, uiState.ownedItems, previewItem) {
    val plantId = if (previewItem?.category == GameConfig.ShopCategory.PLANT) previewItem.id else player.equippedPlantId
    val woodId = if (previewItem?.category == GameConfig.ShopCategory.DRIFTWOOD) previewItem.id else player.equippedDriftwoodId
    val rockId = if (previewItem?.category == GameConfig.ShopCategory.ROCK) previewItem.id else player.equippedRockId
    TankVisualLoadout(
      backdropId = if (previewItem?.category == GameConfig.ShopCategory.BACKDROP) previewItem.id else player.equippedBackdropId,
      oxygenId = if (previewItem?.category == GameConfig.ShopCategory.OXYGEN) previewItem.id else player.equippedOxygenId,
      filterId = if (previewItem?.category == GameConfig.ShopCategory.FILTER) previewItem.id else player.equippedFilterId,
      lightId = if (previewItem?.category == GameConfig.ShopCategory.LIGHT) previewItem.id else player.equippedLightId,
      sandId = if (previewItem?.category == GameConfig.ShopCategory.SAND) previewItem.id else player.equippedSandId,
      plantId = plantId,
      plantPosX = plantId?.let { uiState.ownedItems[it]?.posX ?: GameConfig.findShopItem(it)?.defaultPosX } ?: 165f,
      driftwoodId = woodId,
      driftwoodPosX = woodId?.let { uiState.ownedItems[it]?.posX ?: GameConfig.findShopItem(it)?.defaultPosX } ?: 330f,
      rockId = rockId,
      rockPosX = rockId?.let { uiState.ownedItems[it]?.posX ?: GameConfig.findShopItem(it)?.defaultPosX } ?: 485f,
      isPreviewMode = isPreviewMode,
    )
  }

  val displayLightOn = if (previewItem?.category == GameConfig.ShopCategory.LIGHT) true else uiState.lightEffectivelyOn
  val lighting = remember(uiState.effectiveNowMs, displayLightOn) {
    DayNightEngine.paletteForTime(uiState.effectiveNowMs, displayLightOn)
  }
  val fishGrowthScales = remember(uiState.fishList, uiState.effectiveNowMs) {
    uiState.fishList.associate { fish ->
      fish.id to CareEngine.growthScaleForAge(fish.addedAtEpochMs, uiState.effectiveNowMs)
    }
  }

  val activeRewards = remember { mutableStateListOf<ActiveFloatingReward>() }
  LaunchedEffect(floatingRewardsFlow) {
    floatingRewardsFlow.collect { event ->
      val anim = Animatable(0f)
      val item = ActiveFloatingReward(event, anim)
      activeRewards.add(item)
      launch {
        anim.animateTo(1f, tween(1550, easing = LinearOutSlowInEasing))
        activeRewards.remove(item)
      }
    }
  }

  LaunchedEffect(uiState.statusMessageId, uiState.statusMessage) {
    if (uiState.statusMessage != null) {
      delay(2600L)
      onDismissMessage()
    }
  }

  var selectedTab by remember { mutableStateOf(TankRailTab.FEED) }
  var rootOffset by remember { mutableStateOf(Offset.Zero) }
  var topHudBottomPx by remember { mutableStateOf(0f) }
  var xpBarBounds by remember { mutableStateOf<Rect?>(null) }
  val currentOnXpBarTapped by rememberUpdatedState(onXpBarTapped)
  val density = LocalDensity.current
  val guideBounds = remember { mutableStateMapOf<GuideTarget, Rect>() }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(lighting.waterTop, lighting.waterMid, lighting.waterDeep),
        ),
      )
      .onGloballyPositioned { coords -> rootOffset = coords.positionInRoot() },
  ) {
    Row(modifier = Modifier.fillMaxSize()) {
      // ---- Main Tank Stage (unobstructed left/center viewport) ----
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
      ) {
        TankCanvas(
          fishList = uiState.fishList,
          loadout = loadout,
          luckyPoops = uiState.luckyPoops,
          cleanliness = player.cleanliness,
          isSick = uiState.isSick,
          fishMoods = uiState.fishMoods,
          lightEffectivelyOn = displayLightOn,
          lighting = lighting,
          showFishLabels = player.showFishLabels,
          effectsFlow = tankEffects,
          onFishTapped = { if (!isPreviewMode) onFishTapped(it) },
          onWaterTapped = onWaterTapped,
          onLuckyPoopTapped = onCollectPoop,
          onDecorDragged = onDecorDragged,
          contentDescriptionText = stringResource(R.string.fish_tank_cd),
          modifier = Modifier.fillMaxSize(),
          topOverlayBottomPx = topHudBottomPx,
          isAllDead = player.allFishDead,
          fishGrowthScales = fishGrowthScales,
        )

        // Floating "+coins, +XP" reward popups in flat cartoon seafoam pills
        if (!isPreviewMode) {
          activeRewards.forEachIndexed { idx, reward ->
            val p = reward.progress.value
            val alpha = if (p < 0.7f) 1f else (1f - (p - 0.7f) / 0.3f).coerceIn(0f, 1f)
            val yShiftPx = (-p * 115f).roundToInt() - (idx * 28)
            val ev = reward.event
            val text = if (ev.coins > 0 && ev.xp > 0) {
              val base = stringResource(R.string.reward_popup_coins_xp, ev.coins, ev.xp)
              if (ev.label != null) "${ev.label}: $base" else base
            } else if (ev.xp > 0) {
              stringResource(R.string.reward_popup_xp, ev.xp)
            } else {
              "+${ev.coins} coins"
            }

            Box(
              modifier = Modifier
                .align(Alignment.Center)
                .offset { IntOffset(0, yShiftPx) }
                .alpha(alpha),
            ) {
              Surface(
                color = SeafoamCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.border(2.dp, DeepTealStroke, RoundedCornerShape(16.dp)),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                  if (ev.coins > 0) {
                    CoinArt(modifier = Modifier.size(18.dp))
                  } else {
                    Icon(
                      imageVector = Icons.Default.Star,
                      contentDescription = null,
                      tint = CoralMain,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                  Spacer(Modifier.width(5.dp))
                  Text(
                    text = text,
                    fontFamily = FredokaFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = SeafoamTextDark,
                  )
                }
              }
            }
          }
        }

        if (isPreviewMode && previewItem != null) {
          // ---- Preview Mode Overlay (flat cartoon aquarium style) ----
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .align(Alignment.TopCenter)
              .onGloballyPositioned { coords ->
                topHudBottomPx = (coords.boundsInRoot().bottom - rootOffset.y).coerceAtLeast(0f)
              }
              .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Start + WindowInsetsSides.End))
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Surface(
              color = DeepTealPanel.copy(alpha = 0.94f),
              shape = RoundedCornerShape(18.dp),
              modifier = Modifier
                .widthIn(max = 520.dp)
                .border(2.dp, SunnyYellow, RoundedCornerShape(18.dp)),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
              ) {
                Text(
                  text = stringResource(R.string.preview_banner, previewItem.name),
                  fontFamily = FredokaFont,
                  fontWeight = FontWeight.Bold,
                  fontSize = 15.sp,
                  color = SunnyYellow,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${GameConfig.effectLabel(previewItem)} · ${stringResource(R.string.preview_no_spend)}",
                  fontFamily = NunitoFont,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 12.sp,
                  color = SandCream,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }

          Row(
            modifier = Modifier
              .widthIn(max = 420.dp)
              .align(Alignment.BottomCenter)
              .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
              .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            SeafoamOutlineButton(
              text = stringResource(R.string.preview_exit),
              onClick = onExitPreview,
              modifier = Modifier
                .weight(1f)
                .testTag("preview_exit_button"),
            )
            val alreadyOwned = uiState.ownedItems.containsKey(previewItem.id)
            if (!alreadyOwned) {
              CoralPrimaryButton(
                text = stringResource(R.string.shop_buy_price, previewItem.price),
                enabled = player.coins >= previewItem.price,
                onClick = { onBuyPreviewed(previewItem.id) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("preview_buy_button"),
              )
            }
          }
        } else {
          // ---- Top HUD: Deep Teal Profile + Wave XP, Glass Care Tubes, Shell Coin Badge ----
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .align(Alignment.TopCenter)
              .onGloballyPositioned { coords ->
                topHudBottomPx = (coords.boundsInRoot().bottom - rootOffset.y).coerceAtLeast(0f)
              }
              .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Start))
              .padding(horizontal = 10.dp, vertical = 6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              // Deep teal player card with wave-shaped XP bar tucked under name
              Surface(
                color = DeepTealPanel.copy(alpha = 0.92f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                  .widthIn(min = 154.dp, max = 220.dp)
                  .border(2.dp, DeepTealStroke, RoundedCornerShape(18.dp)),
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = stringResource(R.string.greeting_player, player.playerName),
                      fontFamily = FredokaFont,
                      fontWeight = FontWeight.Bold,
                      fontSize = 14.sp,
                      color = SandCream,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f, fill = false),
                    )
                    Box(
                      modifier = Modifier
                        .background(SeafoamCard, RoundedCornerShape(8.dp))
                        .border(1.2.dp, DeepTealStroke, RoundedCornerShape(8.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                        .testTag("level_badge"),
                    ) {
                      Text(
                        text = stringResource(R.string.level_badge, player.level),
                        fontFamily = FredokaFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = SeafoamTextDark,
                        maxLines = 1,
                      )
                    }
                  }

                  Spacer(Modifier.height(3.dp))

                  // Thin animated wave-shaped XP fill directly under the player's name
                  val xpFrac = (player.xp.toFloat() / uiState.xpForNextLevel.coerceAtLeast(1)).coerceIn(0f, 1f)
                  WaveXpBar(
                    progress = xpFrac,
                    modifier = Modifier
                      .fillMaxWidth()
                      .onGloballyPositioned { coords ->
                        xpBarBounds = coords.boundsInRoot().translate(-rootOffset.x, -rootOffset.y)
                      },
                  )

                  Spacer(Modifier.height(2.dp))

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      DayPhaseVectorIcon(lighting.phase, modifier = Modifier.size(12.dp))
                      Text(
                        text = "${lighting.phase.label} ${lighting.hourLabel}",
                        fontFamily = NunitoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = SandMuted,
                        maxLines = 1,
                      )
                    }
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Text(
                        text = stringResource(R.string.xp_label, player.xp, uiState.xpForNextLevel),
                        fontFamily = NunitoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = AquaPrimary,
                        maxLines = 1,
                      )
                      Text(
                        text = stringResource(R.string.fish_count_badge, uiState.fishList.size, GameConfig.MAX_FISH_IN_TANK),
                        fontFamily = NunitoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = SunnyYellowLight,
                        maxLines = 1,
                      )
                      if (uiState.isSick) {
                        Icon(
                          Icons.Default.Warning,
                          contentDescription = stringResource(R.string.status_sick),
                          tint = SickCoral,
                          modifier = Modifier.size(12.dp),
                        )
                      }
                    }
                  }
                }
              }

              // Deep teal tray holding 3 rounded glass care tubes filled with gently moving liquid
              Surface(
                color = DeepTealPanel.copy(alpha = 0.88f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                  .weight(1f)
                  .border(2.dp, DeepTealStroke, RoundedCornerShape(18.dp)),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  val fullNum = player.fullness.roundToInt()
                  val cleanNum = player.cleanliness.roundToInt()
                  val happyNum = player.happiness.roundToInt()
                  val maxHappyNum = uiState.maxHappiness.roundToInt()
                  GlassCareTube(
                    value = player.fullness,
                    maxValue = GameConfig.STAT_MAX,
                    displayText = "$fullNum",
                    warnBelow = GameConfig.STRESS_THRESHOLD,
                    liquidColor = LiquidFullness,
                    liquidTopColor = LiquidFullnessTop,
                    wavePhaseOffset = 0f,
                    contentDesc = "${stringResource(R.string.stat_fullness)} $fullNum",
                    icon = { FullnessDropIcon(Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1f),
                  )
                  GlassCareTube(
                    value = player.cleanliness,
                    maxValue = GameConfig.STAT_MAX,
                    displayText = "$cleanNum",
                    warnBelow = GameConfig.STRESS_THRESHOLD,
                    liquidColor = LiquidCleanliness,
                    liquidTopColor = LiquidCleanlinessTop,
                    wavePhaseOffset = 2.1f,
                    contentDesc = "${stringResource(R.string.stat_cleanliness)} $cleanNum",
                    icon = { CleanlinessDropletIcon(Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1f),
                  )
                  GlassCareTube(
                    value = player.happiness,
                    maxValue = uiState.maxHappiness,
                    displayText = "$happyNum/$maxHappyNum",
                    warnBelow = GameConfig.SICK_HAPPINESS_THRESHOLD,
                    liquidColor = LiquidHappiness,
                    liquidTopColor = LiquidHappinessTop,
                    wavePhaseOffset = 4.2f,
                    contentDesc = "${stringResource(R.string.stat_happiness)} $happyNum/$maxHappyNum",
                    icon = { HappinessFaceIcon(isSad = uiState.isSick, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1.15f),
                  )
                }
              }

              // Sunny yellow scalloped shell badge for Coins
              ShellCoinBadge(
                coins = player.coins,
                contentDescriptionText = stringResource(R.string.coins_cd, player.coins),
                modifier = Modifier.onGloballyPositioned { coords ->
                  guideBounds[GuideTarget.COINS] = coords.boundsInRoot().translate(-rootOffset.x, -rootOffset.y)
                },
              )
            }

            AnimatedVisibility(visible = uiState.clockMovedBack) {
              Surface(
                color = SickCoral,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .padding(top = 4.dp)
                  .border(1.8.dp, DeepTealStroke, RoundedCornerShape(12.dp)),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                  Icon(Icons.Outlined.Schedule, null, tint = DeepTealStroke, modifier = Modifier.size(14.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(
                    stringResource(R.string.clock_warning),
                    fontFamily = NunitoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = DeepTealStroke,
                  )
                }
              }
            }
          }

          if (!player.allFishDead) {
            xpBarBounds?.let { bounds ->
              val hitHeightPx = with(density) { 48.dp.toPx() }.coerceAtLeast(bounds.height)
              val topPx = (bounds.center.y - hitHeightPx / 2f).coerceAtLeast(0f)
              Box(
                modifier = Modifier
                  .offset { IntOffset(bounds.left.roundToInt(), topPx.roundToInt()) }
                  .width(with(density) { bounds.width.toDp() })
                  .height(with(density) { hitHeightPx.toDp() })
                  .pointerInput(Unit) {
                    detectTapGestures { currentOnXpBarTapped() }
                  },
              )
            }
          }

          // Bottom Status Toast (centered over open tank floor)
          androidx.compose.animation.AnimatedVisibility(
            visible = uiState.statusMessage != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Bottom + WindowInsetsSides.Start))
              .padding(bottom = 12.dp, start = 16.dp, end = 16.dp),
          ) {
            uiState.statusMessage?.let { msg ->
              Surface(
                color = SeafoamCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                  .border(2.dp, DeepTealStroke, RoundedCornerShape(16.dp))
                  .clip(RoundedCornerShape(16.dp))
                  .clickable(onClick = onDismissMessage),
              ) {
                Text(
                  text = msg,
                  fontFamily = FredokaFont,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 13.sp,
                  color = SeafoamTextDark,
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
              }
            }
          }
          // Neglect death card positioned near the bottom so floating belly-up fish remain visible above
          if (player.allFishDead) {
            Box(
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Bottom + WindowInsetsSides.Start))
                .padding(horizontal = 16.dp, vertical = 12.dp),
              contentAlignment = Alignment.Center,
            ) {
              Surface(
                color = DeepTealPanel.copy(alpha = 0.95f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                  .widthIn(max = 420.dp)
                  .fillMaxWidth()
                  .border(2.5.dp, SickCoral, RoundedCornerShape(20.dp))
                  .testTag("neglect_death_card"),
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                  Text(
                    text = stringResource(R.string.dead_title),
                    fontFamily = FredokaFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = SickCoral,
                    textAlign = TextAlign.Center,
                  )
                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = stringResource(R.string.dead_body),
                    fontFamily = NunitoFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = SandCream,
                    textAlign = TextAlign.Center,
                  )
                  if (player.neglectPenaltyApplied) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                      text = stringResource(R.string.dead_coins_lost),
                      fontFamily = NunitoFont,
                      fontWeight = FontWeight.Bold,
                      fontSize = 11.sp,
                      color = SunnyYellowLight,
                      textAlign = TextAlign.Center,
                    )
                  }
                  Spacer(Modifier.height(10.dp))
                  CoralPrimaryButton(
                    text = stringResource(R.string.say_goodbye_button),
                    onClick = onSayGoodbye,
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("say_goodbye_button"),
                  )
                }
              }
            }
          }
        }
      }

      // ---- Right-Side Warm Wood Bubble Rail ----
      if (!isPreviewMode) {
        val portionsText = if (uiState.selectedFoodPortions < 0) "∞" else "${uiState.selectedFoodPortions}"
        val isDead = player.allFishDead
        val feedReady = !isDead && uiState.feedCooldownMs == 0L && !uiState.clockMovedBack
        val cleanReady = !isDead && uiState.cleanCooldownMs == 0L && !uiState.clockMovedBack
        val checkReady = !isDead && uiState.checkCooldownMs == 0L && !uiState.clockMovedBack
        val shopReady = false

        val cleanBadge = if (!isDead && !cleanReady && !uiState.clockMovedBack) CareEngine.formatShortDuration(uiState.cleanCooldownMs) else null
        val checkBadge = if (!isDead && !checkReady && !uiState.clockMovedBack) CareEngine.formatShortDuration(uiState.checkCooldownMs) else null

        GlassyStandRail(
          modifier = Modifier
            .fillMaxHeight()
            .widthIn(min = 84.dp),
        ) {
          Column(
            modifier = Modifier
              .fillMaxHeight()
              .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.End + WindowInsetsSides.Top + WindowInsetsSides.Bottom))
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
          ) {
            val feedSelected = selectedTab == TankRailTab.FEED
            BubbleActionButton(
              label = stringResource(R.string.action_feed),
              badgeText = portionsText,
              isSelected = feedSelected,
              rewardReady = feedReady,
              onClick = {
                if (!isDead) {
                  selectedTab = TankRailTab.FEED
                  onFeedClick()
                }
              },
              contentDescriptionText = "${stringResource(R.string.action_feed)} $portionsText",
              testTag = "feed_button",
              modifier = Modifier
                .alpha(if (isDead) 0.45f else 1f)
                .onGloballyPositioned { coords ->
                  guideBounds[GuideTarget.FEED] = coords.boundsInRoot().translate(-rootOffset.x, -rootOffset.y)
                },
              icon = {
                WhiteFoodIcon(
                  tint = if (feedSelected) Color.White else CreamIconInk,
                  modifier = Modifier.size(22.dp),
                )
              },
            )

            val cleanSelected = selectedTab == TankRailTab.CLEAN
            BubbleActionButton(
              label = stringResource(R.string.action_clean),
              badgeText = cleanBadge,
              isSelected = cleanSelected,
              rewardReady = cleanReady,
              onClick = {
                if (!isDead) {
                  selectedTab = TankRailTab.CLEAN
                  onCleanClick()
                }
              },
              contentDescriptionText = stringResource(R.string.action_clean),
              testTag = "clean_button",
              modifier = Modifier.alpha(if (isDead) 0.45f else 1f),
              icon = {
                WhiteSpongeIcon(
                  tint = if (cleanSelected) Color.White else CreamIconInk,
                  modifier = Modifier.size(22.dp),
                )
              },
            )

            val checkSelected = selectedTab == TankRailTab.CHECK
            BubbleActionButton(
              label = stringResource(R.string.action_check),
              badgeText = checkBadge,
              isSelected = checkSelected,
              rewardReady = checkReady,
              onClick = {
                if (!isDead) {
                  selectedTab = TankRailTab.CHECK
                  onCheckClick()
                }
              },
              contentDescriptionText = stringResource(R.string.action_check),
              testTag = "check_button",
              modifier = Modifier
                .alpha(if (isDead) 0.45f else 1f)
                .onGloballyPositioned { coords ->
                  guideBounds[GuideTarget.CHECK] = coords.boundsInRoot().translate(-rootOffset.x, -rootOffset.y)
                },
              icon = {
                WhiteMagnifyIcon(
                  tint = if (checkSelected) Color.White else CreamIconInk,
                  modifier = Modifier.size(22.dp),
                )
              },
            )

            val shopSelected = selectedTab == TankRailTab.SHOP
            BubbleActionButton(
              label = stringResource(R.string.action_shop),
              isSelected = shopSelected,
              rewardReady = shopReady,
              onClick = {
                selectedTab = TankRailTab.SHOP
                onOpenShop()
              },
              contentDescriptionText = stringResource(R.string.action_shop),
              testTag = "shop_button",
              modifier = Modifier.onGloballyPositioned { coords ->
                guideBounds[GuideTarget.SHOP] = coords.boundsInRoot().translate(-rootOffset.x, -rootOffset.y)
              },
              icon = {
                WhiteShopIcon(
                  tint = if (shopSelected) Color.White else CreamIconInk,
                  modifier = Modifier.size(22.dp),
                )
              },
            )

            val lightSelected = selectedTab == TankRailTab.LIGHT || uiState.lightEffectivelyOn
            BubbleActionButton(
              label = stringResource(R.string.action_light_short),
              isSelected = lightSelected,
              rewardReady = false,
              onClick = {
                selectedTab = TankRailTab.LIGHT
                onToggleLight()
              },
              contentDescriptionText = stringResource(
                if (uiState.lightEffectivelyOn) R.string.action_light_off else R.string.action_light_on,
              ),
              testTag = "light_toggle_button",
              icon = {
                WhiteLightIcon(
                  isOn = uiState.lightEffectivelyOn,
                  tint = if (lightSelected) Color.White else CreamIconInk,
                  modifier = Modifier.size(22.dp),
                )
              },
            )

            val settingsSelected = selectedTab == TankRailTab.SETTINGS
            BubbleActionButton(
              label = stringResource(R.string.action_settings),
              isSelected = settingsSelected,
              rewardReady = false,
              onClick = {
                selectedTab = TankRailTab.SETTINGS
                onOpenSettings()
              },
              contentDescriptionText = stringResource(R.string.action_settings),
              testTag = "settings_button",
              icon = {
                WhiteSettingsIcon(
                  tint = if (settingsSelected) Color.White else CreamIconInk,
                  modifier = Modifier.size(21.dp),
                )
              },
            )
          }
        }
      }
    }

    if (uiState.isGuideVisible && !isPreviewMode) {
      FirstTimeGuideOverlay(
        stepIndex = uiState.guideStep,
        targetBounds = guideBounds,
        onNext = onGuideNext,
        onSkip = onGuideSkip,
      )
    }
  }
}
