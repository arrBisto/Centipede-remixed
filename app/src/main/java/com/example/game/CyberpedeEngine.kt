package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PlasmaAmber
import com.example.ui.theme.ToxicGreen
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

interface EngineCallbacks {
  fun onLaserFired()
  fun onMushroomHit()
  fun onExplosion()
  fun onCentipedeSplit()
  fun onShieldHit()
  fun onWaveClear()
  fun onFleaSpawn()
  fun onGameOver(finalScore: Int, finalWave: Int)
}

class CyberpedeEngine(private val callbacks: EngineCallbacks) {

  private val rng = Random(System.currentTimeMillis())
  private var nextEntityId = 1

  var phase: GamePhase = GamePhase.START
    private set

  var score: Int = 0
    private set

  var highScore: Int = 0
    private set

  var isNewHighScore: Boolean = false
    private set

  var wave: Int = 1
    private set

  var lives: Int = GameConfig.INITIAL_LIVES
    private set

  var shieldPercent: Int = 100
    private set

  private var nextExtraLifeAt: Int = GameConfig.EXTRA_LIFE_STEP

  // Player ship in grid coordinates
  var playerX: Float = 7.5f
    private set

  var playerY: Float = 19.6f
    private set

  var invulnTimer: Float = 0f
    private set

  var muzzleFlashTimer: Float = 0f
    private set

  var screenShake: Float = 0f
    private set

  var damageFlash: Float = 0f
    private set

  var waveBannerTimer: Float = 0f
    private set

  var elapsedSec: Float = 0f
    private set

  // Entities
  val mushrooms = LinkedHashMap<GridCell, Mushroom>(64)
  val chains = mutableListOf<CentipedeChain>()
  val bolts = mutableListOf<PlasmaBolt>()
  var spider: CyberSpider? = null
    private set

  var flea: CyberFlea? = null
    private set

  val particles = mutableListOf<Particle>()
  val shockwaves = mutableListOf<ShockwaveRing>()
  val scorches = mutableListOf<FloorScorch>()
  val callouts = mutableListOf<FloatingCallout>()
  val rainStreaks = mutableListOf<RainStreak>()
  val floorGrates = mutableListOf<FloorGrate>()

  // Timers & difficulty scaling
  private var fireCooldown = 0f
  private var spiderSpawnTimer = 6.5f
  private var fleaCooldownTimer = 3.0f
  private var waveClearDelay = 0f
  private var runDurationSec = 0f
  private var waveDurationSec = 0f
  private var hunterSpawnTimer = 24f

  init {
    initAmbientDeck()
    setupDemoBackdrop()
  }

  fun syncHighScore(persistedHighScore: Int) {
    if (persistedHighScore > highScore) {
      highScore = persistedHighScore
    }
  }

  private fun initAmbientDeck() {
    rainStreaks.clear()
    repeat(44) {
      rainStreaks.add(
        RainStreak(
          x = rng.nextFloat() * GameConfig.GRID_COLS,
          y = rng.nextFloat() * GameConfig.GRID_ROWS,
          speed = 11f + rng.nextFloat() * 8f,
          length = 0.55f + rng.nextFloat() * 0.65f,
          alpha = 0.12f + rng.nextFloat() * 0.18f,
        )
      )
    }

    floorGrates.clear()
    val grateCoords =
      listOf(
        FloorGrate(2, 3, isVent = false),
        FloorGrate(7, 4, isVent = true),
        FloorGrate(11, 7, isVent = true),
        FloorGrate(3, 12, isVent = true),
        FloorGrate(12, 14, isVent = false),
        FloorGrate(2, 20, isVent = true),
        FloorGrate(12, 20, isVent = true),
      )
    floorGrates.addAll(grateCoords)
  }

  private fun setupDemoBackdrop() {
    mushrooms.clear()
    spawnInitialMushrooms(count = 28)
    chains.clear()
    spawnCentipedeWave(waveNum = 1)
  }

  fun startNewGame() {
    score = 0
    isNewHighScore = false
    wave = 1
    lives = GameConfig.INITIAL_LIVES
    shieldPercent = 100
    nextExtraLifeAt = GameConfig.EXTRA_LIFE_STEP
    playerX = 7.5f
    playerY = 19.6f
    invulnTimer = 1.2f
    muzzleFlashTimer = 0f
    screenShake = 0f
    damageFlash = 0f
    fireCooldown = 0.08f
    spiderSpawnTimer = 6.0f
    fleaCooldownTimer = 3.5f
    waveClearDelay = 0f
    waveBannerTimer = 1.8f
    runDurationSec = 0f
    waveDurationSec = 0f
    hunterSpawnTimer = 24f

    bolts.clear()
    particles.clear()
    shockwaves.clear()
    scorches.clear()
    callouts.clear()
    chains.clear()
    mushrooms.clear()
    spider = null
    flea = null

    spawnInitialMushrooms(count = 34)
    spawnCentipedeWave(waveNum = 1)
    phase = GamePhase.PLAYING
  }

  fun pauseGame() {
    if (phase == GamePhase.PLAYING || phase == GamePhase.WAVE_TRANSITION) {
      phase = GamePhase.PAUSED
    }
  }

  fun resumeGame() {
    if (phase == GamePhase.PAUSED) {
      phase = GamePhase.PLAYING
    }
  }

  fun returnToMenu() {
    phase = GamePhase.START
    bolts.clear()
    particles.clear()
    shockwaves.clear()
    scorches.clear()
    callouts.clear()
    spider = null
    flea = null
    setupDemoBackdrop()
  }

  fun movePlayerByDelta(dxCells: Float, dyCells: Float) {
    if (phase != GamePhase.PLAYING && phase != GamePhase.WAVE_TRANSITION) return
    playerX = (playerX + dxCells).coerceIn(GameConfig.PLAYER_MIN_X, GameConfig.PLAYER_MAX_X)
    playerY = (playerY + dyCells).coerceIn(GameConfig.PLAYER_MIN_Y, GameConfig.PLAYER_MAX_Y)
  }

  fun step(rawDt: Float) {
    val dt = rawDt.coerceIn(0.001f, 0.05f)
    elapsedSec += dt
    updateRain(dt)

    if (phase == GamePhase.START) {
      // Gently animate centipede in background preview
      updateCentipedes(dt * 0.55f, allowCollisions = false)
      return
    }
    if (phase == GamePhase.PAUSED || phase == GamePhase.GAME_OVER) {
      updateParticles(dt)
      screenShake = (screenShake - dt * 2.5f).coerceAtLeast(0f)
      return
    }

    if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
    if (muzzleFlashTimer > 0f) muzzleFlashTimer = (muzzleFlashTimer - dt * 9f).coerceAtLeast(0f)
    if (screenShake > 0f) screenShake = (screenShake - dt * 2.8f).coerceAtLeast(0f)
    if (damageFlash > 0f) damageFlash = (damageFlash - dt * 2.4f).coerceAtLeast(0f)
    if (waveBannerTimer > 0f) waveBannerTimer = (waveBannerTimer - dt).coerceAtLeast(0f)

    // Decay mushroom hit flash
    mushrooms.values.forEach { m ->
      if (m.hitFlash > 0f) m.hitFlash = (m.hitFlash - dt * 6f).coerceAtLeast(0f)
    }

    if (phase == GamePhase.WAVE_TRANSITION) {
      waveClearDelay -= dt
      updateBolts(dt)
      updateParticles(dt)
      updateCallouts(dt)
      if (waveClearDelay <= 0f) {
        beginNextWave()
      }
      return
    }

    // Escalate difficulty continuously the longer you play & stay in a wave
    runDurationSec += dt
    waveDurationSec += dt
    hunterSpawnTimer -= dt
    if (hunterSpawnTimer <= 0f) {
      spawnHunterHead()
      hunterSpawnTimer = (22f - wave * 1.2f).coerceIn(10f, 22f)
    }

    // Auto-fire twin plasma cannons
    val fireInterval = if (wave >= 4) 0.132f else 0.155f
    fireCooldown -= dt
    if (fireCooldown <= 0f) {
      fireTwinCannons()
      fireCooldown = fireInterval
    }

    updateBolts(dt)
    val overclock = 1f + ((waveDurationSec - 18f) * 0.014f).coerceIn(0f, 0.42f) + (runDurationSec / 180f).coerceIn(0f, 0.25f)
    updateCentipedes(dt * overclock, allowCollisions = true)
    updateSpider(dt)
    updateFlea(dt)
    resolveBoltCollisions()
    resolvePlayerCollisions()
    updateParticles(dt)
    updateCallouts(dt)

    // Check wave completion
    if (chains.isEmpty() && phase == GamePhase.PLAYING) {
      phase = GamePhase.WAVE_TRANSITION
      waveClearDelay = 1.45f
      val waveBonus = 500 + wave * 150
      addScore(waveBonus)
      shieldPercent = (shieldPercent + 20).coerceAtMost(100)
      callouts.add(
        FloatingCallout(
          text = "SECTOR CLEARED +$waveBonus",
          x = 7.5f,
          y = 10.5f,
          life = 1.35f,
          maxLife = 1.35f,
          color = NeonCyan,
        )
      )
      callbacks.onWaveClear()
    }
  }

  fun currentBiome(): SectorBiome = SectorBiome.forWave(wave)

  private fun beginNextWave() {
    wave += 1
    waveBannerTimer = 2.15f
    waveDurationSec = 0f
    hunterSpawnTimer = (22f - wave * 1.0f).coerceIn(11f, 22f)
    spider = null
    flea = null
    spiderSpawnTimer = (9.0f - wave * 0.6f).coerceAtLeast(3.8f)
    fleaCooldownTimer = (3.2f - wave * 0.15f).coerceAtLeast(1.8f)

    // Top up mushrooms slightly on wave progression without clearing existing fortifications
    val targetMushrooms = (32 + wave * 2).coerceAtMost(48)
    if (mushrooms.size < targetMushrooms) {
      spawnInitialMushrooms(count = targetMushrooms - mushrooms.size)
    }
    spawnCentipedeWave(waveNum = wave)
    val biome = currentBiome()
    callouts.add(
      FloatingCallout(
        text = biome.displayName,
        x = 7.5f,
        y = 8.8f,
        life = 1.45f,
        maxLife = 1.45f,
        color = biome.primaryColor,
      )
    )
    phase = GamePhase.PLAYING
  }

  private fun spawnHunterHead() {
    val fromLeft = rng.nextBoolean()
    val startCol = if (fromLeft) -1 else GameConfig.GRID_COLS
    val dir = if (fromLeft) 1 else -1
    val speed = (8.5f + wave * 0.8f + runDurationSec / 55f).coerceAtMost(16.5f)
    val seg =
      CentipedeSegment(
        id = nextEntityId++,
        col = startCol,
        row = 0,
        prevCol = startCol - dir,
        prevRow = 0,
        dirX = dir,
        dirY = 1,
        isHead = true,
        visualX = startCol.toFloat(),
        visualY = 0f,
        angleDeg = if (dir > 0) -90f else 90f,
      )
    chains.add(
      CentipedeChain(
        id = nextEntityId++,
        segments = mutableListOf(seg),
        speedCellsPerSec = speed,
      )
    )
    callouts.add(FloatingCallout("HUNTER INBOUND", 7.5f, 2.2f, 1.1f, 1.1f, NeonMagenta))
    callbacks.onFleaSpawn()
  }

  private fun spawnInitialMushrooms(count: Int) {
    val variants = MushroomVariant.entries
    var added = 0
    var attempts = 0
    while (added < count && attempts < 400) {
      attempts++
      val col = rng.nextInt(0, GameConfig.GRID_COLS)
      val row = rng.nextInt(1, GameConfig.GRID_ROWS - 2)
      // Keep center spawn bay clear
      if (row >= 18 && col in 5..9) continue
      val cell = GridCell(col, row)
      if (!mushrooms.containsKey(cell)) {
        mushrooms[cell] =
          Mushroom(
            col = col,
            row = row,
            variant = variants[rng.nextInt(variants.size)],
            hp = 4,
          )
        added++
      }
    }
  }

  private fun spawnCentipedeWave(waveNum: Int) {
    chains.clear()
    val segmentCount = (10 + (waveNum - 1) / 2).coerceAtMost(15)
    val baseSpeed = (6.4f + (waveNum - 1) * 0.85f + (runDurationSec / 80f)).coerceAtMost(16.0f)
    val mainSegments = mutableListOf<CentipedeSegment>()

    for (i in 0 until segmentCount) {
      val startCol = -i
      mainSegments.add(
        CentipedeSegment(
          id = nextEntityId++,
          col = startCol,
          row = 0,
          prevCol = startCol - 1,
          prevRow = 0,
          dirX = 1,
          dirY = 1,
          isHead = (i == 0),
          visualX = startCol.toFloat(),
          visualY = 0f,
          angleDeg = -90f,
        )
      )
    }
    chains.add(
      CentipedeChain(
        id = nextEntityId++,
        segments = mainSegments,
        speedCellsPerSec = baseSpeed,
      )
    )

    // Extra rogue head drones scaling up with wave
    val bonusHeads = ((waveNum - 1) / 2).coerceAtMost(5)
    for (h in 0 until bonusHeads) {
      val startCol = if (h % 2 == 0) GameConfig.GRID_COLS + h else -1 - h
      val dir = if (h % 2 == 0) -1 else 1
      val seg =
        CentipedeSegment(
          id = nextEntityId++,
          col = startCol,
          row = 1 + (h % 4),
          prevCol = startCol - dir,
          prevRow = 1 + (h % 4),
          dirX = dir,
          dirY = 1,
          isHead = true,
          visualX = startCol.toFloat(),
          visualY = (1 + (h % 4)).toFloat(),
          angleDeg = if (dir > 0) -90f else 90f,
        )
      chains.add(
        CentipedeChain(
          id = nextEntityId++,
          segments = mutableListOf(seg),
          speedCellsPerSec = (baseSpeed * 1.18f).coerceAtMost(16.8f),
        )
      )
    }
  }

  private fun fireTwinCannons() {
    val leftX = playerX - 0.23f
    val rightX = playerX + 0.23f
    val muzzleY = playerY - 0.56f
    bolts.add(PlasmaBolt(id = nextEntityId++, x = leftX, y = muzzleY, prevY = muzzleY, isLeftCannon = true))
    bolts.add(PlasmaBolt(id = nextEntityId++, x = rightX, y = muzzleY, prevY = muzzleY, isLeftCannon = false))
    muzzleFlashTimer = 1.0f
    callbacks.onLaserFired()
  }

  private fun updateBolts(dt: Float) {
    val boltSpeed = 29f
    val iter = bolts.iterator()
    while (iter.hasNext()) {
      val b = iter.next()
      val updatedY = b.y - boltSpeed * dt
      if (updatedY < -0.6f) {
        iter.remove()
      } else {
        b.y = updatedY
      }
    }
  }

  private fun updateCentipedes(dt: Float, allowCollisions: Boolean) {
    for (chain in chains) {
      if (chain.segments.isEmpty()) continue
      chain.stepProgress += chain.speedCellsPerSec * dt

      while (chain.stepProgress >= 1f) {
        chain.stepProgress -= 1f
        advanceChainOneCell(chain)
      }

      val t = chain.stepProgress
      for (seg in chain.segments) {
        if (seg.hitFlash > 0f) seg.hitFlash = (seg.hitFlash - dt * 6f).coerceAtLeast(0f)
        seg.visualX = lerp(seg.prevCol.toFloat(), seg.col.toFloat(), t)
        seg.visualY = lerp(seg.prevRow.toFloat(), seg.row.toFloat(), t)
        val dx = seg.col - seg.prevCol
        val dy = seg.row - seg.prevRow
        val targetAngle =
          when {
            dx > 0 -> -90f
            dx < 0 -> 90f
            dy > 0 -> 0f
            dy < 0 -> 180f
            else -> seg.angleDeg
          }
        seg.angleDeg = lerpAngleDegrees(seg.angleDeg, targetAngle, (dt * 18f).coerceAtMost(1f))
      }
    }
  }

  private fun advanceChainOneCell(chain: CentipedeChain) {
    val segs = chain.segments
    if (segs.isEmpty()) return

    // Save previous positions so trailing segments follow seamlessly
    for (seg in segs) {
      seg.prevCol = seg.col
      seg.prevRow = seg.row
    }

    val head = segs[0]
    val nextCol = head.col + head.dirX
    val enteringFromLeft = head.col < 0 && head.dirX > 0
    val enteringFromRight = head.col >= GameConfig.GRID_COLS && head.dirX < 0

    val hitWall =
      (!enteringFromLeft && nextCol >= GameConfig.GRID_COLS && head.dirX > 0) ||
        (!enteringFromRight && nextCol < 0 && head.dirX < 0)

    val hitMushroom =
      if (!hitWall && nextCol in 0 until GameConfig.GRID_COLS && head.row in 0 until GameConfig.GRID_ROWS) {
        mushrooms.containsKey(GridCell(nextCol, head.row))
      } else {
        false
      }

    if (hitWall || hitMushroom) {
      var nextDirY = head.dirY
      var nextRow = head.row + nextDirY
      if (nextRow >= GameConfig.GRID_ROWS) {
        nextDirY = -1
        nextRow = GameConfig.GRID_ROWS - 2
      } else if (nextDirY < 0 && nextRow < GameConfig.PLAYER_ZONE_START_ROW) {
        nextDirY = 1
        nextRow = GameConfig.PLAYER_ZONE_START_ROW + 1
      }
      head.row = nextRow.coerceIn(0, GameConfig.GRID_ROWS - 1)
      head.dirX = -head.dirX
      head.dirY = nextDirY
    } else {
      head.col = nextCol
    }

    // Trailing segments move into the previous cell of the segment ahead
    for (i in 1 until segs.size) {
      segs[i].col = segs[i - 1].prevCol
      segs[i].row = segs[i - 1].prevRow
      segs[i].dirX = segs[i - 1].dirX
      segs[i].dirY = segs[i - 1].dirY
    }
  }

  private fun updateSpider(dt: Float) {
    val active = spider
    if (active == null) {
      spiderSpawnTimer -= dt
      if (spiderSpawnTimer <= 0f) {
        val fromLeft = rng.nextBoolean()
        val speedX = (3.5f + wave * 0.38f + runDurationSec / 120f).coerceAtMost(7.2f)
        spider =
          CyberSpider(
            x = if (fromLeft) -0.7f else GameConfig.GRID_COLS + 0.7f,
            y = 17.0f + rng.nextFloat() * 3.0f,
            vx = if (fromLeft) speedX else -speedX,
            vy = if (rng.nextBoolean()) 3.8f + wave * 0.25f else -(3.8f + wave * 0.25f),
            hp = if (wave >= 5) 3 else 2,
          )
        spiderSpawnTimer = (9.5f - wave * 0.55f - runDurationSec / 90f).coerceIn(3.8f, 9.5f)
      }
      return
    }

    if (active.hitFlash > 0f) active.hitFlash = (active.hitFlash - dt * 7f).coerceAtLeast(0f)
    active.legPhase += dt * 16f
    active.dirChangeTimer -= dt
    if (active.dirChangeTimer <= 0f) {
      active.dirChangeTimer = (0.35f + rng.nextFloat() * 0.45f - wave * 0.02f).coerceAtLeast(0.18f)
      active.vy = (if (rng.nextBoolean()) 1f else -1f) * (3.4f + rng.nextFloat() * 3.8f + wave * 0.2f)
    }

    active.x += active.vx * dt
    active.y += active.vy * dt

    if (active.y < 15.8f) {
      active.y = 15.8f
      active.vy = abs(active.vy)
    } else if (active.y > GameConfig.GRID_ROWS - 0.8f) {
      active.y = GameConfig.GRID_ROWS - 0.8f
      active.vy = -abs(active.vy)
    }

    // Eat mushrooms touched by Cyber-Spider
    val cell = GridCell(active.x.roundToInt().coerceIn(0, GameConfig.GRID_COLS - 1), active.y.roundToInt().coerceIn(0, GameConfig.GRID_ROWS - 1))
    val eaten = mushrooms.remove(cell)
    if (eaten != null) {
      spawnBurst(eaten.col + 0.5f, eaten.row + 0.5f, variantColor(eaten.variant), count = 7)
    }

    // Despawn once past opposite edge
    if ((active.vx > 0 && active.x > GameConfig.GRID_COLS + 1.0f) ||
      (active.vx < 0 && active.x < -1.0f)
    ) {
      spider = null
    }
  }

  private fun updateFlea(dt: Float) {
    val active = flea
    if (active == null) {
      fleaCooldownTimer -= dt
      if (fleaCooldownTimer <= 0f) {
        val playerZoneMushrooms = mushrooms.values.count { it.row >= GameConfig.PLAYER_ZONE_START_ROW - 1 }
        val threshold = (5 + (wave - 1) / 3).coerceAtMost(8)
        if (playerZoneMushrooms < threshold) {
          val spawnCol = rng.nextInt(1, GameConfig.GRID_COLS - 1)
          flea =
            CyberFlea(
              col = spawnCol,
              y = -0.6f,
              vy = (7.2f + wave * 0.48f + runDurationSec / 110f).coerceAtMost(12.5f),
              hp = if (wave >= 6) 3 else 2,
            )
          fleaCooldownTimer = (5.5f - wave * 0.25f).coerceIn(3.2f, 5.5f)
          callbacks.onFleaSpawn()
        } else {
          fleaCooldownTimer = 1.4f
        }
      }
      return
    }

    if (active.hitFlash > 0f) active.hitFlash = (active.hitFlash - dt * 7f).coerceAtLeast(0f)
    active.y += active.vy * dt

    val currentRow = active.y.toInt()
    if (currentRow in 2 until (GameConfig.GRID_ROWS - 1) && currentRow > active.lastSpawnedRow) {
      active.lastSpawnedRow = currentRow
      val cell = GridCell(active.col, currentRow)
      val nearShip = abs((active.col + 0.5f) - playerX) < 1.1f && abs((currentRow + 0.5f) - playerY) < 1.1f
      if (!mushrooms.containsKey(cell) && !nearShip && rng.nextFloat() < 0.38f) {
        val variants = MushroomVariant.entries
        mushrooms[cell] =
          Mushroom(
            col = active.col,
            row = currentRow,
            variant = variants[rng.nextInt(variants.size)],
            hp = 4,
            hitFlash = 0.7f,
          )
      }
    }

    if (active.y > GameConfig.GRID_ROWS + 0.8f) {
      flea = null
    }
  }

  private fun resolveBoltCollisions() {
    val boltIter = bolts.iterator()
    while (boltIter.hasNext()) {
      val bolt = boltIter.next()
      var consumed = false

      // 1. Check Cyber-Spider
      val sp = spider
      if (sp != null && hypot((bolt.x - sp.x).toDouble(), (bolt.y - sp.y).toDouble()) < 0.65) {
        consumed = true
        sp.hp -= 1
        sp.hitFlash = 1f
        spawnBurst(bolt.x, bolt.y, NeonCyan, count = 8)
        if (sp.hp <= 0) {
          val dist = abs(sp.y - playerY)
          val pts = if (dist < 2.2f) 900 else if (dist < 4.2f) 600 else 300
          addScore(pts)
          spawnBurst(sp.x, sp.y, NeonMagenta, count = 22)
          spawnBurst(sp.x, sp.y, PlasmaAmber, count = 12)
          addCallout("+$pts", sp.x, sp.y - 0.65f, 0.95f, PlasmaAmber)
          screenShake = (screenShake + 0.4f).coerceAtMost(0.9f)
          spider = null
          callbacks.onExplosion()
        } else {
          callbacks.onMushroomHit()
        }
      }

      // 2. Check Cyber-Flea
      if (!consumed) {
        val fl = flea
        if (fl != null && hypot((bolt.x - (fl.col + 0.5f)).toDouble(), (bolt.y - fl.y).toDouble()) < 0.55) {
          consumed = true
          fl.hp -= 1
          fl.hitFlash = 1f
          spawnBurst(bolt.x, bolt.y, PlasmaAmber, count = 8)
          if (fl.hp <= 0) {
            addScore(200)
            spawnBurst(fl.col + 0.5f, fl.y, PlasmaAmber, count = 18)
            addCallout("+200", fl.col + 0.5f, fl.y - 0.6f, 0.9f, PlasmaAmber)
            screenShake = (screenShake + 0.3f).coerceAtMost(0.9f)
            flea = null
            callbacks.onExplosion()
          } else {
            callbacks.onMushroomHit()
          }
        }
      }

      // 3. Check Cyber-Centipede segments
      if (!consumed) {
        consumed = tryHitCentipede(bolt)
      }

      // 4. Check Cyber-Mushrooms
      if (!consumed) {
        val col = bolt.x.toInt().coerceIn(0, GameConfig.GRID_COLS - 1)
        val row = bolt.y.toInt().coerceIn(0, GameConfig.GRID_ROWS - 1)
        val cell = GridCell(col, row)
        val mush = mushrooms[cell]
        if (mush != null && bolt.y in row.toFloat()..(row + 0.95f)) {
          consumed = true
          mush.hp -= 1
          mush.hitFlash = 1f
          val mushColor = variantColor(mush.variant)
          spawnBurst(col + 0.5f, row + 0.5f, mushColor, count = 7)
          if (mush.hp <= 0) {
            mushrooms.remove(cell)
            addScore(15)
            spawnBurst(col + 0.5f, row + 0.5f, mushColor, count = 15)
            addCallout("+15", col + 0.5f, row - 0.15f, 0.72f, mushColor)
            callbacks.onExplosion()
          } else {
            addScore(5)
            addCallout("+5", col + 0.5f, row - 0.1f, 0.55f, mushColor)
            callbacks.onMushroomHit()
          }
        }
      }

      if (consumed) {
        boltIter.remove()
      }
    }
  }

  private fun tryHitCentipede(bolt: PlasmaBolt): Boolean {
    for (chainIdx in chains.indices) {
      val chain = chains[chainIdx]
      val segs = chain.segments
      for (segIdx in segs.indices) {
        val seg = segs[segIdx]
        val cx = seg.visualX + 0.5f
        val cy = seg.visualY + 0.5f
        if (hypot((bolt.x - cx).toDouble(), (bolt.y - cy).toDouble()) < 0.54) {
          // Segment destroyed!
          val pts = if (seg.isHead) 100 else 25
          addScore(pts)
          spawnBurst(cx, cy, if (seg.isHead) NeonMagenta else NeonPurple, count = 22)
          spawnBurst(cx, cy, PlasmaAmber, count = 12)
          shockwaves.add(
            ShockwaveRing(
              x = cx,
              y = cy,
              life = 0.32f,
              maxLife = 0.32f,
              maxRadius = if (seg.isHead) 1.8f else 1.35f,
              color = if (seg.isHead) NeonMagenta else PlasmaAmber,
            )
          )
          scorches.add(FloorScorch(cx, cy, life = 3.5f, maxLife = 3.5f, radius = 0.7f))
          screenShake = (screenShake + if (seg.isHead) 0.42f else 0.25f).coerceAtMost(0.95f)

          // Spawn a new mushroom at this grid cell if valid and clear of player ship
          val mCol = seg.col.coerceIn(0, GameConfig.GRID_COLS - 1)
          val mRow = seg.row.coerceIn(1, GameConfig.GRID_ROWS - 1)
          val cell = GridCell(mCol, mRow)
          val overlapsShip = abs((mCol + 0.5f) - playerX) < 0.9f && abs((mRow + 0.5f) - playerY) < 0.9f
          if (!mushrooms.containsKey(cell) && !overlapsShip) {
            val variants = MushroomVariant.entries
            mushrooms[cell] =
              Mushroom(
                col = mCol,
                row = mRow,
                variant = variants[rng.nextInt(variants.size)],
                hp = 4,
                hitFlash = 0.8f,
              )
          }

          // Split chain into front and trailing independent chains
          val front = segs.subList(0, segIdx).toMutableList()
          val back = segs.subList(segIdx + 1, segs.size).toMutableList()

          chains.removeAt(chainIdx)
          if (front.isNotEmpty()) {
            front[0].isHead = true
            chains.add(
              CentipedeChain(
                id = chain.id,
                segments = front,
                speedCellsPerSec = chain.speedCellsPerSec,
                stepProgress = chain.stepProgress,
              )
            )
          }
          if (back.isNotEmpty()) {
            // Trailing segment becomes a brand-new red-eyed head & splits!
            val newHead = back[0]
            newHead.isHead = true
            newHead.dirX = -newHead.dirX
            newHead.hitFlash = 1f
            chains.add(
              CentipedeChain(
                id = nextEntityId++,
                segments = back,
                speedCellsPerSec = (chain.speedCellsPerSec * 1.04f).coerceAtMost(14.5f),
                stepProgress = 0.1f,
              )
            )
            if (front.isNotEmpty()) {
              addCallout("+$pts SPLIT!", cx, cy - 0.65f, 1.0f, NeonCyan)
              callbacks.onCentipedeSplit()
            } else {
              addCallout("+$pts", cx, cy - 0.65f, 0.95f, if (seg.isHead) NeonMagenta else PlasmaAmber)
              callbacks.onExplosion()
            }
          } else {
            addCallout("+$pts", cx, cy - 0.65f, 0.95f, if (seg.isHead) NeonMagenta else PlasmaAmber)
            if (seg.isHead) callbacks.onCentipedeSplit() else callbacks.onExplosion()
          }
          return true
        }
      }
    }
    return false
  }

  private fun resolvePlayerCollisions() {
    if (invulnTimer > 0f) return

    var collided = false
    for (chain in chains) {
      for (seg in chain.segments) {
        val sx = seg.visualX + 0.5f
        val sy = seg.visualY + 0.5f
        if (hypot((sx - playerX).toDouble(), (sy - playerY).toDouble()) < 0.72) {
          collided = true
          break
        }
      }
      if (collided) break
    }

    if (!collided) {
      val sp = spider
      if (sp != null && hypot((sp.x - playerX).toDouble(), (sp.y - playerY).toDouble()) < 0.76) {
        collided = true
        spawnBurst(sp.x, sp.y, NeonMagenta, count = 18)
        spider = null
      }
    }

    if (!collided) {
      val fl = flea
      if (fl != null && hypot(((fl.col + 0.5f) - playerX).toDouble(), (fl.y - playerY).toDouble()) < 0.68) {
        collided = true
        spawnBurst(fl.col + 0.5f, fl.y, PlasmaAmber, count = 14)
        flea = null
      }
    }

    if (collided) {
      applyPlayerDamage()
    }
  }

  private fun applyPlayerDamage() {
    shieldPercent = (shieldPercent - 50).coerceAtLeast(0)
    spawnBurst(playerX, playerY, NeonCyan, count = 28)
    spawnBurst(playerX, playerY, PlasmaAmber, count = 18)
    shockwaves.add(ShockwaveRing(playerX, playerY, 0.4f, 0.4f, 2.2f, NeonCyan))
    screenShake = 0.90f
    damageFlash = 1.0f
    callbacks.onShieldHit()

    if (shieldPercent > 0) {
      invulnTimer = 1.6f
      callouts.add(FloatingCallout("SHIELD 50%", playerX, playerY - 0.8f, 0.9f, 0.9f, NeonCyan))
      return
    }

    // Shield depleted -> lose 1 life
    lives -= 1
    callbacks.onExplosion()
    if (lives <= 0) {
      lives = 0
      phase = GamePhase.GAME_OVER
      callbacks.onGameOver(score, wave)
      return
    }

    // Respawn with full shield & clear immediate hazards
    shieldPercent = 100
    invulnTimer = 2.2f
    playerX = 7.5f
    playerY = 19.6f
    spider = null
    flea = null
    // Push any centipede segments in immediate spawn zone back above player zone
    for (chain in chains) {
      for (seg in chain.segments) {
        if (seg.row >= GameConfig.PLAYER_ZONE_START_ROW) {
          seg.row = (seg.row - 5).coerceAtLeast(1)
          seg.prevRow = seg.row
          seg.visualY = seg.row.toFloat()
        }
      }
    }
    callouts.add(FloatingCallout("SHIP DEPLOYED", playerX, playerY - 0.9f, 1.1f, 1.1f, ToxicGreen))
  }

  private fun addScore(points: Int) {
    score += points
    if (score > highScore) {
      highScore = score
      isNewHighScore = true
    }
    if (score >= nextExtraLifeAt) {
      nextExtraLifeAt += GameConfig.EXTRA_LIFE_STEP
      if (lives < GameConfig.MAX_LIVES) {
        lives += 1
        callouts.add(FloatingCallout("+1 LIFE", playerX, playerY - 1.1f, 1.2f, 1.2f, ToxicGreen))
      }
    }
  }

  private fun spawnBurst(x: Float, y: Float, color: Color, count: Int) {
    repeat(count) { idx ->
      val angle = rng.nextFloat() * 2f * PI.toFloat()
      val speed = 1.8f + rng.nextFloat() * 6.8f
      val life = 0.24f + rng.nextFloat() * 0.36f
      val shrapnel = idx % 5 == 0
      particles.add(
        Particle(
          x = x,
          y = y,
          vx = cos(angle) * speed,
          vy = sin(angle) * speed,
          life = life,
          maxLife = life,
          size = if (shrapnel) 0.11f + rng.nextFloat() * 0.12f else 0.08f + rng.nextFloat() * 0.14f,
          color = if (shrapnel && rng.nextBoolean()) Color(0xFFB5C7D8) else color,
          isSpark = !shrapnel && rng.nextFloat() < 0.72f,
          rotationDeg = rng.nextFloat() * 360f,
          rotSpeed = (rng.nextFloat() - 0.5f) * 720f,
          isShrapnel = shrapnel,
        )
      )
    }
  }

  private fun updateParticles(dt: Float) {
    val iter = particles.iterator()
    while (iter.hasNext()) {
      val p = iter.next()
      p.life -= dt
      if (p.life <= 0f) {
        iter.remove()
      } else {
        p.x += p.vx * dt
        p.y += p.vy * dt
        p.vx *= (1f - dt * 3.2f).coerceAtLeast(0.4f)
        p.vy *= (1f - dt * 3.2f).coerceAtLeast(0.4f)
        p.rotationDeg += p.rotSpeed * dt
      }
    }

    val swIter = shockwaves.iterator()
    while (swIter.hasNext()) {
      val s = swIter.next()
      s.life -= dt
      if (s.life <= 0f) swIter.remove()
    }

    val scIter = scorches.iterator()
    while (scIter.hasNext()) {
      val sc = scIter.next()
      sc.life -= dt
      if (sc.life <= 0f) scIter.remove()
    }
  }

  private fun addCallout(text: String, x: Float, y: Float, life: Float, color: Color) {
    if (callouts.size >= 24) {
      callouts.removeAt(0)
    }
    callouts.add(
      FloatingCallout(
        text = text,
        x = x.coerceIn(1.1f, GameConfig.GRID_COLS - 1.1f),
        y = y.coerceAtLeast(0.8f),
        life = life,
        maxLife = life,
        color = color,
      )
    )
  }

  private fun updateCallouts(dt: Float) {
    val iter = callouts.iterator()
    while (iter.hasNext()) {
      val c = iter.next()
      c.life -= dt
      if (c.life <= 0f) {
        iter.remove()
      } else {
        c.y -= dt * 1.1f
      }
    }
  }

  private fun updateRain(dt: Float) {
    for (r in rainStreaks) {
      r.x -= r.speed * 0.18f * dt
      r.y += r.speed * dt
      if (r.y > GameConfig.GRID_ROWS + 0.8f) {
        r.y = -0.8f
        r.x = rng.nextFloat() * (GameConfig.GRID_COLS + 2f)
      }
      if (r.x < -1f) {
        r.x += GameConfig.GRID_COLS + 2f
      }
    }
  }

  fun hudSnapshot(soundEnabled: Boolean): HudSnapshot {
    val biome = currentBiome()
    val sector = "${biome.displayName} ${wave.toString().padStart(2, '0')}"
    val tier =
      when {
        wave >= 4 -> "[MAX]"
        wave >= 2 -> "[MK-II]"
        else -> "[MK-I]"
      }
    return HudSnapshot(
      phase = phase,
      score = score,
      highScore = highScore,
      wave = wave,
      sectorCode = sector,
      biome = biome,
      lives = lives,
      shieldPercent = shieldPercent,
      weaponLabel = "PLASMA TWIN-CANNONS",
      weaponTier = tier,
      soundEnabled = soundEnabled,
      isNewHighScore = isNewHighScore,
    )
  }

  private fun variantColor(variant: MushroomVariant): Color =
    when (variant) {
      MushroomVariant.CYAN -> NeonCyan
      MushroomVariant.GREEN -> ToxicGreen
      MushroomVariant.PURPLE -> NeonPurple
    }

  private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

  private fun lerpAngleDegrees(current: Float, target: Float, t: Float): Float {
    var diff = (target - current) % 360f
    if (diff > 180f) diff -= 360f
    if (diff < -180f) diff += 360f
    return current + diff * t
  }
}
