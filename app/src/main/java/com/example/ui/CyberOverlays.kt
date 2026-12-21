package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PlasmaAmber
import com.example.ui.theme.ToxicGreen
import java.text.NumberFormat
import java.util.Locale

@Composable
fun PauseOverlay(
  hud: HudSnapshot,
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onOpenSettings: () -> Unit,
  onAbortToMenu: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val fmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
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
          .background(CyberVoid.copy(alpha = 0.82f))
          .padding(20.dp),
      contentAlignment = Alignment.Center,
    ) {
      // Red-LED Industrial Metallic Panel Frame (ui_panel_main)
      Box(
        modifier =
          Modifier
            .widthIn(max = 390.dp)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(R.drawable.ui_panel_main),
          contentDescription = null,
          contentScale = ContentScale.FillBounds,
          modifier = Modifier.matchParentSize(),
        )

        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(horizontal = 30.dp, vertical = 30.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          // Industrial Header Banner
          Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(802f / 209f),
            contentAlignment = Alignment.Center,
          ) {
            Image(
              painter = painterResource(R.drawable.ui_banner_wide),
              contentDescription = null,
              contentScale = ContentScale.FillBounds,
              modifier = Modifier.fillMaxSize(),
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.padding(top = 6.dp),
            ) {
              Image(
                painter = painterResource(R.drawable.ui_icon_pause),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(22.dp),
              )
              Text(
                text = stringResource(R.string.title_paused),
                style =
                  MaterialTheme.typography.titleLarge.copy(
                    fontFamily = OrbitronFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                  ),
                color = Color(0xFFFFE0D6),
                textAlign = TextAlign.Center,
              )
            }
          }

          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "WAVE ${hud.wave} // ${hud.biome.displayName}",
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
            color = hud.biome.primaryColor,
          )

          Spacer(modifier = Modifier.height(10.dp))

          // High Score readout with Trophy Icon in Amber Tile
          StatRowWithIcon(
            tileRes = R.drawable.ui_tile_amber,
            iconRes = R.drawable.ui_icon_trophy,
            label = "HIGH SCORE",
            value = fmt.format(hud.highScore),
            valueColor = PlasmaAmber,
          )
          Spacer(modifier = Modifier.height(8.dp))
          StatRowWithIcon(
            tileRes = R.drawable.ui_tile_green,
            iconRes = R.drawable.ui_life_ship,
            label = "SCORE",
            value = fmt.format(hud.score),
            valueColor = ToxicGreen,
          )

          Spacer(modifier = Modifier.height(16.dp))

          // Industrial Action Buttons Row: CONFIRM (Resume) + BACK (Main Menu)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            MetallicImageButton(
              drawableRes = R.drawable.ui_btn_back,
              contentDescription = stringResource(R.string.action_main_menu),
              onClick = onAbortToMenu,
              modifier = Modifier.weight(1f).aspectRatio(190f / 79f).testTag("abort_menu_button"),
            )
            MetallicImageButton(
              drawableRes = R.drawable.ui_btn_confirm,
              contentDescription = stringResource(R.string.action_resume),
              onClick = onResume,
              modifier = Modifier.weight(1f).aspectRatio(190f / 79f).testTag("resume_button"),
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Restart & Settings Secondary Industrial Buttons
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = onRestart,
              shape = RoundedCornerShape(10.dp),
              modifier =
                Modifier
                  .weight(1f)
                  .height(48.dp)
                  .background(CyberVoid.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                  .testTag("pause_restart_button"),
            ) {
              Image(
                painter = painterResource(R.drawable.ui_icon_restart),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "RESTART",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = PlasmaAmber,
                maxLines = 1,
              )
            }
            OutlinedButton(
              onClick = onOpenSettings,
              shape = RoundedCornerShape(10.dp),
              modifier =
                Modifier
                  .weight(1f)
                  .height(48.dp)
                  .background(CyberVoid.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                  .testTag("pause_settings_button"),
            ) {
              Image(
                painter = painterResource(R.drawable.ui_icon_info),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "SETTINGS",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = NeonCyan,
                maxLines = 1,
              )
            }
          }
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
  val fmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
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
          .background(CyberVoid.copy(alpha = 0.85f))
          .padding(20.dp),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier =
          Modifier
            .widthIn(max = 400.dp)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(R.drawable.ui_panel_main),
          contentDescription = null,
          contentScale = ContentScale.FillBounds,
          modifier = Modifier.matchParentSize(),
        )

        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(horizontal = 30.dp, vertical = 30.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          // Industrial Header Banner
          Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(802f / 209f),
            contentAlignment = Alignment.Center,
          ) {
            Image(
              painter = painterResource(R.drawable.ui_banner_wide),
              contentDescription = null,
              contentScale = ContentScale.FillBounds,
              modifier = Modifier.fillMaxSize(),
            )
            Text(
              text = stringResource(R.string.title_game_over),
              style =
                MaterialTheme.typography.titleLarge.copy(
                  fontFamily = OrbitronFontFamily,
                  fontSize = 19.sp,
                  fontWeight = FontWeight.Black,
                  letterSpacing = 2.2.sp,
                ),
              color = AlertCrimson,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(top = 6.dp),
            )
          }

          if (hud.isNewHighScore) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Image(
                painter = painterResource(R.drawable.ui_icon_trophy),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(22.dp),
              )
              Text(
                text = "NEW SECTOR RECORD",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp),
                color = ToxicGreen,
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          StatRowWithIcon(
            tileRes = R.drawable.ui_tile_green,
            iconRes = R.drawable.ui_life_ship,
            label = "FINAL SCORE",
            value = fmt.format(hud.score),
            valueColor = HudTextPrimary,
          )
          Spacer(modifier = Modifier.height(8.dp))
          StatRowWithIcon(
            tileRes = R.drawable.ui_tile_amber,
            iconRes = R.drawable.ui_icon_trophy,
            label = "HIGH SCORE",
            value = fmt.format(hud.highScore),
            valueColor = PlasmaAmber,
          )
          Spacer(modifier = Modifier.height(8.dp))
          StatRowWithIcon(
            tileRes = R.drawable.ui_tile_purple,
            iconRes = R.drawable.ui_icon_controls,
            label = "SECTOR REACHED",
            value = "WAVE ${hud.wave}",
            valueColor = NeonCyan,
          )

          Spacer(modifier = Modifier.height(18.dp))

          // Replay button styled with industrial glow
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                  Brush.horizontalGradient(
                    colors = listOf(Color(0xFF280B1A), Color(0xFF4A132F), Color(0xFF280B1A))
                  )
                )
                .border(1.5.dp, NeonMagenta.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                .clickable(onClick = onRestart)
                .testTag("restart_game_button"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Image(
              painter = painterResource(R.drawable.ui_icon_restart),
              contentDescription = null,
              contentScale = ContentScale.Fit,
              modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.action_restart),
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontFamily = OrbitronFontFamily,
                  fontWeight = FontWeight.Black,
                  letterSpacing = 1.8.sp,
                ),
              color = Color.White,
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Industrial Metallic BACK Button -> Main Menu
          MetallicImageButton(
            drawableRes = R.drawable.ui_btn_back,
            contentDescription = stringResource(R.string.action_main_menu),
            onClick = onMainMenu,
            modifier = Modifier.width(176.dp).aspectRatio(190f / 79f).testTag("game_over_menu_button"),
          )
        }
      }
    }
  }
}

@Composable
fun MetallicImageButton(
  drawableRes: Int,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  Box(
    modifier =
      modifier
        .graphicsLayer {
          val s = if (pressed) 0.94f else 1f
          scaleX = s
          scaleY = s
          alpha = if (pressed) 0.92f else 1f
        }
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = onClick,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(drawableRes),
      contentDescription = contentDescription,
      contentScale = ContentScale.Fit,
      modifier = Modifier.fillMaxSize(),
    )
  }
}

@Composable
private fun StatRowWithIcon(
  tileRes: Int,
  iconRes: Int,
  label: String,
  value: String,
  valueColor: Color,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(8.dp))
        .background(CyberSteelDark.copy(alpha = 0.88f))
        .border(1.dp, CyberSteelBorder, RoundedCornerShape(8.dp))
        .padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
        Image(
          painter = painterResource(tileRes),
          contentDescription = null,
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize(),
        )
        Image(
          painter = painterResource(iconRes),
          contentDescription = null,
          contentScale = ContentScale.Fit,
          modifier = Modifier.size(19.dp),
        )
      }
      Text(text = label, style = MaterialTheme.typography.labelMedium, color = HudTextSecondary)
    }
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium.copy(fontFamily = OrbitronFontFamily, fontWeight = FontWeight.Black),
      color = valueColor,
    )
  }
}
