package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameConfig
import com.example.game.GamePhase
import com.example.game.HudSnapshot
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CyberSteelBorder
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PlasmaAmber
import com.example.ui.theme.ToxicGreen
import java.text.NumberFormat
import java.util.Locale

@Composable
fun TopCyberHud(
  hud: HudSnapshot,
  onPauseClick: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val fmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
  val pulseTransition = rememberInfiniteTransition(label = "hud_score_pulse")
  val glowPulse =
    pulseTransition.animateFloat(
      initialValue = 0.84f,
      targetValue = 1.0f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "score_glow",
    )

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(
            colors = listOf(Color(0xFF060A10), Color(0xFF0C141F))
          )
        )
        .windowInsetsPadding(WindowInsets.statusBars)
  ) {
    // Active Music Track Ticker + Sector Wave Label above the Scoreboard
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .background(Color(0xFF05080D))
          .padding(horizontal = 10.dp, vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (hud.musicEnabled) {
          Image(
            painter = painterResource(R.drawable.ui_icon_music),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = "NOW PLAYING: ${hud.nowPlayingTrack ?: "NEON ARMORY"}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.9.sp),
            color = ToxicGreen,
            maxLines = 1,
            modifier = Modifier.basicMarquee(),
          )
        } else {
          Text(
            text = "AUDIO: MUSIC MUTED",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.8.sp),
            color = HudTextSecondary,
            maxLines = 1,
          )
        }
      }
      if (hud.doubleScoreTimeLeft > 0f) {
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "2X ${String.format(Locale.US, "%.1fs", hud.doubleScoreTimeLeft)}",
          style =
            MaterialTheme.typography.labelSmall.copy(
              fontFamily = OrbitronFontFamily,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.Black,
            ),
          color = Color(0xFFFFD54F),
          maxLines = 1,
          modifier =
            Modifier
              .width(62.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(Color(0xFF3E1306))
              .border(1.dp, PlasmaAmber, RoundedCornerShape(4.dp))
              .padding(horizontal = 5.dp, vertical = 1.dp),
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = "W${hud.wave} // ${hud.biome.displayName}",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
        color = hud.biome.primaryColor,
        maxLines = 1,
      )
    }

    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(1.dp)
          .background(CyberSteelBorder.copy(alpha = 0.55f))
    )

    // Industrial Dual Score & High Score Card Frame + Themed Metallic Action Icons
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Box(
        modifier =
          Modifier
            .weight(1f)
            .aspectRatio(697f / 134f),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(R.drawable.ui_score_panel),
          contentDescription = "Industrial score and high score readout",
          contentScale = ContentScale.FillBounds,
          modifier = Modifier.fillMaxSize(),
        )
        // Overlay crisp dynamic SCORE (emerald CRT window) & HIGH (red-orange CRT window)
        Row(
          modifier =
            Modifier
              .fillMaxSize()
              .padding(start = 24.dp, end = 20.dp, top = 6.dp, bottom = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          // Left: SCORE
          Row(
            modifier = Modifier.weight(1.78f).padding(start = 4.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "SCORE:",
              style =
                TextStyle(
                  fontFamily = OrbitronFontFamily,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.8.sp,
                  shadow = Shadow(color = ToxicGreen.copy(alpha = 0.65f), blurRadius = 8f),
                ),
              color = Color(0xFF7BFFAC),
              maxLines = 1,
            )
            Text(
              text = fmt.format(hud.score),
              style =
                TextStyle(
                  fontFamily = OrbitronFontFamily,
                  fontSize = 21.sp,
                  fontWeight = FontWeight.Black,
                  letterSpacing = 1.0.sp,
                  shadow =
                    Shadow(
                      color = ToxicGreen.copy(alpha = 0.78f),
                      offset = Offset.Zero,
                      blurRadius = 10f,
                    ),
                ),
              color = Color(0xFFD6FFE5),
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.graphicsLayer { alpha = glowPulse.value },
            )
          }

          // Right: HIGH with Trophy Icon
          Column(
            modifier = Modifier.weight(1.06f).padding(start = 6.dp, end = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Image(
                painter = painterResource(R.drawable.ui_icon_trophy),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(12.dp),
              )
              Text(
                text = "HIGH",
                style =
                  TextStyle(
                    fontFamily = OrbitronFontFamily,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.0.sp,
                  ),
                color = Color(0xFFFFA88A).copy(alpha = 0.92f),
                maxLines = 1,
              )
            }
            Text(
              text = fmt.format(hud.highScore),
              style =
                TextStyle(
                  fontFamily = OrbitronFontFamily,
                  fontSize = 13.5.sp,
                  fontWeight = FontWeight.Black,
                  letterSpacing = 0.6.sp,
                  shadow =
                    Shadow(
                      color = Color(0xFFFF5E2E).copy(alpha = 0.76f),
                      offset = Offset.Zero,
                      blurRadius = 8f,
                    ),
                ),
              color = Color(0xFFFFDCCF),
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Clip,
              modifier = Modifier.graphicsLayer { alpha = glowPulse.value },
            )
          }
        }
      }

      // Themed Metallic Settings + Pause Buttons (48dp touch targets)
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onOpenSettings,
          modifier = Modifier.size(48.dp).testTag("hud_settings_button"),
        ) {
          Image(
            painter = painterResource(R.drawable.ui_icon_info),
            contentDescription = "Open settings",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(28.dp),
          )
        }
        if (hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.WAVE_TRANSITION) {
          IconButton(
            onClick = onPauseClick,
            modifier = Modifier.size(48.dp).testTag("pause_button"),
          ) {
            Image(
              painter = painterResource(R.drawable.ui_icon_pause),
              contentDescription = stringResource(R.string.cd_pause),
              contentScale = ContentScale.Fit,
              modifier = Modifier.size(28.dp),
            )
          }
        }
      }
    }

    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(2.dp)
          .background(
            Brush.horizontalGradient(
              colors =
                listOf(
                  hud.biome.primaryColor.copy(alpha = 0.72f),
                  hud.biome.secondaryColor.copy(alpha = 0.85f),
                  hud.biome.primaryColor.copy(alpha = 0.72f),
                )
            )
          )
    )
  }
}

@Composable
fun BottomCyberHud(
  hud: HudSnapshot,
  modifier: Modifier = Modifier,
) {
  val hullBarRes =
    when {
      hud.shieldPercent >= 75 -> R.drawable.ui_hull_100
      hud.shieldPercent >= 40 -> R.drawable.ui_hull_65
      hud.shieldPercent > 0 -> R.drawable.ui_hull_25
      else -> R.drawable.ui_hull_0
    }
  val shieldColor =
    when {
      hud.shieldPercent >= 75 -> ToxicGreen
      hud.shieldPercent >= 40 -> PlasmaAmber
      else -> AlertCrimson
    }

  val pulse = rememberInfiniteTransition(label = "hull_pulse")
  val criticalPulse =
    pulse.animateFloat(
      initialValue = 0.7f,
      targetValue = 1.0f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "crit_pulse",
    )

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(
            colors = listOf(Color(0xFF0C141F), Color(0xFF060A10))
          )
        )
        .windowInsetsPadding(WindowInsets.navigationBars)
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(2.dp)
          .background(
            Brush.horizontalGradient(
              colors =
                listOf(
                  hud.biome.primaryColor.copy(alpha = 0.72f),
                  hud.biome.secondaryColor.copy(alpha = 0.85f),
                  hud.biome.primaryColor.copy(alpha = 0.72f),
                )
            )
          )
    )
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      // 3 Radar Reticle Life Icons (new UI kit asset)
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        val visibleSlots = maxOf(GameConfig.INITIAL_LIVES, hud.lives)
        repeat(visibleSlots.coerceAtMost(GameConfig.MAX_LIVES)) { index ->
          val alive = index < hud.lives
          Image(
            painter = painterResource(R.drawable.ui_life_ship),
            contentDescription = if (alive) "Active ship life" else "Lost ship life",
            contentScale = ContentScale.Fit,
            alpha = if (alive) 1f else 0.22f,
            modifier = Modifier.size(30.dp),
          )
        }
      }

      // Industrial Segmented Hull Stability Bar (4 states from UI kit)
      Column(
        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .aspectRatio(596f / 106f)
              .graphicsLayer { alpha = if (hud.shieldPercent in 1..39) criticalPulse.value else 1f },
          contentAlignment = Alignment.Center,
        ) {
          Image(
            painter = painterResource(hullBarRes),
            contentDescription = "Hull stability ${hud.shieldPercent}%",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
          )
        }
        Text(
          text = "HULL ${hud.shieldPercent}%",
          style =
            MaterialTheme.typography.labelSmall.copy(
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.0.sp,
            ),
          color = shieldColor,
          maxLines = 1,
        )
      }

      // Weapon Tier Readout (fixed width prevents HUD relayout every 0.5s tick)
      Column(
        horizontalAlignment = Alignment.End,
        modifier =
          Modifier
            .width(96.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0A111A))
            .border(1.dp, CyberSteelBorder, RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 4.dp),
      ) {
        Text(
          text = stringResource(R.string.hud_weapon),
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
          color = HudTextSecondary,
        )
        Text(
          text =
            if (hud.weaponTimeLeft > 0f) {
              "${hud.weaponTier} ${String.format(Locale.US, "%.1fs", hud.weaponTimeLeft)}"
            } else {
              hud.weaponTier
            },
          style =
            MaterialTheme.typography.labelMedium.copy(
              fontFamily = OrbitronFontFamily,
              fontSize = 10.sp,
              fontWeight = FontWeight.Black,
            ),
          color =
            when {
              hud.weaponTimeLeft > 0f ->
                when (hud.weaponTier) {
                  "LASER" -> ToxicGreen
                  "ARC" -> Color(0xFF9E8CFF)
                  "FLAME" -> Color(0xFFFF7A26)
                  "MG-EXP" -> PlasmaAmber
                  else -> ToxicGreen
                }
              hud.weaponTier == "[MAX]" -> ToxicGreen
              else -> PlasmaAmber
            },
          maxLines = 1,
        )
      }
    }
  }
}
