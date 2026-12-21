package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ActiveBeamVisual
import com.example.game.ChainArcBeam
import com.example.game.CrateType
import com.example.game.CyberFlea
import com.example.game.CyberpedeEngine
import com.example.game.GameConfig
import com.example.game.GamePhase
import com.example.game.MushroomVariant
import com.example.game.SectorBiome
import com.example.game.VfxSheet
import com.example.game.WeaponType
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CyberSteelDark
import com.example.ui.theme.CyberSteelMid
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PlasmaAmber
import com.example.ui.theme.ToxicGreen
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private class CachedCalloutLayouts(
  val outline: TextLayoutResult,
  val fill: TextLayoutResult,
)

@Composable
fun CyberArenaCanvas(
  engine: CyberpedeEngine,
  frameTick: Long,
  onDragCells: (Float, Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val shipSprite = ImageBitmap.imageResource(R.drawable.sprite_player_ship)
  val headSprite = ImageBitmap.imageResource(R.drawable.sprite_centipede_head)
  val bodySprite = ImageBitmap.imageResource(R.drawable.sprite_centipede_body)
  val mushCyanSprite = ImageBitmap.imageResource(R.drawable.sprite_mushroom_cyan)
  val mushGreenSprite = ImageBitmap.imageResource(R.drawable.sprite_mushroom_green)
  val mushPurpleSprite = ImageBitmap.imageResource(R.drawable.sprite_mushroom_purple)
  val spiderSprite = ImageBitmap.imageResource(R.drawable.sprite_spider)
  val bonusAlienSprite = ImageBitmap.imageResource(R.drawable.sprite_bonus_alien)
  val crate2xSprite = ImageBitmap.imageResource(R.drawable.sprite_crate_2x)
  val crateHealthSprite = ImageBitmap.imageResource(R.drawable.sprite_crate_health)
  val crateWeaponSprite = ImageBitmap.imageResource(R.drawable.sprite_crate_weapon)

  val vfxLaserSheet = ImageBitmap.imageResource(R.drawable.vfx_laser_sheet)
  val vfxThunderSheet = ImageBitmap.imageResource(R.drawable.vfx_thunder_sheet)
  val vfxFlameSheet = ImageBitmap.imageResource(R.drawable.vfx_flame_sheet)
  val vfxMgSheet = ImageBitmap.imageResource(R.drawable.vfx_mg_sheet)

  val bgCyberGrid = ImageBitmap.imageResource(R.drawable.img_bg_sector_cyber_grid_1797022786429)
  val bgToxicFoundry = ImageBitmap.imageResource(R.drawable.img_bg_sector_toxic_foundry_1797022786841)
  val bgNeonVault = ImageBitmap.imageResource(R.drawable.img_bg_sector_neon_vault_1797022784631)
  val bgReactorCore = ImageBitmap.imageResource(R.drawable.img_bg_sector_reactor_core_1797022784809)

  val hitTintFilter =
    remember { ColorFilter.tint(Color.White.copy(alpha = 0.72f), BlendMode.SrcAtop) }
  val alienNeonOutlineFilter = remember { solidTintFilter(ToxicGreen) }
  val crate2xOutlineFilter = remember { solidTintFilter(Color(0xFFFF5A2E)) }
  val crateHealthOutlineFilter = remember { solidTintFilter(ToxicGreen) }
  val crateWeaponOutlineFilter = remember { solidTintFilter(NeonCyan) }

  val textMeasurer = rememberTextMeasurer()
  val calloutCache = remember { HashMap<String, CachedCalloutLayouts>() }
  val density = LocalDensity.current

  val calloutBaseStyle =
    remember {
      TextStyle(
        fontFamily = OrbitronFontFamily,
        fontWeight = FontWeight.Black,
        fontSize = 21.sp,
        letterSpacing = 1.0.sp,
      )
    }

  BoxWithConstraints(modifier = modifier) {
    val widthPx = with(density) { maxWidth.toPx() }
    val heightPx = with(density) { maxHeight.toPx() }
    val (cellWInput, cellHInput) =
      remember(widthPx, heightPx) {
        val wall = (widthPx * 0.036f).coerceIn(10f, 26f)
        val cw = ((widthPx - wall * 2f) / GameConfig.GRID_COLS).coerceAtLeast(8f)
        val ch = (heightPx / GameConfig.GRID_ROWS).coerceAtLeast(8f)
        cw to ch
      }

    // Pre-build static gradient brushes per arena size instead of allocating every frame
    val floorScrimBrush =
      remember(heightPx) {
        Brush.verticalGradient(
          colors =
            listOf(
              Color(0xFF04070D).copy(alpha = 0.24f),
              Color(0xFF040810).copy(alpha = 0.16f),
              Color(0xFF04070D).copy(alpha = 0.26f),
            ),
          startY = 0f,
          endY = heightPx.coerceAtLeast(1f),
        )
      }

    val vignetteBrush =
      remember(widthPx, heightPx) {
        val wall = (widthPx * 0.036f).coerceIn(10f, 26f)
        val bw = (widthPx - wall * 2f).coerceAtLeast(1f)
        val bh = heightPx.coerceAtLeast(1f)
        Brush.radialGradient(
          colors = listOf(Color.Transparent, Color.Transparent, CyberVoid.copy(alpha = 0.42f)),
          center = Offset(bw * 0.5f, bh * 0.5f),
          radius = bh * 0.72f,
        )
      }

    Canvas(
      modifier =
        Modifier.fillMaxSize().pointerInput(cellWInput, cellHInput) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var activeId = down.id
            while (true) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull { it.id == activeId } ?: event.changes.firstOrNull()
              if (change == null || !change.pressed) break
              activeId = change.id
              val delta = change.positionChange()
              if (delta != Offset.Zero) {
                onDragCells(delta.x / cellWInput, delta.y / cellHInput)
                change.consume()
              }
            }
          }
        }
    ) {
      @Suppress("UNUSED_VARIABLE")
      val tick = frameTick

      val wallW = (size.width * 0.036f).coerceIn(10f, 26f)
      val boardW = size.width - wallW * 2f
      val boardH = size.height
      val cellW = boardW / GameConfig.GRID_COLS
      val cellH = boardH / GameConfig.GRID_ROWS
      val unit = min(cellW, cellH)
      val elapsed = engine.elapsedSec

      val biome = engine.currentBiome()
      val floorTexture =
        when (biome) {
          SectorBiome.CYBER_GRID -> bgCyberGrid
          SectorBiome.TOXIC_FOUNDRY -> bgToxicFoundry
          SectorBiome.NEON_VAULT -> bgNeonVault
          SectorBiome.REACTOR_CORE -> bgReactorCore
        }

      val shakeAmp = engine.screenShake * unit * 0.40f
      val shakeX = if (shakeAmp > 0.2f) sin(elapsed * 74f) * shakeAmp else 0f
      val shakeY = if (shakeAmp > 0.2f) cos(elapsed * 63f) * shakeAmp else 0f

      drawRect(color = CyberVoid)

      translate(left = wallW + shakeX, top = shakeY) {
        drawBiomeFloor(biome, floorTexture, floorScrimBrush, cellW, cellH, unit, boardW, boardH)
        drawSideWallGlow(elapsed, biome, cellH, unit, boardW, boardH)

        clipRect(left = -unit * 0.22f, top = 0f, right = boardW + unit * 0.22f, bottom = boardH) {
          // Scorch craters (fast translucent dark circles)
          for (sc in engine.scorches) {
            val alpha = (sc.life / sc.maxLife).coerceIn(0f, 1f) * 0.46f
            val r = sc.radius * unit
            val c = Offset(sc.x * cellW, sc.y * cellH)
            drawCircle(color = Color(0xFF030508).copy(alpha = alpha * 0.5f), radius = r, center = c)
            drawCircle(color = Color(0xFF030508).copy(alpha = alpha * 0.7f), radius = r * 0.55f, center = c)
          }

          // 1. Cyber-Mushrooms with organic sway + fast layered bioluminescent glow
          for (mush in engine.mushrooms.values) {
            val sprite =
              when (mush.variant) {
                MushroomVariant.CYAN -> mushCyanSprite
                MushroomVariant.GREEN -> mushGreenSprite
                MushroomVariant.PURPLE -> mushPurpleSprite
              }
            val auraColor =
              when (mush.variant) {
                MushroomVariant.CYAN -> NeonCyan
                MushroomVariant.GREEN -> ToxicGreen
                MushroomVariant.PURPLE -> NeonPurple
              }
            val cx = (mush.col + 0.5f) * cellW
            val cy = (mush.row + 0.5f) * cellH
            val hpScale = 0.58f + 0.42f * (mush.hp / 4f)
            val hpAlpha = 0.52f + 0.48f * (mush.hp / 4f)
            val mushPhase = mush.col * 0.85f + mush.row * 0.55f
            val shimmer = 0.86f + 0.14f * sin(elapsed * 3.6f + mushPhase)
            val swayDeg = sin(elapsed * 2.2f + mushPhase) * 4.2f
            val bobY = sin(elapsed * 1.85f + mushPhase * 1.3f) * unit * 0.032f
            val breathe = 1f + 0.028f * sin(elapsed * 2.6f + mushPhase)

            // Contact shadow
            drawOval(
              color = Color.Black.copy(alpha = 0.38f * hpAlpha),
              topLeft = Offset(cx - unit * 0.36f * hpScale, cy + unit * 0.30f * hpScale),
              size = Size(unit * 0.72f * hpScale, unit * 0.24f * hpScale),
            )
            // Fast two-layer neon floor halo (replaces expensive radialGradient+Screen)
            val haloR = unit * 0.86f * hpScale * breathe
            drawCircle(
              color = auraColor.copy(alpha = 0.14f * hpAlpha * shimmer),
              radius = haloR,
              center = Offset(cx, cy + unit * 0.10f),
            )
            drawCircle(
              color = auraColor.copy(alpha = 0.18f * hpAlpha * shimmer),
              radius = haloR * 0.52f,
              center = Offset(cx, cy + unit * 0.06f),
            )

            val drawW = (unit * 1.04f * hpScale * breathe).roundToInt().coerceAtLeast(4)
            val drawH = (unit * 1.18f * hpScale * breathe).roundToInt().coerceAtLeast(4)
            if (mush.burnTimer > 0f) {
              val fPulse = 0.65f + 0.35f * sin(elapsed * 22f + mushPhase)
              drawCircle(color = Color(0xFFFF7A26).copy(alpha = 0.34f * fPulse), radius = unit * 0.66f * hpScale, center = Offset(cx, cy))
              drawCircle(color = PlasmaAmber.copy(alpha = 0.42f * fPulse), radius = unit * 0.36f * hpScale, center = Offset(cx, cy - unit * 0.12f))
            }
            rotate(degrees = swayDeg, pivot = Offset(cx, cy + drawH * 0.40f)) {
              drawImage(
                image = sprite,
                dstOffset = IntOffset((cx - drawW / 2f).roundToInt(), (cy - drawH / 2f + bobY).roundToInt()),
                dstSize = IntSize(drawW, drawH),
                alpha = hpAlpha,
                filterQuality = FilterQuality.Medium,
                colorFilter = if (mush.hitFlash > 0.2f) hitTintFilter else null,
              )
            }
          }

          // 1b. Shootable Dropped Crates (2X Bonus / Health Pack / Weapon Crate)
          for (crate in engine.droppedCrates) {
            val blinkVisible = crate.life > 2.5f || ((elapsed * 10f).toInt() % 2 == 0)
            if (!blinkVisible) continue
            val cx = crate.x * cellW
            val cy = crate.y * cellH + sin(crate.bobPhase) * unit * 0.08f
            val pulse = 0.75f + 0.25f * sin(elapsed * 7f + crate.id)
            val sway = sin(crate.bobPhase * 0.75f) * 3.5f

            val (sprite, outlineFilter, sizeMult) =
              when (crate.type) {
                CrateType.BONUS_2X -> Triple(crate2xSprite, crate2xOutlineFilter, 1.36f)
                CrateType.HEALTH -> Triple(crateHealthSprite, crateHealthOutlineFilter, 1.40f)
                CrateType.WEAPON -> Triple(crateWeaponSprite, crateWeaponOutlineFilter, 1.46f)
              }
            val cw = (unit * sizeMult).roundToInt()
            val ch = (cw * (sprite.height.toFloat() / sprite.width.toFloat())).roundToInt()

            rotate(degrees = sway, pivot = Offset(cx, cy)) {
              // Tight glowing outline hugging the crate silhouette
              drawTightNeonOutline(
                image = sprite,
                cx = cx,
                cy = cy,
                drawW = cw,
                drawH = ch,
                outlinePx = (unit * 0.075f).coerceIn(2f, 5.5f),
                outlineFilter = outlineFilter,
                alpha = 0.62f * pulse,
              )
              drawImage(
                image = sprite,
                dstOffset = IntOffset((cx - cw / 2f).roundToInt(), (cy - ch / 2f).roundToInt()),
                dstSize = IntSize(cw, ch),
                filterQuality = FilterQuality.Medium,
                colorFilter = if (crate.hitFlash > 0.2f) hitTintFilter else null,
              )
            }
          }

          // 2. Plasma Bolts & Explosive MG Tracer Rounds
          for (bolt in engine.bolts) {
            val bx = bolt.x * cellW
            val by = bolt.y * cellH
            if (bolt.vfxSheet == VfxSheet.MG) {
              val frame = 1 + (((elapsed * 18f).toInt() + bolt.id) and 3)
              val w = (unit * 1.42f).roundToInt()
              val h = (unit * 2.05f).roundToInt()
              drawVfxFrame(
                sheet = vfxMgSheet,
                frameIndex = frame,
                cx = bx,
                cy = by + unit * 0.36f,
                drawW = w,
                drawH = h,
                alpha = 0.96f,
                blendMode = BlendMode.SrcOver,
              )
            } else {
              drawCircle(color = NeonCyan.copy(alpha = 0.14f), radius = unit * 0.58f, center = Offset(bx, by))
              drawLine(
                color = PlasmaAmber.copy(alpha = 0.36f),
                start = Offset(bx, by + unit * 0.10f),
                end = Offset(bx - bolt.vx * unit * 0.03f, by + unit * 1.25f),
                strokeWidth = unit * 0.30f,
                cap = StrokeCap.Round,
              )
              drawLine(
                color = NeonCyan.copy(alpha = 0.78f),
                start = Offset(bx, by - unit * 0.32f),
                end = Offset(bx - bolt.vx * unit * 0.02f, by + unit * 0.78f),
                strokeWidth = unit * 0.24f,
                cap = StrokeCap.Round,
              )
              drawLine(
                color = Color.White,
                start = Offset(bx, by - unit * 0.24f),
                end = Offset(bx - bolt.vx * unit * 0.015f, by + unit * 0.60f),
                strokeWidth = unit * 0.11f,
                cap = StrokeCap.Round,
              )
            }
          }

          // 2b. Active Weapon Beams / Flame Stream (animated frames 0..5)
          engine.activeBeam?.let { beam ->
            drawActiveWeaponBeam(
              beam = beam,
              laserSheet = vfxLaserSheet,
              thunderSheet = vfxThunderSheet,
              flameSheet = vfxFlameSheet,
              cellW = cellW,
              cellH = cellH,
              unit = unit,
              elapsed = elapsed,
            )
          }

          // 2c. Thunder Chain-Lightning Arcs jumping between targets
          for (arc in engine.chainArcs) {
            drawChainArcBeam(arc, cellW, cellH, unit, elapsed)
          }

          // 3. Cyber-Centipede Chains (shadow + armored sprite + glowing red eyes & scanner cones)
          for (chain in engine.chains) {
            for (idx in chain.segments.indices.reversed()) {
              val seg = chain.segments[idx]
              val cx = (seg.visualX + 0.5f) * cellW
              val cy = (seg.visualY + 0.5f) * cellH
              val eyePulse = 0.78f + 0.22f * sin(elapsed * 9f + seg.id)

              drawCircle(
                color = Color.Black.copy(alpha = 0.36f),
                radius = unit * (if (seg.isHead) 0.58f else 0.48f),
                center = Offset(cx + unit * 0.06f, cy + unit * 0.12f),
              )

              if (seg.burnTimer > 0f) {
                val fPulse = 0.68f + 0.32f * sin(elapsed * 24f + seg.id)
                drawCircle(
                  color = Color(0xFFFF7A26).copy(alpha = 0.42f * fPulse),
                  radius = unit * 0.90f,
                  center = Offset(cx, cy),
                )
              } else if (seg.isHead) {
                drawCircle(
                  color = AlertCrimson.copy(alpha = 0.20f * eyePulse),
                  radius = unit * 1.15f,
                  center = Offset(cx, cy),
                )
              } else {
                drawCircle(
                  color = NeonPurple.copy(alpha = 0.12f),
                  radius = unit * 0.72f,
                  center = Offset(cx, cy),
                )
              }

              rotate(degrees = seg.angleDeg, pivot = Offset(cx, cy)) {
                val sprite = if (seg.isHead) headSprite else bodySprite
                val w = if (seg.isHead) (unit * 2.18f).roundToInt() else (unit * 2.14f).roundToInt()
                val h = if (seg.isHead) (unit * 1.32f).roundToInt() else (unit * 0.56f).roundToInt()
                drawImage(
                  image = sprite,
                  dstOffset = IntOffset((cx - w / 2f).roundToInt(), (cy - h / 2f).roundToInt()),
                  dstSize = IntSize(w, h),
                  filterQuality = FilterQuality.Medium,
                  colorFilter = if (seg.hitFlash > 0.2f) hitTintFilter else null,
                )

                if (seg.isHead) {
                  // Fiery glowing red eye cluster matched to the centipede head sprite
                  val eyeR = unit * 0.14f
                  val eyes =
                    listOf(
                      Offset(cx - w * 0.125f, cy - h * 0.14f),
                      Offset(cx + w * 0.125f, cy - h * 0.14f),
                      Offset(cx - w * 0.095f, cy - h * 0.06f),
                      Offset(cx + w * 0.095f, cy - h * 0.06f),
                      Offset(cx - w * 0.045f, cy - h * 0.01f),
                      Offset(cx + w * 0.045f, cy - h * 0.01f),
                    )
                  for (eye in eyes) {
                    drawCircle(color = AlertCrimson.copy(alpha = 0.42f * eyePulse), radius = eyeR * 1.45f, center = eye)
                    drawCircle(color = Color(0xFFFF1744).copy(alpha = 0.90f * eyePulse), radius = eyeR * 0.72f, center = eye)
                    drawCircle(color = Color.White.copy(alpha = 0.92f * eyePulse), radius = eyeR * 0.34f, center = eye)
                  }
                  // Forward crimson menace scanner cones
                  for (side in listOf(-1f, 1f)) {
                    val eyeOrigin = Offset(cx + side * w * 0.11f, cy - h * 0.06f)
                    val beam =
                      Path().apply {
                        moveTo(eyeOrigin.x, eyeOrigin.y)
                        lineTo(eyeOrigin.x - unit * 0.17f, eyeOrigin.y + unit * 0.88f)
                        lineTo(eyeOrigin.x + unit * 0.17f, eyeOrigin.y + unit * 0.88f)
                        close()
                      }
                    drawPath(path = beam, color = AlertCrimson.copy(alpha = 0.16f * eyePulse))
                  }
                } else {
                  val corePulse = 0.55f + 0.45f * sin(elapsed * 7f - idx * 0.7f)
                  for (side in listOf(-1f, 1f)) {
                    drawCircle(
                      color = NeonPurple.copy(alpha = 0.24f * corePulse),
                      radius = unit * 0.16f,
                      center = Offset(cx + side * unit * 0.18f, cy),
                    )
                  }
                }
              }
            }
          }

          // 4. High-Detail Armored Cyber-Flea
          engine.flea?.let { flea -> drawCyberFlea(flea, cellW, cellH, unit, elapsed) }

          // 4b. Bonus Brain Alien flying left-to-right with tight neon glowing outline aura
          engine.bonusAlien?.let { alien ->
            val ax = alien.x * cellW
            val ay = alien.y * cellH
            val pulse = 0.78f + 0.22f * sin(elapsed * 8.5f)
            val wobble = sin(alien.bobPhase * 1.4f) * 6f
            val aw = (unit * 2.08f).roundToInt()
            val ah = (aw * (bonusAlienSprite.height.toFloat() / bonusAlienSprite.width.toFloat())).roundToInt()

            drawOval(
              color = Color.Black.copy(alpha = 0.34f),
              topLeft = Offset(ax - unit * 0.72f, ay + unit * 0.56f),
              size = Size(unit * 1.44f, unit * 0.36f),
            )
            if (alien.burnTimer > 0f) {
              val fPulse = 0.68f + 0.32f * sin(elapsed * 22f)
              drawCircle(color = Color(0xFFFF7A26).copy(alpha = 0.40f * fPulse), radius = unit * 1.18f, center = Offset(ax, ay))
            }
            rotate(degrees = wobble, pivot = Offset(ax, ay)) {
              // Tight neon green silhouette outline hugging the alien's shape (not a huge round aura)
              drawTightNeonOutline(
                image = bonusAlienSprite,
                cx = ax,
                cy = ay,
                drawW = aw,
                drawH = ah,
                outlinePx = (unit * 0.09f).coerceIn(2.5f, 6.5f),
                outlineFilter = alienNeonOutlineFilter,
                alpha = 0.78f * pulse,
              )
              drawImage(
                image = bonusAlienSprite,
                dstOffset = IntOffset((ax - aw / 2f).roundToInt(), (ay - ah / 2f).roundToInt()),
                dstSize = IntSize(aw, ah),
                filterQuality = FilterQuality.Medium,
                colorFilter = if (alien.hitFlash > 0.2f) hitTintFilter else null,
              )
            }
          }

          // 5. Black Widow Cyber-Spider with glowing crimson hourglass & eyes
          engine.spider?.let { sp ->
            val sx = sp.x * cellW
            val sy = sp.y * cellH
            val wobble = sin(sp.legPhase) * 7f
            val eyePulse = 0.75f + 0.25f * sin(elapsed * 11f)
            drawCircle(
              color = Color.Black.copy(alpha = 0.40f),
              radius = unit * 0.65f,
              center = Offset(sx + unit * 0.06f, sy + unit * 0.14f),
            )
            drawCircle(
              color = if (sp.burnTimer > 0f) Color(0xFFFF7A26).copy(alpha = 0.44f * eyePulse) else AlertCrimson.copy(alpha = 0.20f * eyePulse),
              radius = unit * (if (sp.burnTimer > 0f) 1.24f else 1.05f),
              center = Offset(sx, sy),
            )
            rotate(degrees = wobble, pivot = Offset(sx, sy)) {
              val sw = (unit * 1.98f).roundToInt()
              val sh = (unit * 1.28f).roundToInt()
              drawImage(
                image = spiderSprite,
                dstOffset = IntOffset((sx - sw / 2f).roundToInt(), (sy - sh / 2f).roundToInt()),
                dstSize = IntSize(sw, sh),
                filterQuality = FilterQuality.Medium,
                colorFilter = if (sp.hitFlash > 0.2f) hitTintFilter else null,
              )
              // Pulsing crimson hourglass glow on abdomen
              val hourglassCenter = Offset(sx, sy - sh * 0.24f)
              drawCircle(color = AlertCrimson.copy(alpha = 0.26f * eyePulse), radius = unit * 0.34f, center = hourglassCenter)
              drawCircle(color = Color(0xFFFF1744).copy(alpha = 0.40f * eyePulse), radius = unit * 0.16f, center = hourglassCenter)

              // Glowing black widow spider eyes cluster
              val spiderEyes =
                listOf(
                  Offset(sx - sw * 0.036f, sy + sh * 0.085f),
                  Offset(sx + sw * 0.036f, sy + sh * 0.085f),
                  Offset(sx - sw * 0.018f, sy + sh * 0.125f),
                  Offset(sx + sw * 0.018f, sy + sh * 0.125f),
                  Offset(sx - sw * 0.044f, sy + sh * 0.132f),
                  Offset(sx + sw * 0.044f, sy + sh * 0.132f),
                )
              for ((i, eye) in spiderEyes.withIndex()) {
                val r = if (i < 4) unit * 0.095f else unit * 0.072f
                drawCircle(color = AlertCrimson.copy(alpha = 0.48f * eyePulse), radius = r * 1.4f, center = eye)
                drawCircle(color = Color(0xFFFF1744).copy(alpha = 0.92f * eyePulse), radius = r * 0.72f, center = eye)
                drawCircle(color = Color.White.copy(alpha = 0.92f * eyePulse), radius = r * 0.35f, center = eye)
              }
            }
          }

          // 6. Player Ship with glowing twin main + wing thrusters, muzzle flash, cockpit glow & shield aura
          if (engine.phase != GamePhase.START && engine.phase != GamePhase.GAME_OVER) {
            drawPlayerShip(engine, shipSprite, cellW, cellH, unit)
          }

          // 7. Expanding Shockwave Rings
          for (sw in engine.shockwaves) {
            val progress = 1f - (sw.life / sw.maxLife).coerceIn(0f, 1f)
            val radius = (0.25f + progress * sw.maxRadius) * unit
            val alpha = (1f - progress).coerceIn(0f, 1f)
            drawCircle(
              color = sw.color.copy(alpha = alpha * 0.90f),
              radius = radius,
              center = Offset(sw.x * cellW, sw.y * cellH),
              style = Stroke(width = (1f - progress) * 5.5f + 1.4f),
            )
          }

          // 7b. Animated 4x2 Sprite-Sheet Impact / Blast / Muzzle VFX
          for (fx in engine.vfxEffects) {
            val sheet =
              when (fx.sheet) {
                VfxSheet.LASER -> vfxLaserSheet
                VfxSheet.THUNDER -> vfxThunderSheet
                VfxSheet.FLAME -> vfxFlameSheet
                VfxSheet.MG -> vfxMgSheet
              }
            val t = (fx.age / fx.duration).coerceIn(0f, 0.999f)
            val frameCount = (fx.endFrame - fx.startFrame + 1).coerceAtLeast(1)
            val frameIdx = (fx.startFrame + (t * frameCount).toInt()).coerceIn(fx.startFrame, fx.endFrame)
            val drawSize = (fx.sizeCells * unit * (0.92f + 0.22f * t)).roundToInt().coerceAtLeast(12)
            val fadeAlpha = if (t < 0.72f) 1f else ((1f - t) / 0.28f).coerceIn(0f, 1f)
            drawVfxFrame(
              sheet = sheet,
              frameIndex = frameIdx,
              cx = fx.x * cellW,
              cy = fx.y * cellH,
              drawW = drawSize,
              drawH = (drawSize * 1.12f).roundToInt(),
              alpha = fadeAlpha,
              blendMode = if (fx.additive) BlendMode.Screen else BlendMode.SrcOver,
            )
          }

          // 8. Glowing Particles, Sparks & Rotating Metallic Shrapnel
          for (p in engine.particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            val px = p.x * cellW
            val py = p.y * cellH
            if (p.isShrapnel) {
              rotate(degrees = p.rotationDeg, pivot = Offset(px, py)) {
                val r = p.size * unit * (0.55f + 0.45f * alpha)
                val shard =
                  Path().apply {
                    moveTo(px, py - r)
                    lineTo(px + r * 0.85f, py + r * 0.65f)
                    lineTo(px - r * 0.70f, py + r * 0.40f)
                    close()
                  }
                drawPath(path = shard, color = p.color.copy(alpha = alpha * 0.95f))
              }
            } else if (p.isSpark) {
              drawLine(
                color = p.color.copy(alpha = alpha),
                start = Offset(px, py),
                end = Offset(px - p.vx * unit * 0.044f, py - p.vy * unit * 0.044f),
                strokeWidth = p.size * unit * 0.82f,
                cap = StrokeCap.Round,
              )
            } else {
              drawCircle(
                color = p.color.copy(alpha = alpha * 0.86f),
                radius = p.size * unit * alpha,
                center = Offset(px, py),
              )
            }
          }

          // 9. Biome-Tinted Cyber Rain / Reactor Embers
          for (r in engine.rainStreaks) {
            val rx = r.x * cellW
            val ry = r.y * cellH
            val len = r.length * unit
            drawLine(
              color = biome.rainColor.copy(alpha = r.alpha * 0.60f),
              start = Offset(rx, ry),
              end = Offset(rx - len * 0.18f, ry + len),
              strokeWidth = 1.5f,
              cap = StrokeCap.Round,
            )
          }

          // 10. Floating Callouts (cached layout, large, crisp, bold outlined hit scores)
          for (c in engine.callouts) {
            drawCalloutText(
              textMeasurer = textMeasurer,
              cache = calloutCache,
              baseStyle = calloutBaseStyle,
              text = c.text,
              cx = c.x * cellW,
              cy = c.y * cellH,
              color = c.color,
              lifeRatio = c.life / c.maxLife,
              boardW = boardW,
            )
          }
        }

        // Visor vignette & reactive crimson damage flash
        drawRect(
          brush = vignetteBrush,
          topLeft = Offset.Zero,
          size = Size(boardW, boardH),
        )
        if (engine.damageFlash > 0.02f) {
          drawRect(
            color = AlertCrimson.copy(alpha = engine.damageFlash * 0.30f),
            topLeft = Offset.Zero,
            size = Size(boardW, boardH),
          )
        }
      }
    }
  }
}

private fun DrawScope.drawBiomeFloor(
  biome: SectorBiome,
  floorTexture: ImageBitmap,
  floorScrimBrush: Brush,
  cellW: Float,
  cellH: Float,
  unit: Float,
  boardW: Float,
  boardH: Float,
) {
  drawImage(
    image = floorTexture,
    dstOffset = IntOffset.Zero,
    dstSize = IntSize(boardW.roundToInt().coerceAtLeast(1), boardH.roundToInt().coerceAtLeast(1)),
    filterQuality = FilterQuality.Medium,
  )

  drawRect(
    brush = floorScrimBrush,
    topLeft = Offset.Zero,
    size = Size(boardW, boardH),
  )

  // Subtle translucent tactical 15x22 grid alignment lines
  val lineColor = biome.primaryColor.copy(alpha = 0.12f)
  for (col in 1 until GameConfig.GRID_COLS) {
    val x = col * cellW
    drawLine(color = lineColor, start = Offset(x, 0f), end = Offset(x, boardH), strokeWidth = 1f)
  }
  for (row in 1 until GameConfig.GRID_ROWS) {
    val y = row * cellH
    drawLine(color = lineColor, start = Offset(0f, y), end = Offset(boardW, y), strokeWidth = 1f)
  }

  // Player zone tactical perimeter dashed line (bottom ~22% bay)
  val zoneY = GameConfig.PLAYER_ZONE_START_ROW * cellH
  drawRect(
    color = biome.zoneColor.copy(alpha = 0.06f),
    topLeft = Offset(0f, zoneY),
    size = Size(boardW, boardH - zoneY),
  )
  val dashLen = unit * 0.52f
  var dx = 0f
  while (dx < boardW) {
    drawLine(
      color = biome.zoneColor.copy(alpha = 0.58f),
      start = Offset(dx, zoneY),
      end = Offset((dx + dashLen * 0.60f).coerceAtMost(boardW), zoneY),
      strokeWidth = 2.4f,
    )
    dx += dashLen
  }
}

private fun DrawScope.drawSideWallGlow(
  elapsedSec: Float,
  biome: SectorBiome,
  cellH: Float,
  unit: Float,
  boardW: Float,
  boardH: Float,
) {
  val pulse = 0.80f + 0.20f * sin(elapsedSec * 2.8f)
  val edgePairs =
    listOf(
      Triple(true, 2.2f, biome.primaryColor),
      Triple(true, 16.5f, biome.primaryColor),
      Triple(false, 4.5f, biome.secondaryColor),
      Triple(false, 16.2f, biome.secondaryColor),
    )

  for ((isLeft, yCells, color) in edgePairs) {
    val ly = yCells * cellH
    val lh = 2.6f * cellH
    val edgeX = if (isLeft) 0f else boardW
    val glowCenter = Offset(edgeX, ly + lh * 0.5f)
    drawCircle(color = color.copy(alpha = 0.14f * pulse), radius = unit * 2.8f, center = glowCenter)
    drawLine(
      color = color.copy(alpha = 0.85f * pulse),
      start = Offset(edgeX, ly),
      end = Offset(edgeX, ly + lh),
      strokeWidth = 5f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = Color.White.copy(alpha = 0.90f * pulse),
      start = Offset(edgeX, ly + 4f),
      end = Offset(edgeX, ly + lh - 4f),
      strokeWidth = 1.8f,
      cap = StrokeCap.Round,
    )
  }

  drawLine(color = biome.primaryColor.copy(alpha = 0.48f), start = Offset(0f, 0f), end = Offset(0f, boardH), strokeWidth = 1.5f)
  drawLine(color = biome.secondaryColor.copy(alpha = 0.48f), start = Offset(boardW, 0f), end = Offset(boardW, boardH), strokeWidth = 1.5f)
}

private fun DrawScope.drawPlayerShip(
  engine: CyberpedeEngine,
  shipSprite: ImageBitmap,
  cellW: Float,
  cellH: Float,
  unit: Float,
) {
  val px = engine.playerX * cellW
  val py = engine.playerY * cellH
  val elapsed = engine.elapsedSec
  val jetFlicker = 0.85f + 0.15f * sin(elapsed * 42f)

  drawOval(
    color = Color.Black.copy(alpha = 0.42f),
    topLeft = Offset(px - unit * 0.65f, py + unit * 0.35f),
    size = Size(unit * 1.30f, unit * 0.52f),
  )

  val shipW = (unit * 1.76f).roundToInt()
  val shipH = (unit * 1.92f).roundToInt()

  // Twin main rear glowing thruster nozzles + outer wing thruster jets
  for (side in listOf(-1f, 1f)) {
    val mainX = px + side * shipW * 0.125f
    val mainY = py + shipH * 0.34f
    val mainLen = unit * (0.84f + 0.22f * sin(elapsed * 52f + side))
    drawCircle(color = NeonCyan.copy(alpha = 0.34f * jetFlicker), radius = unit * 0.42f, center = Offset(mainX, mainY))
    drawLine(
      color = NeonCyan.copy(alpha = 0.72f * jetFlicker),
      start = Offset(mainX, mainY),
      end = Offset(mainX, mainY + mainLen),
      strokeWidth = unit * 0.24f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = Color.White.copy(alpha = 0.94f * jetFlicker),
      start = Offset(mainX, mainY),
      end = Offset(mainX, mainY + mainLen * 0.55f),
      strokeWidth = unit * 0.10f,
      cap = StrokeCap.Round,
    )

    val wingX = px + side * shipW * 0.352f
    val wingY = py + shipH * 0.22f
    val wingLen = unit * (0.48f + 0.15f * sin(elapsed * 58f - side * 1.4f))
    drawCircle(color = NeonCyan.copy(alpha = 0.28f * jetFlicker), radius = unit * 0.24f, center = Offset(wingX, wingY))
    drawLine(
      color = NeonCyan.copy(alpha = 0.70f * jetFlicker),
      start = Offset(wingX, wingY),
      end = Offset(wingX, wingY + wingLen),
      strokeWidth = unit * 0.13f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = Color.White.copy(alpha = 0.90f * jetFlicker),
      start = Offset(wingX, wingY),
      end = Offset(wingX, wingY + wingLen * 0.5f),
      strokeWidth = unit * 0.06f,
      cap = StrokeCap.Round,
    )
  }

  // Under-hull cyan thruster bloom
  drawCircle(
    color = NeonCyan.copy(alpha = 0.18f * jetFlicker),
    radius = unit * 1.35f,
    center = Offset(px, py + shipH * 0.36f),
  )

  val hullShieldColor =
    when {
      engine.shieldPercent <= 25 -> AlertCrimson
      engine.shieldPercent <= 50 -> PlasmaAmber
      else -> NeonCyan
    }
  drawCircle(
    color = hullShieldColor.copy(alpha = 0.11f),
    radius = unit * 1.24f,
    center = Offset(px, py),
  )

  if (engine.muzzleFlashTimer > 0.04f) {
    val flashAlpha = engine.muzzleFlashTimer.coerceIn(0f, 1f)
    for (side in listOf(-1f, 1f)) {
      val m = Offset(px + side * shipW * 0.138f, py - shipH * 0.46f)
      drawCircle(color = ToxicGreen.copy(alpha = flashAlpha * 0.34f), radius = unit * 0.56f, center = m)
      drawCircle(color = PlasmaAmber.copy(alpha = flashAlpha * 0.72f), radius = unit * 0.30f, center = m)
      drawCircle(color = Color.White.copy(alpha = flashAlpha), radius = unit * 0.14f, center = m)
    }
  }

  val blinkAlpha = if (engine.invulnTimer > 0f && ((elapsed * 18f).toInt() % 2 == 0)) 0.55f else 1f

  drawImage(
    image = shipSprite,
    dstOffset = IntOffset((px - shipW / 2f).roundToInt(), (py - shipH / 2f).roundToInt()),
    dstSize = IntSize(shipW, shipH),
    alpha = blinkAlpha,
    filterQuality = FilterQuality.Medium,
  )

  val coilPulse = 0.72f + 0.28f * sin(elapsed * 10f)
  drawCircle(
    color = NeonCyan.copy(alpha = 0.20f * coilPulse),
    radius = unit * 0.24f,
    center = Offset(px, py - shipH * 0.17f),
  )
  for (side in listOf(-1f, 1f)) {
    drawLine(
      color = NeonCyan.copy(alpha = 0.34f * coilPulse),
      start = Offset(px + side * shipW * 0.138f, py - shipH * 0.44f),
      end = Offset(px + side * shipW * 0.138f, py - shipH * 0.18f),
      strokeWidth = 2.2f,
      cap = StrokeCap.Round,
    )
  }

  if (engine.invulnTimer > 0f) {
    val pulse = 0.55f + 0.35f * sin(elapsed * 14f)
    val hexPath = Path()
    val r = unit * 1.24f
    for (i in 0 until 6) {
      val a = (i * 60f - 30f) * (PI.toFloat() / 180f)
      val vx = px + cos(a) * r
      val vy = py + sin(a) * r
      if (i == 0) hexPath.moveTo(vx, vy) else hexPath.lineTo(vx, vy)
    }
    hexPath.close()
    drawPath(
      path = hexPath,
      color = NeonCyan.copy(alpha = pulse * 0.88f),
      style = Stroke(width = 2.6f),
    )
  }
}

private fun DrawScope.drawCyberFlea(
  flea: CyberFlea,
  cellW: Float,
  cellH: Float,
  unit: Float,
  elapsedSec: Float,
) {
  val fx = (flea.col + 0.5f) * cellW
  val fy = flea.y * cellH
  val pulse = 0.75f + 0.25f * sin(elapsedSec * 18f)

  for (i in 1..3) {
    val cy = fy - unit * (0.48f + i * 0.36f)
    val alpha = (1f - i * 0.24f) * (0.65f + 0.3f * sin(elapsedSec * 20f - i))
    val chevron =
      Path().apply {
        moveTo(fx - unit * 0.26f, cy - unit * 0.11f)
        lineTo(fx, cy + unit * 0.14f)
        lineTo(fx + unit * 0.26f, cy - unit * 0.11f)
      }
    drawPath(
      path = chevron,
      color = PlasmaAmber.copy(alpha = alpha.coerceIn(0f, 1f)),
      style = Stroke(width = 3.2f, cap = StrokeCap.Round),
    )
  }

  drawCircle(color = Color.Black.copy(alpha = 0.40f), radius = unit * 0.46f, center = Offset(fx + unit * 0.05f, fy + unit * 0.12f))
  drawCircle(color = PlasmaAmber.copy(alpha = 0.22f * pulse), radius = unit * 0.82f, center = Offset(fx, fy))

  val hit = flea.hitFlash > 0.2f
  val hullColor = if (hit) Color.White else CyberSteelMid
  val darkArmor = if (hit) Color.White else CyberSteelDark

  for (side in listOf(-1f, 1f)) {
    drawLine(darkArmor, Offset(fx + side * unit * 0.22f, fy - unit * 0.14f), Offset(fx + side * unit * 0.56f, fy - unit * 0.34f), 3.4f, StrokeCap.Round)
    drawLine(darkArmor, Offset(fx + side * unit * 0.26f, fy + unit * 0.02f), Offset(fx + side * unit * 0.62f, fy + unit * 0.08f), 3.4f, StrokeCap.Round)
    drawLine(darkArmor, Offset(fx + side * unit * 0.22f, fy + unit * 0.18f), Offset(fx + side * unit * 0.54f, fy + unit * 0.42f), 3.4f, StrokeCap.Round)
  }

  val hullPath =
    Path().apply {
      moveTo(fx, fy - unit * 0.48f)
      lineTo(fx + unit * 0.34f, fy - unit * 0.18f)
      lineTo(fx + unit * 0.30f, fy + unit * 0.24f)
      lineTo(fx, fy + unit * 0.46f)
      lineTo(fx - unit * 0.30f, fy + unit * 0.24f)
      lineTo(fx - unit * 0.34f, fy - unit * 0.18f)
      close()
    }
  drawPath(path = hullPath, color = hullColor)
  drawPath(path = hullPath, color = PlasmaAmber, style = Stroke(width = 2.2f))

  drawCircle(color = PlasmaAmber.copy(alpha = 0.90f * pulse), radius = unit * 0.13f, center = Offset(fx, fy - unit * 0.06f))
  drawCircle(color = AlertCrimson.copy(alpha = 0.95f * pulse), radius = unit * 0.09f, center = Offset(fx - unit * 0.11f, fy + unit * 0.24f))
  drawCircle(color = AlertCrimson.copy(alpha = 0.95f * pulse), radius = unit * 0.09f, center = Offset(fx + unit * 0.11f, fy + unit * 0.24f))
}

private fun DrawScope.drawCalloutText(
  textMeasurer: TextMeasurer,
  cache: HashMap<String, CachedCalloutLayouts>,
  baseStyle: TextStyle,
  text: String,
  cx: Float,
  cy: Float,
  color: Color,
  lifeRatio: Float,
  boardW: Float,
) {
  val alpha = (lifeRatio * 1.25f).coerceIn(0f, 1f)
  val layouts =
    cache.getOrPut(text) {
      if (cache.size > 48) cache.clear()
      CachedCalloutLayouts(
        outline =
          textMeasurer.measure(
            text = text,
            style = baseStyle.copy(drawStyle = Stroke(width = 8f, join = StrokeJoin.Round)),
          ),
        fill = textMeasurer.measure(text = text, style = baseStyle),
      )
    }

  val halfW = layouts.fill.size.width / 2f
  val halfH = layouts.fill.size.height / 2f
  val clampedX = (cx - halfW).coerceIn(8f, (boardW - layouts.fill.size.width - 8f).coerceAtLeast(8f))
  val yPos = (cy - halfH).coerceAtLeast(6f)
  val pos = Offset(clampedX, yPos)

  drawText(textLayoutResult = layouts.outline, color = Color.Black.copy(alpha = alpha * 0.95f), topLeft = pos)
  drawText(textLayoutResult = layouts.fill, color = color.copy(alpha = alpha), topLeft = pos)
}

private fun solidTintFilter(color: Color): ColorFilter =
  ColorFilter.colorMatrix(
    ColorMatrix(
      floatArrayOf(
        0f, 0f, 0f, 0f, color.red * 255f,
        0f, 0f, 0f, 0f, color.green * 255f,
        0f, 0f, 0f, 0f, color.blue * 255f,
        0f, 0f, 0f, 1f, 0f,
      )
    )
  )

private fun DrawScope.drawTightNeonOutline(
  image: ImageBitmap,
  cx: Float,
  cy: Float,
  drawW: Int,
  drawH: Int,
  outlinePx: Float,
  outlineFilter: ColorFilter,
  alpha: Float,
) {
  val d = outlinePx * 0.7071f
  val baseX = cx - drawW / 2f
  val baseY = cy - drawH / 2f
  val dstSize = IntSize(drawW, drawH)
  val offsets =
    arrayOf(
      Offset(-outlinePx, 0f),
      Offset(outlinePx, 0f),
      Offset(0f, -outlinePx),
      Offset(0f, outlinePx),
      Offset(-d, -d),
      Offset(d, -d),
      Offset(-d, d),
      Offset(d, d),
    )
  for (off in offsets) {
    drawImage(
      image = image,
      dstOffset = IntOffset((baseX + off.x).roundToInt(), (baseY + off.y).roundToInt()),
      dstSize = dstSize,
      alpha = alpha,
      filterQuality = FilterQuality.Low,
      colorFilter = outlineFilter,
    )
  }
}

private fun DrawScope.drawVfxFrame(
  sheet: ImageBitmap,
  frameIndex: Int,
  cx: Float,
  cy: Float,
  drawW: Int,
  drawH: Int,
  alpha: Float,
  blendMode: BlendMode,
) {
  val clamped = frameIndex.coerceIn(0, 7)
  val col = clamped and 3
  val row = clamped shr 2
  val srcCellW = sheet.width / 4
  val srcCellH = sheet.height / 2
  drawImage(
    image = sheet,
    srcOffset = IntOffset(col * srcCellW, row * srcCellH),
    srcSize = IntSize(srcCellW, srcCellH),
    dstOffset = IntOffset((cx - drawW / 2f).roundToInt(), (cy - drawH / 2f).roundToInt()),
    dstSize = IntSize(drawW, drawH),
    alpha = alpha,
    filterQuality = FilterQuality.Medium,
    blendMode = blendMode,
  )
}

private fun DrawScope.drawActiveWeaponBeam(
  beam: ActiveBeamVisual,
  laserSheet: ImageBitmap,
  thunderSheet: ImageBitmap,
  flameSheet: ImageBitmap,
  cellW: Float,
  cellH: Float,
  unit: Float,
  elapsed: Float,
) {
  val ox = beam.originX * cellW
  val oy = beam.originY * cellH
  val ex = beam.endX * cellW
  val ey = beam.endY * cellH
  val beamLenPx = (oy - ey).coerceAtLeast(unit * 0.8f)
  val progress = (beam.age / beam.duration).coerceIn(0f, 1f)
  val alpha = if (progress < 0.72f) 0.96f else ((1f - progress) / 0.28f).coerceIn(0f, 1f)

  when (beam.type) {
    WeaponType.GREEN_LASER -> {
      // Top-left->bottom-right sequence: 0,1 charge at muzzle -> 2,3,4 twisting beam segments -> 5 impact cap
      val chargeFrame = ((elapsed * 18f).toInt() and 1)
      drawVfxFrame(laserSheet, chargeFrame, ox, oy - unit * 0.15f, (unit * 1.9f).roundToInt(), (unit * 1.9f).roundToInt(), alpha * 0.9f, BlendMode.SrcOver)

      val segH = (unit * 3.1f).coerceAtLeast(24f)
      val segW = (unit * 2.15f).roundToInt().coerceAtLeast(18)
      val count = (beamLenPx / (segH * 0.72f)).toInt().coerceAtLeast(1)
      for (i in 0 until count) {
        val segFrame = 2 + (((elapsed * 20f).toInt() + i) % 3)
        val segCy = oy - (i + 0.5f) * (beamLenPx / count)
        drawVfxFrame(laserSheet, segFrame, ox, segCy, segW, (segH * 1.05f).roundToInt(), alpha, BlendMode.SrcOver)
      }
      drawVfxFrame(laserSheet, 5, ex, ey, (unit * 2.4f).roundToInt(), (unit * 2.4f).roundToInt(), alpha, BlendMode.SrcOver)
    }
    WeaponType.THUNDER_ARC -> {
      // Additive lightning sequence: 0,1 origin spark/orb -> 2,3,4 branching vertical bolts -> 5 halo impact crown
      val orbFrame = ((elapsed * 24f).toInt() and 1)
      drawVfxFrame(thunderSheet, orbFrame, ox, oy - unit * 0.15f, (unit * 2.0f).roundToInt(), (unit * 2.0f).roundToInt(), alpha, BlendMode.Screen)

      val segH = (unit * 3.4f).coerceAtLeast(28f)
      val segW = (unit * 2.35f).roundToInt().coerceAtLeast(22)
      val count = (beamLenPx / (segH * 0.78f)).toInt().coerceAtLeast(1)
      for (i in 0 until count) {
        val boltFrame = 2 + (((elapsed * 28f).toInt() + i) % 3)
        val segCy = oy - (i + 0.5f) * (beamLenPx / count)
        drawVfxFrame(thunderSheet, boltFrame, ox, segCy, segW, (segH * 1.08f).roundToInt(), alpha, BlendMode.Screen)
      }
      drawVfxFrame(thunderSheet, 5, ex, ey, (unit * 2.75f).roundToInt(), (unit * 2.75f).roundToInt(), alpha, BlendMode.Screen)
    }
    WeaponType.FLAME_THROWER -> {
      // Roaring flame sequence: 0 pilot ignition at nozzle -> 1..4 full roaring flame column -> 5 bloom flare
      val sway = sin(elapsed * 26f) * unit * 0.14f
      val flameW = (unit * 2.95f).roundToInt().coerceAtLeast(24)
      val flameH = (beamLenPx * 1.10f).roundToInt().coerceAtLeast(28)
      val flameFrame = 1 + ((elapsed * 22f).toInt() and 3)
      drawVfxFrame(flameSheet, flameFrame, ox + sway, oy - beamLenPx * 0.48f, flameW, flameH, alpha * 0.96f, BlendMode.SrcOver)
      drawVfxFrame(flameSheet, 0, ox, oy - unit * 0.45f, (unit * 1.65f).roundToInt(), (unit * 1.95f).roundToInt(), alpha, BlendMode.SrcOver)
      if (((elapsed * 18f).toInt() and 1) == 0) {
        drawVfxFrame(flameSheet, 5, ox + sway * 1.2f, ey + unit * 0.9f, (unit * 2.65f).roundToInt(), (unit * 2.65f).roundToInt(), alpha * 0.85f, BlendMode.SrcOver)
      }
    }
    else -> Unit
  }
}

private fun DrawScope.drawChainArcBeam(
  arc: ChainArcBeam,
  cellW: Float,
  cellH: Float,
  unit: Float,
  elapsed: Float,
) {
  val alpha = (arc.life / arc.maxLife).coerceIn(0f, 1f)
  val x1 = arc.x1 * cellW
  val y1 = arc.y1 * cellH
  val x2 = arc.x2 * cellW
  val y2 = arc.y2 * cellH
  val dx = x2 - x1
  val dy = y2 - y1
  val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
  val nx = -dy / len
  val ny = dx / len

  val path = Path()
  path.moveTo(x1, y1)
  val steps = 5
  for (i in 1 until steps) {
    val t = i / steps.toFloat()
    val jitter = sin(elapsed * 95f + arc.seed * 3.1f + i * 2.7f) * unit * 0.36f
    path.lineTo(x1 + dx * t + nx * jitter, y1 + dy * t + ny * jitter)
  }
  path.lineTo(x2, y2)

  drawPath(path = path, color = Color(0xFF7B61FF).copy(alpha = alpha * 0.55f), style = Stroke(width = unit * 0.24f, cap = StrokeCap.Round, join = StrokeJoin.Round))
  drawPath(path = path, color = Color(0xFFB3E5FC).copy(alpha = alpha * 0.90f), style = Stroke(width = unit * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
  drawPath(path = path, color = Color.White.copy(alpha = alpha), style = Stroke(width = unit * 0.05f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
