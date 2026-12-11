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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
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
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.CyberFlea
import com.example.game.CyberpedeEngine
import com.example.game.GameConfig
import com.example.game.GamePhase
import com.example.game.MushroomVariant
import com.example.game.SectorBiome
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

  val bgCyberGrid = ImageBitmap.imageResource(R.drawable.img_bg_sector_cyber_grid_1797022786429)
  val bgToxicFoundry = ImageBitmap.imageResource(R.drawable.img_bg_sector_toxic_foundry_1797022786841)
  val bgNeonVault = ImageBitmap.imageResource(R.drawable.img_bg_sector_neon_vault_1797022784631)
  val bgReactorCore = ImageBitmap.imageResource(R.drawable.img_bg_sector_reactor_core_1797022784809)

  val textMeasurer = rememberTextMeasurer()
  val density = LocalDensity.current

  BoxWithConstraints(modifier = modifier) {
    val widthPx = with(density) { maxWidth.toPx() }
    val heightPx = with(density) { maxHeight.toPx() }
    val (cellWInput, cellHInput) =
      remember(widthPx, heightPx) {
        val wall = (widthPx * 0.036f).coerceIn(8f, 26f)
        val cw = ((widthPx - wall * 2f) / GameConfig.GRID_COLS).coerceAtLeast(8f)
        val ch = (heightPx / GameConfig.GRID_ROWS).coerceAtLeast(8f)
        cw to ch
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

      val wallW = (size.width * 0.036f).coerceIn(8f, 26f)
      val boardW = size.width - wallW * 2f
      val boardH = size.height
      val cellW = boardW / GameConfig.GRID_COLS
      val cellH = boardH / GameConfig.GRID_ROWS
      val unit = min(cellW, cellH)

      val biome = engine.currentBiome()
      val floorTexture =
        when (biome) {
          SectorBiome.CYBER_GRID -> bgCyberGrid
          SectorBiome.TOXIC_FOUNDRY -> bgToxicFoundry
          SectorBiome.NEON_VAULT -> bgNeonVault
          SectorBiome.REACTOR_CORE -> bgReactorCore
        }

      val shakeAmp = engine.screenShake * unit * 0.42f
      val shakeX = if (shakeAmp > 0.2f) sin(engine.elapsedSec * 74f) * shakeAmp else 0f
      val shakeY = if (shakeAmp > 0.2f) cos(engine.elapsedSec * 63f) * shakeAmp else 0f

      drawRect(color = CyberVoid)

      translate(left = wallW + shakeX, top = shakeY) {
        drawBiomeFloor(engine, biome, floorTexture, cellW, cellH, unit, boardW, boardH)
        drawIndustrialSideWalls(engine, biome, cellH, unit, boardW, boardH, wallW)

        clipRect(left = -unit * 0.22f, top = 0f, right = boardW + unit * 0.22f, bottom = boardH) {
          // Scorch craters from recent explosions
          for (sc in engine.scorches) {
            val alpha = (sc.life / sc.maxLife).coerceIn(0f, 1f) * 0.52f
            val sx = sc.x * cellW
            val sy = sc.y * cellH
            drawCircle(
              brush =
                Brush.radialGradient(
                  colors = listOf(Color(0xFF030508).copy(alpha = alpha), Color.Transparent),
                  center = Offset(sx, sy),
                  radius = sc.radius * unit,
                ),
              radius = sc.radius * unit,
              center = Offset(sx, sy),
            )
          }

          // 1. Cyber-Mushrooms with wet-floor specular reflection + organic gentle sway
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
            val shimmer = 0.88f + 0.12f * sin(engine.elapsedSec * 3.6f + mushPhase)
            val swayDeg = sin(engine.elapsedSec * 2.2f + mushPhase) * 4.2f
            val bobY = sin(engine.elapsedSec * 1.85f + mushPhase * 1.3f) * unit * 0.032f
            val breathe = 1f + 0.03f * sin(engine.elapsedSec * 2.6f + mushPhase)

            // Contact shadow on wet floor
            drawOval(
              color = Color.Black.copy(alpha = 0.42f * hpAlpha),
              topLeft = Offset(cx - unit * 0.36f * hpScale, cy + unit * 0.32f * hpScale),
              size = Size(unit * 0.72f * hpScale, unit * 0.24f * hpScale),
            )

            // Wet-floor neon reflection pool
            drawCircle(
              brush =
                Brush.radialGradient(
                  colors =
                    listOf(
                      auraColor.copy(alpha = 0.52f * hpAlpha * shimmer),
                      auraColor.copy(alpha = 0.15f * hpAlpha),
                      Color.Transparent,
                    ),
                  center = Offset(cx, cy + unit * 0.14f),
                  radius = unit * 1.04f * hpScale * breathe,
                ),
              radius = unit * 1.04f * hpScale * breathe,
              center = Offset(cx, cy + unit * 0.14f),
              blendMode = BlendMode.Screen,
            )

            val drawW = (unit * 1.04f * hpScale * breathe).roundToInt().coerceAtLeast(4)
            val drawH = (unit * 1.18f * hpScale * breathe).roundToInt().coerceAtLeast(4)
            rotate(degrees = swayDeg, pivot = Offset(cx, cy + drawH * 0.40f)) {
              drawImage(
                image = sprite,
                dstOffset = IntOffset((cx - drawW / 2f).roundToInt(), (cy - drawH / 2f + bobY).roundToInt()),
                dstSize = IntSize(drawW, drawH),
                alpha = hpAlpha,
                filterQuality = FilterQuality.High,
                colorFilter =
                  if (mush.hitFlash > 0.2f) ColorFilter.tint(Color.White.copy(alpha = 0.70f), BlendMode.SrcAtop) else null,
              )
            }
          }

          // 2. Twin Plasma Bolts (incandescent core + dynamic floor glow)
          for (bolt in engine.bolts) {
            val bx = bolt.x * cellW
            val by = bolt.y * cellH
            drawCircle(
              brush =
                Brush.radialGradient(
                  colors = listOf(NeonCyan.copy(alpha = 0.24f), Color.Transparent),
                  center = Offset(bx, by),
                  radius = unit * 0.9f,
                ),
              radius = unit * 0.9f,
              center = Offset(bx, by),
              blendMode = BlendMode.Screen,
            )
            drawLine(
              brush =
                Brush.verticalGradient(
                  colors = listOf(NeonCyan.copy(alpha = 0.85f), PlasmaAmber.copy(alpha = 0.52f), Color.Transparent),
                  startY = by - unit * 0.34f,
                  endY = by + unit * 1.44f,
                ),
              start = Offset(bx, by - unit * 0.34f),
              end = Offset(bx, by + unit * 1.44f),
              strokeWidth = unit * 0.40f,
              cap = StrokeCap.Round,
              blendMode = BlendMode.Screen,
            )
            drawLine(
              brush =
                Brush.verticalGradient(
                  colors = listOf(Color.White, NeonCyan, PlasmaAmber),
                  startY = by - unit * 0.26f,
                  endY = by + unit * 0.76f,
                ),
              start = Offset(bx, by - unit * 0.26f),
              end = Offset(bx, by + unit * 0.76f),
              strokeWidth = unit * 0.14f,
              cap = StrokeCap.Round,
            )
          }

          // 3. Cyber-Centipede Chains (drop shadow + glowing eyes & scanner beams + dorsal cores)
          for (chain in engine.chains) {
            for (idx in chain.segments.indices.reversed()) {
              val seg = chain.segments[idx]
              val cx = (seg.visualX + 0.5f) * cellW
              val cy = (seg.visualY + 0.5f) * cellH
              val eyePulse = 0.78f + 0.22f * sin(engine.elapsedSec * 9f + seg.id)

              // Grounded drop shadow
              drawCircle(
                color = Color.Black.copy(alpha = 0.38f),
                radius = unit * (if (seg.isHead) 0.58f else 0.48f),
                center = Offset(cx + unit * 0.06f, cy + unit * 0.12f),
              )

              if (seg.isHead) {
                drawCircle(
                  brush =
                    Brush.radialGradient(
                      colors = listOf(NeonMagenta.copy(alpha = 0.56f * eyePulse), AlertCrimson.copy(alpha = 0.24f), Color.Transparent),
                      center = Offset(cx, cy),
                      radius = unit * 1.30f,
                    ),
                  radius = unit * 1.30f,
                  center = Offset(cx, cy),
                  blendMode = BlendMode.Screen,
                )
              } else {
                drawCircle(
                  brush =
                    Brush.radialGradient(
                      colors = listOf(NeonPurple.copy(alpha = 0.28f), Color.Transparent),
                      center = Offset(cx, cy),
                      radius = unit * 0.88f,
                    ),
                  radius = unit * 0.88f,
                  center = Offset(cx, cy),
                  blendMode = BlendMode.Screen,
                )
              }

              rotate(degrees = seg.angleDeg, pivot = Offset(cx, cy)) {
                val sprite = if (seg.isHead) headSprite else bodySprite
                val w = if (seg.isHead) (unit * 2.18f).roundToInt() else (unit * 2.12f).roundToInt()
                val h = if (seg.isHead) (unit * 1.18f).roundToInt() else (unit * 0.90f).roundToInt()
                drawImage(
                  image = sprite,
                  dstOffset = IntOffset((cx - w / 2f).roundToInt(), (cy - h / 2f).roundToInt()),
                  dstSize = IntSize(w, h),
                  filterQuality = FilterQuality.High,
                  colorFilter =
                    if (seg.hitFlash > 0.2f) ColorFilter.tint(Color.White.copy(alpha = 0.70f), BlendMode.SrcAtop) else null,
                )

                if (seg.isHead) {
                  val leftEye = Offset(cx - unit * 0.23f, cy + unit * 0.14f)
                  val rightEye = Offset(cx + unit * 0.23f, cy + unit * 0.14f)
                  for (eye in listOf(leftEye, rightEye)) {
                    drawCircle(
                      brush =
                        Brush.radialGradient(
                          colors =
                            listOf(
                              Color.White.copy(alpha = 0.96f * eyePulse),
                              NeonMagenta.copy(alpha = 0.88f * eyePulse),
                              AlertCrimson.copy(alpha = 0.40f),
                              Color.Transparent,
                            ),
                          center = eye,
                          radius = unit * 0.36f,
                        ),
                      radius = unit * 0.36f,
                      center = eye,
                      blendMode = BlendMode.Screen,
                    )
                    val beam =
                      Path().apply {
                        moveTo(eye.x, eye.y)
                        lineTo(eye.x - unit * 0.19f, eye.y + unit * 0.98f)
                        lineTo(eye.x + unit * 0.19f, eye.y + unit * 0.98f)
                        close()
                      }
                    drawPath(
                      path = beam,
                      brush =
                        Brush.verticalGradient(
                          colors = listOf(NeonMagenta.copy(alpha = 0.36f * eyePulse), Color.Transparent),
                          startY = eye.y,
                          endY = eye.y + unit * 0.98f,
                        ),
                      blendMode = BlendMode.Screen,
                    )
                  }
                } else {
                  val corePulse = 0.55f + 0.45f * sin(engine.elapsedSec * 7f - idx * 0.7f)
                  drawCircle(
                    brush =
                      Brush.radialGradient(
                        colors = listOf(NeonMagenta.copy(alpha = 0.24f * corePulse), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = unit * 0.26f,
                      ),
                    radius = unit * 0.26f,
                    center = Offset(cx, cy),
                    blendMode = BlendMode.Screen,
                  )
                }
              }
            }
          }

          // 4. High-Detail Armored Cyber-Flea
          engine.flea?.let { flea -> drawCyberFlea(flea, cellW, cellH, unit, engine.elapsedSec) }

          // 5. Cyber-Spider with grounded shadow & glowing eyes
          engine.spider?.let { sp ->
            val sx = sp.x * cellW
            val sy = sp.y * cellH
            val wobble = sin(sp.legPhase) * 7f
            val eyePulse = 0.75f + 0.25f * sin(engine.elapsedSec * 11f)
            drawCircle(
              color = Color.Black.copy(alpha = 0.42f),
              radius = unit * 0.65f,
              center = Offset(sx + unit * 0.06f, sy + unit * 0.14f),
            )
            drawCircle(
              brush =
                Brush.radialGradient(
                  colors = listOf(AlertCrimson.copy(alpha = 0.44f), NeonCyan.copy(alpha = 0.20f), Color.Transparent),
                  center = Offset(sx, sy),
                  radius = unit * 1.18f,
                ),
              radius = unit * 1.18f,
              center = Offset(sx, sy),
              blendMode = BlendMode.Screen,
            )
            rotate(degrees = wobble, pivot = Offset(sx, sy)) {
              val sw = (unit * 1.68f).roundToInt()
              val sh = (unit * 1.68f).roundToInt()
              drawImage(
                image = spiderSprite,
                dstOffset = IntOffset((sx - sw / 2f).roundToInt(), (sy - sh / 2f).roundToInt()),
                dstSize = IntSize(sw, sh),
                filterQuality = FilterQuality.High,
                colorFilter =
                  if (sp.hitFlash > 0.2f) ColorFilter.tint(Color.White.copy(alpha = 0.70f), BlendMode.SrcAtop) else null,
              )
              // Spider eye & thorax neon accents
              for (side in listOf(-1f, 1f)) {
                drawCircle(
                  color = AlertCrimson.copy(alpha = 0.90f * eyePulse),
                  radius = unit * 0.075f,
                  center = Offset(sx + side * unit * 0.11f, sy - unit * 0.28f),
                  blendMode = BlendMode.Screen,
                )
              }
            }
          }

          // 6. Player Ship with crisp cockpit glow, thruster exhaust, cannon rails & shield aura
          if (engine.phase != GamePhase.START && engine.phase != GamePhase.GAME_OVER) {
            drawPlayerShip(engine, shipSprite, cellW, cellH, unit)
          }

          // 7. Expanding Shockwave Rings
          for (sw in engine.shockwaves) {
            val progress = 1f - (sw.life / sw.maxLife).coerceIn(0f, 1f)
            val radius = (0.25f + progress * sw.maxRadius) * unit
            val alpha = (1f - progress).coerceIn(0f, 1f)
            drawCircle(
              color = sw.color.copy(alpha = alpha * 0.92f),
              radius = radius,
              center = Offset(sw.x * cellW, sw.y * cellH),
              style = Stroke(width = (1f - progress) * 6f + 1.4f),
              blendMode = BlendMode.Screen,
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
                blendMode = BlendMode.Screen,
              )
            } else {
              drawCircle(
                color = p.color.copy(alpha = alpha * 0.88f),
                radius = p.size * unit * alpha,
                center = Offset(px, py),
                blendMode = BlendMode.Screen,
              )
            }
          }

          // 9. Biome-Reactive Atmospheric Steam / Thermal Mist
          val mistDrift = sin(engine.elapsedSec * 0.7f) * unit * 0.48f
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(biome.primaryColor.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(unit * 1.1f, cellH * 7f + mistDrift),
                radius = unit * 4.2f,
              ),
            radius = unit * 4.2f,
            center = Offset(unit * 1.1f, cellH * 7f + mistDrift),
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(biome.secondaryColor.copy(alpha = 0.07f), Color.Transparent),
                center = Offset(boardW - unit * 1.1f, cellH * 15f - mistDrift),
                radius = unit * 4.4f,
              ),
            radius = unit * 4.4f,
            center = Offset(boardW - unit * 1.1f, cellH * 15f - mistDrift),
          )

          // 10. Biome-Tinted Cyber Rain / Reactor Embers
          for (r in engine.rainStreaks) {
            val rx = r.x * cellW
            val ry = r.y * cellH
            val len = r.length * unit
            drawLine(
              color = biome.rainColor.copy(alpha = r.alpha * 0.68f),
              start = Offset(rx, ry),
              end = Offset(rx - len * 0.18f, ry + len),
              strokeWidth = 1.6f,
              cap = StrokeCap.Round,
            )
          }

          // 11. Floating Callouts (large, crisp, outlined hit scores)
          for (c in engine.callouts) {
            drawCalloutText(textMeasurer, c.text, c.x * cellW, c.y * cellH, c.color, c.life / c.maxLife, boardW)
          }
        }

        // Visor vignette & reactive crimson damage flash
        drawRect(
          brush =
            Brush.radialGradient(
              colors = listOf(Color.Transparent, Color.Transparent, CyberVoid.copy(alpha = 0.42f)),
              center = Offset(boardW * 0.5f, boardH * 0.5f),
              radius = boardH * 0.72f,
            ),
          topLeft = Offset.Zero,
          size = Size(boardW, boardH),
        )
        if (engine.damageFlash > 0.02f) {
          drawRect(
            brush =
              Brush.radialGradient(
                colors = listOf(Color.Transparent, AlertCrimson.copy(alpha = engine.damageFlash * 0.50f)),
                center = Offset(boardW * 0.5f, boardH * 0.5f),
                radius = boardH * 0.62f,
              ),
            topLeft = Offset.Zero,
            size = Size(boardW, boardH),
          )
        }
      }
    }
  }
}

private fun DrawScope.drawBiomeFloor(
  engine: CyberpedeEngine,
  biome: SectorBiome,
  floorTexture: ImageBitmap,
  cellW: Float,
  cellH: Float,
  unit: Float,
  boardW: Float,
  boardH: Float,
) {
  // Draw ultra-detailed 9:16 biome deck texture cleanly edge-to-edge with high-quality filtering
  drawImage(
    image = floorTexture,
    dstOffset = IntOffset.Zero,
    dstSize = IntSize(boardW.roundToInt().coerceAtLeast(1), boardH.roundToInt().coerceAtLeast(1)),
    filterQuality = FilterQuality.High,
  )

  // Calibrated contrast scrim so sprites, plasma bolts, and mushrooms pop clearly over intricate floors
  drawRect(
    brush =
      Brush.verticalGradient(
        colors =
          listOf(
            Color(0xFF04070D).copy(alpha = 0.24f),
            Color(0xFF040810).copy(alpha = 0.18f),
            Color(0xFF04070D).copy(alpha = 0.26f),
          ),
        startY = 0f,
        endY = boardH,
      ),
    topLeft = Offset.Zero,
    size = Size(boardW, boardH),
  )

  // Subtle translucent tactical 15x22 grid alignment lines matching the active biome
  val lineAlpha = 0.14f
  for (col in 0..GameConfig.GRID_COLS) {
    val x = col * cellW
    drawLine(
      color = biome.primaryColor.copy(alpha = lineAlpha),
      start = Offset(x, 0f),
      end = Offset(x, boardH),
      strokeWidth = 1f,
    )
  }
  for (row in 0..GameConfig.GRID_ROWS) {
    val y = row * cellH
    drawLine(
      color = biome.primaryColor.copy(alpha = lineAlpha),
      start = Offset(0f, y),
      end = Offset(boardW, y),
      strokeWidth = 1f,
    )
  }

  // Crisp micro crosshair nodes at key tactical intersections
  val tickLen = unit * 0.12f
  for (row in 3 until GameConfig.GRID_ROWS step 3) {
    for (col in 3 until GameConfig.GRID_COLS step 3) {
      val ix = col * cellW
      val iy = row * cellH
      drawLine(
        color = biome.secondaryColor.copy(alpha = 0.28f),
        start = Offset(ix - tickLen, iy),
        end = Offset(ix + tickLen, iy),
        strokeWidth = 1.4f,
      )
      drawLine(
        color = biome.secondaryColor.copy(alpha = 0.28f),
        start = Offset(ix, iy - tickLen),
        end = Offset(ix, iy + tickLen),
        strokeWidth = 1.4f,
      )
    }
  }

  // Top hazard threshold bar
  val topBarH = cellH * 0.24f
  drawRect(color = Color(0xFF0A1018).copy(alpha = 0.78f), topLeft = Offset(0f, 0f), size = Size(boardW, topBarH))
  var hx = 0f
  while (hx < boardW) {
    drawLine(
      color = biome.zoneColor.copy(alpha = 0.62f),
      start = Offset(hx, 0f),
      end = Offset(hx + unit * 0.24f, topBarH),
      strokeWidth = 3.8f,
    )
    hx += unit * 0.55f
  }

  // Player zone tactical perimeter markings (bottom ~22% bay)
  val zoneY = GameConfig.PLAYER_ZONE_START_ROW * cellH
  drawRect(
    brush =
      Brush.verticalGradient(
        colors = listOf(biome.zoneColor.copy(alpha = 0.12f), Color.Transparent),
        startY = zoneY,
        endY = boardH,
      ),
    topLeft = Offset(0f, zoneY),
    size = Size(boardW, boardH - zoneY),
  )
  val dashLen = unit * 0.48f
  var dx = 0f
  while (dx < boardW) {
    drawLine(
      color = biome.zoneColor.copy(alpha = 0.65f),
      start = Offset(dx, zoneY),
      end = Offset((dx + dashLen * 0.62f).coerceAtMost(boardW), zoneY),
      strokeWidth = 2.6f,
    )
    dx += dashLen
  }
  val bracketLen = unit * 1.4f
  drawLine(color = biome.zoneColor.copy(alpha = 0.72f), start = Offset(unit * 0.15f, zoneY), end = Offset(unit * 0.15f, zoneY + bracketLen), strokeWidth = 3f)
  drawLine(color = biome.zoneColor.copy(alpha = 0.72f), start = Offset(boardW - unit * 0.15f, zoneY), end = Offset(boardW - unit * 0.15f, zoneY + bracketLen), strokeWidth = 3f)
}

private fun DrawScope.drawIndustrialSideWalls(
  engine: CyberpedeEngine,
  biome: SectorBiome,
  cellH: Float,
  unit: Float,
  boardW: Float,
  boardH: Float,
  wallWidth: Float,
) {
  if (wallWidth <= 2f) return

  drawRect(
    brush = Brush.horizontalGradient(listOf(Color(0xFF070B10), Color(0xFF151E2A)), startX = -wallWidth, endX = 0f),
    topLeft = Offset(-wallWidth, 0f),
    size = Size(wallWidth, boardH),
  )
  drawRect(
    brush = Brush.horizontalGradient(listOf(Color(0xFF151E2A), Color(0xFF070B10)), startX = boardW, endX = boardW + wallWidth),
    topLeft = Offset(boardW, 0f),
    size = Size(wallWidth, boardH),
  )

  val bayRows = listOf(8f, 13f)
  for (bayRow in bayRows) {
    val by = bayRow * cellH
    val bh = cellH * 2.2f
    drawRect(color = Color(0xFF0B1018), topLeft = Offset(-wallWidth, by), size = Size(wallWidth, bh))
    drawRect(color = Color(0xFF0B1018), topLeft = Offset(boardW, by), size = Size(wallWidth, bh))
    var sy = by + 4f
    while (sy < by + bh - 4f) {
      drawLine(
        color = biome.zoneColor.copy(alpha = 0.65f),
        start = Offset(-wallWidth + 2f, sy),
        end = Offset(-2f, sy + 7f),
        strokeWidth = 3.2f,
      )
      drawLine(
        color = biome.zoneColor.copy(alpha = 0.65f),
        start = Offset(boardW + 2f, sy + 7f),
        end = Offset(boardW + wallWidth - 2f, sy),
        strokeWidth = 3.2f,
      )
      sy += 14f
    }
  }

  val pulse = 0.82f + 0.18f * sin(engine.elapsedSec * 2.8f)
  data class WallLight(val isLeft: Boolean, val yCells: Float, val hCells: Float, val color: Color)
  val lights =
    listOf(
      WallLight(true, 2.2f, 2.6f, biome.primaryColor),
      WallLight(true, 16.5f, 2.8f, biome.primaryColor),
      WallLight(false, 4.5f, 2.8f, biome.secondaryColor),
      WallLight(false, 16.2f, 2.6f, biome.secondaryColor),
    )

  for (light in lights) {
    val ly = light.yCells * cellH
    val lh = light.hCells * cellH
    val edgeX = if (light.isLeft) 0f else boardW
    val glowCenter = Offset(edgeX, ly + lh * 0.5f)

    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(light.color.copy(alpha = 0.40f * pulse), light.color.copy(alpha = 0.11f * pulse), Color.Transparent),
          center = glowCenter,
          radius = unit * 3.8f,
        ),
      radius = unit * 3.8f,
      center = glowCenter,
      blendMode = BlendMode.Screen,
    )

    drawLine(
      color = light.color.copy(alpha = 0.90f * pulse),
      start = Offset(edgeX, ly),
      end = Offset(edgeX, ly + lh),
      strokeWidth = 6f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = Color.White.copy(alpha = 0.94f * pulse),
      start = Offset(edgeX, ly + 4f),
      end = Offset(edgeX, ly + lh - 4f),
      strokeWidth = 2.2f,
      cap = StrokeCap.Round,
    )
  }

  drawLine(color = biome.primaryColor.copy(alpha = 0.52f), start = Offset(0f, 0f), end = Offset(0f, boardH), strokeWidth = 1.6f)
  drawLine(color = biome.secondaryColor.copy(alpha = 0.52f), start = Offset(boardW, 0f), end = Offset(boardW, boardH), strokeWidth = 1.6f)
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
  val jetFlicker = 0.85f + 0.15f * sin(engine.elapsedSec * 42f)

  // Ground shadow below fighter
  drawOval(
    color = Color.Black.copy(alpha = 0.45f),
    topLeft = Offset(px - unit * 0.65f, py + unit * 0.35f),
    size = Size(unit * 1.30f, unit * 0.52f),
  )

  for (side in listOf(-1f, 1f)) {
    val nozzleX = px + side * unit * 0.36f
    val nozzleY = py + unit * 0.72f
    val jetLen = unit * (0.74f + 0.18f * sin(engine.elapsedSec * 48f + side))
    drawLine(
      brush =
        Brush.verticalGradient(
          colors = listOf(Color.White, NeonCyan.copy(alpha = 0.92f * jetFlicker), Color.Transparent),
          startY = nozzleY,
          endY = nozzleY + jetLen,
        ),
      start = Offset(nozzleX, nozzleY),
      end = Offset(nozzleX, nozzleY + jetLen),
      strokeWidth = unit * 0.24f,
      cap = StrokeCap.Round,
      blendMode = BlendMode.Screen,
    )
  }

  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(NeonCyan.copy(alpha = 0.52f * jetFlicker), Color.Transparent),
        center = Offset(px, py + unit * 0.75f),
        radius = unit * 1.50f,
      ),
    radius = unit * 1.50f,
    center = Offset(px, py + unit * 0.75f),
    blendMode = BlendMode.Screen,
  )

  val hullShieldColor =
    when {
      engine.shieldPercent <= 25 -> AlertCrimson
      engine.shieldPercent <= 50 -> PlasmaAmber
      else -> NeonCyan
    }
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(hullShieldColor.copy(alpha = 0.20f), Color.Transparent),
        center = Offset(px, py),
        radius = unit * 1.28f,
      ),
    radius = unit * 1.28f,
    center = Offset(px, py),
    blendMode = BlendMode.Screen,
  )

  if (engine.muzzleFlashTimer > 0.04f) {
    val flashAlpha = engine.muzzleFlashTimer.coerceIn(0f, 1f)
    val leftMuzzle = Offset(px - unit * 0.26f, py - unit * 0.88f)
    val rightMuzzle = Offset(px + unit * 0.26f, py - unit * 0.88f)
    for (m in listOf(leftMuzzle, rightMuzzle)) {
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                Color.White.copy(alpha = flashAlpha),
                PlasmaAmber.copy(alpha = flashAlpha * 0.90f),
                NeonMagenta.copy(alpha = flashAlpha * 0.38f),
                Color.Transparent,
              ),
            center = m,
            radius = unit * 0.68f,
          ),
        radius = unit * 0.68f,
        center = m,
        blendMode = BlendMode.Screen,
      )
    }
  }

  val blinkAlpha =
    if (engine.invulnTimer > 0f && ((engine.elapsedSec * 18f).toInt() % 2 == 0)) 0.55f else 1f

  val shipW = (unit * 1.62f).roundToInt()
  val shipH = (unit * 1.98f).roundToInt()
  drawImage(
    image = shipSprite,
    dstOffset = IntOffset((px - shipW / 2f).roundToInt(), (py - shipH / 2f).roundToInt()),
    dstSize = IntSize(shipW, shipH),
    alpha = blinkAlpha,
    filterQuality = FilterQuality.High,
  )

  val coilPulse = 0.72f + 0.28f * sin(engine.elapsedSec * 10f)
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(NeonCyan.copy(alpha = 0.24f * coilPulse), Color.Transparent),
        center = Offset(px, py - unit * 0.16f),
        radius = unit * 0.26f,
      ),
    radius = unit * 0.26f,
    center = Offset(px, py - unit * 0.16f),
    blendMode = BlendMode.Screen,
  )
  for (side in listOf(-1f, 1f)) {
    drawLine(
      color = NeonCyan.copy(alpha = 0.35f * coilPulse),
      start = Offset(px + side * unit * 0.28f, py - unit * 0.78f),
      end = Offset(px + side * unit * 0.28f, py - unit * 0.25f),
      strokeWidth = 2.4f,
      cap = StrokeCap.Round,
      blendMode = BlendMode.Screen,
    )
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(NeonMagenta.copy(alpha = 0.55f * coilPulse), Color.Transparent),
          center = Offset(px + side * unit * 0.64f, py + unit * 0.42f),
          radius = unit * 0.20f,
        ),
      radius = unit * 0.20f,
      center = Offset(px + side * unit * 0.64f, py + unit * 0.42f),
      blendMode = BlendMode.Screen,
    )
  }

  if (engine.invulnTimer > 0f) {
    val pulse = 0.55f + 0.35f * sin(engine.elapsedSec * 14f)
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
      color = NeonCyan.copy(alpha = pulse * 0.90f),
      style = Stroke(width = 2.8f),
      blendMode = BlendMode.Screen,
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

  // Plasma chevron drop trail
  for (i in 1..4) {
    val cy = fy - unit * (0.48f + i * 0.34f)
    val alpha = (1f - i * 0.2f) * (0.65f + 0.3f * sin(elapsedSec * 20f - i))
    val chevron =
      Path().apply {
        moveTo(fx - unit * 0.26f, cy - unit * 0.11f)
        lineTo(fx, cy + unit * 0.14f)
        lineTo(fx + unit * 0.26f, cy - unit * 0.11f)
      }
    drawPath(
      path = chevron,
      color = PlasmaAmber.copy(alpha = alpha.coerceIn(0f, 1f)),
      style = Stroke(width = 3.6f, cap = StrokeCap.Round),
      blendMode = BlendMode.Screen,
    )
  }

  // Ground shadow + glowing thruster core halo
  drawCircle(
    color = Color.Black.copy(alpha = 0.42f),
    radius = unit * 0.46f,
    center = Offset(fx + unit * 0.05f, fy + unit * 0.12f),
  )
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(PlasmaAmber.copy(alpha = 0.48f * pulse), Color.Transparent),
        center = Offset(fx, fy),
        radius = unit * 0.92f,
      ),
    radius = unit * 0.92f,
    center = Offset(fx, fy),
    blendMode = BlendMode.Screen,
  )

  val hit = flea.hitFlash > 0.2f
  val hullColor = if (hit) Color.White else CyberSteelMid
  val darkArmor = if (hit) Color.White else CyberSteelDark

  // Articulated cybernetic legs (6 spikes)
  for (side in listOf(-1f, 1f)) {
    drawLine(
      color = darkArmor,
      start = Offset(fx + side * unit * 0.22f, fy - unit * 0.14f),
      end = Offset(fx + side * unit * 0.56f, fy - unit * 0.34f),
      strokeWidth = 3.4f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = darkArmor,
      start = Offset(fx + side * unit * 0.26f, fy + unit * 0.02f),
      end = Offset(fx + side * unit * 0.62f, fy + unit * 0.08f),
      strokeWidth = 3.4f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = darkArmor,
      start = Offset(fx + side * unit * 0.22f, fy + unit * 0.18f),
      end = Offset(fx + side * unit * 0.54f, fy + unit * 0.42f),
      strokeWidth = 3.4f,
      cap = StrokeCap.Round,
    )
  }

  // Faceted hexagonal armored thorax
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

  // Glowing dorsal reactor core & twin crimson visor eyes
  drawCircle(
    color = PlasmaAmber.copy(alpha = 0.90f * pulse),
    radius = unit * 0.13f,
    center = Offset(fx, fy - unit * 0.06f),
    blendMode = BlendMode.Screen,
  )
  drawCircle(
    color = AlertCrimson.copy(alpha = 0.95f * pulse),
    radius = unit * 0.09f,
    center = Offset(fx - unit * 0.11f, fy + unit * 0.24f),
  )
  drawCircle(
    color = AlertCrimson.copy(alpha = 0.95f * pulse),
    radius = unit * 0.09f,
    center = Offset(fx + unit * 0.11f, fy + unit * 0.24f),
  )
}

private fun DrawScope.drawCalloutText(
  textMeasurer: TextMeasurer,
  text: String,
  cx: Float,
  cy: Float,
  color: Color,
  lifeRatio: Float,
  boardW: Float,
) {
  val alpha = (lifeRatio * 1.25f).coerceIn(0f, 1f)
  val baseStyle =
    TextStyle(
      fontFamily = OrbitronFontFamily,
      fontWeight = FontWeight.Black,
      fontSize = 21.sp,
      letterSpacing = 1.0.sp,
    )
  val outlineResult =
    textMeasurer.measure(
      text = text,
      style =
        baseStyle.copy(
          color = Color.Black.copy(alpha = alpha * 0.96f),
          drawStyle = Stroke(width = 8.5f, join = StrokeJoin.Round),
        ),
    )
  val boldStrokeResult =
    textMeasurer.measure(
      text = text,
      style =
        baseStyle.copy(
          color = color.copy(alpha = alpha),
          drawStyle = Stroke(width = 2.0f, join = StrokeJoin.Round),
        ),
    )
  val mainResult =
    textMeasurer.measure(
      text = text,
      style =
        baseStyle.copy(
          color = color.copy(alpha = alpha),
          shadow =
            Shadow(
              color = color.copy(alpha = alpha * 0.85f),
              offset = Offset.Zero,
              blurRadius = 12f,
            ),
        ),
    )

  val halfW = mainResult.size.width / 2f
  val halfH = mainResult.size.height / 2f
  val clampedX = (cx - halfW).coerceIn(8f, (boardW - mainResult.size.width - 8f).coerceAtLeast(8f))
  val yPos = (cy - halfH).coerceAtLeast(6f)
  val pos = Offset(clampedX, yPos)

  drawText(outlineResult, topLeft = pos)
  drawText(boldStrokeResult, topLeft = pos)
  drawText(mainResult, topLeft = pos)
}
