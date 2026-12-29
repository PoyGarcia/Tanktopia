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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.game.ProgressionEngine
import com.example.ui.art.CoinArt
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.CoinGold
import com.example.ui.theme.KelpGreen
import com.example.ui.theme.SandCream
import com.example.ui.theme.SandMuted
import com.example.ui.theme.TankPanelDark
import com.example.ui.theme.TankPanelElevated

@Composable
fun LevelUpDialog(
  playerName: String,
  info: ProgressionEngine.LevelUpInfo,
  onDismiss: () -> Unit,
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(decorFitsSystemWindows = false),
  ) {
    KeepDialogImmersive()
    PixelPanel(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("level_up_dialog"),
      backgroundColor = TankPanelDark,
      borderColor = CoinGold,
      borderWidth = 3.dp,
      contentPadding = 20.dp,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(
          modifier = Modifier
            .size(64.dp)
            .background(CoinGold.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
            .border(2.dp, CoinGold, RoundedCornerShape(14.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.EmojiEvents,
            contentDescription = null,
            tint = CoinGold,
            modifier = Modifier.size(36.dp),
          )
        }

        Spacer(Modifier.height(12.dp))

        Text(
          text = stringResource(R.string.level_up_title),
          style = MaterialTheme.typography.displaySmall,
          color = CoinGold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = stringResource(R.string.level_up_subtitle, playerName, info.newLevel),
          style = MaterialTheme.typography.bodyLarge,
          color = SandCream,
          textAlign = TextAlign.Center,
        )

        if (info.coinsRewarded > 0) {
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
              text = stringResource(R.string.level_up_coins_reward, info.coinsRewarded),
              style = MaterialTheme.typography.titleLarge,
              color = CoinGold,
            )
          }
        }

        if (info.unlocks.isNotEmpty()) {
          Spacer(Modifier.height(12.dp))
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .background(KelpGreen.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
              .border(1.dp, KelpGreen.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
              .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = stringResource(R.string.level_up_unlocks_header),
              style = MaterialTheme.typography.labelLarge,
              color = KelpGreen,
            )
            info.unlocks.forEach { unlock ->
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Default.LockOpen,
                  contentDescription = null,
                  tint = AquaPrimary,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  text = unlock,
                  style = MaterialTheme.typography.bodyMedium,
                  color = SandCream,
                )
              }
            }
          }
        }

        Spacer(Modifier.height(16.dp))

        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(
            containerColor = CoinGold,
            contentColor = AbyssDeep,
          ),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("level_up_dismiss_button"),
        ) {
          Text(
            text = stringResource(R.string.level_up_button),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}
