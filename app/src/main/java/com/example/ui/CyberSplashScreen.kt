package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.HudSnapshot
import com.example.ui.theme.CyberSteelBorder
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PlasmaAmber
import com.example.ui.theme.TiltNeonFontFamily
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CyberSplashScreen(
  hud: HudSnapshot,
  elapsedSec: Float,
  frameTick: Long,
  onStartClick: () -> Unit,
  onToggleSound: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val headSprite = ImageBitmap.imageResource(R.drawable.sprite_centipede_head)
  val bodySprite = ImageBitmap.imageResource(R.drawable.sprite_centipede_body)
  val fmt = NumberFormat.getIntegerInstance(Locale.US)

  val infiniteTransition = rememberInfiniteTransition(label = "splash_fx")
  val pulseAlpha by
    infiniteTransition.animateFloat(
      initialValue = 0.45f,
      targetValue = 1.0f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "pulse_alpha",
    )
  val neonPulse by
    infiniteTransition.animateFloat(
      initialValue = 0.58f,
      targetValue = 1.0f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "neon_purple_pulse",
    )
  // Subtle organic fluorescent gas tube shimmer
  val tubeFlicker =
    (0.92f + 0.08f * sin(elapsedSec * 29f) * cos(elapsedSec * 13f)).coerceIn(0.80f, 1.0f)
  val titleIntensity = (neonPulse * tubeFlicker).coerceIn(0.50f, 1.0f)

  val heroScale by
    infiniteTransition.animateFloat(
      initialValue = 1.02f,
      targetValue = 1.09f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 9000, easing = LinearEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "hero_scale",
    )

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(CyberVoid)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onStartClick,
        )
  ) {
    // 1. Full-bleed concept art backdrop with subtle cinematic breathe
    Image(
      painter = painterResource(R.drawable.hero_cyber_grid),
      contentDescription = "Cyberpede atmospheric battleground",
      contentScale = ContentScale.Crop,
      modifier =
        Modifier
          .fillMaxSize()
          .graphicsLayer {
            scaleX = heroScale
            scaleY = heroScale
          },
    )

    // Atmospheric dark gradient & neon edge tinting
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors =
                listOf(
                  CyberVoid.copy(alpha = 0.84f),
                  CyberVoid.copy(alpha = 0.36f),
                  CyberVoid.copy(alpha = 0.48f),
                  CyberVoid.copy(alpha = 0.94f),
                )
            )
          )
    )

    // 2. Live 60 FPS Animated Cyber-Centipede & Rain VFX Canvas
    Canvas(modifier = Modifier.fillMaxSize()) {
      @Suppress("UNUSED_VARIABLE")
      val tick = frameTick
      val w = size.width
      val h = size.height

      // Ambient volumetric neon lights from sides
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(NeonCyan.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(0f, h * 0.36f),
            radius = w * 0.55f,
          ),
        radius = w * 0.55f,
        center = Offset(0f, h * 0.36f),
      )
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(NeonMagenta.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(w, h * 0.54f),
            radius = w * 0.55f,
          ),
        radius = w * 0.55f,
        center = Offset(w, h * 0.54f),
      )

      // Diagonal cyberpunk rain streaks
      for (i in 0 until 42) {
        val rx = ((i * 97f + elapsedSec * -110f) % (w + 160f) + (w + 160f)) % (w + 160f) - 80f
        val ry = ((i * 151f + elapsedSec * (540f + (i % 4) * 90f)) % (h + 120f)) - 60f
        val len = 26f + (i % 5) * 10f
        drawLine(
          color = NeonCyan.copy(alpha = 0.14f + (i % 3) * 0.05f),
          start = Offset(rx, ry),
          end = Offset(rx - len * 0.2f, ry + len),
          strokeWidth = 1.6f,
          cap = StrokeCap.Round,
        )
      }

      // Animated 13-segment Cyber-Centipede weaving across the splash screen!
      val segmentCount = 13
      val segSpacingSec = 0.095f
      val segSize = (w * 0.115f).coerceIn(38f, 68f)

      fun pathPoint(t: Float): Offset {
        val px = w * 0.5f + sin(t * 1.15f) * (w * 0.38f)
        val py = h * 0.45f + sin(t * 2.3f) * (h * 0.105f) + cos(t * 0.7f) * (h * 0.045f)
        return Offset(px, py)
      }

      // Draw tail-to-head so each overlapping armored plate layers cleanly
      for (i in (segmentCount - 1) downTo 0) {
        val t = elapsedSec * 1.65f - i * segSpacingSec
        val pos = pathPoint(t)
        val ahead = pathPoint(t + 0.04f)
        val dx = ahead.x - pos.x
        val dy = ahead.y - pos.y
        // Sprite naturally faces +Y (down, 90deg screen angle), so subtract 90deg
        val angleDeg = (atan2(dy, dx) * (180f / PI.toFloat())) - 90f
        val isHead = i == 0

        if (isHead) {
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(NeonMagenta.copy(alpha = 0.45f), NeonCyan.copy(alpha = 0.12f), Color.Transparent),
                center = pos,
                radius = segSize * 1.5f,
              ),
            radius = segSize * 1.5f,
            center = pos,
            blendMode = BlendMode.Screen,
          )
        } else {
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(NeonPurple.copy(alpha = 0.20f), Color.Transparent),
                center = pos,
                radius = segSize * 0.9f,
              ),
            radius = segSize * 0.9f,
            center = pos,
          )
        }

        rotate(degrees = angleDeg, pivot = pos) {
          val sprite = if (isHead) headSprite else bodySprite
          val drawW = if (isHead) (segSize * 2.05f).roundToInt() else (segSize * 1.92f).roundToInt()
          val drawH = if (isHead) (segSize * 1.12f).roundToInt() else (segSize * 0.84f).roundToInt()
          drawImage(
            image = sprite,
            dstOffset = IntOffset((pos.x - drawW / 2f).roundToInt(), (pos.y - drawH / 2f).roundToInt()),
            dstSize = IntSize(drawW, drawH),
            filterQuality = FilterQuality.High,
          )
          if (isHead) {
            val leftEye = Offset(pos.x - segSize * 0.23f, pos.y + segSize * 0.14f)
            val rightEye = Offset(pos.x + segSize * 0.23f, pos.y + segSize * 0.14f)
            for (eye in listOf(leftEye, rightEye)) {
              drawCircle(
                brush =
                  Brush.radialGradient(
                    colors = listOf(Color.White, NeonMagenta.copy(alpha = 0.85f), Color.Transparent),
                    center = eye,
                    radius = segSize * 0.34f,
                  ),
                radius = segSize * 0.34f,
                center = eye,
                blendMode = BlendMode.Screen,
              )
            }
          }
        }
      }
    }

    // 3. Top Header: Sound toggle + Brand Emblem
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.statusBars)
          .windowInsetsPadding(WindowInsets.navigationBars)
          .padding(horizontal = 20.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(CyberVoid.copy(alpha = 0.78f))
                .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp)
          ) {
            Text(
              text = "SECTOR 01 // GRID ONLINE",
              style = MaterialTheme.typography.labelSmall,
              color = NeonCyan,
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onToggleSound,
              modifier = Modifier.size(48.dp).testTag("splash_sound_button"),
            ) {
              Icon(
                imageVector =
                  if (hud.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp
                  else Icons.AutoMirrored.Filled.VolumeOff,
                contentDescription = stringResource(R.string.cd_sound),
                tint = if (hud.soundEnabled) NeonCyan else HudTextSecondary,
              )
            }
            IconButton(
              onClick = onOpenSettings,
              modifier = Modifier.size(48.dp).testTag("splash_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "Open settings",
                tint = NeonMagenta,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        FluorescentNeonTitle(intensity = titleIntensity)

        Spacer(modifier = Modifier.height(14.dp))

        Row(
          modifier =
            Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(CyberVoid.copy(alpha = 0.82f))
              .border(1.dp, CyberSteelBorder, RoundedCornerShape(8.dp))
              .padding(horizontal = 16.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = stringResource(R.string.hud_high_score),
            style = MaterialTheme.typography.labelSmall,
            color = HudTextSecondary,
          )
          Text(
            text = fmt.format(hud.highScore),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
            color = PlasmaAmber,
          )
        }
      }

      // 4. Bottom "PRESS TO START" Interactive Neon Trigger
      Column(
        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(58.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(
                Brush.horizontalGradient(
                  colors =
                    listOf(
                      NeonCyan.copy(alpha = 0.16f + 0.14f * pulseAlpha),
                      NeonMagenta.copy(alpha = 0.22f + 0.14f * pulseAlpha),
                      NeonCyan.copy(alpha = 0.16f + 0.14f * pulseAlpha),
                    )
                )
              )
              .border(
                width = 1.8.dp,
                color = NeonCyan.copy(alpha = pulseAlpha),
                shape = RoundedCornerShape(10.dp),
              )
              .clickable(onClick = onStartClick)
              .testTag("start_game_button"),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.PlayArrow,
              contentDescription = null,
              tint = NeonCyan.copy(alpha = pulseAlpha),
              modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.action_press_to_start),
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontSize = 19.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 3.sp,
                ),
              color = HudTextPrimary.copy(alpha = 0.65f + 0.35f * pulseAlpha),
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
          text = "TOUCH & DRAG TO STEER  •  AUTO-PLASMA TWIN CANNONS",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
          color = HudTextSecondary,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
private fun FluorescentNeonTitle(intensity: Float) {
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .drawBehind {
          drawCircle(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    NeonPurple.copy(alpha = 0.42f * intensity),
                    NeonPurple.copy(alpha = 0.14f * intensity),
                    Color.Transparent,
                  ),
                center = Offset(size.width * 0.5f, size.height * 0.5f),
                radius = size.width * 0.62f,
              ),
            radius = size.width * 0.62f,
            center = Offset(size.width * 0.5f, size.height * 0.5f),
          )
        }
        .padding(vertical = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    FluorescentTubeText(
      text = "CENTIPEDE",
      fontSize = 44.sp,
      letterSpacing = 4.5.sp,
      intensity = intensity,
    )
    Spacer(modifier = Modifier.height(2.dp))
    FluorescentTubeText(
      text = "REMIXED",
      fontSize = 31.sp,
      letterSpacing = 8.sp,
      intensity = (intensity * 0.96f).coerceIn(0.45f, 1.0f),
    )
  }
}

@Composable
private fun FluorescentTubeText(
  text: String,
  fontSize: TextUnit,
  letterSpacing: TextUnit,
  intensity: Float,
) {
  val baseStyle =
    TextStyle(
      fontFamily = TiltNeonFontFamily,
      fontWeight = FontWeight.Normal,
      fontSize = fontSize,
      letterSpacing = letterSpacing,
      textAlign = TextAlign.Center,
    )
  val tubePurple = Color(0xFFC566FF)
  val hotCore = Color(0xFFF6E3FF)

  Box(contentAlignment = Alignment.Center) {
    // Wide outer purple fluorescent halo
    Text(
      text = text,
      style =
        baseStyle.copy(
          color = NeonPurple.copy(alpha = 0.85f * intensity),
          shadow =
            Shadow(
              color = NeonPurple.copy(alpha = intensity),
              offset = Offset.Zero,
              blurRadius = 38f * intensity,
            ),
        ),
    )
    // Fluorescent glass tube outer stroke
    Text(
      text = text,
      style =
        baseStyle.copy(
          color = tubePurple.copy(alpha = 0.92f * intensity),
          drawStyle = Stroke(width = 7f, join = StrokeJoin.Round),
          shadow =
            Shadow(
              color = Color(0xFFD97BFF).copy(alpha = 0.95f * intensity),
              offset = Offset.Zero,
              blurRadius = 18f,
            ),
        ),
    )
    // Bright glowing inner gas filament core
    Text(
      text = text,
      style =
        baseStyle.copy(
          color = hotCore.copy(alpha = 0.72f + 0.28f * intensity),
          shadow =
            Shadow(
              color = tubePurple.copy(alpha = 0.95f * intensity),
              offset = Offset.Zero,
              blurRadius = 10f,
            ),
        ),
    )
  }
}
