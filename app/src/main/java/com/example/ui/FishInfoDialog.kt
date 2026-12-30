package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.game.CareEngine
import com.example.game.GameConfig
import com.example.game.PersonalityEngine
import com.example.game.data.FishEntity
import com.example.game.data.OwnedItemEntity
import com.example.game.data.PlacedDecorEntity
import com.example.game.data.PlayerStateEntity
import androidx.compose.foundation.shape.CircleShape
import com.example.game.sprites.FishColorMorph
import com.example.game.sprites.FishSprites
import com.example.ui.theme.AquaOnPrimary
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.CoinGold
import com.example.ui.theme.KelpGreen
import com.example.ui.theme.SandCream
import com.example.ui.theme.SandMuted
import com.example.ui.theme.SickCoral
import com.example.ui.theme.TankBorderHighlight
import com.example.ui.theme.TankPanelDark
import com.example.ui.theme.TankPanelElevated
import kotlin.math.roundToInt

@androidx.compose.runtime.Composable
fun FishInfoDialog(
  fish: FishEntity,
  playerState: PlayerStateEntity,
  ownedItems: Map<String, OwnedItemEntity>,
  effectiveNowMs: Long,
  onDismiss: () -> Unit,
  placedDecor: List<PlacedDecorEntity> = emptyList(),
  onFishPictureTapped: () -> Unit = {},
) {
  val currentOnFishPicTapped by rememberUpdatedState(onFishPictureTapped)
  val species = remember(fish.speciesId) { GameConfig.findSpecies(fish.speciesId) }
  val sprites = remember(fish.speciesId, fish.colorVariant) { FishSprites.get(fish.speciesId, fish.colorVariant) }
  val variant = remember(fish.speciesId, fish.colorVariant) { FishColorMorph.variantMeta(fish.speciesId, fish.colorVariant) }
  val personality = remember(fish.speciesId) { PersonalityEngine.personalityFor(fish.speciesId) }
  val breakdown = remember(fish.speciesId, playerState, ownedItems, placedDecor) {
    PersonalityEngine.moodBreakdown(playerState, ownedItems, fish.speciesId, placedDecor)
  }
  val days = remember(fish.addedAtEpochMs, effectiveNowMs) {
    CareEngine.daysInTank(fish.addedAtEpochMs, effectiveNowMs)
  }
  val moodValue = breakdown.totalMood.roundToInt()
  val isTrulySick = fish.isSick
  val isSick = isTrulySick || breakdown.isSickAndSlow
  val isBright = !isTrulySick && breakdown.isBrightAndLively

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(decorFitsSystemWindows = false),
  ) {
    KeepDialogImmersive()
    PixelPanel(
      modifier = Modifier.fillMaxWidth(),
      backgroundColor = TankPanelDark,
      borderColor = when {
        isTrulySick -> SickCoral
        isBright -> CoinGold
        else -> AquaPrimary
      },
      borderWidth = 2.5.dp,
      contentPadding = 16.dp,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            modifier = Modifier
              .size(width = 104.dp, height = 70.dp)
              .background(TankPanelElevated, RoundedCornerShape(10.dp))
              .border(
                1.5.dp,
                when {
                  isTrulySick -> SickCoral
                  isBright -> CoinGold.copy(alpha = 0.85f)
                  else -> TankBorderHighlight
                },
                RoundedCornerShape(10.dp),
              )
              .pointerInput(Unit) {
                detectTapGestures { currentOnFishPicTapped() }
              },
            contentAlignment = Alignment.Center,
          ) {
            PixelSprite(
              bitmap = if (isSick) sprites.sickA else sprites.frameA,
              contentDescription = fish.name,
              modifier = Modifier.size(width = 82.dp, height = 52.dp),
            )
          }

          Spacer(Modifier.width(12.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = fish.name,
              style = MaterialTheme.typography.headlineSmall,
              color = SandCream,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = stringResource(R.string.fish_species_label, species.displayName),
              style = MaterialTheme.typography.bodyMedium,
              color = AquaPrimary,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(10.dp)
                  .background(Color(variant.swatchHex), CircleShape)
                  .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
              )
              Text(
                text = variant.name,
                style = MaterialTheme.typography.bodySmall,
                color = SandMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            val daysLabel = when (days) {
              0 -> stringResource(R.string.fish_days_today)
              1 -> stringResource(R.string.fish_days_one)
              else -> stringResource(R.string.fish_days_many, days)
            }
            Text(
              text = daysLabel,
              style = MaterialTheme.typography.bodySmall,
              color = SandMuted,
            )
            val growthPercent = remember(days) {
              CareEngine.growthPercentLabel(CareEngine.growthStageForDays(days))
            }
            Text(
              text = stringResource(R.string.fish_growth_label, growthPercent),
              style = MaterialTheme.typography.bodySmall,
              color = AquaPrimary,
            )
          }
        }

        Spacer(Modifier.height(10.dp))

        val moodText = when {
          isSick -> stringResource(R.string.fish_mood_sick)
          isBright -> stringResource(R.string.fish_mood_bright)
          breakdown.totalMood >= 55.0 -> stringResource(R.string.fish_mood_happy)
          else -> stringResource(R.string.fish_mood_okay)
        }
        val moodColor = when {
          isSick -> SickCoral
          isBright -> CoinGold
          breakdown.totalMood >= 55.0 -> KelpGreen
          else -> AquaPrimary
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(moodColor.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
            .border(1.dp, moodColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.fish_mood_score, moodValue),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = moodColor,
            modifier = Modifier.testTag("fish_dialog_mood_score"),
          )
          Text(
            text = moodText,
            style = MaterialTheme.typography.labelMedium,
            color = moodColor,
          )
        }

        if (isTrulySick) {
          Spacer(Modifier.height(8.dp))
          val remainingMs = if (fish.sickSeenAtEpochMs > 0L) {
            (GameConfig.SICK_DEATH_UNTREATED_MS - (effectiveNowMs - fish.sickSeenAtEpochMs)).coerceAtLeast(0L)
          } else {
            GameConfig.SICK_DEATH_UNTREATED_MS
          }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(SickCoral.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
              .border(1.2.dp, SickCoral, RoundedCornerShape(8.dp))
              .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.fish_sick_warning),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = SickCoral,
              modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = CareEngine.formatShortDuration(remainingMs),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = SandCream,
            )
          }
        }

        Spacer(Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // Likes column
          Column(
            modifier = Modifier
              .weight(1f)
              .background(TankPanelElevated, RoundedCornerShape(10.dp))
              .border(1.dp, KelpGreen.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
              .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = KelpGreen,
                modifier = Modifier.size(15.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = stringResource(R.string.fish_likes_header),
                style = MaterialTheme.typography.labelLarge,
                color = KelpGreen,
              )
            }
            PreferenceRow(
              text = stringResource(R.string.fish_pref_food, PersonalityEngine.itemDisplayName(personality.lovedFoodId)),
              badgeText = if (breakdown.foodDelta > 0) stringResource(R.string.fish_pref_active_plus) else if (GameConfig.isPhase2Item(personality.lovedFoodId)) stringResource(R.string.badge_phase_2) else null,
              badgeColor = if (breakdown.foodDelta > 0) KelpGreen else SandMuted,
            )
            PreferenceRow(
              text = stringResource(R.string.fish_pref_decor, PersonalityEngine.itemDisplayName(personality.lovedDecorId)),
              badgeText = if (breakdown.decorDelta > 0) stringResource(R.string.fish_pref_active_plus) else if (GameConfig.isPhase2Item(personality.lovedDecorId)) stringResource(R.string.badge_phase_2) else null,
              badgeColor = if (breakdown.decorDelta > 0) KelpGreen else SandMuted,
            )
            PreferenceRow(
              text = stringResource(R.string.fish_pref_light, PersonalityEngine.itemDisplayName(personality.lovedLightId)),
              badgeText = if (breakdown.lightDelta > 0) stringResource(R.string.fish_pref_active_plus) else if (GameConfig.isPhase2Item(personality.lovedLightId)) stringResource(R.string.badge_phase_2) else null,
              badgeColor = if (breakdown.lightDelta > 0) KelpGreen else SandMuted,
            )
          }

          // Dislikes column
          Column(
            modifier = Modifier
              .weight(1f)
              .background(TankPanelElevated, RoundedCornerShape(10.dp))
              .border(1.dp, SickCoral.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
              .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.SentimentDissatisfied,
                contentDescription = null,
                tint = SickCoral,
                modifier = Modifier.size(15.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = stringResource(R.string.fish_dislikes_header),
                style = MaterialTheme.typography.labelLarge,
                color = SickCoral,
              )
            }
            val singleHatedFood = personality.hatedFoodIds.singleOrNull()
            PreferenceRow(
              text = stringResource(R.string.fish_pref_food, personality.hatedFoodLabel),
              badgeText = if (breakdown.foodDelta < 0) stringResource(R.string.fish_pref_active_minus) else if (singleHatedFood != null && GameConfig.isPhase2Item(singleHatedFood)) stringResource(R.string.badge_phase_2) else null,
              badgeColor = if (breakdown.foodDelta < 0) SickCoral else SandMuted,
            )
            PreferenceRow(
              text = stringResource(R.string.fish_pref_light, PersonalityEngine.itemDisplayName(personality.hatedLightId)),
              badgeText = if (breakdown.lightDelta < 0) stringResource(R.string.fish_pref_active_minus) else if (GameConfig.isPhase2Item(personality.hatedLightId)) stringResource(R.string.badge_phase_2) else null,
              badgeColor = if (breakdown.lightDelta < 0) SickCoral else SandMuted,
            )
          }
        }

        Spacer(Modifier.height(14.dp))

        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(
            containerColor = AquaPrimary,
            contentColor = AquaOnPrimary,
          ),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("fish_dialog_close_button"),
        ) {
          Text(
            text = stringResource(R.string.close_button),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

@androidx.compose.runtime.Composable
private fun PreferenceRow(
  text: String,
  badgeText: String?,
  badgeColor: Color,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = if (badgeText != null) SandCream else SandMuted,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    if (badgeText != null) {
      Spacer(Modifier.width(4.dp))
      Text(
        text = badgeText,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = badgeColor,
        modifier = Modifier
          .background(badgeColor.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
          .padding(horizontal = 4.dp, vertical = 1.dp),
      )
    }
  }
}
