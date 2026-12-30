package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BubbleChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.game.FishFacts
import com.example.game.GameConfig
import com.example.game.GameUiState
import com.example.game.MiniGameEngine
import com.example.game.TankAudioManager
import com.example.game.sprites.FishSprites
import com.example.ui.art.CoinArt
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.CoralMain
import com.example.ui.theme.CreamBubbleBottom
import com.example.ui.theme.CreamBubbleTop
import com.example.ui.theme.CreamIconInk
import com.example.ui.theme.DeepTealDark
import com.example.ui.theme.DeepTealHighlight
import com.example.ui.theme.DeepTealPanel
import com.example.ui.theme.DeepTealRaised
import com.example.ui.theme.DeepTealStroke
import com.example.ui.theme.FredokaFont
import com.example.ui.theme.LiquidCleanliness
import com.example.ui.theme.LiquidFullness
import com.example.ui.theme.NunitoFont
import com.example.ui.theme.SandCream
import com.example.ui.theme.SandMuted
import com.example.ui.theme.SeafoamCard
import com.example.ui.theme.SeafoamCardMuted
import com.example.ui.theme.SeafoamStroke
import com.example.ui.theme.SeafoamTextDark
import com.example.ui.theme.SeafoamTextMuted
import com.example.ui.theme.SickCoral
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SunnyYellowLight
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private enum class GamesView {
  MENU,
  FISH_MATCH,
  BUBBLE_POP,
  FACT_BOOK,
}

@Composable
fun GamesScreen(
  uiState: GameUiState,
  onAwardCoins: (Int, (MiniGameEngine.MiniGameRewardResult) -> Unit) -> Unit,
  onPlaySfx: (TankAudioManager.Sfx) -> Unit,
  onBack: () -> Unit,
) {
  var currentView by remember { mutableStateOf(GamesView.MENU) }

  BackHandler {
    if (currentView == GamesView.MENU) {
      onBack()
    } else {
      currentView = GamesView.MENU
    }
  }

  val headerTitle = when (currentView) {
    GamesView.MENU -> stringResource(R.string.games_title)
    GamesView.FISH_MATCH -> stringResource(R.string.games_fish_match_title)
    GamesView.BUBBLE_POP -> stringResource(R.string.games_bubble_pop_title)
    GamesView.FACT_BOOK -> stringResource(R.string.games_fact_book_title)
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(Color(0xFF1A6D80), Color(0xFF0E4552), DeepTealDark),
        ),
      ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top + WindowInsetsSides.Bottom))
        .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
      // Compact Landscape Header Bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          color = SeafoamCard,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .size(48.dp)
            .border(2.dp, DeepTealStroke, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable {
              if (currentView == GamesView.MENU) {
                onBack()
              } else {
                currentView = GamesView.MENU
              }
            }
            .testTag("games_back_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.back_button),
              tint = SeafoamTextDark,
              modifier = Modifier.size(22.dp),
            )
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = headerTitle,
            fontFamily = FredokaFont,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = SandCream,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = if (uiState.clockMovedBack) {
              stringResource(R.string.games_clock_paused)
            } else {
              stringResource(R.string.games_daily_cap_note)
            },
            fontFamily = NunitoFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = if (uiState.clockMovedBack) SickCoral else SandMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        // Shared daily mini-game coins pill
        val capReached = uiState.miniGameCoinsToday >= GameConfig.MINIGAME_DAILY_COIN_LIMIT && !uiState.clockMovedBack
        Surface(
          color = DeepTealPanel,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.border(
            2.dp,
            if (uiState.clockMovedBack) SickCoral else if (capReached) CoralMain else SunnyYellow,
            RoundedCornerShape(14.dp),
          ),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          ) {
            if (uiState.clockMovedBack) {
              Icon(Icons.Outlined.Schedule, null, tint = SickCoral, modifier = Modifier.size(16.dp))
            } else {
              CoinArt(modifier = Modifier.size(18.dp))
            }
            Text(
              text = stringResource(
                R.string.games_daily_coins,
                uiState.miniGameCoinsToday,
                GameConfig.MINIGAME_DAILY_COIN_LIMIT,
              ),
              fontFamily = FredokaFont,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
              color = if (capReached) SunnyYellowLight else SandCream,
              maxLines = 1,
            )
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      // Body area
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
      ) {
        AnimatedContent(
          targetState = currentView,
          transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
          label = "games_content",
        ) { view ->
          when (view) {
            GamesView.MENU -> GamesMenuContent(
              unlockedFactCount = uiState.unlockedFactIds.size,
              totalFactCount = FishFacts.ALL.size,
              capReached = uiState.miniGameCoinsToday >= GameConfig.MINIGAME_DAILY_COIN_LIMIT && !uiState.clockMovedBack,
              onOpenFishMatch = { currentView = GamesView.FISH_MATCH },
              onOpenBubblePop = { currentView = GamesView.BUBBLE_POP },
              onOpenFactBook = { currentView = GamesView.FACT_BOOK },
            )

            GamesView.FISH_MATCH -> FishMatchGame(
              clockMovedBack = uiState.clockMovedBack,
              onAwardCoins = onAwardCoins,
              onPlaySfx = onPlaySfx,
            )

            GamesView.BUBBLE_POP -> BubblePopGame(
              clockMovedBack = uiState.clockMovedBack,
              onAwardCoins = onAwardCoins,
              onPlaySfx = onPlaySfx,
            )

            GamesView.FACT_BOOK -> FactBookView(
              unlockedFactIds = uiState.unlockedFactIds,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun GamesMenuContent(
  unlockedFactCount: Int,
  totalFactCount: Int,
  capReached: Boolean,
  onOpenFishMatch: () -> Unit,
  onOpenBubblePop: () -> Unit,
  onOpenFactBook: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f, fill = false),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      GameMenuCard(
        title = stringResource(R.string.games_fish_match_title),
        description = stringResource(R.string.games_fish_match_desc),
        badge = if (capReached) stringResource(R.string.games_cap_reached) else "+${GameConfig.FISH_MATCH_WIN_COINS} coins/win",
        badgeColor = if (capReached) CoralMain else SunnyYellow,
        badgeTextColor = if (capReached) Color.White else DeepTealStroke,
        buttonLabel = stringResource(R.string.games_play_button),
        accentColor = LiquidCleanliness,
        icon = {
          Icon(
            imageVector = Icons.Default.GridView,
            contentDescription = null,
            tint = CreamIconInk,
            modifier = Modifier.size(30.dp),
          )
        },
        onClick = onOpenFishMatch,
        testTag = "menu_fish_match_card",
        modifier = Modifier.weight(1f),
      )

      GameMenuCard(
        title = stringResource(R.string.games_bubble_pop_title),
        description = stringResource(R.string.games_bubble_pop_desc),
        badge = if (capReached) stringResource(R.string.games_cap_reached) else "Up to ${GameConfig.BUBBLE_POP_MAX_COINS_PER_ROUND} coins",
        badgeColor = if (capReached) CoralMain else SunnyYellow,
        badgeTextColor = if (capReached) Color.White else DeepTealStroke,
        buttonLabel = stringResource(R.string.games_play_button),
        accentColor = LiquidFullness,
        icon = {
          Icon(
            imageVector = Icons.Default.BubbleChart,
            contentDescription = null,
            tint = CreamIconInk,
            modifier = Modifier.size(32.dp),
          )
        },
        onClick = onOpenBubblePop,
        testTag = "menu_bubble_pop_card",
        modifier = Modifier.weight(1f),
      )

      GameMenuCard(
        title = stringResource(R.string.games_fact_book_title),
        description = stringResource(R.string.games_fact_book_desc, unlockedFactCount, totalFactCount),
        badge = "$unlockedFactCount / $totalFactCount",
        badgeColor = AquaPrimary,
        badgeTextColor = DeepTealStroke,
        buttonLabel = stringResource(R.string.settings_about_button),
        accentColor = SunnyYellow,
        icon = {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.MenuBook,
            contentDescription = null,
            tint = CreamIconInk,
            modifier = Modifier.size(30.dp),
          )
        },
        onClick = onOpenFactBook,
        testTag = "menu_fact_book_card",
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun GameMenuCard(
  title: String,
  description: String,
  badge: String,
  badgeColor: Color,
  badgeTextColor: Color,
  buttonLabel: String,
  accentColor: Color,
  icon: @Composable () -> Unit,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = SeafoamCard,
    shape = RoundedCornerShape(22.dp),
    modifier = modifier
      .height(220.dp)
      .border(3.dp, DeepTealStroke, RoundedCornerShape(22.dp))
      .clip(RoundedCornerShape(22.dp))
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 12.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Box(
        modifier = Modifier
          .size(56.dp)
          .clip(CircleShape)
          .background(Brush.verticalGradient(listOf(CreamBubbleTop, CreamBubbleBottom)))
          .border(2.5.dp, accentColor, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        icon()
      }

      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = title,
          fontFamily = FredokaFont,
          fontWeight = FontWeight.Bold,
          fontSize = 17.sp,
          color = SeafoamTextDark,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Text(
          text = description,
          fontFamily = NunitoFont,
          fontWeight = FontWeight.SemiBold,
          fontSize = 11.5.sp,
          color = SeafoamTextMuted,
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Surface(
        color = badgeColor,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.border(1.5.dp, DeepTealStroke, RoundedCornerShape(10.dp)),
      ) {
        Text(
          text = badge,
          fontFamily = FredokaFont,
          fontWeight = FontWeight.Bold,
          fontSize = 11.sp,
          color = badgeTextColor,
          maxLines = 1,
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
        )
      }

      CoralPrimaryButton(
        text = buttonLabel,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

// =====================================================================
// FISH MATCH (12 cards, 6 pairs, 10 coins/win, shared 50/day cap, no XP)
// =====================================================================

private data class MatchCardState(
  val uid: Int,
  val speciesId: String,
  val speciesName: String,
  val isFlipped: Boolean = false,
  val isMatched: Boolean = false,
)

private fun buildMatchDeck(): List<MatchCardState> {
  val chosen = GameConfig.FISH_SPECIES.shuffled().take(GameConfig.FISH_MATCH_PAIR_COUNT)
  val cards = mutableListOf<MatchCardState>()
  var nextUid = 1
  for (species in chosen) {
    cards.add(MatchCardState(uid = nextUid++, speciesId = species.id, speciesName = species.displayName))
    cards.add(MatchCardState(uid = nextUid++, speciesId = species.id, speciesName = species.displayName))
  }
  return cards.shuffled()
}

@Composable
private fun FishMatchGame(
  clockMovedBack: Boolean,
  onAwardCoins: (Int, (MiniGameEngine.MiniGameRewardResult) -> Unit) -> Unit,
  onPlaySfx: (TankAudioManager.Sfx) -> Unit,
) {
  var deck by remember { mutableStateOf(buildMatchDeck()) }
  var selectedIndices by remember { mutableStateOf<List<Int>>(emptyList()) }
  var moves by remember { mutableIntStateOf(0) }
  var isChecking by remember { mutableStateOf(false) }
  var hasWon by remember { mutableStateOf(false) }
  var lastReward by remember { mutableStateOf<MiniGameEngine.MiniGameRewardResult?>(null) }

  val matchedPairs = deck.count { it.isMatched } / 2

  fun resetGame() {
    deck = buildMatchDeck()
    selectedIndices = emptyList()
    moves = 0
    isChecking = false
    hasWon = false
    lastReward = null
  }

  LaunchedEffect(selectedIndices) {
    if (selectedIndices.size == 2) {
      isChecking = true
      val firstIdx = selectedIndices[0]
      val secondIdx = selectedIndices[1]
      val firstCard = deck[firstIdx]
      val secondCard = deck[secondIdx]
      moves += 1

      if (firstCard.speciesId == secondCard.speciesId) {
        delay(260L)
        deck = deck.mapIndexed { idx, card ->
          if (idx == firstIdx || idx == secondIdx) card.copy(isMatched = true, isFlipped = true) else card
        }
        selectedIndices = emptyList()
        isChecking = false
        onPlaySfx(TankAudioManager.Sfx.HEART)

        if (deck.all { it.isMatched } && !hasWon) {
          hasWon = true
          onAwardCoins(GameConfig.FISH_MATCH_WIN_COINS) { result ->
            lastReward = result
          }
        }
      } else {
        delay(680L)
        deck = deck.mapIndexed { idx, card ->
          if (idx == firstIdx || idx == secondIdx) card.copy(isFlipped = false) else card
        }
        selectedIndices = emptyList()
        isChecking = false
      }
    }
  }

  Column(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Sub-header status bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        MiniStatPill("Pairs: $matchedPairs/${GameConfig.FISH_MATCH_PAIR_COUNT}")
        MiniStatPill("Moves: $moves")
      }
      Surface(
        color = DeepTealRaised,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .height(48.dp)
          .border(1.5.dp, SeafoamStroke, RoundedCornerShape(12.dp))
          .clip(RoundedCornerShape(12.dp))
          .clickable { resetGame() }
          .testTag("fish_match_restart_button"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          modifier = Modifier.padding(horizontal = 12.dp),
        ) {
          Icon(Icons.Default.Refresh, null, tint = SandCream, modifier = Modifier.size(18.dp))
          Text(
            text = stringResource(R.string.games_play_again),
            fontFamily = FredokaFont,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = SandCream,
          )
        }
      }
    }

    // 4 x 3 landscape card grid (fits 6.5" landscape with zero scroll)
    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        for (rowIdx in 0 until 3) {
          Row(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            for (colIdx in 0 until 4) {
              val cardIdx = rowIdx * 4 + colIdx
              val card = deck[cardIdx]
              FishMatchCard(
                card = card,
                onClick = {
                  if (!isChecking && !card.isFlipped && !card.isMatched && selectedIndices.size < 2) {
                    onPlaySfx(TankAudioManager.Sfx.BUBBLE)
                    deck = deck.mapIndexed { idx, item ->
                      if (idx == cardIdx) item.copy(isFlipped = true) else item
                    }
                    selectedIndices = selectedIndices + cardIdx
                  }
                },
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight()
                  .testTag("match_card_$cardIdx"),
              )
            }
          }
        }
      }

      if (hasWon) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99062026)),
          contentAlignment = Alignment.Center,
        ) {
          Surface(
            color = SeafoamCard,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
              .widthIn(max = 360.dp)
              .border(3.dp, DeepTealStroke, RoundedCornerShape(22.dp))
              .testTag("fish_match_win_dialog"),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = "You matched them all!",
                fontFamily = FredokaFont,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = SeafoamTextDark,
              )
              Spacer(Modifier.height(4.dp))
              val reward = lastReward
              val rewardText = when {
                clockMovedBack -> stringResource(R.string.games_clock_paused)
                reward == null -> "+${GameConfig.FISH_MATCH_WIN_COINS} coins"
                reward.grantedCoins > 0 -> "+${reward.grantedCoins} coins (${reward.earnedTodayAfter}/${GameConfig.MINIGAME_DAILY_COIN_LIMIT} today)"
                else -> "${stringResource(R.string.games_cap_reached)} — no coins added"
              }
              Text(
                text = "Moves: $moves · $rewardText",
                fontFamily = NunitoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = if (clockMovedBack) SickCoral else CoralMain,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(10.dp))
              CoralPrimaryButton(
                text = stringResource(R.string.games_play_again),
                onClick = { resetGame() },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("fish_match_play_again_button"),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FishMatchCard(
  card: MatchCardState,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val revealed = card.isFlipped || card.isMatched
  val flipScaleX by animateFloatAsState(
    targetValue = if (revealed) 1f else 0.96f,
    animationSpec = tween(180),
    label = "card_scale",
  )
  val sprites = remember(card.speciesId) { FishSprites.get(card.speciesId, 0) }

  Surface(
    color = when {
      card.isMatched -> Color(0xFFD5F7DF)
      card.isFlipped -> SeafoamCard
      else -> DeepTealPanel
    },
    shape = RoundedCornerShape(16.dp),
    modifier = modifier
      .graphicsLayer { scaleX = flipScaleX }
      .border(
        width = if (card.isMatched) 3.dp else 2.dp,
        color = when {
          card.isMatched -> LiquidFullness
          card.isFlipped -> SunnyYellow
          else -> DeepTealHighlight
        },
        shape = RoundedCornerShape(16.dp),
      )
      .clip(RoundedCornerShape(16.dp))
      .clickable(enabled = !revealed, onClick = onClick),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(6.dp),
      contentAlignment = Alignment.Center,
    ) {
      if (revealed) {
        Column(
          modifier = Modifier.fillMaxSize(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(Brush.verticalGradient(listOf(Color(0xFF1A5E75), Color(0xFF0E3C4F))))
              .padding(4.dp),
            contentAlignment = Alignment.Center,
          ) {
            PixelSprite(
              bitmap = sprites.frameA,
              contentDescription = card.speciesName,
              modifier = Modifier.fillMaxSize(),
            )
            if (card.isMatched) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = LiquidFullness,
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .size(16.dp),
              )
            }
          }
          Spacer(Modifier.height(2.dp))
          Text(
            text = card.speciesName,
            fontFamily = FredokaFont,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = SeafoamTextDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      } else {
        // Card back: soft cream bubble emblem
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(0x337CEAF5))
            .border(1.5.dp, Color(0x99B4F6FF), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "?",
            fontFamily = FredokaFont,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = SandCream,
          )
        }
      }
    }
  }
}

// =====================================================================
// BUBBLE POP (30s round, 1 coin / 5 pops, max 10/round, shared 50/day cap)
// =====================================================================

private class PopBubble(
  val id: Int,
  val baseX: Float,
  var y: Float,
  val radiusDp: Float,
  val speed: Float,
  val wobblePhase: Float,
  val wobbleAmp: Float,
  val hueShift: Int,
)

private class PopBurst(
  val x: Float,
  val y: Float,
  val radiusDp: Float,
  var age: Float = 0f,
)

private enum class BubblePopPhase {
  READY,
  PLAYING,
  FINISHED,
}

@Composable
private fun BubblePopGame(
  clockMovedBack: Boolean,
  onAwardCoins: (Int, (MiniGameEngine.MiniGameRewardResult) -> Unit) -> Unit,
  onPlaySfx: (TankAudioManager.Sfx) -> Unit,
) {
  var phase by remember { mutableStateOf(BubblePopPhase.READY) }
  var timeLeftSec by remember { mutableIntStateOf(GameConfig.BUBBLE_POP_DURATION_SEC) }
  var poppedCount by remember { mutableIntStateOf(0) }
  var lastReward by remember { mutableStateOf<MiniGameEngine.MiniGameRewardResult?>(null) }

  val bubbles = remember { mutableStateListOf<PopBubble>() }
  val bursts = remember { mutableStateListOf<PopBurst>() }
  var nextBubbleId by remember { mutableIntStateOf(1) }
  var frameClockSec by remember { mutableStateOf(0f) }

  fun spawnBubble(startY: Float = 1.1f): PopBubble {
    val id = nextBubbleId++
    return PopBubble(
      id = id,
      baseX = Random.nextFloat() * 0.80f + 0.10f,
      y = startY,
      radiusDp = 26f + Random.nextFloat() * 14f,
      speed = 0.22f + Random.nextFloat() * 0.17f,
      wobblePhase = Random.nextFloat() * (2f * PI.toFloat()),
      wobbleAmp = 0.015f + Random.nextFloat() * 0.025f,
      hueShift = id % 3,
    )
  }

  fun startRound() {
    bubbles.clear()
    bursts.clear()
    poppedCount = 0
    timeLeftSec = GameConfig.BUBBLE_POP_DURATION_SEC
    lastReward = null
    repeat(8) { i ->
      bubbles.add(spawnBubble(startY = 0.20f + i * 0.13f))
    }
    phase = BubblePopPhase.PLAYING
  }

  // Countdown timer
  LaunchedEffect(phase) {
    if (phase == BubblePopPhase.PLAYING) {
      while (timeLeftSec > 0 && phase == BubblePopPhase.PLAYING) {
        delay(1000L)
        timeLeftSec -= 1
      }
      if (phase == BubblePopPhase.PLAYING) {
        phase = BubblePopPhase.FINISHED
        val earned = MiniGameEngine.bubblePopCoinsForCount(poppedCount)
        onAwardCoins(earned) { result ->
          lastReward = result
        }
      }
    }
  }

  // Smooth frame loop for rising bubbles and pop bursts
  LaunchedEffect(phase) {
    if (phase != BubblePopPhase.PLAYING) return@LaunchedEffect
    var lastNanos = 0L
    while (phase == BubblePopPhase.PLAYING) {
      withFrameNanos { nanos ->
        val dt = if (lastNanos == 0L) 0.016f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
        lastNanos = nanos
        frameClockSec += dt

        for (i in bubbles.indices.reversed()) {
          val b = bubbles[i]
          b.y -= b.speed * dt
          if (b.y < -0.14f) {
            bubbles[i] = spawnBubble(startY = 1.08f + Random.nextFloat() * 0.14f)
          }
        }
        while (bubbles.size < 9) {
          bubbles.add(spawnBubble(startY = 1.06f + Random.nextFloat() * 0.25f))
        }

        for (i in bursts.indices.reversed()) {
          val burst = bursts[i]
          burst.age += dt
          if (burst.age >= 0.35f) {
            bursts.removeAt(i)
          }
        }
      }
    }
  }

  val pendingCoins = MiniGameEngine.bubblePopCoinsForCount(poppedCount)

  Column(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // HUD Row
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        color = if (timeLeftSec <= 5 && phase == BubblePopPhase.PLAYING) SickCoral else DeepTealPanel,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.border(1.5.dp, SunnyYellow, RoundedCornerShape(12.dp)),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Icon(Icons.Default.Timer, null, tint = SandCream, modifier = Modifier.size(16.dp))
          Text(
            text = "${timeLeftSec}s",
            fontFamily = FredokaFont,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = SandCream,
          )
        }
      }

      MiniStatPill("Popped: $poppedCount")
      MiniStatPill("Coins: $pendingCoins/${GameConfig.BUBBLE_POP_MAX_COINS_PER_ROUND}")
    }

    // Playfield
    BoxWithConstraints(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .background(
          Brush.verticalGradient(
            colors = listOf(Color(0xFF2896AD), Color(0xFF14647B), Color(0xFF0A394A)),
          ),
        )
        .border(3.dp, DeepTealStroke, RoundedCornerShape(20.dp)),
    ) {
      val widthPx = constraints.maxWidth.toFloat()
      val heightPx = constraints.maxHeight.toFloat()
      val density = LocalDensity.current

      // Ambient underwater bubble bursts & glossy bubbles
      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .pointerInput(phase) {
            if (phase != BubblePopPhase.PLAYING) return@pointerInput
            detectTapGestures { tap ->
              var hitIndex = -1
              var bestDist = Float.MAX_VALUE
              for (i in bubbles.indices) {
                val b = bubbles[i]
                val wobbleX = sin(frameClockSec * 2.1f + b.wobblePhase) * b.wobbleAmp
                val cx = (b.baseX + wobbleX) * widthPx
                val cy = b.y * heightPx
                val visualR = with(density) { b.radiusDp.dp.toPx() }
                val hitR = maxOf(visualR * 1.25f, with(density) { 28.dp.toPx() })
                val dx = tap.x - cx
                val dy = tap.y - cy
                val d2 = dx * dx + dy * dy
                if (d2 <= hitR * hitR && d2 < bestDist) {
                  bestDist = d2
                  hitIndex = i
                }
              }
              if (hitIndex >= 0) {
                val popped = bubbles[hitIndex]
                val wobbleX = sin(frameClockSec * 2.1f + popped.wobblePhase) * popped.wobbleAmp
                val cx = (popped.baseX + wobbleX) * widthPx
                val cy = popped.y * heightPx
                bursts.add(PopBurst(x = cx, y = cy, radiusDp = popped.radiusDp))
                bubbles[hitIndex] = spawnBubble(startY = 1.12f + Random.nextFloat() * 0.16f)
                poppedCount += 1
                onPlaySfx(TankAudioManager.Sfx.BUBBLE)
              }
            }
          }
          .testTag("bubble_pop_field"),
      ) {
        // Soft water sun rays
        drawLine(
          color = Color(0x18FFFFFF),
          start = Offset(size.width * 0.18f, 0f),
          end = Offset(size.width * 0.34f, size.height),
          strokeWidth = 70f,
        )
        drawLine(
          color = Color(0x14FFFFFF),
          start = Offset(size.width * 0.62f, 0f),
          end = Offset(size.width * 0.78f, size.height),
          strokeWidth = 55f,
        )

        // Pop bursts
        bursts.forEach { burst ->
          val progress = (burst.age / 0.35f).coerceIn(0f, 1f)
          val baseR = burst.radiusDp.dp.toPx()
          val ringR = baseR * (1f + progress * 0.9f)
          drawCircle(
            color = Color.White.copy(alpha = (1f - progress) * 0.85f),
            radius = ringR,
            center = Offset(burst.x, burst.y),
            style = Stroke(width = 3.dp.toPx() * (1f - progress * 0.5f)),
          )
        }

        // Interactive bubbles
        bubbles.forEach { b ->
          val wobbleX = sin(frameClockSec * 2.1f + b.wobblePhase) * b.wobbleAmp
          val cx = (b.baseX + wobbleX) * size.width
          val cy = b.y * size.height
          val r = b.radiusDp.dp.toPx()
          val tint = when (b.hueShift) {
            0 -> Color(0x99A5F5FF)
            1 -> Color(0x99B5FFD9)
            else -> Color(0x99FFEBA3)
          }
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(Color(0x55FFFFFF), tint, Color(0xAA46BFD4)),
              center = Offset(cx - r * 0.25f, cy - r * 0.25f),
              radius = r * 1.15f,
            ),
            radius = r,
            center = Offset(cx, cy),
          )
          drawCircle(
            color = Color(0xEEFFFFFF),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 2.dp.toPx()),
          )
          // Glossy crescent highlight
          drawCircle(
            color = Color(0xE6FFFFFF),
            radius = r * 0.22f,
            center = Offset(cx - r * 0.34f, cy - r * 0.34f),
          )
        }
      }

      if (phase == BubblePopPhase.READY) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color(0x88062026)),
          contentAlignment = Alignment.Center,
        ) {
          Surface(
            color = SeafoamCard,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
              .widthIn(max = 350.dp)
              .border(3.dp, DeepTealStroke, RoundedCornerShape(22.dp)),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = stringResource(R.string.games_bubble_pop_title),
                fontFamily = FredokaFont,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = SeafoamTextDark,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = stringResource(R.string.games_bubble_pop_desc),
                fontFamily = NunitoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = SeafoamTextMuted,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(12.dp))
              CoralPrimaryButton(
                text = stringResource(R.string.games_start_round),
                onClick = { startRound() },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("bubble_pop_start_button"),
              )
            }
          }
        }
      }

      if (phase == BubblePopPhase.FINISHED) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99062026)),
          contentAlignment = Alignment.Center,
        ) {
          Surface(
            color = SeafoamCard,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
              .widthIn(max = 360.dp)
              .border(3.dp, DeepTealStroke, RoundedCornerShape(22.dp))
              .testTag("bubble_pop_summary_dialog"),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = "Time's up!",
                fontFamily = FredokaFont,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = SeafoamTextDark,
              )
              Spacer(Modifier.height(4.dp))
              val reward = lastReward
              val rewardText = when {
                clockMovedBack -> stringResource(R.string.games_clock_paused)
                pendingCoins == 0 -> "Pop 5 bubbles to earn a coin!"
                reward == null -> "+$pendingCoins coins"
                reward.grantedCoins > 0 -> "+${reward.grantedCoins} coins (${reward.earnedTodayAfter}/${GameConfig.MINIGAME_DAILY_COIN_LIMIT} today)"
                else -> "${stringResource(R.string.games_cap_reached)} — no coins added"
              }
              Text(
                text = "Bubbles popped: $poppedCount",
                fontFamily = FredokaFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = DeepTealPanel,
              )
              Text(
                text = rewardText,
                fontFamily = NunitoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = if (clockMovedBack) SickCoral else CoralMain,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(10.dp))
              CoralPrimaryButton(
                text = stringResource(R.string.games_play_again),
                onClick = { startRound() },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("bubble_pop_play_again_button"),
              )
            }
          }
        }
      }
    }
  }
}

// =====================================================================
// FACT BOOK (All 15 fish facts discovered from floating bottles, no coins)
// =====================================================================

@Composable
private fun FactBookView(
  unlockedFactIds: Set<String>,
) {
  LazyVerticalGrid(
    columns = GridCells.Fixed(3),
    modifier = Modifier
      .fillMaxSize()
      .testTag("fact_book_grid"),
    contentPadding = PaddingValues(vertical = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    items(FishFacts.ALL, key = { it.speciesId }) { entry ->
      val isUnlocked = entry.speciesId in unlockedFactIds
      val sprites = remember(entry.speciesId) { FishSprites.get(entry.speciesId, 0) }
      Surface(
        color = if (isUnlocked) SeafoamCard else DeepTealPanel.copy(alpha = 0.85f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .height(104.dp)
          .border(
            width = 2.dp,
            color = if (isUnlocked) SunnyYellow else DeepTealHighlight,
            shape = RoundedCornerShape(16.dp),
          ),
      ) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier = Modifier
              .size(width = 64.dp, height = 54.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(
                if (isUnlocked) {
                  Brush.verticalGradient(listOf(Color(0xFF1A5E75), Color(0xFF0E3C4F)))
                } else {
                  Brush.verticalGradient(listOf(Color(0xFF0D2F3A), Color(0xFF082028)))
                },
              )
              .border(1.5.dp, DeepTealStroke, RoundedCornerShape(10.dp))
              .padding(4.dp),
            contentAlignment = Alignment.Center,
          ) {
            if (isUnlocked) {
              PixelSprite(
                bitmap = sprites.frameA,
                contentDescription = entry.speciesName,
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = stringResource(R.string.badge_locked),
                tint = SandMuted.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp),
              )
            }
          }

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
          ) {
            Text(
              text = entry.speciesName,
              fontFamily = FredokaFont,
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
              color = if (isUnlocked) SeafoamTextDark else SandCream.copy(alpha = 0.8f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
              text = if (isUnlocked) entry.fact else stringResource(R.string.games_fact_locked_hint),
              fontFamily = NunitoFont,
              fontWeight = if (isUnlocked) FontWeight.Bold else FontWeight.SemiBold,
              fontSize = 10.5.sp,
              lineHeight = 13.sp,
              color = if (isUnlocked) DeepTealPanel else SandMuted,
              maxLines = 3,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MiniStatPill(text: String) {
  Surface(
    color = DeepTealPanel,
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.border(1.5.dp, SeafoamStroke, RoundedCornerShape(12.dp)),
  ) {
    Text(
      text = text,
      fontFamily = FredokaFont,
      fontWeight = FontWeight.Bold,
      fontSize = 12.sp,
      color = SandCream,
      maxLines = 1,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
    )
  }
}
