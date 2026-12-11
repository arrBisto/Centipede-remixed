package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GamePhase
import com.example.game.HudSnapshot
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CyberSteelBorder
import com.example.ui.theme.CyberSteelDark
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PlasmaAmber
import com.example.ui.theme.ToxicGreen
import java.text.NumberFormat
import java.util.Locale

@Composable
fun StartOverlay(
  hud: HudSnapshot,
  onStartClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val fmt = NumberFormat.getIntegerInstance(Locale.US)
  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(CyberVoid.copy(alpha = 0.78f))
        .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 460.dp)
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(
            Brush.verticalGradient(
              colors = listOf(Color(0xF00D1622), Color(0xF5070B11))
            )
          )
          .border(1.5.dp, NeonCyan.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
          .padding(18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Hero concept art banner
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, NeonMagenta.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
      ) {
        Image(
          painter = painterResource(R.drawable.hero_cyber_grid),
          contentDescription = "Cyberpede industrial grid battle",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier =
            Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color.Transparent, CyberVoid.copy(alpha = 0.85f))
                )
              )
        )
        Text(
          text = "CYBERPEDE",
          style = MaterialTheme.typography.headlineMedium.copy(
            fontSize = 30.sp,
            letterSpacing = 3.5.sp,
          ),
          color = NeonCyan,
          modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      // High Score telemetry card
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(CyberSteelDark)
            .border(1.dp, CyberSteelBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.hud_high_score),
          style = MaterialTheme.typography.labelMedium,
          color = HudTextSecondary,
        )
        Text(
          text = fmt.format(hud.highScore),
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp),
          color = PlasmaAmber,
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Controls & Threat Briefing
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(CyberVoid.copy(alpha = 0.65f))
            .border(1.dp, CyberSteelBorder.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        BriefingRow(color = NeonCyan, label = "TOUCH & DRAG", detail = "Steer fighter across lower bay")
        BriefingRow(color = ToxicGreen, label = "AUTO-PLASMA", detail = "Twin cannons fire continuously")
        BriefingRow(color = NeonMagenta, label = "SPLIT PROTOCOL", detail = "Sever segments to fracture chains")
      }

      Spacer(modifier = Modifier.height(16.dp))

      Button(
        onClick = onStartClick,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = NeonCyan,
            contentColor = CyberVoid,
          ),
        shape = RoundedCornerShape(10.dp),
        modifier =
          Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("start_game_button"),
      ) {
        Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.action_deploy),
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
          ),
        )
      }
    }
  }
}

@Composable
private fun BriefingRow(color: Color, label: String, detail: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier
          .size(8.dp)
          .clip(RoundedCornerShape(2.dp))
          .background(color)
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = "$label:",
      style = MaterialTheme.typography.labelMedium,
      color = color,
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = detail,
      style = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.5.sp),
      color = HudTextPrimary.copy(alpha = 0.9f),
    )
  }
}

@Composable
fun PauseOverlay(
  hud: HudSnapshot,
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onOpenSettings: () -> Unit,
  onAbortToMenu: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(enabled = hud.phase == GamePhase.PAUSED) {
    onResume()
  }

  AnimatedVisibility(
    visible = hud.phase == GamePhase.PAUSED,
    enter = fadeIn(),
    exit = fadeOut(),
    modifier = modifier,
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(CyberVoid.copy(alpha = 0.80f))
          .padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier =
          Modifier
            .widthIn(max = 380.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xF20D1622))
            .border(1.5.dp, NeonCyan.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Icon(
          imageVector = Icons.Filled.Shield,
          contentDescription = null,
          tint = NeonCyan,
          modifier = Modifier.size(34.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = stringResource(R.string.title_paused),
          style = MaterialTheme.typography.headlineMedium,
          color = NeonCyan,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "WAVE ${hud.wave} // ${hud.sectorCode}",
          style = MaterialTheme.typography.labelMedium,
          color = HudTextSecondary,
        )
        Spacer(modifier = Modifier.height(18.dp))

        Button(
          onClick = onResume,
          colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = CyberVoid),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resume_button"),
        ) {
          Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_resume),
            style = MaterialTheme.typography.titleMedium,
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
          onClick = onRestart,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_restart_button"),
        ) {
          Icon(imageVector = Icons.Filled.Refresh, contentDescription = null, tint = PlasmaAmber)
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_restart),
            style = MaterialTheme.typography.titleMedium,
            color = PlasmaAmber,
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
          onClick = onOpenSettings,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_settings_button"),
        ) {
          Icon(imageVector = Icons.Filled.Settings, contentDescription = null, tint = NeonCyan)
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "SETTINGS / MUSIC",
            style = MaterialTheme.typography.titleMedium,
            color = NeonCyan,
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
          onClick = onAbortToMenu,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("abort_menu_button"),
        ) {
          Text(
            text = stringResource(R.string.action_main_menu),
            style = MaterialTheme.typography.titleMedium,
            color = HudTextSecondary,
          )
        }
      }
    }
  }
}

@Composable
fun GameOverOverlay(
  hud: HudSnapshot,
  onRestart: () -> Unit,
  onMainMenu: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val fmt = NumberFormat.getIntegerInstance(Locale.US)
  BackHandler(enabled = hud.phase == GamePhase.GAME_OVER) {
    onMainMenu()
  }

  AnimatedVisibility(
    visible = hud.phase == GamePhase.GAME_OVER,
    enter = fadeIn(),
    exit = fadeOut(),
    modifier = modifier,
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(CyberVoid.copy(alpha = 0.84f))
          .padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier =
          Modifier
            .widthIn(max = 400.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xF5110B14))
            .border(1.5.dp, AlertCrimson.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = stringResource(R.string.title_game_over),
          style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 2.5.sp),
          color = AlertCrimson,
          textAlign = TextAlign.Center,
        )
        if (hud.isNewHighScore) {
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "NEW SECTOR RECORD",
            style = MaterialTheme.typography.labelMedium,
            color = ToxicGreen,
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        StatRow(label = "FINAL SCORE", value = fmt.format(hud.score), valueColor = HudTextPrimary)
        Spacer(modifier = Modifier.height(8.dp))
        StatRow(label = "HIGH SCORE", value = fmt.format(hud.highScore), valueColor = PlasmaAmber)
        Spacer(modifier = Modifier.height(8.dp))
        StatRow(label = "SECTOR REACHED", value = "WAVE ${hud.wave}", valueColor = NeonCyan)

        Spacer(modifier = Modifier.height(20.dp))

        Button(
          onClick = onRestart,
          colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = CyberVoid),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().height(54.dp).testTag("restart_game_button"),
        ) {
          Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.action_restart),
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              letterSpacing = 2.sp,
            ),
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
          onClick = onMainMenu,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("game_over_menu_button"),
        ) {
          Text(
            text = stringResource(R.string.action_main_menu),
            style = MaterialTheme.typography.titleMedium,
            color = HudTextSecondary,
          )
        }
      }
    }
  }
}

@Composable
private fun StatRow(label: String, value: String, valueColor: Color) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(8.dp))
        .background(CyberSteelDark)
        .border(1.dp, CyberSteelBorder, RoundedCornerShape(8.dp))
        .padding(horizontal = 14.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, style = MaterialTheme.typography.labelMedium, color = HudTextSecondary)
    Text(text = value, style = MaterialTheme.typography.titleMedium, color = valueColor)
  }
}
