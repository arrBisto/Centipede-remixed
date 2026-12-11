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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
fun TopCyberHud(
  hud: HudSnapshot,
  onPauseClick: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val fmt = NumberFormat.getIntegerInstance(Locale.US)
  val pulseTransition = rememberInfiniteTransition(label = "hud_score_pulse")
  val glowPulse by
    pulseTransition.animateFloat(
      initialValue = 0.68f,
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
            colors = listOf(Color(0xFF070C14), Color(0xFF0E1824))
          )
        )
        .windowInsetsPadding(WindowInsets.statusBars)
  ) {
    // Active Track Ticker above the scoreboard
    if (hud.musicEnabled) {
      val trackLabel = hud.nowPlayingTrack ?: "Cyber Rain Grid"
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .background(Color(0xFF050A11))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.MusicNote,
          contentDescription = null,
          tint = NeonMagenta,
          modifier = Modifier.size(13.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "NOW PLAYING: $trackLabel",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.sp),
          color = NeonCyan,
          maxLines = 1,
          modifier = Modifier.basicMarquee(),
        )
      }
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(CyberSteelBorder.copy(alpha = 0.55f))
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      // Left: High Score & Wave/Sector
      Column(modifier = Modifier.weight(0.92f)) {
        Text(
          text = "HIGH: ${fmt.format(hud.highScore)}",
          style = MaterialTheme.typography.labelSmall,
          color = PlasmaAmber.copy(alpha = 0.9f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "W${hud.wave} // ${hud.sectorCode}",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
          color = hud.biome.primaryColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      // Center: Chamfered Holographic Glowing Score Pod
      Box(
        modifier =
          Modifier
            .drawBehind {
              val w = size.width
              val h = size.height
              val cut = 10.dp.toPx()

              // Outer volumetric biome halo
              drawCircle(
                brush =
                  Brush.radialGradient(
                    colors = listOf(hud.biome.primaryColor.copy(alpha = 0.28f * glowPulse), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = w * 0.65f,
                  ),
                radius = w * 0.65f,
                center = Offset(w * 0.5f, h * 0.5f),
              )

              val podPath =
                Path().apply {
                  moveTo(cut, 0f)
                  lineTo(w - cut, 0f)
                  lineTo(w, cut)
                  lineTo(w, h - cut)
                  lineTo(w - cut, h)
                  lineTo(cut, h)
                  lineTo(0f, h - cut)
                  lineTo(0f, cut)
                  close()
                }

              // Dark metallic pod fill
              drawPath(
                path = podPath,
                brush =
                  Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A1624), Color(0xFF050A12))
                  ),
              )

              // Inner horizontal scanline glow bar
              drawLine(
                brush =
                  Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, hud.biome.primaryColor.copy(alpha = 0.35f * glowPulse), Color.Transparent)
                  ),
                start = Offset(cut, h * 0.25f),
                end = Offset(w - cut, h * 0.25f),
                strokeWidth = 1.5f,
              )

              // Glowing neon frame border
              drawPath(
                path = podPath,
                brush =
                  Brush.horizontalGradient(
                    colors =
                      listOf(
                        hud.biome.primaryColor.copy(alpha = 0.85f * glowPulse),
                        hud.biome.secondaryColor.copy(alpha = 0.78f * glowPulse),
                        hud.biome.primaryColor.copy(alpha = 0.85f * glowPulse),
                      )
                  ),
                style = Stroke(width = 2.2f),
              )

              // Bright cyber corner accents
              val br = 7.dp.toPx()
              drawLine(hud.biome.primaryColor, Offset(cut, 0f), Offset(cut + br, 0f), strokeWidth = 3.5f, cap = StrokeCap.Round)
              drawLine(hud.biome.primaryColor, Offset(w - cut - br, 0f), Offset(w - cut, 0f), strokeWidth = 3.5f, cap = StrokeCap.Round)
              drawLine(hud.biome.secondaryColor, Offset(cut, h), Offset(cut + br, h), strokeWidth = 3.5f, cap = StrokeCap.Round)
              drawLine(hud.biome.secondaryColor, Offset(w - cut - br, h), Offset(w - cut, h), strokeWidth = 3.5f, cap = StrokeCap.Round)
            }
            .padding(horizontal = 15.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = stringResource(R.string.hud_score),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp),
            color = hud.biome.primaryColor,
          )
          val scoreText = fmt.format(hud.score)
          val scoreBaseStyle =
            TextStyle(
              fontFamily = OrbitronFontFamily,
              fontSize = 29.sp,
              fontWeight = FontWeight.Black,
              letterSpacing = 1.6.sp,
            )
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = scoreText,
              style = scoreBaseStyle.copy(drawStyle = Stroke(width = 2.0f, join = StrokeJoin.Round)),
              color = Color.White,
              maxLines = 1,
              softWrap = false,
            )
            Text(
              text = scoreText,
              style =
                scoreBaseStyle.copy(
                  shadow =
                    Shadow(
                      color = hud.biome.primaryColor.copy(alpha = 0.88f * glowPulse),
                      offset = Offset.Zero,
                      blurRadius = 16f,
                    ),
                ),
              color = Color.White,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }

      // Right: Settings + Pause Controls (48dp touch targets)
      Row(
        modifier = Modifier.weight(0.92f),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onOpenSettings,
          modifier = Modifier.size(48.dp).testTag("hud_settings_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Settings,
            contentDescription = "Open settings",
            tint = NeonCyan,
          )
        }
        if (hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.WAVE_TRANSITION) {
          IconButton(
            onClick = onPauseClick,
            modifier = Modifier.size(48.dp).testTag("pause_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Pause,
              contentDescription = stringResource(R.string.cd_pause),
              tint = NeonMagenta,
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
                  hud.biome.primaryColor.copy(alpha = 0.75f),
                  hud.biome.secondaryColor.copy(alpha = 0.88f),
                  hud.biome.primaryColor.copy(alpha = 0.75f),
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
  val shieldRatio = (hud.shieldPercent / 100f).coerceIn(0f, 1f)
  val shieldColor =
    when {
      hud.shieldPercent <= 25 -> AlertCrimson
      hud.shieldPercent <= 50 -> PlasmaAmber
      else -> NeonCyan
    }

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(
            colors = listOf(Color(0xFF0E1824), Color(0xFF070C14))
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
                  hud.biome.primaryColor.copy(alpha = 0.75f),
                  hud.biome.secondaryColor.copy(alpha = 0.88f),
                  hud.biome.primaryColor.copy(alpha = 0.75f),
                )
            )
          )
    )
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      // Lives Icons
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.hud_lives),
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
          color = HudTextSecondary,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
          repeat(GameConfig.MAX_LIVES) { index ->
            val alive = index < hud.lives
            Image(
              painter = painterResource(R.drawable.sprite_player_ship),
              contentDescription = null,
              contentScale = ContentScale.Fit,
              alpha = if (alive) 1f else 0.18f,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      // Energy Shield Bar
      Column(
        modifier = Modifier.weight(1.35f).padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "${stringResource(R.string.hud_shield)}: ${hud.shieldPercent}%",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
          color = shieldColor,
          maxLines = 1,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(10.dp)
              .clip(RoundedCornerShape(3.dp))
              .background(CyberSteelDark)
              .border(1.dp, CyberSteelBorder, RoundedCornerShape(3.dp))
        ) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth(shieldRatio)
                .fillMaxHeight()
                .background(
                  Brush.horizontalGradient(
                    colors = listOf(shieldColor.copy(alpha = 0.7f), shieldColor)
                  )
                )
          )
        }
      }

      // Weapon Status
      Column(
        modifier = Modifier.weight(1.1f),
        horizontalAlignment = Alignment.End,
      ) {
        Text(
          text = stringResource(R.string.hud_weapon),
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
          color = HudTextSecondary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "PLASMA ${hud.weaponTier}",
          style =
            MaterialTheme.typography.labelMedium.copy(
              fontSize = 10.5.sp,
              fontWeight = FontWeight.Bold,
            ),
          color = if (hud.weaponTier == "[MAX]") ToxicGreen else PlasmaAmber,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
