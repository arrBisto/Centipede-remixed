package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.HudSnapshot
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PlasmaAmber
import com.example.ui.theme.ToxicGreen
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private data class SplashRipple(val x: Float, val y: Float, val createdAt: Float)

@Composable
fun CyberSplashScreen(
  hud: HudSnapshot,
  elapsedSecProvider: () -> Float,
  frameTickProvider: () -> Long,
  onStartClick: () -> Unit,
  onToggleSound: () -> Unit,
  onOpenSettings: () -> Unit,
  onSplashTapHaptic: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val fmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
  var ripple by remember { mutableStateOf<SplashRipple?>(null) }

  val infiniteTransition = rememberInfiniteTransition(label = "splash_cinematic")
  // Keep animated values as State<Float> so reading them in graphicsLayer/Canvas avoids 60 FPS recomposition
  val heroScale =
    infiniteTransition.animateFloat(
      initialValue = 1.03f,
      targetValue = 1.12f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 12500, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "hero_scale",
    )
  val heroDriftX =
    infiniteTransition.animateFloat(
      initialValue = -16f,
      targetValue = 16f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 14000, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "hero_drift_x",
    )
  val heroDriftY =
    infiniteTransition.animateFloat(
      initialValue = -10f,
      targetValue = 12f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 10500, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "hero_drift_y",
    )
  val energyPulse =
    infiniteTransition.animateFloat(
      initialValue = 0.55f,
      targetValue = 1.0f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "energy_pulse",
    )
  val logoFloat =
    infiniteTransition.animateFloat(
      initialValue = -5f,
      targetValue = 5f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "logo_float",
    )
  val logoBreath =
    infiniteTransition.animateFloat(
      initialValue = 0.985f,
      targetValue = 1.028f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "logo_breath",
    )

  val startInteraction = remember { MutableInteractionSource() }
  val startPressed by startInteraction.collectIsPressedAsState()
  val startPressScale =
    animateFloatAsState(
      targetValue = if (startPressed) 0.94f else 1f,
      animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
      label = "start_scale",
    )

  val settingsInteraction = remember { MutableInteractionSource() }
  val settingsPressed by settingsInteraction.collectIsPressedAsState()
  val settingsScale =
    animateFloatAsState(
      targetValue = if (settingsPressed) 0.93f else 1f,
      animationSpec = spring(dampingRatio = 0.6f, stiffness = 550f),
      label = "settings_scale",
    )

  val vignetteBrush =
    remember {
      Brush.verticalGradient(
        colors =
          listOf(
            CyberVoid.copy(alpha = 0.72f),
            CyberVoid.copy(alpha = 0.22f),
            CyberVoid.copy(alpha = 0.18f),
            CyberVoid.copy(alpha = 0.50f),
            CyberVoid.copy(alpha = 0.88f),
          )
      )
    }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(CyberVoid)
        .pointerInput(Unit) {
          while (true) {
            awaitPointerEventScope {
              val down = awaitFirstDown(requireUnconsumed = false)
              ripple = SplashRipple(down.position.x, down.position.y, elapsedSecProvider())
              onSplashTapHaptic()
              waitForUpOrCancellation()
            }
          }
        }
  ) {
    // 1. Cinematic animated Ken Burns splash background artwork
    Image(
      painter = painterResource(R.drawable.hero_cyber_grid),
      contentDescription = "Centipede Remixed cinematic battle artwork",
      contentScale = ContentScale.Crop,
      modifier =
        Modifier
          .fillMaxSize()
          .graphicsLayer {
            scaleX = heroScale.value
            scaleY = heroScale.value
            translationX = heroDriftX.value
            translationY = heroDriftY.value
          },
    )

    // Atmospheric dark cinema vignette so logo and LED buttons pop vividly
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(vignetteBrush)
    )

    // 2. Fast Cinematic VFX Canvas: green plasma beam shimmer, lightning flashes, rising embers, tap shockwaves
    Canvas(modifier = Modifier.fillMaxSize()) {
      @Suppress("UNUSED_VARIABLE")
      val tick = frameTickProvider()
      val elapsedSec = elapsedSecProvider()
      val emberClock = (elapsedSec * 0.125f) % 1f
      val lightningCycle = (elapsedSec % 5.4f)
      val lightningFlash =
        when {
          lightningCycle in 0.12f..0.24f -> ((lightningCycle - 0.12f) / 0.12f).let { sin(it * PI.toFloat()) } * 0.52f
          lightningCycle in 0.30f..0.48f -> ((lightningCycle - 0.30f) / 0.18f).let { sin(it * PI.toFloat()) } * 0.68f
          lightningCycle in 2.80f..2.94f -> ((lightningCycle - 2.80f) / 0.14f).let { sin(it * PI.toFloat()) } * 0.38f
          else -> 0f
        }
      val w = size.width
      val h = size.height

      // Pulsing toxic-green plasma beam glow aligned to artwork's diagonal laser beam
      val beamPulse = 0.72f + 0.28f * sin(elapsedSec * 7.5f)
      drawLine(
        color = ToxicGreen.copy(alpha = 0.16f * beamPulse),
        start = Offset(w * 0.62f, h * 0.29f),
        end = Offset(w * 0.42f, h * 0.78f),
        strokeWidth = w * 0.13f,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = Color(0xFFB8FF80).copy(alpha = 0.18f * beamPulse),
        start = Offset(w * 0.62f, h * 0.29f),
        end = Offset(w * 0.42f, h * 0.78f),
        strokeWidth = w * 0.045f,
        cap = StrokeCap.Round,
      )

      // Upper boss purple lightning ambient bloom & strike flash (layered circles = super fast)
      val bossCenter = Offset(w * 0.66f, h * 0.18f)
      drawCircle(
        color = NeonPurple.copy(alpha = (0.09f + lightningFlash * 0.24f)),
        radius = w * 0.62f,
        center = bossCenter,
      )
      drawCircle(
        color = Color(0xFFC27CFF).copy(alpha = lightningFlash * 0.22f),
        radius = w * 0.34f,
        center = bossCenter,
      )
      if (lightningFlash > 0.08f) {
        drawRect(color = Color(0xFFD8B0FF).copy(alpha = lightningFlash * 0.10f))
      }

      // Floating toxic green / orange / purple spores & embers drifting upward (fast layered circles)
      for (i in 0 until 32) {
        val seed = i * 37.3f
        val progress = ((emberClock * (0.7f + (i % 5) * 0.22f) + (i * 0.19f)) % 1f)
        val xBase = ((i * 89f) % w)
        val px = (xBase + sin(elapsedSec * (0.9f + (i % 4) * 0.3f) + seed) * (16f + (i % 3) * 12f) + w) % w
        val py = h * (1.06f - progress * 1.12f)
        val r = (2.0f + (i % 4) * 1.3f) * (0.7f + 0.3f * sin(elapsedSec * 5f + seed))
        val pAlpha = (sin(progress * PI.toFloat()).coerceIn(0f, 1f)) * (0.34f + (i % 3) * 0.16f)
        val pColor =
          when (i % 3) {
            0 -> ToxicGreen
            1 -> PlasmaAmber
            else -> NeonPurple
          }
        drawCircle(color = pColor.copy(alpha = pAlpha * 0.35f), radius = r * 2.8f, center = Offset(px, py))
        drawCircle(color = pColor.copy(alpha = pAlpha * 0.85f), radius = r * 1.25f, center = Offset(px, py))
        drawCircle(color = Color.White.copy(alpha = pAlpha * 0.65f), radius = r * 0.55f, center = Offset(px, py))
      }

      // Subtle diagonal energy dust streaks
      for (i in 0 until 14) {
        val sx = ((i * 127f + elapsedSec * -32f) % (w + 90f) + (w + 90f)) % (w + 90f) - 45f
        val sy = ((i * 181f + elapsedSec * (115f + (i % 3) * 42f)) % (h + 80f)) - 40f
        drawLine(
          color = Color(0xFFB5FFAA).copy(alpha = 0.14f + (i % 3) * 0.05f),
          start = Offset(sx, sy),
          end = Offset(sx - 6f, sy + 18f),
          strokeWidth = 1.6f,
          cap = StrokeCap.Round,
        )
      }

      // Interactive tap shockwave ripple on splash background
      ripple?.let { r ->
        val age = elapsedSec - r.createdAt
        if (age in 0f..0.75f) {
          val p = (age / 0.75f).coerceIn(0f, 1f)
          val radius = 24f + p * w * 0.34f
          val alpha = (1f - p).pow(1.4f)
          drawCircle(
            color = ToxicGreen.copy(alpha = alpha * 0.68f),
            radius = radius,
            center = Offset(r.x, r.y),
            style = Stroke(width = 4.2f * (1f - p) + 1f),
          )
          drawCircle(
            color = NeonPurple.copy(alpha = alpha * 0.48f),
            radius = radius * 0.68f,
            center = Offset(r.x, r.y),
            style = Stroke(width = 2.4f * (1f - p) + 0.5f),
          )
        }
      }
    }

    // 3. Foreground UI Layout: Top Audio Pill + Controls, Animated Metallic Logo, Bottom Industrial LED Buttons
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.statusBars)
          .windowInsetsPadding(WindowInsets.navigationBars)
          .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Top Music Ticker + High-Detail Industrial Icon Controls
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier =
              Modifier
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(6.dp))
                .background(CyberVoid.copy(alpha = 0.76f))
                .border(1.dp, ToxicGreen.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Image(
              painter = painterResource(R.drawable.ui_icon_music),
              contentDescription = null,
              contentScale = ContentScale.Fit,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (hud.musicEnabled) (hud.nowPlayingTrack ?: "THE VOID MENU") else "MUSIC MUTED",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.1.sp),
              color = if (hud.musicEnabled) ToxicGreen else HudTextSecondary,
              maxLines = 1,
              modifier = Modifier.basicMarquee(),
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onToggleSound,
              modifier = Modifier.size(48.dp).testTag("splash_sound_button"),
            ) {
              Image(
                painter = painterResource(R.drawable.ui_icon_sfx),
                contentDescription = stringResource(R.string.cd_sound),
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(30.dp).alpha(if (hud.soundEnabled) 1f else 0.35f),
              )
            }
            IconButton(
              onClick = onOpenSettings,
              modifier = Modifier.size(48.dp).testTag("splash_settings_button"),
            ) {
              Image(
                painter = painterResource(R.drawable.ui_icon_info),
                contentDescription = "Open settings",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(30.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Animated New Metallic Logo with Green Crack Glow, Purple Arc VFX & Particle Aura
        AnimatedTitleLogo(
          elapsedSecProvider = elapsedSecProvider,
          energyPulseProvider = { energyPulse.value },
          modifier =
            Modifier
              .fillMaxWidth()
              .widthIn(max = 460.dp)
              .graphicsLayer {
                translationY = logoFloat.value
                scaleX = logoBreath.value
                scaleY = logoBreath.value
              },
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Prominent High Score Badge with Trophy Icon inside Industrial Amber Tile
        Row(
          modifier =
            Modifier
              .clip(RoundedCornerShape(10.dp))
              .background(CyberVoid.copy(alpha = 0.84f))
              .border(1.2.dp, PlasmaAmber.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
              .padding(start = 6.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier = Modifier.size(34.dp),
            contentAlignment = Alignment.Center,
          ) {
            Image(
              painter = painterResource(R.drawable.ui_tile_amber),
              contentDescription = null,
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxSize(),
            )
            Image(
              painter = painterResource(R.drawable.ui_icon_trophy),
              contentDescription = "High score trophy",
              contentScale = ContentScale.Fit,
              modifier = Modifier.size(21.dp),
            )
          }
          Text(
            text = stringResource(R.string.hud_high_score),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, letterSpacing = 1.1.sp),
            color = HudTextSecondary,
          )
          Text(
            text = fmt.format(hud.highScore),
            style =
              MaterialTheme.typography.titleMedium.copy(
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                letterSpacing = 1.sp,
              ),
            color = PlasmaAmber,
          )
        }
      }

      // 4. Bottom Upgraded Industrial START & SETTINGS Buttons
      Column(
        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          // Primary Industrial START Button
          Box(
            modifier =
              Modifier
                .weight(1.22f)
                .graphicsLayer {
                  val s = if (startPressed) startPressScale.value else 1f + (energyPulse.value - 0.77f) * 0.045f
                  scaleX = s
                  scaleY = s
                }
                .aspectRatio(307f / 126f)
                .clickable(
                  interactionSource = startInteraction,
                  indication = null,
                  onClick = onStartClick,
                )
                .testTag("start_game_button"),
            contentAlignment = Alignment.Center,
          ) {
            Image(
              painter = painterResource(R.drawable.ui_btn_start),
              contentDescription = stringResource(R.string.action_press_to_start),
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxSize(),
            )
          }

          // Secondary Industrial SETTINGS Button
          Box(
            modifier =
              Modifier
                .weight(1f)
                .graphicsLayer {
                  scaleX = settingsScale.value
                  scaleY = settingsScale.value
                }
                .aspectRatio(309f / 126f)
                .clickable(
                  interactionSource = settingsInteraction,
                  indication = null,
                  onClick = onOpenSettings,
                )
                .testTag("splash_settings_cta"),
            contentAlignment = Alignment.Center,
          ) {
            Image(
              painter = painterResource(R.drawable.ui_btn_settings),
              contentDescription = "Open settings",
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxSize(),
            )
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
          text = "TOUCH & DRAG TO STEER  •  AUTO-PLASMA TWIN CANNONS",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
          color = HudTextSecondary.copy(alpha = 0.90f),
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

private fun bakeBlackOutlinedLogo(source: ImageBitmap, padPx: Int = 8): ImageBitmap {
  val w = (source.width + padPx * 2).coerceAtLeast(1)
  val h = (source.height + padPx * 2).coerceAtLeast(1)
  val result = ImageBitmap(w, h)
  val canvas = ComposeCanvas(result)
  val blackFilter =
    ColorFilter.colorMatrix(
      ColorMatrix(
        floatArrayOf(
          0f, 0f, 0f, 0f, 0f,
          0f, 0f, 0f, 0f, 0f,
          0f, 0f, 0f, 0f, 0f,
          0f, 0f, 0f, 1f, 0f,
        )
      )
    )
  val dstSize = IntSize(source.width.coerceAtLeast(1), source.height.coerceAtLeast(1))
  val d = padPx * 0.7071f
  val offsetsX = floatArrayOf(-padPx.toFloat(), padPx.toFloat(), 0f, 0f, -d, d, -d, d)
  val offsetsY = floatArrayOf(0f, 0f, -padPx.toFloat(), padPx.toFloat(), -d, -d, d, d)
  CanvasDrawScope().draw(
    density = Density(1f),
    layoutDirection = LayoutDirection.Ltr,
    canvas = canvas,
    size = Size(w.toFloat(), h.toFloat()),
  ) {
    for (i in 0 until 8) {
      drawImage(
        image = source,
        dstOffset = IntOffset((padPx + offsetsX[i]).roundToInt(), (padPx + offsetsY[i]).roundToInt()),
        dstSize = dstSize,
        filterQuality = FilterQuality.Low,
        colorFilter = blackFilter,
      )
    }
    drawImage(
      image = source,
      dstOffset = IntOffset(padPx, padPx),
      dstSize = dstSize,
      filterQuality = FilterQuality.Low,
    )
  }
  return result
}

@Composable
private fun AnimatedTitleLogo(
  elapsedSecProvider: () -> Float,
  energyPulseProvider: () -> Float,
  modifier: Modifier = Modifier,
) {
  val logoBitmap = ImageBitmap.imageResource(R.drawable.img_title_logo)
  // Pre-bake black silhouette outline once (replaces 9 overlapping 1197x444 Image layers with 1 blit)
  val logoOutlined = remember(logoBitmap) { bakeBlackOutlinedLogo(logoBitmap, padPx = 8) }

  val rayPath = remember { Path() }
  val logoArcPath = remember { Path() }
  val brushCache = remember {
    object {
      var w: Float = -1f
      var h: Float = -1f
      var primary: Brush? = null
      var secondary: Brush? = null
    }
  }

  Box(
    modifier = modifier.aspectRatio(1213f / 460f),
    contentAlignment = Alignment.Center,
  ) {
    // 360-degree green god rays bursting out behind the logo in all directions (no circular aura)
    Canvas(modifier = Modifier.fillMaxSize()) {
      val elapsedSec = elapsedSecProvider()
      val energyPulse = energyPulseProvider()
      val cx = size.width * 0.5f
      val cy = size.height * 0.48f
      val maxRayLen = size.width * 0.96f
      val baseRotation = elapsedSec * 0.14f
      val rayCount = 24

      if (size.width != brushCache.w || size.height != brushCache.h || brushCache.primary == null || brushCache.secondary == null) {
        brushCache.w = size.width
        brushCache.h = size.height
        brushCache.primary =
          Brush.radialGradient(
            0.0f to Color(0xFFD8FF9A).copy(alpha = 0.62f),
            0.22f to ToxicGreen.copy(alpha = 0.50f),
            0.55f to Color(0xFF1ED760).copy(alpha = 0.22f),
            1.0f to Color.Transparent,
            center = Offset(cx, cy),
            radius = maxRayLen.coerceAtLeast(1f),
          )
        brushCache.secondary =
          Brush.radialGradient(
            0.0f to Color(0xFFB8FF80).copy(alpha = 0.40f),
            0.28f to ToxicGreen.copy(alpha = 0.28f),
            0.70f to Color(0xFF00C853).copy(alpha = 0.10f),
            1.0f to Color.Transparent,
            center = Offset(cx, cy),
            radius = (maxRayLen * 0.85f).coerceAtLeast(1f),
          )
      }
      val rayBrush = brushCache.primary ?: return@Canvas
      val secondaryRayBrush = brushCache.secondary ?: return@Canvas

      for (i in 0 until rayCount) {
        val isPrimary = i % 2 == 0
        val angleBase = (i.toFloat() / rayCount) * (2f * PI.toFloat())
        val angle = angleBase + if (isPrimary) baseRotation else -baseRotation * 0.65f
        val shimmer = 0.72f + 0.28f * sin(elapsedSec * (1.8f + (i % 5) * 0.45f) + i * 1.37f)
        val lengthFactor =
          (if (isPrimary) 0.78f + 0.22f * ((i * 7) % 5) / 4f else 0.56f + 0.24f * ((i * 3) % 4) / 3f) *
            (0.92f + 0.08f * energyPulse)
        val rayLen = maxRayLen * lengthFactor
        val halfSpread = if (isPrimary) 0.052f + (i % 3) * 0.016f else 0.028f + (i % 2) * 0.014f

        rayPath.reset()
        rayPath.moveTo(cx, cy)
        rayPath.lineTo(cx + cos(angle - halfSpread) * rayLen, cy + sin(angle - halfSpread) * rayLen)
        rayPath.lineTo(cx + cos(angle + halfSpread) * rayLen, cy + sin(angle + halfSpread) * rayLen)
        rayPath.close()

        drawPath(
          path = rayPath,
          brush = if (isPrimary) rayBrush else secondaryRayBrush,
          alpha = shimmer * (if (isPrimary) 0.88f else 0.68f),
        )
      }
    }

    // Single pre-baked black-outlined metallic CENTIPEDE REMIXED logo image
    Image(
      bitmap = logoOutlined,
      contentDescription = "Centipede Remixed",
      contentScale = ContentScale.Fit,
      modifier = Modifier.fillMaxSize(),
    )

    // Foreground animated VFX: purple electric arcs on REMIXED + rising sparks
    Canvas(modifier = Modifier.fillMaxSize()) {
      val elapsedSec = elapsedSecProvider()
      val w = size.width
      val h = size.height
      val flicker = (0.65f + 0.35f * sin(elapsedSec * 23f) * cos(elapsedSec * 11f)).coerceIn(0.3f, 1f)

      logoArcPath.reset()
      val startX = w * 0.30f
      val endX = w * 0.70f
      val baseY = h * 0.80f
      val steps = 10
      logoArcPath.moveTo(startX, baseY)
      for (s in 1 until steps) {
        val px = startX + (endX - startX) * (s / steps.toFloat())
        val jitter = sin(elapsedSec * 42f + s * 3.7f) * (h * 0.032f)
        logoArcPath.lineTo(px, baseY + jitter)
      }
      logoArcPath.lineTo(endX, baseY)
      drawPath(
        path = logoArcPath,
        color = Color(0xFFD27BFF).copy(alpha = 0.45f * flicker),
        style = Stroke(width = 3.2f),
      )
      drawPath(
        path = logoArcPath,
        color = Color.White.copy(alpha = 0.28f * flicker),
        style = Stroke(width = 1.2f),
      )

      // Floating glowing green / amber / purple sparks lifting off the cracked letters
      for (i in 0 until 16) {
        val phase = ((elapsedSec * (0.65f + (i % 4) * 0.18f) + i * 0.31f) % 1f)
        val sx = w * (0.12f + ((i * 0.618f) % 1f) * 0.76f) + sin(elapsedSec * 3.2f + i) * 14f
        val sy = h * (0.72f - phase * 0.68f)
        val alpha = sin(phase * PI.toFloat()).coerceIn(0f, 1f) * 0.82f
        val color =
          when (i % 4) {
            0, 1 -> ToxicGreen
            2 -> PlasmaAmber
            else -> NeonPurple
          }
        drawCircle(color = color.copy(alpha = alpha * 0.38f), radius = 9f, center = Offset(sx, sy))
        drawCircle(color = color.copy(alpha = alpha * 0.88f), radius = 4f, center = Offset(sx, sy))
        drawCircle(color = Color.White.copy(alpha = alpha * 0.7f), radius = 1.8f, center = Offset(sx, sy))
      }
    }
  }
}
