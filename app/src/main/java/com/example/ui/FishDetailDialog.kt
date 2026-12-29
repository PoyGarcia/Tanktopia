package com.example.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SentimentDissatisfied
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
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.game.GameConfig
import com.example.game.MarketEngine
import com.example.game.PersonalityEngine
import com.example.game.sprites.FishColorMorph
import com.example.game.sprites.FishSprites
import com.example.ui.art.CoinArt
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CoralMain
import com.example.ui.theme.CoralOnMain
import com.example.ui.theme.FredokaFont
import com.example.ui.theme.KelpGreen
import com.example.ui.theme.NunitoFont
import com.example.ui.theme.SandCream
import com.example.ui.theme.SandMuted
import com.example.ui.theme.SickCoral
import com.example.ui.theme.TankBorderHighlight
import com.example.ui.theme.TankPanelDark
import com.example.ui.theme.TankPanelElevated

/**
 * Shared fish detail dialog used by New Game, Replacement Fish picker, and Shop.
 * Displays animated preview, 3 color variants, price, personality, rare requirements,
 * and (when selectable) a top-aligned name input visible above the keyboard in landscape.
 */
@Composable
fun FishDetailDialog(
  species: GameConfig.FishSpecies,
  isFreeStarter: Boolean,
  canSelectAndBuy: Boolean,
  statusReason: String?,
  requirements: List<MarketEngine.FishRequirement>,
  onConfirm: (colorVariant: Int, fishName: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedVariant by rememberSaveable(species.id) { mutableIntStateOf(0) }
  var fishName by rememberSaveable(species.id) { mutableStateOf(GameConfig.randomCuteName()) }
  var confirmingName by rememberSaveable(species.id) { mutableStateOf(false) }

  val focusManager = LocalFocusManager.current
  val validation = remember(fishName) { GameConfig.validateName(fishName) }
  val canConfirmName = validation is GameConfig.NameValidation.Valid
  val cleanName = remember(fishName) { GameConfig.sanitizeName(fishName) }

  val variants = remember(species.id) { FishColorMorph.variantsFor(species.id) }
  val sprites = remember(species.id, selectedVariant) { FishSprites.get(species.id, selectedVariant) }
  val personality = remember(species.id) { PersonalityEngine.personalityFor(species.id) }

  val transition = rememberInfiniteTransition(label = "fish_detail_swim")
  val swimPhase by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(720), RepeatMode.Restart),
    label = "fish_detail_frame",
  )

  if (confirmingName) {
    PermanentNameConfirmDialog(
      message = stringResource(R.string.confirm_fish_name_body, cleanName),
      onEdit = { confirmingName = false },
      onConfirm = {
        confirmingName = false
        onConfirm(selectedVariant, cleanName)
      },
    )
    return
  }

  val tierColor = when (species.tier) {
    GameConfig.FishTier.STARTER -> KelpGreen
    GameConfig.FishTier.MID -> AquaPrimary
    GameConfig.FishTier.RARE -> CoinGold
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
        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
        .imePadding()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      contentAlignment = Alignment.TopCenter,
    ) {
      PixelPanel(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 680.dp)
          .testTag("fish_detail_dialog_${species.id}"),
        backgroundColor = TankPanelDark,
        borderColor = tierColor,
        borderWidth = 2.5.dp,
        contentPadding = 12.dp,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // ---- TOP BAR: either Name + Confirm (kept strictly at top above keyboard) or View-Only header ----
          if (canSelectAndBuy) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              PixelSprite(
                bitmap = if (swimPhase >= 0.5f) sprites.frameB else sprites.frameA,
                contentDescription = species.displayName,
                modifier = Modifier.size(width = 48.dp, height = 34.dp),
              )
              OutlinedTextField(
                value = fishName,
                onValueChange = { if (it.length <= 20) fishName = it },
                singleLine = true,
                label = {
                  Text(
                    text = if (isFreeStarter) {
                      "${stringResource(R.string.fish_name_label)} (${species.displayName})"
                    } else {
                      stringResource(R.string.buy_fish_dialog_title, species.displayName)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                isError = !canConfirmName,
                keyboardOptions = KeyboardOptions(
                  capitalization = KeyboardCapitalization.Words,
                  imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                  onDone = {
                    if (canConfirmName) {
                      focusManager.clearFocus()
                      confirmingName = true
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
                  .testTag("fish_detail_name_input"),
              )
              IconButton(
                onClick = { fishName = GameConfig.randomCuteName(excluding = fishName) },
                modifier = Modifier
                  .background(TankPanelElevated, RoundedCornerShape(8.dp))
                  .border(1.dp, TankBorderHighlight, RoundedCornerShape(8.dp))
                  .testTag("fish_detail_random_name"),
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
                  confirmingName = true
                },
                enabled = canConfirmName,
                colors = ButtonDefaults.buttonColors(containerColor = CoralMain, contentColor = CoralOnMain),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .height(48.dp)
                  .testTag("fish_detail_confirm_button"),
              ) {
                Text(
                  text = stringResource(R.string.confirm_button),
                  style = MaterialTheme.typography.labelLarge,
                )
              }
              IconButton(
                onClick = {
                  focusManager.clearFocus()
                  onDismiss()
                },
                modifier = Modifier.testTag("fish_detail_close_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = stringResource(R.string.close_button),
                  tint = SandMuted,
                )
              }
            }
            if (!canConfirmName) {
              Text(
                text = when (validation) {
                  GameConfig.NameValidation.TooShort -> stringResource(R.string.name_error_empty)
                  GameConfig.NameValidation.TooLong -> stringResource(R.string.name_error_too_long)
                  is GameConfig.NameValidation.Valid -> ""
                },
                style = MaterialTheme.typography.labelSmall,
                color = SickCoral,
              )
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = species.displayName,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = FredokaFont,
                color = SandCream,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = species.tier.label,
                fontFamily = FredokaFont,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = tierColor,
                modifier = Modifier
                  .background(tierColor.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                  .border(1.dp, tierColor.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                  .padding(horizontal = 7.dp, vertical = 2.dp),
              )
              Spacer(Modifier.weight(1f))
              if (statusReason != null) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier
                    .background(Color(0xFF282436), RoundedCornerShape(8.dp))
                    .border(1.dp, CoinGold.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = CoinGold,
                    modifier = Modifier.size(12.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = statusReason,
                    style = MaterialTheme.typography.labelSmall,
                    color = CoinGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("fish_detail_close_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = stringResource(R.string.close_button),
                  tint = SandCream,
                )
              }
            }
          }

          // ---- BODY: Two compact columns (Left: preview + colors, Right: personality + requirements) ----
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
          ) {
            // Left Column: Fish Preview + Price/Tagline + 3 Color Variants
            Column(
              modifier = Modifier.weight(0.95f),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(82.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    Brush.verticalGradient(listOf(Color(0xFF1A5E75), Color(0xFF0E3C4F))),
                  )
                  .border(1.5.dp, tierColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                  .padding(6.dp),
                contentAlignment = Alignment.Center,
              ) {
                PixelSprite(
                  bitmap = if (swimPhase >= 0.5f) sprites.frameB else sprites.frameA,
                  contentDescription = "${species.displayName} (${variants[selectedVariant].name})",
                  modifier = Modifier.fillMaxSize(),
                )
                // Price pill top-end
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier
                    .align(Alignment.TopEnd)
                    .background(TankPanelDark.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                  if (isFreeStarter) {
                    Text(
                      text = stringResource(R.string.badge_free),
                      fontFamily = FredokaFont,
                      fontWeight = FontWeight.Bold,
                      fontSize = 11.sp,
                      color = KelpGreen,
                    )
                  } else {
                    CoinArt(modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                      text = "${species.price}",
                      fontFamily = FredokaFont,
                      fontWeight = FontWeight.Bold,
                      fontSize = 11.sp,
                      color = CoinGold,
                    )
                  }
                }
                // Tier pill top-start
                Text(
                  text = species.tier.label,
                  fontFamily = FredokaFont,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp,
                  color = tierColor,
                  modifier = Modifier
                    .align(Alignment.TopStart)
                    .background(TankPanelDark.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }

              Text(
                text = species.tagline,
                fontFamily = NunitoFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = SandMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
              )

              Text(
                text = stringResource(R.string.fish_color_header),
                style = MaterialTheme.typography.labelMedium,
                color = SandCream,
              )

              // 3 Color Variant buttons (≥ 48dp touch height)
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                variants.forEach { variant ->
                  val isChosen = variant.index == selectedVariant
                  Surface(
                    color = if (isChosen) TankPanelElevated else TankPanelDark,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                      .weight(1f)
                      .heightIn(min = 48.dp)
                      .border(
                        width = if (isChosen) 2.dp else 1.dp,
                        color = if (isChosen) AquaPrimary else TankBorderHighlight.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                      )
                      .clip(RoundedCornerShape(10.dp))
                      .clickable { selectedVariant = variant.index }
                      .testTag("fish_color_${species.id}_${variant.index}"),
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 5.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.Center,
                    ) {
                      Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(
                          modifier = Modifier
                            .size(12.dp)
                            .background(Color(variant.swatchHex), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape),
                        )
                        Box(
                          modifier = Modifier
                            .size(12.dp)
                            .background(Color(variant.accentHex), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape),
                        )
                      }
                      Spacer(Modifier.height(2.dp))
                      Text(
                        text = variant.name,
                        fontFamily = NunitoFont,
                        fontWeight = if (isChosen) FontWeight.ExtraBold else FontWeight.SemiBold,
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                        color = if (isChosen) SandCream else SandMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                      )
                    }
                  }
                }
              }
            }

            // Right Column: Personality (Likes & Dislikes) + Rare Requirements
            Column(
              modifier = Modifier.weight(1.15f),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              // Likes box
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(TankPanelElevated, RoundedCornerShape(10.dp))
                  .border(1.dp, KelpGreen.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                  .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.Favorite, null, tint = KelpGreen, modifier = Modifier.size(13.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = stringResource(R.string.fish_likes_header),
                    style = MaterialTheme.typography.labelMedium,
                    color = KelpGreen,
                  )
                }
                DetailPrefRow(stringResource(R.string.fish_pref_food, PersonalityEngine.itemDisplayName(personality.lovedFoodId)), GameConfig.isPhase2Item(personality.lovedFoodId))
                DetailPrefRow(stringResource(R.string.fish_pref_decor, PersonalityEngine.itemDisplayName(personality.lovedDecorId)), GameConfig.isPhase2Item(personality.lovedDecorId))
                DetailPrefRow(stringResource(R.string.fish_pref_light, PersonalityEngine.itemDisplayName(personality.lovedLightId)), GameConfig.isPhase2Item(personality.lovedLightId))
              }

              // Dislikes box
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(TankPanelElevated, RoundedCornerShape(10.dp))
                  .border(1.dp, SickCoral.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                  .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.SentimentDissatisfied, null, tint = SickCoral, modifier = Modifier.size(13.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = stringResource(R.string.fish_dislikes_header),
                    style = MaterialTheme.typography.labelMedium,
                    color = SickCoral,
                  )
                }
                val singleHatedFood = personality.hatedFoodIds.singleOrNull()
                DetailPrefRow(
                  stringResource(R.string.fish_pref_food, personality.hatedFoodLabel),
                  singleHatedFood != null && GameConfig.isPhase2Item(singleHatedFood),
                )
                DetailPrefRow(
                  stringResource(R.string.fish_pref_light, PersonalityEngine.itemDisplayName(personality.hatedLightId)),
                  GameConfig.isPhase2Item(personality.hatedLightId),
                )
              }

              // Requirements box (for Rare fish)
              if (requirements.isNotEmpty()) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .background(TankPanelElevated, RoundedCornerShape(10.dp))
                    .border(1.dp, CoinGold.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                  verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Text(
                    text = stringResource(R.string.fish_requirements_header),
                    style = MaterialTheme.typography.labelMedium,
                    color = CoinGold,
                  )
                  requirements.forEach { req ->
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                      ) {
                        Icon(
                          imageVector = when {
                            req.met -> Icons.Default.CheckCircle
                            req.comingSoon -> Icons.Default.Lock
                            else -> Icons.Default.Close
                          },
                          contentDescription = null,
                          tint = when {
                            req.met -> KelpGreen
                            req.comingSoon -> CoinGold
                            else -> SickCoral
                          },
                          modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                          text = req.label,
                          style = MaterialTheme.typography.bodySmall,
                          color = if (req.met) SandCream else SandMuted,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                      if (req.comingSoon && !req.met) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                          text = stringResource(R.string.badge_phase_2),
                          style = MaterialTheme.typography.labelSmall,
                          color = CoinGold,
                          modifier = Modifier
                            .background(CoinGold.copy(alpha = 0.16f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DetailPrefRow(
  text: String,
  isPhase2: Boolean,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = SandCream,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    if (isPhase2) {
      Spacer(Modifier.width(4.dp))
      Text(
        text = stringResource(R.string.badge_phase_2),
        style = MaterialTheme.typography.labelSmall,
        color = SandMuted,
        modifier = Modifier
          .background(SandMuted.copy(alpha = 0.16f), RoundedCornerShape(4.dp))
          .padding(horizontal = 4.dp, vertical = 0.5.dp),
      )
    }
  }
}
