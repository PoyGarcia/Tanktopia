package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameConfig
import com.example.game.MarketEngine
import com.example.game.data.PlayerStateEntity
import com.example.game.sprites.FishSprites
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CoralOnMain
import com.example.ui.theme.FredokaFont
import com.example.ui.theme.KelpGreen
import com.example.ui.theme.SandCream
import com.example.ui.theme.SandMuted
import com.example.ui.theme.SickCoral
import com.example.ui.theme.TankBorderHighlight
import com.example.ui.theme.TankPanelDark
import com.example.ui.theme.TankPanelElevated
import com.example.ui.theme.WaterDeepLight
import com.example.ui.theme.WaterMidLight
import com.example.ui.theme.WaterTopLight
import kotlin.math.sin

@Composable
fun StarterFlowScreen(
  onComplete: (playerName: String, speciesId: String, colorVariant: Int, fishName: String) -> Unit,
) {
  var step by rememberSaveable { mutableIntStateOf(0) }
  var playerName by rememberSaveable { mutableStateOf("") }
  var inspectedSpeciesId by rememberSaveable { mutableStateOf<String?>(null) }
  var confirmingPlayerName by rememberSaveable { mutableStateOf(false) }

  BackHandler(enabled = step == 1 && inspectedSpeciesId == null) {
    step = 0
  }

  Box(modifier = Modifier.fillMaxSize()) {
    AmbientOceanBackground()

    AnimatedContent(
      targetState = step,
      label = "starter_step",
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.displayCutout)
        .imePadding(),
    ) { currentStep ->
      if (currentStep == 0) {
        PlayerNameStep(
          playerName = playerName,
          onNameChange = { if (it.length <= 20) playerName = it },
          onNext = {
            playerName = GameConfig.sanitizeName(playerName)
            confirmingPlayerName = true
          },
        )
      } else {
        StarterFishStep(
          playerName = playerName,
          isReplacementMode = false,
          selectedSpeciesId = inspectedSpeciesId,
          onTapSpecies = { species -> inspectedSpeciesId = species.id },
          onBack = {
            inspectedSpeciesId = null
            step = 0
          },
        )
      }
    }

    if (confirmingPlayerName) {
      val cleanPlayer = GameConfig.sanitizeName(playerName)
      PermanentNameConfirmDialog(
        message = stringResource(R.string.confirm_player_name_body, cleanPlayer),
        onEdit = { confirmingPlayerName = false },
        onConfirm = {
          confirmingPlayerName = false
          playerName = cleanPlayer
          step = 1
        },
      )
    }

    val dialogSpecies = remember(inspectedSpeciesId) {
      inspectedSpeciesId?.let { GameConfig.findSpecies(it) }
    }
    if (dialogSpecies != null) {
      val isStarter = dialogSpecies.isBasic
      val previewRequirements = remember(dialogSpecies.id) {
        MarketEngine.requirementsFor(dialogSpecies.id, PlayerStateEntity(), emptyMap())
      }
      FishDetailDialog(
        species = dialogSpecies,
        isFreeStarter = isStarter,
        canSelectAndBuy = isStarter,
        statusReason = if (isStarter) null else stringResource(R.string.fish_available_in_shop),
        requirements = previewRequirements,
        onConfirm = { colorVariant, cleanFish ->
          inspectedSpeciesId = null
          onComplete(
            GameConfig.sanitizeName(playerName),
            dialogSpecies.id,
            colorVariant,
            cleanFish,
          )
        },
        onDismiss = { inspectedSpeciesId = null },
      )
    }
  }
}

/** Reused after neglect death so the player picks and names a free starter fish with the same 3x5 layout. */
@Composable
fun ReplacementFishPickerScreen(
  playerName: String,
  onConfirmFish: (speciesId: String, colorVariant: Int, fishName: String) -> Unit,
) {
  var inspectedSpeciesId by rememberSaveable { mutableStateOf<String?>(null) }

  Box(modifier = Modifier.fillMaxSize()) {
    AmbientOceanBackground()

    Box(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.displayCutout)
        .imePadding(),
    ) {
      StarterFishStep(
        playerName = playerName,
        isReplacementMode = true,
        selectedSpeciesId = inspectedSpeciesId,
        onTapSpecies = { species -> inspectedSpeciesId = species.id },
        onBack = { inspectedSpeciesId = null },
      )
    }

    val dialogSpecies = remember(inspectedSpeciesId) {
      inspectedSpeciesId?.let { GameConfig.findSpecies(it) }
    }
    if (dialogSpecies != null) {
      val isStarter = dialogSpecies.isBasic
      val previewRequirements = remember(dialogSpecies.id) {
        MarketEngine.requirementsFor(dialogSpecies.id, PlayerStateEntity(), emptyMap())
      }
      FishDetailDialog(
        species = dialogSpecies,
        isFreeStarter = isStarter,
        canSelectAndBuy = isStarter,
        statusReason = if (isStarter) null else stringResource(R.string.fish_available_in_shop),
        requirements = previewRequirements,
        onConfirm = { colorVariant, cleanFish ->
          inspectedSpeciesId = null
          onConfirmFish(dialogSpecies.id, colorVariant, cleanFish)
        },
        onDismiss = { inspectedSpeciesId = null },
      )
    }
  }
}

@Composable
private fun AmbientOceanBackground() {
  val transition = rememberInfiniteTransition(label = "ocean_bg")
  val phase by transition.animateFloat(
    initialValue = 0f,
    targetValue = 6.283185f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 6000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "wave_phase",
  )

  Canvas(modifier = Modifier.fillMaxSize()) {
    drawRect(
      brush = Brush.verticalGradient(
        colors = listOf(WaterTopLight, WaterMidLight, WaterDeepLight),
      ),
    )
    val w = size.width
    val h = size.height
    for (i in 0..3) {
      val xStart = w * (0.12f + i * 0.24f) + sin(phase + i * 1.1f) * 18f
      drawLine(
        color = Color.White.copy(alpha = 0.08f),
        start = Offset(xStart, 0f),
        end = Offset(xStart - 70f, h * 0.85f),
        strokeWidth = 44f,
      )
    }
    for (i in 0..9) {
      val bx = w * ((i * 0.13f + 0.08f) % 0.92f) + sin(phase + i * 1.7f) * 12f
      val progress = ((phase / 6.283185f) + i * 0.11f) % 1f
      val by = h * (1f - progress)
      drawCircle(
        color = Color.White.copy(alpha = 0.22f),
        radius = if (i % 3 == 0) 10f else 6f,
        center = Offset(bx, by),
      )
    }
  }
}

/** Top-aligned name entry so text box & Confirm remain completely visible above the keyboard in landscape. */
@Composable
private fun PlayerNameStep(
  playerName: String,
  onNameChange: (String) -> Unit,
  onNext: () -> Unit,
) {
  val focusManager = LocalFocusManager.current
  val validation = remember(playerName) { GameConfig.validateName(playerName) }
  val canContinue = validation is GameConfig.NameValidation.Valid
  val previewFish = remember { FishSprites.get("goldfish") }

  val transition = rememberInfiniteTransition(label = "hero_swim")
  val frameToggle by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(700), RepeatMode.Restart),
    label = "hero_frame",
  )

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 20.dp, vertical = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    PixelPanel(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 620.dp),
      backgroundColor = TankPanelDark.copy(alpha = 0.95f),
      borderColor = AquaPrimary,
      borderWidth = 2.5.dp,
      contentPadding = 14.dp,
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier
              .size(width = 62.dp, height = 44.dp)
              .background(TankPanelElevated.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
              .border(1.5.dp, TankBorderHighlight.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
          ) {
            PixelSprite(
              bitmap = if (frameToggle < 0.5f) previewFish.frameA else previewFish.frameB,
              contentDescription = null,
              modifier = Modifier.size(width = 50.dp, height = 34.dp),
            )
          }

          OutlinedTextField(
            value = playerName,
            onValueChange = onNameChange,
            singleLine = true,
            label = { Text(stringResource(R.string.welcome_subtitle)) },
            placeholder = { Text(stringResource(R.string.player_name_hint)) },
            isError = playerName.isNotEmpty() && !canContinue,
            keyboardOptions = KeyboardOptions(
              capitalization = KeyboardCapitalization.Words,
              imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
              onDone = {
                if (canContinue) {
                  focusManager.clearFocus()
                  onNext()
                }
              },
            ),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = AquaPrimary,
              unfocusedBorderColor = TankBorderHighlight,
              focusedLabelColor = AquaPrimary,
              unfocusedLabelColor = SandMuted,
              focusedTextColor = SandCream,
              unfocusedTextColor = SandCream,
              cursorColor = AquaPrimary,
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("player_name_input"),
          )

          Button(
            onClick = {
              focusManager.clearFocus()
              onNext()
            },
            enabled = canContinue,
            colors = ButtonDefaults.buttonColors(
              containerColor = CoralAccent,
              contentColor = CoralOnMain,
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .height(50.dp)
              .testTag("continue_button"),
          ) {
            Text(
              text = stringResource(R.string.confirm_button),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }

        Spacer(Modifier.height(4.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.welcome_title),
            fontFamily = FredokaFont,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = AquaPrimary,
          )
          val cleanLen = GameConfig.sanitizeName(playerName).length
          val hintText = when {
            playerName.isNotEmpty() && validation is GameConfig.NameValidation.TooLong ->
              stringResource(R.string.name_error_too_long)
            playerName.isNotEmpty() && validation is GameConfig.NameValidation.TooShort ->
              stringResource(R.string.name_error_empty)
            else -> "$cleanLen / ${GameConfig.NAME_MAX_LENGTH} characters"
          }
          Text(
            text = hintText,
            style = MaterialTheme.typography.labelSmall,
            color = if (playerName.isNotEmpty() && !canContinue) SickCoral else SandMuted,
          )
        }
      }
    }
  }
}

/** Shows all 15 fish simultaneously in 3 rows of 5 (Starter, Mid, Rare). All are tappable to view. */
@Composable
private fun StarterFishStep(
  playerName: String,
  isReplacementMode: Boolean,
  selectedSpeciesId: String?,
  onTapSpecies: (GameConfig.FishSpecies) -> Unit,
  onBack: () -> Unit,
) {
  val swimTransition = rememberInfiniteTransition(label = "starter_grid_swim")
  val swimPhase by swimTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(750), RepeatMode.Restart),
    label = "grid_frame",
  )

  val starterRow = remember { GameConfig.FISH_SPECIES.filter { it.tier == GameConfig.FishTier.STARTER } }
  val midRow = remember { GameConfig.FISH_SPECIES.filter { it.tier == GameConfig.FishTier.MID } }
  val rareRow = remember { GameConfig.FISH_SPECIES.filter { it.tier == GameConfig.FishTier.RARE } }
  val rows = remember { listOf(starterRow, midRow, rareRow) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 10.dp, vertical = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (!isReplacementMode) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("starter_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.back_button),
            tint = SandCream,
          )
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(
            if (isReplacementMode) R.string.replacement_title else R.string.starter_title,
          ),
          style = MaterialTheme.typography.titleMedium,
          fontFamily = FredokaFont,
          color = SandCream,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = if (isReplacementMode) {
            stringResource(R.string.replacement_subtitle)
          } else {
            "${stringResource(R.string.greeting_player, playerName)} ${stringResource(R.string.starter_subtitle_tap)}"
          },
          style = MaterialTheme.typography.labelSmall,
          color = SandMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    // All 15 fish visible at once in 3 rows of 5 (Starter / Mid / Rare)
    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      rows.forEach { rowSpecies ->
        Row(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          rowSpecies.forEach { species ->
            StarterFishCard(
              species = species,
              selected = species.id == selectedSpeciesId,
              swimFrameB = swimPhase >= 0.5f,
              onClick = { onTapSpecies(species) },
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StarterFishCard(
  species: GameConfig.FishSpecies,
  selected: Boolean,
  swimFrameB: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val locked = !species.isBasic
  val spriteSet = remember(species.id) { FishSprites.get(species.id) }
  val tierColor = when (species.tier) {
    GameConfig.FishTier.STARTER -> KelpGreen
    GameConfig.FishTier.MID -> AquaPrimary
    GameConfig.FishTier.RARE -> CoinGold
  }
  val borderColor = when {
    selected -> CoralAccent
    locked -> tierColor.copy(alpha = 0.42f)
    else -> KelpGreen.copy(alpha = 0.85f)
  }
  val bgColor = when {
    selected -> TankPanelElevated.copy(alpha = 0.96f)
    locked -> TankPanelDark.copy(alpha = 0.78f)
    else -> TankPanelDark.copy(alpha = 0.92f)
  }

  Surface(
    color = bgColor,
    shape = RoundedCornerShape(9.dp),
    modifier = modifier
      .border(if (selected) 2.dp else 1.2.dp, borderColor, RoundedCornerShape(9.dp))
      .clip(RoundedCornerShape(9.dp))
      .clickable(onClick = onClick)
      .testTag("fish_card_${species.id}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 4.dp, vertical = 3.dp)
        .alpha(if (locked) 0.84f else 1f),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (locked) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .background(Color(0xFF282436), RoundedCornerShape(4.dp))
              .padding(horizontal = 4.dp, vertical = 0.5.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = null,
              tint = CoinGold,
              modifier = Modifier.size(9.dp),
            )
            Spacer(Modifier.width(2.dp))
            Text(
              text = "${species.price}",
              fontFamily = FredokaFont,
              fontWeight = FontWeight.Bold,
              fontSize = 8.5.sp,
              lineHeight = 10.sp,
              color = CoinGold,
              maxLines = 1,
            )
          }
        } else {
          Text(
            text = stringResource(R.string.badge_free),
            fontFamily = FredokaFont,
            fontWeight = FontWeight.Bold,
            fontSize = 8.5.sp,
            lineHeight = 10.sp,
            color = KelpGreen,
            modifier = Modifier
              .background(KelpGreen.copy(alpha = 0.16f), RoundedCornerShape(4.dp))
              .padding(horizontal = 4.dp, vertical = 0.5.dp),
          )
        }
        Text(
          text = species.tier.label,
          fontSize = 7.5.sp,
          lineHeight = 9.sp,
          color = tierColor.copy(alpha = 0.85f),
          maxLines = 1,
        )
      }

      PixelSprite(
        bitmap = if (swimFrameB && !locked) spriteSet.frameB else spriteSet.frameA,
        contentDescription = species.displayName,
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(horizontal = 2.dp),
      )

      Text(
        text = species.displayName,
        fontFamily = FredokaFont,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        lineHeight = 11.sp,
        color = if (locked) SandCream.copy(alpha = 0.88f) else SandCream,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
    }
  }
}
