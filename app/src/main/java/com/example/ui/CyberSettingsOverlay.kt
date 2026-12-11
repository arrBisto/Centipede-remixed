package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.MusicUiState
import com.example.ui.theme.CyberSteelBorder
import com.example.ui.theme.CyberSteelDark
import com.example.ui.theme.CyberSteelMid
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PlasmaAmber
import com.example.ui.theme.ToxicGreen
import kotlin.math.roundToInt

@Composable
fun CyberSettingsOverlay(
  visible: Boolean,
  sfxEnabled: Boolean,
  musicState: MusicUiState,
  onToggleSfx: () -> Unit,
  onSetSfxVolume: (Float) -> Unit,
  onSetMusicEnabled: (Boolean) -> Unit,
  onSetMusicVolume: (Float) -> Unit,
  onSetShuffle: (Boolean) -> Unit,
  onFolderPicked: (android.net.Uri) -> Unit,
  onFilesPicked: (List<android.net.Uri>) -> Unit,
  onClearCustomMusic: () -> Unit,
  onPrevTrack: () -> Unit,
  onNextTrack: () -> Unit,
  onSelectTrack: (Int) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val folderPickerLauncher =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocumentTree()) { uri ->
      if (uri != null) onFolderPicked(uri)
    }

  val filesPickerLauncher =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenMultipleDocuments()) { uris ->
      if (uris.isNotEmpty()) onFilesPicked(uris)
    }

  BackHandler(enabled = visible) {
    onClose()
  }

  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(),
    exit = fadeOut(),
    modifier = modifier,
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(CyberVoid.copy(alpha = 0.88f))
          .windowInsetsPadding(WindowInsets.statusBars)
          .windowInsetsPadding(WindowInsets.navigationBars)
          .padding(16.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier =
          Modifier
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
              Brush.verticalGradient(
                colors = listOf(Color(0xF50F1826), Color(0xFA070B12))
              )
            )
            .border(1.5.dp, NeonCyan.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Settings,
              contentDescription = null,
              tint = NeonCyan,
              modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "SYSTEM SETTINGS",
              style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
              color = NeonCyan,
            )
          }
          IconButton(
            onClick = onClose,
            modifier = Modifier.size(48.dp).testTag("close_settings_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close settings",
              tint = HudTextSecondary,
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Sound Effects Switch + Volume Slider
        SettingToggleRow(
          title = "COMBAT SOUND FX",
          subtitle = "Plasma cannons, explosions & alarms",
          checked = sfxEnabled,
          onCheckedChange = { onToggleSfx() },
          accent = NeonCyan,
        )

        Spacer(modifier = Modifier.height(8.dp))

        VolumeSliderCard(
          label = "SOUND EFFECTS VOLUME",
          value = musicState.sfxVolume,
          onValueChange = onSetSfxVolume,
          accent = NeonCyan,
          enabled = sfxEnabled,
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Music Switch + Volume Slider
        SettingToggleRow(
          title = "IN-GAME MUSIC",
          subtitle = musicState.sourceLabel,
          checked = musicState.musicEnabled,
          onCheckedChange = onSetMusicEnabled,
          accent = NeonMagenta,
        )

        Spacer(modifier = Modifier.height(8.dp))

        VolumeSliderCard(
          label = "MUSIC VOLUME",
          value = musicState.musicVolume,
          onValueChange = onSetMusicVolume,
          accent = NeonMagenta,
          enabled = musicState.musicEnabled,
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Custom MP3 Folder / File Loader Card
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(CyberSteelDark)
              .border(1.dp, NeonMagenta.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
              .padding(12.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                tint = NeonMagenta,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "CUSTOM MP3 SOUNDTRACK",
                style = MaterialTheme.typography.labelMedium,
                color = NeonMagenta,
              )
            }
            if (musicState.tracks.isNotEmpty()) {
              Text(
                text = "${musicState.tracks.size} TRACKS",
                style = MaterialTheme.typography.labelSmall,
                color = ToxicGreen,
              )
            }
          }

          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Grant folder access to load MP3 tracks from device storage.",
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.sp),
            color = HudTextSecondary,
          )

          Spacer(modifier = Modifier.height(10.dp))

          // Folder & File Picker Buttons
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = { folderPickerLauncher.launch(null) },
              colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = CyberVoid),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.weight(1.2f).height(48.dp).testTag("select_music_folder_button"),
            ) {
              Icon(imageVector = Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "LOAD FOLDER",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
              )
            }

            OutlinedButton(
              onClick = { filesPickerLauncher.launch(arrayOf("audio/mpeg", "audio/*")) },
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.weight(1f).height(48.dp).testTag("pick_mp3_files_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.AudioFile,
                contentDescription = null,
                tint = PlasmaAmber,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "MP3 FILES",
                style = MaterialTheme.typography.labelMedium,
                color = PlasmaAmber,
                maxLines = 1,
              )
            }
          }

          // Now Playing & Track Switcher
          if (musicState.tracks.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .background(CyberVoid.copy(alpha = 0.7f))
                  .border(1.dp, CyberSteelBorder, RoundedCornerShape(8.dp))
                  .padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "NOW PLAYING",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                  color = NeonCyan,
                )
                Text(
                  text = musicState.currentTrackTitle ?: musicState.tracks.first().title,
                  style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                  color = HudTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrevTrack, modifier = Modifier.size(40.dp)) {
                  Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous track", tint = HudTextPrimary)
                }
                IconButton(onClick = onNextTrack, modifier = Modifier.size(40.dp)) {
                  Icon(Icons.Filled.SkipNext, contentDescription = "Next track", tint = HudTextPrimary)
                }
                IconButton(
                  onClick = { onSetShuffle(!musicState.shuffleEnabled) },
                  modifier = Modifier.size(40.dp),
                ) {
                  Icon(
                    Icons.Filled.Shuffle,
                    contentDescription = "Shuffle music",
                    tint = if (musicState.shuffleEnabled) ToxicGreen else HudTextSecondary,
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Compact scrollable track list
            LazyColumn(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .heightIn(max = 128.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .background(CyberVoid.copy(alpha = 0.55f))
                  .border(1.dp, CyberSteelBorder.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
            ) {
              itemsIndexed(musicState.tracks) { idx, track ->
                val isCurrent = track.title == musicState.currentTrackTitle
                Row(
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .clickable { onSelectTrack(idx) }
                      .background(if (isCurrent) NeonCyan.copy(alpha = 0.14f) else Color.Transparent)
                      .padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "${(idx + 1).toString().padStart(2, '0')}.",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCurrent) NeonCyan else HudTextSecondary,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = track.title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.5.sp),
                    color = if (isCurrent) NeonCyan else HudTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
              onClick = onClearCustomMusic,
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth().height(42.dp),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = null, tint = HudTextSecondary, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "USE BUILT-IN CYBER RAIN",
                style = MaterialTheme.typography.labelSmall,
                color = HudTextSecondary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun VolumeSliderCard(
  label: String,
  value: Float,
  onValueChange: (Float) -> Unit,
  accent: Color,
  enabled: Boolean,
) {
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .background(CyberSteelDark)
        .border(1.dp, CyberSteelBorder, RoundedCornerShape(10.dp))
        .padding(horizontal = 14.dp, vertical = 8.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = if (enabled) HudTextSecondary else HudTextSecondary.copy(alpha = 0.5f),
      )
      Text(
        text = "${(value * 100).roundToInt()}%",
        style = MaterialTheme.typography.labelMedium,
        color = if (enabled) accent else HudTextSecondary.copy(alpha = 0.5f),
      )
    }
    Slider(
      value = value,
      onValueChange = onValueChange,
      enabled = enabled,
      colors =
        SliderDefaults.colors(
          thumbColor = accent,
          activeTrackColor = accent,
          inactiveTrackColor = CyberSteelMid,
          disabledThumbColor = HudTextSecondary.copy(alpha = 0.4f),
          disabledActiveTrackColor = HudTextSecondary.copy(alpha = 0.3f),
        ),
    )
  }
}

@Composable
private fun SettingToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  accent: Color,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .background(CyberSteelDark)
        .border(1.dp, CyberSteelBorder, RoundedCornerShape(10.dp))
        .padding(horizontal = 14.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
      Text(text = title, style = MaterialTheme.typography.labelMedium, color = HudTextPrimary)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.sp),
        color = HudTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = CyberVoid,
          checkedTrackColor = accent,
          uncheckedThumbColor = HudTextSecondary,
          uncheckedTrackColor = CyberSteelMid,
        ),
    )
  }
}
