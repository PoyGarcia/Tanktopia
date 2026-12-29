package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.game.CareEngine
import com.example.game.GameConfig
import com.example.game.GameUiState
import com.example.game.MarketEngine
import com.example.game.ShopEngine
import com.example.game.data.FishEntity
import com.example.game.data.OwnedItemEntity
import com.example.game.sprites.FishSprites
import com.example.ui.art.CoinArt
import com.example.ui.art.SampleItemArtCanvas
import com.example.ui.art.ShopTabIcon
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CoralLight
import com.example.ui.theme.CoralMain
import com.example.ui.theme.CoralOnMain
import com.example.ui.theme.CoralShadow
import com.example.ui.theme.CreamBubbleBottom
import com.example.ui.theme.CreamBubbleMid
import com.example.ui.theme.CreamBubbleRim
import com.example.ui.theme.CreamBubbleTop
import com.example.ui.theme.CreamIconInk
import com.example.ui.theme.CreamLabelBg
import com.example.ui.theme.DeepTealDark
import com.example.ui.theme.DeepTealPanel
import com.example.ui.theme.DeepTealStroke
import com.example.ui.theme.FredokaFont
import com.example.ui.theme.KelpGreen
import com.example.ui.theme.NunitoFont
import com.example.ui.theme.SandCream
import com.example.ui.theme.SandMuted
import com.example.ui.theme.SeafoamCard
import com.example.ui.theme.SeafoamCardMuted
import com.example.ui.theme.WoodPanelBottom
import com.example.ui.theme.WoodPanelTop
import com.example.ui.theme.SeafoamStroke
import com.example.ui.theme.SeafoamTextDark
import com.example.ui.theme.SickCoral
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SunnyYellowDark
import com.example.ui.theme.TankBorderHighlight
import com.example.ui.theme.TankPanelDark
import com.example.ui.theme.TankPanelElevated

@Composable
fun ShopScreen(
  uiState: GameUiState,
  onSelectTab: (GameConfig.ShopTab) -> Unit,
  onBuy: (String) -> Unit,
  onUpgrade: (String) -> Unit,
  onEquip: (String) -> Unit,
  onPreview: (String) -> Unit,
  onBuyNewFish: (speciesId: String, name: String) -> Unit,
  onReleaseFish: (fishId: Long) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val player = uiState.playerState
  val tabs = GameConfig.ShopTab.entries

  var pendingBuySpecies by remember { mutableStateOf<GameConfig.FishSpecies?>(null) }
  var pendingReleaseFish by remember { mutableStateOf<FishEntity?>(null) }
  var showFishMarketMode by rememberSaveable { mutableStateOf(false) }

  Row(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(DeepTealPanel, DeepTealDark),
        ),
      ),
  ) {
    // ---- LEFT: Header + 2-Column Vertical Scroll Grid ----
    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxHeight()
        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Start + WindowInsetsSides.Top + WindowInsetsSides.Bottom)),
    ) {
      // Compact top bar with Back button, active tab title, and Shell Coin badge
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("shop_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.back_button),
            tint = SandCream,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.shop_title),
            fontFamily = FredokaFont,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = SandCream,
            maxLines = 1,
          )
          Text(
            text = uiState.activeShopTab.label,
            fontFamily = NunitoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = AquaPrimary,
            maxLines = 1,
          )
        }
        ShellCoinBadge(
          coins = player.coins,
          contentDescriptionText = stringResource(R.string.coins_cd, player.coins),
        )
      }

      // Main 2-column grid content
      LazyColumn(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentPadding = PaddingValues(start = 10.dp, end = 8.dp, top = 4.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        when (uiState.activeShopTab) {
          GameConfig.ShopTab.FISH -> {
            item {
              FishMarketToggleBar(
                isMarketMode = showFishMarketMode,
                marketUnlocked = MarketEngine.isMarketUnlocked(player),
                fishCount = uiState.fishList.size,
                onSelectMode = { showFishMarketMode = it },
              )
            }
            if (!showFishMarketMode) {
              if (!MarketEngine.isFishTabUnlocked(player)) {
                item {
                  LockedTabCard(
                    title = stringResource(R.string.fish_tab_locked_title),
                    description = stringResource(R.string.fish_tab_locked_desc),
                    levelNeeded = GameConfig.FISH_TAB_UNLOCK_LEVEL,
                    currentLevel = player.level,
                  )
                }
              } else {
                items(GameConfig.FISH_SPECIES.chunked(2)) { pair ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    pair.forEach { species ->
                      val check = MarketEngine.checkBuyFish(player, uiState.fishList.size, species.id)
                      FishShopGridCard(
                        species = species,
                        buyCheck = check,
                        onBuyClick = { pendingBuySpecies = species },
                        modifier = Modifier.weight(1f),
                      )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                  }
                }
              }
            } else {
              if (!MarketEngine.isMarketUnlocked(player)) {
                item {
                  LockedTabCard(
                    title = stringResource(R.string.market_locked_title),
                    description = stringResource(R.string.market_locked_desc),
                    levelNeeded = GameConfig.MARKET_UNLOCK_LEVEL,
                    currentLevel = player.level,
                  )
                }
              } else {
                items(uiState.fishList.chunked(2)) { pair ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    pair.forEach { fish ->
                      val check = MarketEngine.checkReleaseFish(player, uiState.fishList, fish, uiState.effectiveNowMs)
                      MarketFishGridCard(
                        fish = fish,
                        effectiveNowMs = uiState.effectiveNowMs,
                        releaseCheck = check,
                        onReleaseClick = { pendingReleaseFish = fish },
                        modifier = Modifier.weight(1f),
                      )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                  }
                }
              }
            }
          }

          GameConfig.ShopTab.BACKDROPS -> shopItemGrid(
            items = GameConfig.BACKDROP_ITEMS,
            uiState = uiState,
            onBuy = onBuy,
            onUpgrade = onUpgrade,
            onEquip = onEquip,
            onPreview = onPreview,
          )

          GameConfig.ShopTab.FOOD -> {
            items(GameConfig.FOOD_ITEMS.chunked(2)) { pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                pair.forEach { item ->
                  FoodGridCard(
                    item = item,
                    owned = uiState.ownedItems[item.id],
                    isSelected = player.selectedFoodId == item.id,
                    coins = player.coins,
                    onBuyPack = { onBuy(item.id) },
                    onSelect = { onEquip(item.id) },
                    modifier = Modifier.weight(1f),
                  )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
              }
            }
          }

          GameConfig.ShopTab.OXYGEN -> shopItemGrid(GameConfig.OXYGEN_ITEMS, uiState, onBuy, onUpgrade, onEquip, onPreview)
          GameConfig.ShopTab.FILTERS -> shopItemGrid(GameConfig.FILTER_ITEMS, uiState, onBuy, onUpgrade, onEquip, onPreview)
          GameConfig.ShopTab.LIGHTS -> shopItemGrid(GameConfig.LIGHT_ITEMS, uiState, onBuy, onUpgrade, onEquip, onPreview)
          GameConfig.ShopTab.SAND -> shopItemGrid(GameConfig.SAND_ITEMS, uiState, onBuy, onUpgrade, onEquip, onPreview)
          GameConfig.ShopTab.PLANTS -> {
            item { DragHintBanner() }
            shopItemGrid(GameConfig.PLANT_ITEMS, uiState, onBuy, onUpgrade, onEquip, onPreview)
          }
          GameConfig.ShopTab.DRIFTWOOD -> {
            item { DragHintBanner() }
            shopItemGrid(GameConfig.DRIFTWOOD_ITEMS, uiState, onBuy, onUpgrade, onEquip, onPreview)
          }
          GameConfig.ShopTab.ROCKS -> {
            item { DragHintBanner() }
            shopItemGrid(GameConfig.ROCK_ITEMS, uiState, onBuy, onUpgrade, onEquip, onPreview)
          }
        }
      }
    }

    // ---- RIGHT: Scrollable Vertical Tab Rail (Icon + Label, ≥48dp, fade + arrow indicators) ----
    ShopRightTabRail(
      tabs = tabs,
      selectedTab = uiState.activeShopTab,
      fishLocked = !MarketEngine.isFishTabUnlocked(player),
      onSelectTab = onSelectTab,
    )
  }

  pendingBuySpecies?.let { species ->
    NameNewFishDialog(
      species = species,
      onConfirm = { name ->
        onBuyNewFish(species.id, name)
        pendingBuySpecies = null
      },
      onDismiss = { pendingBuySpecies = null },
    )
  }

  pendingReleaseFish?.let { fish ->
    ReleaseConfirmDialog(
      fish = fish,
      onConfirm = {
        onReleaseFish(fish.id)
        pendingReleaseFish = null
      },
      onDismiss = { pendingReleaseFish = null },
    )
  }
}

private fun androidx.compose.foundation.lazy.LazyListScope.shopItemGrid(
  items: List<GameConfig.ShopItem>,
  uiState: GameUiState,
  onBuy: (String) -> Unit,
  onUpgrade: (String) -> Unit,
  onEquip: (String) -> Unit,
  onPreview: (String) -> Unit,
) {
  val player = uiState.playerState
  items(items.chunked(2)) { pair ->
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      pair.forEach { item ->
        val isEquipped = ShopEngine.equippedIdForCategory(player, item.category) == item.id
        ShopItemGridCard(
          item = item,
          owned = uiState.ownedItems[item.id],
          isEquipped = isEquipped,
          coins = player.coins,
          onBuy = { onBuy(item.id) },
          onUpgrade = { onUpgrade(item.id) },
          onEquip = { onEquip(item.id) },
          onPreview = { onPreview(item.id) },
          modifier = Modifier.weight(1f),
        )
      }
      if (pair.size == 1) Spacer(Modifier.weight(1f))
    }
  }
}

@Composable
private fun ShopRightTabRail(
  tabs: List<GameConfig.ShopTab>,
  selectedTab: GameConfig.ShopTab,
  fishLocked: Boolean,
  onSelectTab: (GameConfig.ShopTab) -> Unit,
) {
  val scrollState = rememberScrollState()
  val canScrollUp by remember { derivedStateOf { scrollState.value > 4 } }
  val canScrollDown by remember { derivedStateOf { scrollState.value < scrollState.maxValue - 4 } }

  // Keep selected tab scrolled cleanly into view (e.g. after returning from preview)
  LaunchedEffect(selectedTab) {
    val idx = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val approxPx = (idx * 140)
    if (scrollState.maxValue > 0) {
      scrollState.animateScrollTo(approxPx.coerceIn(0, scrollState.maxValue))
    }
  }

  GlassyStandRail(
    modifier = Modifier
      .fillMaxHeight()
      .widthIn(min = 88.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxHeight()
        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.End + WindowInsetsSides.Top + WindowInsetsSides.Bottom))
        .width(88.dp)
        .verticalScroll(scrollState)
        .padding(vertical = 22.dp, horizontal = 4.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      tabs.forEach { tab ->
        val isSelected = tab == selectedTab
        val locked = tab == GameConfig.ShopTab.FISH && fishLocked
        val scale by animateFloatAsState(
          targetValue = if (isSelected) 1.09f else 1.0f,
          animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
          label = "shop_bubble_scale_${tab.name}",
        )
        val glowAlpha by animateFloatAsState(
          targetValue = if (isSelected) 0.62f else 0f,
          animationSpec = tween(220),
          label = "shop_bubble_glow_${tab.name}",
        )

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onSelectTab(tab) }
            .padding(vertical = 2.dp)
            .testTag("shop_tab_${tab.name.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          // Soft coral halo when selected
          if (glowAlpha > 0.02f) {
            Canvas(modifier = Modifier.size(52.dp).scale(scale)) {
              drawCircle(
                brush = Brush.radialGradient(
                  listOf(CoralLight.copy(alpha = glowAlpha), CoralLight.copy(alpha = 0f)),
                ),
                radius = size.minDimension * 0.56f,
              )
            }
          }

          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.scale(scale),
          ) {
            Box(
              modifier = Modifier.size(38.dp),
              contentAlignment = Alignment.Center,
            ) {
              Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension * 0.47f
                if (isSelected) {
                  drawCircle(
                    brush = Brush.radialGradient(
                      listOf(CoralLight, CoralMain, CoralShadow),
                      center = c + Offset(-r * 0.25f, -r * 0.28f),
                      radius = r * 1.48f,
                    ),
                    radius = r,
                    center = c,
                  )
                } else {
                  drawCircle(
                    brush = Brush.radialGradient(
                      listOf(CreamBubbleTop, CreamBubbleMid, CreamBubbleBottom),
                      center = c + Offset(-r * 0.28f, -r * 0.30f),
                      radius = r * 1.48f,
                    ),
                    radius = r,
                    center = c,
                  )
                }
                // Glossy bubble highlight arc
                drawArc(
                  color = Color.White.copy(alpha = if (isSelected) 0.72f else 0.90f),
                  startAngle = 204f,
                  sweepAngle = 64f,
                  useCenter = false,
                  topLeft = Offset(c.x - r * 0.73f, c.y - r * 0.73f),
                  size = Size(r * 1.46f, r * 1.46f),
                  style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round),
                )
                drawCircle(
                  color = if (isSelected) CoralLight else CreamBubbleRim,
                  radius = r,
                  center = c,
                  style = Stroke(width = if (isSelected) 1.9.dp.toPx() else 1.5.dp.toPx()),
                )
              }
              ShopTabIcon(
                tab = tab,
                tint = if (isSelected) Color.White else CreamIconInk,
                modifier = Modifier.size(21.dp),
              )
              if (locked) {
                Icon(
                  imageVector = Icons.Default.Lock,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(13.dp)
                    .background(CoralShadow, CircleShape)
                    .padding(1.5.dp),
                )
              }
            }
            Spacer(Modifier.height(2.dp))
            Box(
              modifier = Modifier
                .background(
                  color = if (isSelected) CoralMain else CreamLabelBg,
                  shape = RoundedCornerShape(8.dp),
                )
                .border(
                  width = 0.9.dp,
                  color = if (isSelected) CoralLight.copy(alpha = 0.85f) else CreamBubbleRim.copy(alpha = 0.85f),
                  shape = RoundedCornerShape(8.dp),
                )
                .padding(horizontal = 5.dp, vertical = 1.dp),
            ) {
              Text(
                text = tab.label,
                fontFamily = FredokaFont,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 9.5.sp,
                lineHeight = 11.sp,
                color = if (isSelected) Color.White else CreamIconInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      }
    }

    // Subtle top fade & arrow indicator when more tabs lie above
    AnimatedVisibility(
      visible = canScrollUp,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.TopCenter),
    ) {
      Box(
        modifier = Modifier
          .width(88.dp)
          .height(26.dp)
          .background(Brush.verticalGradient(listOf(WoodPanelTop.copy(alpha = 0.92f), Color.Transparent))),
        contentAlignment = Alignment.TopCenter,
      ) {
        Icon(
          imageVector = Icons.Default.KeyboardArrowUp,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    // Subtle bottom fade & arrow indicator when more tabs lie below
    AnimatedVisibility(
      visible = canScrollDown,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.BottomCenter),
    ) {
      Box(
        modifier = Modifier
          .width(88.dp)
          .height(28.dp)
          .background(Brush.verticalGradient(listOf(Color.Transparent, WoodPanelBottom.copy(alpha = 0.94f)))),
        contentAlignment = Alignment.BottomCenter,
      ) {
        Icon(
          imageVector = Icons.Default.KeyboardArrowDown,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun DragHintBanner() {
  Text(
    text = stringResource(R.string.decor_drag_hint),
    fontFamily = NunitoFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = 11.sp,
    color = SeafoamCard,
    modifier = Modifier
      .fillMaxWidth()
      .background(DeepTealPanel.copy(alpha = 0.72f), RoundedCornerShape(10.dp))
      .padding(horizontal = 10.dp, vertical = 5.dp),
  )
}

@Composable
private fun FishMarketToggleBar(
  isMarketMode: Boolean,
  marketUnlocked: Boolean,
  fishCount: Int,
  onSelectMode: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      color = if (!isMarketMode) CoralMain else DeepTealPanel,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .weight(1f)
        .height(48.dp)
        .border(1.5.dp, if (!isMarketMode) CoralShadow else SeafoamStroke.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
        .clickable { onSelectMode(false) }
        .testTag("fish_subtab_buy"),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Text(
          text = "Buy ($fishCount/${GameConfig.MAX_FISH_IN_TANK})",
          fontFamily = FredokaFont,
          fontWeight = FontWeight.Bold,
          fontSize = 13.sp,
          color = if (!isMarketMode) CoralOnMain else SandCream,
        )
      }
    }
    Surface(
      color = if (isMarketMode) SunnyYellow else DeepTealPanel,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .weight(1f)
        .height(48.dp)
        .border(1.5.dp, if (isMarketMode) SunnyYellowDark else SeafoamStroke.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
        .clickable { onSelectMode(true) }
        .testTag("fish_subtab_market"),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        if (!marketUnlocked) {
          Icon(Icons.Default.Lock, null, tint = SandMuted, modifier = Modifier.size(13.dp))
          Spacer(Modifier.width(4.dp))
        }
        Text(
          text = "Market",
          fontFamily = FredokaFont,
          fontWeight = FontWeight.Bold,
          fontSize = 13.sp,
          color = if (isMarketMode) SeafoamTextDark else SandCream,
        )
      }
    }
  }
}

@Composable
private fun ShopItemGridCard(
  item: GameConfig.ShopItem,
  owned: OwnedItemEntity?,
  isEquipped: Boolean,
  coins: Int,
  onBuy: () -> Unit,
  onUpgrade: () -> Unit,
  onEquip: () -> Unit,
  onPreview: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isOwned = owned != null
  val level = owned?.level ?: 1
  val upgradePrice = if (isOwned && item.isUpgradeable) GameConfig.upgradeCost(item, level) else null
  val borderColor = when {
    isEquipped -> KelpGreen
    isOwned -> AquaPrimary
    else -> SeafoamStroke
  }

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .background(SeafoamCard)
      .border(width = if (isEquipped) 2.5.dp else 1.5.dp, color = borderColor, shape = RoundedCornerShape(16.dp))
      .padding(8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Large centered proportional artwork on top
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(78.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(
          Brush.verticalGradient(listOf(Color(0xFF1A5E75), Color(0xFF0E3C4F))),
        )
        .border(1.dp, DeepTealStroke.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
        .padding(4.dp),
      contentAlignment = Alignment.Center,
    ) {
      SampleItemArtCanvas(itemId = item.id, contentDescription = item.name)
      if (isOwned && item.isUpgradeable) {
        Text(
          text = stringResource(R.string.shop_level_chip, level),
          fontFamily = FredokaFont,
          fontWeight = FontWeight.Bold,
          fontSize = 10.sp,
          color = SeafoamTextDark,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .background(SunnyYellow, RoundedCornerShape(8.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp),
        )
      }
    }

    Spacer(Modifier.height(5.dp))

    Text(
      text = item.name,
      fontFamily = FredokaFont,
      fontWeight = FontWeight.Bold,
      fontSize = 13.sp,
      color = SeafoamTextDark,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
    )

    val effectText = if (item.isDecor) {
      "${GameConfig.effectLabel(item, level)} · +${item.luckyPoopBonus}"
    } else {
      GameConfig.effectLabel(item, level)
    }
    Text(
      text = effectText,
      fontFamily = NunitoFont,
      fontWeight = FontWeight.Bold,
      fontSize = 11.sp,
      color = DeepTealPanel,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
    )

    Spacer(Modifier.height(3.dp))

    // Price or Next Upgrade hint
    if (!isOwned) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        CoinArt(modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(3.dp))
        Text(
          text = "${item.price}",
          fontFamily = FredokaFont,
          fontWeight = FontWeight.Bold,
          fontSize = 12.sp,
          color = DeepTealStroke,
        )
      }
    } else if (upgradePrice != null) {
      Text(
        text = "Lv.${level + 1}: ${GameConfig.effectLabel(item, level + 1)}",
        fontFamily = NunitoFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        color = DeepTealPanel.copy(alpha = 0.85f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    } else {
      Text(
        text = if (isEquipped) stringResource(R.string.shop_equipped) else "Owned",
        fontFamily = FredokaFont,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        color = KelpGreen,
        maxLines = 1,
      )
    }

    Spacer(Modifier.height(5.dp))

    // Action buttons (≥ 48dp touch height)
    if (!isOwned) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if (item.isPreviewable) {
          IconButton(
            onClick = onPreview,
            modifier = Modifier
              .size(48.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(SeafoamCardMuted)
              .border(1.2.dp, SeafoamStroke, RoundedCornerShape(12.dp))
              .testTag("preview_${item.id}"),
          ) {
            Icon(Icons.Default.Visibility, stringResource(R.string.shop_preview), tint = DeepTealPanel, modifier = Modifier.size(20.dp))
          }
        }
        Button(
          onClick = onBuy,
          enabled = coins >= item.price,
          colors = ButtonDefaults.buttonColors(containerColor = CoralMain, contentColor = CoralOnMain),
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 4.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("buy_${item.id}"),
        ) {
          Text(stringResource(R.string.shop_buy), fontFamily = FredokaFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
        }
      }
    } else {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if (item.isPreviewable && upgradePrice == null) {
          IconButton(
            onClick = onPreview,
            modifier = Modifier
              .size(48.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(SeafoamCardMuted)
              .border(1.2.dp, SeafoamStroke, RoundedCornerShape(12.dp))
              .testTag("preview_${item.id}"),
          ) {
            Icon(Icons.Default.Visibility, stringResource(R.string.shop_preview), tint = DeepTealPanel, modifier = Modifier.size(20.dp))
          }
        }
        if (!isEquipped) {
          Button(
            onClick = onEquip,
            colors = ButtonDefaults.buttonColors(containerColor = DeepTealPanel, contentColor = SandCream),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("equip_${item.id}"),
          ) {
            Text(stringResource(R.string.shop_equip), fontFamily = FredokaFont, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
          }
        } else if (upgradePrice == null) {
          OutlinedButton(
            onClick = {},
            enabled = false,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Icon(Icons.Default.Check, null, tint = KelpGreen, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(3.dp))
            Text(stringResource(R.string.shop_equipped), fontFamily = FredokaFont, fontSize = 11.sp, color = KelpGreen, maxLines = 1)
          }
        }
        if (upgradePrice != null) {
          Button(
            onClick = onUpgrade,
            enabled = coins >= upgradePrice,
            colors = ButtonDefaults.buttonColors(containerColor = SunnyYellow, contentColor = SeafoamTextDark),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("upgrade_${item.id}"),
          ) {
            Icon(Icons.Default.ArrowUpward, null, modifier = Modifier.size(14.dp))
            Text("$upgradePrice", fontFamily = FredokaFont, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
          }
        }
      }
    }
  }
}

@Composable
private fun FoodGridCard(
  item: GameConfig.ShopItem,
  owned: OwnedItemEntity?,
  isSelected: Boolean,
  coins: Int,
  onBuyPack: () -> Unit,
  onSelect: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isPellets = item.id == GameConfig.FOOD_PELLETS_ID
  val portions = if (isPellets) -1 else (owned?.quantity ?: 0)
  val borderColor = if (isSelected) KelpGreen else SeafoamStroke

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .background(SeafoamCard)
      .border(width = if (isSelected) 2.5.dp else 1.5.dp, color = borderColor, shape = RoundedCornerShape(16.dp))
      .padding(8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(78.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(Brush.verticalGradient(listOf(Color(0xFF1A5E75), Color(0xFF0E3C4F))))
        .border(1.dp, DeepTealStroke.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
        .padding(4.dp),
      contentAlignment = Alignment.Center,
    ) {
      SampleItemArtCanvas(itemId = item.id, contentDescription = item.name)
      Text(
        text = if (isPellets) "∞" else "$portions",
        fontFamily = FredokaFont,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        color = SeafoamTextDark,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .background(SunnyYellow, RoundedCornerShape(8.dp))
          .padding(horizontal = 6.dp, vertical = 1.dp),
      )
    }

    Spacer(Modifier.height(5.dp))

    Text(
      text = item.name,
      fontFamily = FredokaFont,
      fontWeight = FontWeight.Bold,
      fontSize = 13.sp,
      color = SeafoamTextDark,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = GameConfig.effectLabel(item),
      fontFamily = NunitoFont,
      fontWeight = FontWeight.Bold,
      fontSize = 10.sp,
      color = DeepTealPanel,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(3.dp))
    if (!isPellets) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        CoinArt(modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(3.dp))
        Text("${item.price} / 10x", fontFamily = FredokaFont, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = DeepTealStroke)
      }
    } else {
      Text("Free", fontFamily = FredokaFont, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = KelpGreen)
    }
    Spacer(Modifier.height(5.dp))

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
      if (!isPellets) {
        Button(
          onClick = onBuyPack,
          enabled = coins >= item.price,
          colors = ButtonDefaults.buttonColors(containerColor = CoralMain, contentColor = CoralOnMain),
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 4.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("buy_food_${item.id}"),
        ) {
          Text(stringResource(R.string.shop_buy), fontFamily = FredokaFont, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
        }
      }
      if (isSelected) {
        OutlinedButton(
          onClick = {},
          enabled = false,
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 4.dp),
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Icon(Icons.Default.Check, null, tint = KelpGreen, modifier = Modifier.size(15.dp))
          if (isPellets) {
            Spacer(Modifier.width(3.dp))
            Text(stringResource(R.string.shop_selected), fontFamily = FredokaFont, fontSize = 11.sp, color = KelpGreen, maxLines = 1)
          }
        }
      } else if (isPellets || portions > 0) {
        Button(
          onClick = onSelect,
          colors = ButtonDefaults.buttonColors(containerColor = DeepTealPanel, contentColor = SandCream),
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 4.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("select_food_${item.id}"),
        ) {
          Text("Use", fontFamily = FredokaFont, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun FishShopGridCard(
  species: GameConfig.FishSpecies,
  buyCheck: MarketEngine.BuyFishCheck,
  onBuyClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val sprites = remember(species.id) { FishSprites.get(species.id) }
  val canBuy = buyCheck is MarketEngine.BuyFishCheck.Allowed

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .background(SeafoamCard)
      .border(width = 1.5.dp, color = if (species.isBasic) SeafoamStroke else SunnyYellowDark, shape = RoundedCornerShape(16.dp))
      .padding(8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(78.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(Brush.verticalGradient(listOf(Color(0xFF1A5E75), Color(0xFF0E3C4F))))
        .border(1.dp, DeepTealStroke.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
        .padding(4.dp),
      contentAlignment = Alignment.Center,
    ) {
      PixelSprite(bitmap = sprites.frameA, contentDescription = species.displayName, modifier = Modifier.fillMaxSize())
    }
    Spacer(Modifier.height(5.dp))
    Text(species.displayName, fontFamily = FredokaFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SeafoamTextDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text(species.tagline, fontFamily = NunitoFont, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = DeepTealPanel, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Spacer(Modifier.height(3.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
      CoinArt(modifier = Modifier.size(14.dp))
      Spacer(Modifier.width(3.dp))
      Text("${species.price}", fontFamily = FredokaFont, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = DeepTealStroke)
    }
    Spacer(Modifier.height(5.dp))
    Button(
      onClick = onBuyClick,
      enabled = canBuy,
      colors = ButtonDefaults.buttonColors(containerColor = CoralMain, contentColor = CoralOnMain),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("buy_species_${species.id}"),
    ) {
      val label = if (buyCheck is MarketEngine.BuyFishCheck.TankFull) stringResource(R.string.fish_tank_full) else stringResource(R.string.shop_buy)
      Text(label, fontFamily = FredokaFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
    }
  }
}

@Composable
private fun MarketFishGridCard(
  fish: FishEntity,
  effectiveNowMs: Long,
  releaseCheck: MarketEngine.ReleaseCheck,
  onReleaseClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val species = remember(fish.speciesId) { GameConfig.findSpecies(fish.speciesId) }
  val sprites = remember(fish.speciesId) { FishSprites.get(fish.speciesId) }
  val daysOwned = remember(fish.addedAtEpochMs, effectiveNowMs) { CareEngine.daysInTank(fish.addedAtEpochMs, effectiveNowMs) }
  val refund = GameConfig.fishReleasePrice(fish.speciesId)

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .background(SeafoamCard)
      .border(1.5.dp, if (releaseCheck is MarketEngine.ReleaseCheck.Allowed) KelpGreen else SeafoamStroke, RoundedCornerShape(16.dp))
      .padding(8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(74.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(Brush.verticalGradient(listOf(Color(0xFF1A5E75), Color(0xFF0E3C4F))))
        .padding(4.dp),
      contentAlignment = Alignment.Center,
    ) {
      PixelSprite(bitmap = sprites.frameA, contentDescription = fish.name, modifier = Modifier.fillMaxSize())
    }
    Spacer(Modifier.height(4.dp))
    Text(fish.name, fontFamily = FredokaFont, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SeafoamTextDark, maxLines = 1)
    Text(species.displayName, fontFamily = NunitoFont, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = DeepTealPanel, maxLines = 1)
    Text(
      text = when (daysOwned) {
        0 -> stringResource(R.string.fish_days_today)
        1 -> stringResource(R.string.fish_days_one)
        else -> stringResource(R.string.fish_days_many, daysOwned)
      },
      fontFamily = NunitoFont,
      fontSize = 10.sp,
      color = DeepTealPanel.copy(alpha = 0.8f),
    )
    Spacer(Modifier.height(5.dp))
    when (releaseCheck) {
      is MarketEngine.ReleaseCheck.Allowed -> Button(
        onClick = onReleaseClick,
        colors = ButtonDefaults.buttonColors(containerColor = SunnyYellow, contentColor = SeafoamTextDark),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("release_fish_${fish.id}"),
      ) {
        CoinArt(modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text("+$refund", fontFamily = FredokaFont, fontWeight = FontWeight.Bold, fontSize = 13.sp)
      }
      MarketEngine.ReleaseCheck.LastFish -> OutlinedButton(onClick = {}, enabled = false, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) {
        Text(stringResource(R.string.market_last_fish), fontFamily = FredokaFont, fontSize = 10.sp, maxLines = 1)
      }
      is MarketEngine.ReleaseCheck.TooYoung -> OutlinedButton(onClick = {}, enabled = false, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) {
        Text(CareEngine.formatShortDuration(releaseCheck.remainingMs), fontFamily = FredokaFont, fontSize = 11.sp, maxLines = 1)
      }
      MarketEngine.ReleaseCheck.LockedByLevel -> Unit
    }
  }
}

@Composable
private fun LockedTabCard(
  title: String,
  description: String,
  levelNeeded: Int,
  currentLevel: Int,
) {
  PixelPanel(
    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    backgroundColor = TankPanelDark,
    borderColor = TankBorderHighlight.copy(alpha = 0.6f),
    contentPadding = 20.dp,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
      Box(
        modifier = Modifier
          .size(60.dp)
          .background(TankPanelElevated, RoundedCornerShape(14.dp))
          .border(1.5.dp, CoinGold.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Default.Lock, null, tint = CoinGold, modifier = Modifier.size(30.dp))
      }
      Spacer(Modifier.height(10.dp))
      Text(title, style = MaterialTheme.typography.headlineSmall, color = SandCream)
      Spacer(Modifier.height(4.dp))
      Text(description, style = MaterialTheme.typography.bodyLarge, color = SandMuted, textAlign = TextAlign.Center)
      Spacer(Modifier.height(8.dp))
      Text("Your level: $currentLevel / $levelNeeded", style = MaterialTheme.typography.labelLarge, color = AquaPrimary)
    }
  }
}

@Composable
private fun NameNewFishDialog(
  species: GameConfig.FishSpecies,
  onConfirm: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember(species.id) { mutableStateOf(GameConfig.randomCuteName()) }
  var confirmingName by remember(species.id) { mutableStateOf(false) }
  val validation = remember(name) { GameConfig.validateName(name) }
  val canSave = validation is GameConfig.NameValidation.Valid
  val cleanName = remember(name) { GameConfig.sanitizeName(name) }
  val sprites = remember(species.id) { FishSprites.get(species.id) }

  if (confirmingName) {
    PermanentNameConfirmDialog(
      message = stringResource(R.string.confirm_fish_name_body, cleanName),
      onEdit = { confirmingName = false },
      onConfirm = {
        confirmingName = false
        onConfirm(cleanName)
      },
    )
    return
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      decorFitsSystemWindows = false,
      usePlatformDefaultWidth = false,
    ),
  ) {
    KeepDialogImmersive()
    Box(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
        .imePadding()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      contentAlignment = Alignment.TopCenter,
    ) {
      PixelPanel(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 560.dp),
        backgroundColor = TankPanelDark,
        borderColor = AquaPrimary,
        borderWidth = 2.5.dp,
        contentPadding = 12.dp,
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            PixelSprite(
              bitmap = sprites.frameA,
              contentDescription = species.displayName,
              modifier = Modifier.size(width = 52.dp, height = 36.dp),
            )
            OutlinedTextField(
              value = name,
              onValueChange = { if (it.length <= 20) name = it },
              singleLine = true,
              label = { Text(stringResource(R.string.buy_fish_dialog_title, species.displayName)) },
              isError = !canSave,
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AquaPrimary,
                unfocusedBorderColor = TankBorderHighlight,
                focusedLabelColor = AquaPrimary,
                unfocusedLabelColor = SandMuted,
                focusedTextColor = SandCream,
                unfocusedTextColor = SandCream,
                cursorColor = AquaPrimary,
              ),
              modifier = Modifier.weight(1f).testTag("new_fish_name_input"),
            )
            IconButton(
              onClick = { name = GameConfig.randomCuteName(excluding = name) },
              modifier = Modifier
                .background(TankPanelElevated, RoundedCornerShape(8.dp))
                .border(1.dp, TankBorderHighlight, RoundedCornerShape(8.dp))
                .testTag("new_fish_random_name"),
            ) {
              Icon(Icons.Default.Casino, stringResource(R.string.random_name_cd), tint = CoinGold)
            }
            Button(
              onClick = { confirmingName = true },
              enabled = canSave,
              colors = ButtonDefaults.buttonColors(containerColor = CoralMain, contentColor = CoralOnMain),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.height(48.dp).testTag("new_fish_confirm_button"),
            ) {
              Text(stringResource(R.string.confirm_button), style = MaterialTheme.typography.labelLarge)
            }
          }
          Spacer(Modifier.height(4.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            val hint = when (validation) {
              GameConfig.NameValidation.TooShort -> stringResource(R.string.name_error_empty)
              GameConfig.NameValidation.TooLong -> stringResource(R.string.name_error_too_long)
              is GameConfig.NameValidation.Valid -> "${validation.name.length} / ${GameConfig.NAME_MAX_LENGTH} · ${species.price} coins"
            }
            Text(hint, style = MaterialTheme.typography.labelSmall, color = if (canSave) SandMuted else SickCoral)
            OutlinedButton(
              onClick = onDismiss,
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.height(48.dp),
            ) {
              Text(stringResource(R.string.cancel_button), style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ReleaseConfirmDialog(
  fish: FishEntity,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val species = remember(fish.speciesId) { GameConfig.findSpecies(fish.speciesId) }
  val refund = GameConfig.fishReleasePrice(fish.speciesId)

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(decorFitsSystemWindows = false),
  ) {
    KeepDialogImmersive()
    PixelPanel(
      modifier = Modifier.fillMaxWidth().testTag("release_confirm_dialog"),
      backgroundColor = TankPanelDark,
      borderColor = SickCoral,
      borderWidth = 2.5.dp,
      contentPadding = 18.dp,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.market_confirm_title, fish.name), style = MaterialTheme.typography.headlineSmall, color = SandCream)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.market_confirm_body, fish.name, species.displayName, refund), style = MaterialTheme.typography.bodyLarge, color = SandMuted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f).height(48.dp)) {
            Text(stringResource(R.string.cancel_button), style = MaterialTheme.typography.labelLarge)
          }
          Button(
            onClick = onConfirm,
            colors = ButtonDefaults.buttonColors(containerColor = SickCoral, contentColor = AbyssDeep),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("release_confirm_button"),
          ) {
            Text(stringResource(R.string.market_confirm_action), style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }
  }
}
