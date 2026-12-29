package com.example.ui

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.CoralMain
import com.example.ui.theme.CoralOnMain
import com.example.ui.theme.DeepTealPanel
import com.example.ui.theme.FredokaFont
import com.example.ui.theme.NunitoFont
import com.example.ui.theme.SandCream
import com.example.ui.theme.SandMuted

/**
 * One-time confirmation popup shown before permanently locking in a player name or fish name.
 * Top-aligned so it stays fully visible above the keyboard in landscape.
 */
@Composable
fun PermanentNameConfirmDialog(
  message: String,
  onEdit: () -> Unit,
  onConfirm: () -> Unit,
) {
  Dialog(
    onDismissRequest = onEdit,
    properties = DialogProperties(
      decorFitsSystemWindows = false,
      usePlatformDefaultWidth = false,
    ),
  ) {
    KeepDialogImmersive()
    Box(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(
          WindowInsets.displayCutout.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
          )
        )
        .imePadding()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      contentAlignment = Alignment.TopCenter,
    ) {
      PixelPanel(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 460.dp)
          .testTag("confirm_name_dialog"),
        backgroundColor = DeepTealPanel,
        borderColor = AquaPrimary,
        borderWidth = 2.5.dp,
        contentPadding = 16.dp,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = message,
            fontFamily = FredokaFont,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            lineHeight = 24.sp,
            color = SandCream,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.confirm_name_hint),
            fontFamily = NunitoFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = SandMuted,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(16.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = onEdit,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("confirm_name_edit_button"),
            ) {
              Text(
                text = stringResource(R.string.edit_button),
                fontFamily = FredokaFont,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = SandCream,
              )
            }
            Button(
              onClick = onConfirm,
              colors = ButtonDefaults.buttonColors(
                containerColor = CoralMain,
                contentColor = CoralOnMain,
              ),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("confirm_name_confirm_button"),
            ) {
              Text(
                text = stringResource(R.string.confirm_button),
                fontFamily = FredokaFont,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
              )
            }
          }
        }
      }
    }
  }
}
