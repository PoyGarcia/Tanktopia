package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.game.ReminderEngine
import com.example.game.data.PlayerStateEntity
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.AquaOnPrimary
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.CoinGold
import com.example.ui.theme.SandCream
import com.example.ui.theme.SandMuted
import com.example.ui.theme.SickCoral
import com.example.ui.theme.TankBorderHighlight
import com.example.ui.theme.TankPanelDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  playerState: PlayerStateEntity,
  notificationsAllowed: Boolean,
  onToggleFishLabels: (Boolean) -> Unit,
  onToggleMusic: (Boolean) -> Unit,
  onToggleSound: (Boolean) -> Unit,
  onToggleReminder: (Boolean) -> Unit,
  onChangeReminderTime: (hour: Int, minute: Int) -> Unit,
  onReplayGuide: () -> Unit,
  onNewGame: () -> Unit,
  onAboutPanelTapped: () -> Unit = {},
  statusMessage: String? = null,
  onDismissMessage: () -> Unit = {},
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val currentOnAboutPanelTapped by rememberUpdatedState(onAboutPanelTapped)
  val currentOnDismissMessage by rememberUpdatedState(onDismissMessage)

  LaunchedEffect(statusMessage) {
    if (statusMessage != null) {
      delay(2600L)
      currentOnDismissMessage()
    }
  }

  var showTimePicker by remember { mutableStateOf(false) }
  var showAbout by remember { mutableStateOf(false) }
  var newGameStep by remember { mutableStateOf(0) } // 0 = closed, 1 = first confirm, 2 = final confirm

  Box(modifier = Modifier.fillMaxSize()) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(AbyssDeep)
      .windowInsetsPadding(WindowInsets.displayCutout)
      .imePadding()
      .padding(horizontal = 16.dp, vertical = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 560.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.testTag("settings_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = stringResource(R.string.back_button),
          tint = SandCream,
        )
      }
      Text(
        text = stringResource(R.string.settings_title),
        style = MaterialTheme.typography.headlineMedium,
        color = SandCream,
      )
    }

    Spacer(Modifier.height(12.dp))

    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .widthIn(max = 560.dp)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Fish labels toggle card
      PixelPanel(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = TankPanelDark,
        borderColor = TankBorderHighlight,
        contentPadding = 16.dp,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
              text = stringResource(R.string.settings_show_labels),
              style = MaterialTheme.typography.titleLarge,
              color = SandCream,
            )
            Spacer(Modifier.height(2.dp))
            Text(
              text = stringResource(R.string.settings_show_labels_desc),
              style = MaterialTheme.typography.bodyMedium,
              color = SandMuted,
            )
          }
          Switch(
            checked = playerState.showFishLabels,
            onCheckedChange = onToggleFishLabels,
            colors = SwitchDefaults.colors(
              checkedThumbColor = AbyssDeep,
              checkedTrackColor = AquaPrimary,
            ),
            modifier = Modifier.testTag("settings_show_labels_switch"),
          )
        }
      }

      // Audio toggles card (separate Music & Sound switches)
      PixelPanel(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = TankPanelDark,
        borderColor = TankBorderHighlight,
        contentPadding = 16.dp,
      ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = stringResource(R.string.settings_audio_title),
            style = MaterialTheme.typography.titleLarge,
            color = SandCream,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
              Text(
                text = stringResource(R.string.settings_music_label),
                style = MaterialTheme.typography.titleMedium,
                color = SandCream,
              )
              Text(
                text = stringResource(R.string.settings_music_desc),
                style = MaterialTheme.typography.bodySmall,
                color = SandMuted,
              )
            }
            Switch(
              checked = playerState.musicEnabled,
              onCheckedChange = onToggleMusic,
              colors = SwitchDefaults.colors(
                checkedThumbColor = AbyssDeep,
                checkedTrackColor = AquaPrimary,
              ),
              modifier = Modifier.testTag("settings_music_switch"),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
              Text(
                text = stringResource(R.string.settings_sound_label),
                style = MaterialTheme.typography.titleMedium,
                color = SandCream,
              )
              Text(
                text = stringResource(R.string.settings_sound_desc),
                style = MaterialTheme.typography.bodySmall,
                color = SandMuted,
              )
            }
            Switch(
              checked = playerState.soundEnabled,
              onCheckedChange = onToggleSound,
              colors = SwitchDefaults.colors(
                checkedThumbColor = AbyssDeep,
                checkedTrackColor = AquaPrimary,
              ),
              modifier = Modifier.testTag("settings_sound_switch"),
            )
          }
          Text(
            text = stringResource(R.string.settings_audio_source_note),
            style = MaterialTheme.typography.labelSmall,
            color = SandMuted.copy(alpha = 0.85f),
          )
        }
      }

      // Daily reminder card
      PixelPanel(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = TankPanelDark,
        borderColor = TankBorderHighlight,
        contentPadding = 16.dp,
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
              Text(
                text = stringResource(R.string.settings_reminder_title),
                style = MaterialTheme.typography.titleLarge,
                color = SandCream,
              )
              Spacer(Modifier.height(2.dp))
              Text(
                text = stringResource(R.string.settings_reminder_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = SandMuted,
              )
            }
            Switch(
              checked = playerState.reminderEnabled,
              onCheckedChange = onToggleReminder,
              colors = SwitchDefaults.colors(
                checkedThumbColor = AbyssDeep,
                checkedTrackColor = AquaPrimary,
              ),
              modifier = Modifier.testTag("settings_reminder_switch"),
            )
          }
          Spacer(Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Schedule, contentDescription = null, tint = CoinGold, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Column {
                Text(
                  text = stringResource(R.string.settings_reminder_time_label),
                  style = MaterialTheme.typography.labelMedium,
                  color = SandMuted,
                )
                Text(
                  text = ReminderEngine.formatReminderTime(playerState.reminderHour, playerState.reminderMinute),
                  style = MaterialTheme.typography.titleLarge,
                  color = CoinGold,
                )
              }
            }
            OutlinedButton(
              onClick = { showTimePicker = true },
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .height(48.dp)
                .testTag("settings_reminder_time_button"),
            ) {
              Text(
                text = stringResource(R.string.settings_reminder_change_time),
                style = MaterialTheme.typography.labelLarge,
                color = AquaPrimary,
              )
            }
          }
          if (!notificationsAllowed) {
            Spacer(Modifier.height(8.dp))
            Text(
              text = stringResource(R.string.settings_reminder_permission_note),
              style = MaterialTheme.typography.labelSmall,
              color = SickCoral,
            )
          }
        }
      }

      // Replay first-time guide card
      PixelPanel(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = TankPanelDark,
        borderColor = TankBorderHighlight,
        contentPadding = 16.dp,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
              text = stringResource(R.string.settings_guide_title),
              style = MaterialTheme.typography.titleLarge,
              color = SandCream,
            )
            Spacer(Modifier.height(2.dp))
            Text(
              text = stringResource(R.string.settings_guide_desc),
              style = MaterialTheme.typography.bodyMedium,
              color = SandMuted,
            )
          }
          OutlinedButton(
            onClick = onReplayGuide,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("settings_replay_guide_button"),
          ) {
            Icon(Icons.Default.HelpOutline, contentDescription = null, tint = AquaPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.settings_replay_guide),
              style = MaterialTheme.typography.labelLarge,
              color = AquaPrimary,
            )
          }
        }
      }

      // About section card (above New Game so New Game stays at the very bottom)
      PixelPanel(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = TankPanelDark,
        borderColor = TankBorderHighlight,
        contentPadding = 16.dp,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
              text = stringResource(R.string.settings_about_title),
              style = MaterialTheme.typography.titleLarge,
              color = SandCream,
            )
            Spacer(Modifier.height(2.dp))
            Text(
              text = stringResource(R.string.settings_about_desc),
              style = MaterialTheme.typography.bodyMedium,
              color = SandMuted,
            )
          }
          OutlinedButton(
            onClick = { showAbout = true },
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("settings_about_button"),
          ) {
            Icon(Icons.Default.Info, contentDescription = null, tint = AquaPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.settings_about_button),
              style = MaterialTheme.typography.labelLarge,
              color = AquaPrimary,
            )
          }
        }
      }

      // New Game button at the very bottom in a warning color
      PixelPanel(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = TankPanelDark,
        borderColor = SickCoral.copy(alpha = 0.85f),
        contentPadding = 16.dp,
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Button(
            onClick = { newGameStep = 1 },
            colors = ButtonDefaults.buttonColors(
              containerColor = SickCoral,
              contentColor = AbyssDeep,
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("settings_new_game_button"),
          ) {
            Icon(
              imageVector = Icons.Default.DeleteForever,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.new_game_button),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }

      Spacer(Modifier.height(12.dp))
    }
  }

  if (statusMessage != null && !showAbout) {
    PixelPanel(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 18.dp, start = 16.dp, end = 16.dp),
      backgroundColor = TankPanelDark,
      borderColor = CoinGold,
      borderWidth = 1.5.dp,
      contentPadding = 10.dp,
    ) {
      Text(
        text = statusMessage,
        style = MaterialTheme.typography.labelLarge,
        color = SandCream,
        textAlign = TextAlign.Center,
      )
    }
  }
  }

  if (showTimePicker) {
    val timePickerState = rememberTimePickerState(
      initialHour = playerState.reminderHour,
      initialMinute = playerState.reminderMinute,
      is24Hour = true,
    )
    AlertDialog(
      onDismissRequest = { showTimePicker = false },
      properties = DialogProperties(decorFitsSystemWindows = false),
      containerColor = TankPanelDark,
      titleContentColor = SandCream,
      textContentColor = SandCream,
      title = {
        KeepDialogImmersive()
        Text(
          text = stringResource(R.string.reminder_time_picker_title),
          style = MaterialTheme.typography.titleLarge,
        )
      },
      text = {
        TimePicker(
          state = timePickerState,
          colors = TimePickerDefaults.colors(
            clockDialColor = AbyssDeep,
            selectorColor = AquaPrimary,
            containerColor = TankPanelDark,
            timeSelectorSelectedContainerColor = AquaPrimary.copy(alpha = 0.25f),
            timeSelectorUnselectedContainerColor = AbyssDeep,
            timeSelectorSelectedContentColor = AquaPrimary,
            timeSelectorUnselectedContentColor = SandCream,
          ),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onChangeReminderTime(timePickerState.hour, timePickerState.minute)
            showTimePicker = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary, contentColor = AquaOnPrimary),
          modifier = Modifier.height(48.dp).testTag("reminder_time_confirm_button"),
        ) {
          Text(stringResource(R.string.save_button))
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showTimePicker = false },
          modifier = Modifier.height(48.dp).testTag("reminder_time_cancel_button"),
        ) {
          Text(stringResource(R.string.cancel_button), color = SandMuted)
        }
      },
    )
  }

  if (newGameStep == 1) {
    AlertDialog(
      onDismissRequest = { newGameStep = 0 },
      properties = DialogProperties(decorFitsSystemWindows = false),
      containerColor = TankPanelDark,
      titleContentColor = SandCream,
      textContentColor = SandMuted,
      title = {
        KeepDialogImmersive()
        Text(
          text = stringResource(R.string.new_game_button),
          style = MaterialTheme.typography.titleLarge,
          color = SickCoral,
        )
      },
      text = {
        Text(
          text = stringResource(R.string.new_game_confirm_1_body),
          style = MaterialTheme.typography.bodyLarge,
          color = SandCream,
        )
      },
      confirmButton = {
        Button(
          onClick = { newGameStep = 2 },
          colors = ButtonDefaults.buttonColors(containerColor = SickCoral, contentColor = AbyssDeep),
          modifier = Modifier.height(48.dp).testTag("new_game_continue_button"),
        ) {
          Text(stringResource(R.string.continue_button))
        }
      },
      dismissButton = {
        TextButton(
          onClick = { newGameStep = 0 },
          modifier = Modifier.height(48.dp).testTag("new_game_cancel_button"),
        ) {
          Text(stringResource(R.string.cancel_button), color = SandMuted)
        }
      },
    )
  }

  if (newGameStep == 2) {
    AlertDialog(
      onDismissRequest = { newGameStep = 0 },
      properties = DialogProperties(decorFitsSystemWindows = false),
      containerColor = TankPanelDark,
      titleContentColor = SandCream,
      textContentColor = SandMuted,
      title = {
        KeepDialogImmersive()
        Text(
          text = stringResource(R.string.new_game_confirm_2_title),
          style = MaterialTheme.typography.titleLarge,
          color = SickCoral,
        )
      },
      text = {
        Text(
          text = stringResource(R.string.new_game_confirm_2_body),
          style = MaterialTheme.typography.bodyLarge,
          color = SandCream,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            newGameStep = 0
            onNewGame()
          },
          colors = ButtonDefaults.buttonColors(containerColor = SickCoral, contentColor = AbyssDeep),
          modifier = Modifier.height(48.dp).testTag("new_game_start_over_button"),
        ) {
          Text(stringResource(R.string.new_game_start_over))
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { newGameStep = 0 },
          modifier = Modifier.height(48.dp).testTag("new_game_keep_button"),
        ) {
          Text(stringResource(R.string.new_game_keep_game), color = AquaPrimary)
        }
      },
    )
  }

  if (showAbout) {
    AlertDialog(
      onDismissRequest = { showAbout = false },
      properties = DialogProperties(decorFitsSystemWindows = false),
      containerColor = TankPanelDark,
      titleContentColor = SandCream,
      textContentColor = SandCream,
      title = {
        KeepDialogImmersive()
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = AquaPrimary,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = stringResource(R.string.settings_about_title),
            style = MaterialTheme.typography.titleLarge,
            color = SandCream,
          )
        }
      },
      text = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .pointerInput(Unit) {
              detectTapGestures {
                currentOnAboutPanelTapped()
              }
            },
        ) {
          Text(
            text = stringResource(R.string.about_tanktopia_heading),
            style = MaterialTheme.typography.titleSmall,
            color = AquaPrimary,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.about_tanktopia_body),
            style = MaterialTheme.typography.bodyMedium,
            color = SandCream,
          )
          Spacer(Modifier.height(14.dp))
          Text(
            text = stringResource(R.string.about_maker_heading),
            style = MaterialTheme.typography.titleSmall,
            color = AquaPrimary,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.about_maker_body),
            style = MaterialTheme.typography.bodyMedium,
            color = SandCream,
          )
          Spacer(Modifier.height(16.dp))
          Text(
            text = stringResource(R.string.about_version_label, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.labelSmall,
            color = SandMuted,
            modifier = Modifier.testTag("about_version_text"),
          )
          if (statusMessage != null) {
            Spacer(Modifier.height(12.dp))
            PixelPanel(
              modifier = Modifier.fillMaxWidth(),
              backgroundColor = AbyssDeep,
              borderColor = CoinGold,
              borderWidth = 1.5.dp,
              contentPadding = 8.dp,
            ) {
              Text(
                text = statusMessage,
                style = MaterialTheme.typography.labelMedium,
                color = SandCream,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = { showAbout = false },
          colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary, contentColor = AquaOnPrimary),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.height(48.dp).testTag("about_close_button"),
        ) {
          Text(stringResource(R.string.close_button))
        }
      },
    )
  }
}
