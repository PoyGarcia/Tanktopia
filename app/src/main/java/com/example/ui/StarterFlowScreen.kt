package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import com.example.game.sprites.FishSprites
import com.example.ui.theme.AquaOnPrimary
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
  onComplete: (playerName: String, speciesId: String, fishName: String) -> Unit,
) {
  var step by rememberSaveable { mutableIntStateOf(0) }
  var playerName by rememberSaveable { mutableStateOf("") }
  var selectedSpeciesId by rememberSaveable { mutableStateOf<String?>(null) }
  var fishName by rememberSaveable { mutableStateOf(GameConfig.randomCuteName()) }
  var confirmingPlayerName by rememberSaveable { mutableStateOf(false) }
  var confirmingFishName by rememberSaveable { mutableStateOf(false) }

  BackHandler(enabled = step == 1 && !confirmingFishName) {
    if (selectedSpeciesId != null) {
      selectedSpeciesId = null
    } else {
      step = 0
    }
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
          selectedSpeciesId = selectedSpeciesId,
          fishName = fishName,
          onSelectSpecies = { species ->
            if (species.isBasic) {
              selectedSpeciesId = species.id
            }
          },
          onDismissNameBox = { selectedSpeciesId = null },
          onFishNameChange = { if (it.length <= 20) fishName = it },
          onRandomizeName = { fishName = GameConfig.randomCuteName(excluding = fishName) },
          onBack = {
            selectedSpeciesId = null
            step = 0
          },
          onStart = {
            fishName = GameConfig.sanitizeName(fishName)
            confirmingFishName = true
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

    val chosenId = selectedSpeciesId
    if (confirmingFishName && chosenId != null) {
      val cleanFish = GameConfig.sanitizeName(fishName)
      PermanentNameConfirmDialog(
        message = stringResource(R.string.confirm_fish_name_body, cleanFish),
        onEdit = { confirmingFishName = false },
        onConfirm = {
          confirmingFishName = false
          onComplete(
            GameConfig.sanitizeName(playerName),
            chosenId,
            cleanFish,
          )
        },
      )
    }
  }
}

/** Reused after neglect death so the player picks and names a free basic fish with the same 2x5 layout. */
@Composable
fun ReplacementFishPickerScreen(
  playerName: String,
  onConfirmFish: (speciesId: String, fishName: String) -> Unit,
) {
  var selectedSpeciesId by rememberSaveable { mutableStateOf<String?>(null) }
  var fishName by rememberSaveable { mutableStateOf(GameConfig.randomCuteName()) }
  var confirmingFishName by rememberSaveable { mutableStateOf(false) }

  BackHandler(enabled = selectedSpeciesId != null && !confirmingFishName) {
    selectedSpeciesId = null
  }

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
        selectedSpeciesId = selectedSpeciesId,
        fishName = fishName,
        onSelectSpecies = { species ->
          if (species.isBasic) {
            selectedSpeciesId = species.id
          }
        },
        onDismissNameBox = { selectedSpeciesId = null },
        onFishNameChange = { if (it.length <= 20) fishName = it },
        onRandomizeName = { fishName = GameConfig.randomCuteName(excluding = fishName) },
        onBack = { selectedSpeciesId = null },
        onStart = {
          fishName = GameConfig.sanitizeName(fishName)
          confirmingFishName = true
        },
      )
    }

    val chosenId = selectedSpeciesId
    if (confirmingFishName && chosenId != null) {
      val cleanFish = GameConfig.sanitizeName(fishName)
      PermanentNameConfirmDialog(
        message = stringResource(R.string.confirm_fish_name_body, cleanFish),
        onEdit = { confirmingFishName = false },
        onConfirm = {
          confirmingFishName = false
          onConfirmFish(chosenId, cleanFish)
        },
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

/** Shows all 10 fish simultaneously in 2 rows of 5; tapping a free fish opens the name box at the top. */
@Composable
private fun StarterFishStep(
  playerName: String,
  isReplacementMode: Boolean,
  selectedSpeciesId: String?,
  fishName: String,
  onSelectSpecies: (GameConfig.FishSpecies) -> Unit,
  onDismissNameBox: () -> Unit,
  onFishNameChange: (String) -> Unit,
  onRandomizeName: () -> Unit,
  onBack: () -> Unit,
  onStart: () -> Unit,
) {
  val validation = remember(fishName) { GameConfig.validateName(fishName) }
  val canStart = validation is GameConfig.NameValidation.Valid
  val focusManager = LocalFocusManager.current
  val focusRequester = remember { FocusRequester() }
  val swimTransition = rememberInfiniteTransition(label = "starter_grid_swim")
  val swimPhase by swimTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(750), RepeatMode.Restart),
    label = "grid_frame",
  )

  val basicFish = remember { GameConfig.FISH_SPECIES.filter { it.isBasic } }
  val premiumFish = remember { GameConfig.FISH_SPECIES.filter { !it.isBasic } }
  val activeSpecies = remember(selectedSpeciesId) {
    selectedSpeciesId?.let { GameConfig.findSpecies(it) }
  }

  LaunchedEffect(selectedSpeciesId) {
    if (selectedSpeciesId != null) {
      focusRequester.requestFocus()
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 12.dp, vertical = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Top bar: either compact header OR the fish name entry box cleanly at the top above keyboard
    AnimatedVisibility(
      visible = activeSpecies != null,
      enter = fadeIn() + slideInVertically { -it / 2 },
      exit = fadeOut() + slideOutVertically { -it / 2 },
    ) {
      if (activeSpecies != null) {
        val sprites = remember(activeSpecies.id) { FishSprites.get(activeSpecies.id) }
        PixelPanel(
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp),
          backgroundColor = TankPanelDark.copy(alpha = 0.96f),
          borderColor = if (canStart) AquaPrimary else SickCoral,
          borderWidth = 2.dp,
          contentPadding = 10.dp,
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              PixelSprite(
                bitmap = if (swimPhase >= 0.5f) sprites.frameB else sprites.frameA,
                contentDescription = activeSpecies.displayName,
                modifier = Modifier.size(width = 48.dp, height = 34.dp),
              )
              OutlinedTextField(
                value = fishName,
                onValueChange = onFishNameChange,
                singleLine = true,
                label = { Text("${stringResource(R.string.fish_name_label)} (${activeSpecies.displayName})") },
                isError = !canStart,
                keyboardOptions = KeyboardOptions(
                  capitalization = KeyboardCapitalization.Words,
                  imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                  onDone = {
                    if (canStart) {
                      focusManager.clearFocus()
                      onStart()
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
                  .focusRequester(focusRequester)
                  .testTag("fish_name_input"),
              )
              IconButton(
                onClick = onRandomizeName,
                modifier = Modifier
                  .background(TankPanelElevated, RoundedCornerShape(8.dp))
                  .border(1.dp, TankBorderHighlight, RoundedCornerShape(8.dp))
                  .testTag("random_fish_name_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Casino,
                  contentDescription = stringResource(R.string.random_name_cd),
                  tint = CoinGold,
                )
              }
              Button(
                onClick = {
                  focusManager.clearFocus()
                  onStart()
                },
                enabled = canStart,
                colors = ButtonDefaults.buttonColors(
                  containerColor = CoralAccent,
                  contentColor = CoralOnMain,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .height(48.dp)
                  .testTag("start_tank_button"),
              ) {
                Text(
                  text = stringResource(R.string.confirm_button),
                  style = MaterialTheme.typography.labelLarge,
                )
              }
              IconButton(
                onClick = {
                  focusManager.clearFocus()
                  onDismissNameBox()
                },
                modifier = Modifier.testTag("close_fish_name_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = stringResource(R.string.cancel_button),
                  tint = SandMuted,
                )
              }
            }
          }
        }
      }
    }

    if (activeSpecies == null) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 4.dp),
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
            style = MaterialTheme.typography.titleLarge,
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
            style = MaterialTheme.typography.bodySmall,
            color = SandMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    // All 10 fish visible at once in 2 rows of 5 (Row 1 = 5 free basic, Row 2 = 5 locked premium)
    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        basicFish.forEach { species ->
          StarterFishCard(
            species = species,
            selected = species.id == selectedSpeciesId,
            swimFrameB = swimPhase >= 0.5f,
            onClick = { onSelectSpecies(species) },
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight(),
          )
        }
      }
      Row(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        premiumFish.forEach { species ->
          StarterFishCard(
            species = species,
            selected = false,
            swimFrameB = false,
            onClick = {},
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight(),
          )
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
  val borderColor = when {
    selected -> CoralAccent
    locked -> TankBorderHighlight.copy(alpha = 0.35f)
    else -> TankBorderHighlight
  }
  val bgColor = when {
    selected -> TankPanelElevated.copy(alpha = 0.96f)
    locked -> TankPanelDark.copy(alpha = 0.72f)
    else -> TankPanelDark.copy(alpha = 0.90f)
  }

  Surface(
    color = bgColor,
    shape = RoundedCornerShape(10.dp),
    modifier = modifier
      .border(if (selected) 2.5.dp else 1.5.dp, borderColor, RoundedCornerShape(10.dp))
      .clip(RoundedCornerShape(10.dp))
      .clickable(enabled = !locked, onClick = onClick)
      .testTag("fish_card_${species.id}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 6.dp, vertical = 6.dp)
        .alpha(if (locked) 0.72f else 1f),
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
              .padding(horizontal = 5.dp, vertical = 1.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = null,
              tint = CoinGold,
              modifier = Modifier.size(11.dp),
            )
            Spacer(Modifier.width(2.dp))
            Text(
              text = "${species.price}",
              style = MaterialTheme.typography.labelSmall,
              color = CoinGold,
              maxLines = 1,
            )
          }
        } else {
          Text(
            text = stringResource(R.string.badge_free),
            style = MaterialTheme.typography.labelSmall,
            color = KelpGreen,
            modifier = Modifier
              .background(KelpGreen.copy(alpha = 0.16f), RoundedCornerShape(4.dp))
              .padding(horizontal = 5.dp, vertical = 1.dp),
          )
        }

        if (selected) {
          Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = CoralAccent,
            modifier = Modifier.size(16.dp),
          )
        }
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
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = if (locked) SandMuted else SandCream,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
    }
  }
}
