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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.game.GrowthPopupEvent
import com.example.game.sprites.FishSprites
import com.example.ui.art.CoinArt
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.CoinGold
import com.example.ui.theme.SandCream
import com.example.ui.theme.TankPanelDark
import com.example.ui.theme.TankPanelElevated

@Composable
fun GrowthPopupDialog(
  event: GrowthPopupEvent,
  onDismiss: () -> Unit,
) {
  val sprites = remember(event.speciesId, event.colorVariant) { FishSprites.get(event.speciesId, event.colorVariant) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(decorFitsSystemWindows = false),
  ) {
    KeepDialogImmersive()
    PixelPanel(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("growth_popup_dialog"),
      backgroundColor = TankPanelDark,
      borderColor = AquaPrimary,
      borderWidth = 3.dp,
      contentPadding = 20.dp,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(
          modifier = Modifier
            .size(width = 112.dp, height = 74.dp)
            .background(TankPanelElevated, RoundedCornerShape(14.dp))
            .border(2.dp, AquaPrimary.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
          contentAlignment = Alignment.Center,
        ) {
          PixelSprite(
            bitmap = sprites.frameA,
            contentDescription = event.fishName,
            modifier = Modifier.size(width = 86.dp, height = 56.dp),
          )
        }

        Spacer(Modifier.height(12.dp))

        Text(
          text = stringResource(R.string.growth_title),
          style = MaterialTheme.typography.displaySmall,
          color = AquaPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = stringResource(R.string.growth_body, event.fishName, event.sizePercent),
          style = MaterialTheme.typography.bodyLarge,
          color = SandCream,
          textAlign = TextAlign.Center,
        )

        if (event.coinsEarned > 0) {
          Spacer(Modifier.height(14.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
              .fillMaxWidth()
              .background(TankPanelElevated, RoundedCornerShape(8.dp))
              .border(1.5.dp, CoinGold.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
              .padding(horizontal = 12.dp, vertical = 10.dp),
          ) {
            CoinArt(modifier = Modifier.size(24.dp), animate = true)
            Spacer(Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.growth_coins_reward, event.coinsEarned),
              style = MaterialTheme.typography.titleLarge,
              color = CoinGold,
            )
          }
        }

        Spacer(Modifier.height(16.dp))

        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(
            containerColor = AquaPrimary,
            contentColor = AbyssDeep,
          ),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("growth_popup_dismiss_button"),
        ) {
          Text(
            text = stringResource(R.string.growth_button),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}
