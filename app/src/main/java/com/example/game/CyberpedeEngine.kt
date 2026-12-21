package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PlasmaAmber
import com.example.ui.theme.ToxicGreen
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

/** Zero-allocation fast math helpers (precomputed trig LUT + squared-distance checks). */
private object FastMath {
  private const val LUT_SIZE = 256
  private const val LUT_MASK = LUT_SIZE - 1
  private const val RAD_TO_IDX = LUT_SIZE / (2f * PI.toFloat())
  private val sinLut = FloatArray(LUT_SIZE) { i -> kotlin.math.sin((i * 2.0 * PI) / LUT_SIZE).toFloat() }
  private val cosLut = FloatArray(LUT_SIZE) { i -> kotlin.math.cos((i * 2.0 * PI) / LUT_SIZE).toFloat() }

  fun sin(rad: Float): Float = sinLut[(rad * RAD_TO_IDX).toInt() and LUT_MASK]
  fun cos(rad: Float): Float = cosLut[(rad * RAD_TO_IDX).toInt() and LUT_MASK]
  fun distSq(dx: Float, dy: Float): Float = dx * dx + dy * dy
}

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

  var bonusAlien: BonusAlien? = null
    private set

  val droppedCrates = mutableListOf<DroppedCrate>()

  var doubleScoreTimer: Float = 0f
    private set

  var activeWeapon: WeaponType = WeaponType.TWIN_PLASMA
    private set

  var weaponTimer: Float = 0f
    private set

  val particles = mutableListOf<Particle>()
  val shockwaves = mutableListOf<ShockwaveRing>()
  val scorches = mutableListOf<FloorScorch>()
  val callouts = mutableListOf<FloatingCallout>()
  val rainStreaks = mutableListOf<RainStreak>()
  val floorGrates = mutableListOf<FloorGrate>()
  val vfxEffects = mutableListOf<SpriteVfxEffect>()
  val chainArcs = mutableListOf<ChainArcBeam>()
  var activeBeam: ActiveBeamVisual? = null
    private set

  // Timers & difficulty scaling
  private var fireCooldown = 0f
  private var spiderSpawnTimer = 6.5f
  private var fleaCooldownTimer = 3.0f
  private var alienSpawnTimer = 11.0f
  private var waveClearDelay = 0f
  private var runDurationSec = 0f
  private var waveDurationSec = 0f
  private var hunterSpawnTimer = 24f
  private var lastCrateWeapon: WeaponType? = null
  private var weaponPhaseSec = 0f

  // Pre-allocated scratch buffers to avoid GC pressure during weapon fire and DoT ticks
  private val reusableSegIds = ArrayList<Int>(16)
  private val reusableMushList = ArrayList<Mushroom>(16)
  private val reusableCols = IntArray(3)
  private val specialWeapons = arrayOf(WeaponType.THUNDER_ARC)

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
    alienSpawnTimer = 10f + rng.nextFloat() * 5f
    doubleScoreTimer = 0f
    activeWeapon = WeaponType.TWIN_PLASMA
    weaponTimer = 0f
    waveClearDelay = 0f
    waveBannerTimer = 1.8f
    runDurationSec = 0f
    waveDurationSec = 0f
    hunterSpawnTimer = 24f

    bolts.clear()
    droppedCrates.clear()
    particles.clear()
    shockwaves.clear()
    scorches.clear()
    callouts.clear()
    vfxEffects.clear()
    chainArcs.clear()
    activeBeam = null
    weaponPhaseSec = 0f
    chains.clear()
    mushrooms.clear()
    spider = null
    flea = null
    bonusAlien = null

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
    droppedCrates.clear()
    particles.clear()
    shockwaves.clear()
    scorches.clear()
    callouts.clear()
    vfxEffects.clear()
    chainArcs.clear()
    activeBeam = null
    weaponPhaseSec = 0f
    spider = null
    flea = null
    bonusAlien = null
    doubleScoreTimer = 0f
    activeWeapon = WeaponType.TWIN_PLASMA
    weaponTimer = 0f
    setupDemoBackdrop()
  }

  fun movePlayerByDelta(dxCells: Float, dyCells: Float) {
    if (phase != GamePhase.PLAYING && phase != GamePhase.WAVE_TRANSITION) return
    if (!dxCells.isFinite() || !dyCells.isFinite()) return
    playerX = (playerX + dxCells).coerceIn(GameConfig.PLAYER_MIN_X, GameConfig.PLAYER_MAX_X)
    playerY = (playerY + dyCells).coerceIn(GameConfig.PLAYER_MIN_Y, GameConfig.PLAYER_MAX_Y)
  }

  fun step(rawDt: Float) {
    val dt = if (rawDt.isFinite()) rawDt.coerceIn(0.001f, 0.05f) else 0.016f
    elapsedSec += dt

    if (phase == GamePhase.START) {
      return
    }
    updateRain(dt)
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

    // Decay mushroom hit flash without iterator lambda allocation
    for (m in mushrooms.values) {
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

    // Active bonus & weapon timers
    if (doubleScoreTimer > 0f) {
      doubleScoreTimer = (doubleScoreTimer - dt).coerceAtLeast(0f)
    }
    if (weaponTimer > 0f) {
      weaponTimer = (weaponTimer - dt).coerceAtLeast(0f)
      weaponPhaseSec += dt
      if (weaponTimer <= 0f) {
        activeWeapon = WeaponType.TWIN_PLASMA
        activeBeam = null
        weaponPhaseSec = 0f
      }
    }

    // Auto-fire active weapon
    val baseInterval = if (wave >= 4) 0.132f else 0.155f
    val fireInterval =
      when (activeWeapon) {
        WeaponType.TWIN_PLASMA -> baseInterval
        WeaponType.GREEN_LASER -> 0.19f
        WeaponType.THUNDER_ARC -> 0.27f
        WeaponType.FLAME_THROWER -> 0.15f
        WeaponType.EXPLOSIVE_MG -> 0.13f
      }
    fireCooldown -= dt
    if (fireCooldown <= 0f) {
      fireActiveWeapon()
      fireCooldown = fireInterval
    }

    updateBolts(dt)
    val overclock = 1f + ((waveDurationSec - 18f) * 0.014f).coerceIn(0f, 0.42f) + (runDurationSec / 180f).coerceIn(0f, 0.25f)
    updateCentipedes(dt * overclock, allowCollisions = true)
    updateSpider(dt)
    updateFlea(dt)
    updateBonusAlien(dt)
    updateDroppedCrates(dt)
    updateBurnDot(dt)
    resolveBoltCollisions()
    resolvePlayerCollisions()
    updateVfx(dt)
    updateParticles(dt)
    updateCallouts(dt)

    // Check wave completion
    if (chains.isEmpty() && phase == GamePhase.PLAYING) {
      phase = GamePhase.WAVE_TRANSITION
      waveClearDelay = 1.45f
      val waveBonus = 500 + wave * 150
      addScore(waveBonus)
      shieldPercent = (shieldPercent + 20).coerceAtMost(100)
      addCallout("SECTOR CLEARED +$waveBonus", 7.5f, 10.5f, 1.35f, NeonCyan)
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
    addCallout(biome.displayName, 7.5f, 8.8f, 1.45f, biome.primaryColor)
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
    addCallout("HUNTER INBOUND", 7.5f, 2.2f, 1.1f, NeonMagenta)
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

  private fun fireActiveWeapon() {
    val muzzleY = playerY - 0.56f
    when (activeWeapon) {
      WeaponType.TWIN_PLASMA -> {
        bolts.add(PlasmaBolt(id = nextEntityId++, x = playerX - 0.23f, y = muzzleY, prevY = muzzleY, isLeftCannon = true))
        bolts.add(PlasmaBolt(id = nextEntityId++, x = playerX + 0.23f, y = muzzleY, prevY = muzzleY, isLeftCannon = false))
      }
      WeaponType.GREEN_LASER -> {
        fireGreenLaser(playerX, muzzleY)
      }
      WeaponType.THUNDER_ARC -> {
        fireThunderArc(playerX, muzzleY)
      }
      WeaponType.FLAME_THROWER -> {
        fireFlameThrower(playerX, muzzleY)
      }
      WeaponType.EXPLOSIVE_MG -> {
        val left = (nextEntityId % 2) == 0
        val spreadVx = (rng.nextFloat() - 0.5f) * 3.8f
        bolts.add(
          PlasmaBolt(
            id = nextEntityId++,
            x = playerX + (if (left) -0.20f else 0.20f),
            y = muzzleY - 0.08f,
            prevY = muzzleY,
            isLeftCannon = left,
            vx = spreadVx,
            speed = 33f,
            explosive = true,
            vfxSheet = VfxSheet.MG,
          )
        )
        // Star muzzle flash frame 0 on ship nose
        addVfx(VfxSheet.MG, playerX + (if (left) -0.18f else 0.18f), muzzleY - 0.18f, duration = 0.09f, startFrame = 0, endFrame = 0, sizeCells = 1.65f, additive = true)
      }
    }
    muzzleFlashTimer = 1.0f
    callbacks.onLaserFired()
  }

  private fun fireGreenLaser(originX: Float, originY: Float) {
    val halfWidth = 0.58f
    var mushroomsHit = 0
    var beamTopY = -0.35f

    // Scan bottom-to-top so the laser pierces 1 mushroom and stops at the 2nd mushroom!
    val c0 = originX.toInt().coerceIn(0, GameConfig.GRID_COLS - 1)
    val c1 = (originX - 0.35f).toInt().coerceIn(0, GameConfig.GRID_COLS - 1)
    val c2 = (originX + 0.35f).toInt().coerceIn(0, GameConfig.GRID_COLS - 1)
    var colCount = 0
    reusableCols[colCount++] = c0
    if (c1 != c0) reusableCols[colCount++] = c1
    if (c2 != c0 && c2 != c1) reusableCols[colCount++] = c2

    val startRow = originY.toInt().coerceIn(0, GameConfig.GRID_ROWS - 1)
    for (row in startRow downTo 0) {
      var hitInRow: Mushroom? = null
      for (ci in 0 until colCount) {
        val col = reusableCols[ci]
        val m = mushrooms[GridCell(col, row)]
        if (m != null && abs((col + 0.5f) - originX) < halfWidth + 0.28f) {
          hitInRow = m
          break
        }
      }
      if (hitInRow != null) {
        mushroomsHit++
        val mx = hitInRow.col + 0.5f
        val my = hitInRow.row + 0.5f
        damageMushroom(hitInRow, 1, ToxicGreen, VfxSheet.LASER, additiveVfx = false)
        if (mushroomsHit == 1) {
          // Pierced through 1st mushroom! Spawn green energy spark ring.
          addVfx(VfxSheet.LASER, mx, my, duration = 0.26f, startFrame = 5, endFrame = 6, sizeCells = 1.9f, additive = false)
        } else {
          // Stopped at 2nd mushroom
          beamTopY = my
          addVfx(VfxSheet.LASER, mx, my, duration = 0.34f, startFrame = 5, endFrame = 7, sizeCells = 2.5f, additive = false)
          break
        }
      }
    }

    // Activate any dropped crate inside the laser column (remove before callback!)
    val crateIter = droppedCrates.iterator()
    while (crateIter.hasNext()) {
      val crate = crateIter.next()
      if (crate.y <= originY && crate.y >= beamTopY && abs(crate.x - originX) < halfWidth + 0.35f) {
        crateIter.remove()
        activateCrate(crate)
      }
    }

    // Hit Bonus Alien
    bonusAlien?.let { alien ->
      if (alien.y <= originY && alien.y >= beamTopY && abs(alien.x - originX) < halfWidth + 0.52f) {
        damageBonusAlien(alien, 1, VfxSheet.LASER, additiveVfx = false)
      }
    }

    // Hit Spider
    spider?.let { sp ->
      if (sp.y <= originY && sp.y >= beamTopY && abs(sp.x - originX) < halfWidth + 0.42f) {
        damageSpider(sp, 1, VfxSheet.LASER, additiveVfx = false)
      }
    }

    // Hit Flea
    flea?.let { fl ->
      if (fl.y <= originY && fl.y >= beamTopY && abs((fl.col + 0.5f) - originX) < halfWidth + 0.38f) {
        damageFlea(fl, 1, VfxSheet.LASER, additiveVfx = false)
      }
    }

    // Hit Centipede segments intersected by the twisting beam (collect IDs first for safe mutation)
    reusableSegIds.clear()
    for (chain in chains) {
      for (seg in chain.segments) {
        val sx = seg.visualX + 0.5f
        val sy = seg.visualY + 0.5f
        if (sy <= originY && sy >= beamTopY && abs(sx - originX) < halfWidth + 0.32f) {
          reusableSegIds.add(seg.id)
        }
      }
    }
    var hitCount = 0
    for (i in 0 until reusableSegIds.size) {
      if (hitCount >= 3) break
      val segVfx = if (hitCount == 0) VfxSheet.LASER else null
      if (destroyCentipedeById(reusableSegIds[i], segVfx, additiveVfx = false, spawnMushroom = true)) {
        hitCount++
      }
    }

    if (beamTopY < 0f) {
      addVfx(VfxSheet.LASER, originX, 0.25f, duration = 0.22f, startFrame = 5, endFrame = 6, sizeCells = 2.1f, additive = false)
    }

    activeBeam = ActiveBeamVisual(WeaponType.GREEN_LASER, originX, originY, originX, beamTopY.coerceAtLeast(0.15f), age = 0f, duration = 0.22f)
  }

  private fun fireThunderArc(originX: Float, originY: Float) {
    val colHalfW = 0.68f
    var primaryX = originX
    var primaryY = 0.25f
    var hitSomething = false
    var primarySegId = -1

    // Check dropped crates first
    val crateIter = droppedCrates.iterator()
    while (crateIter.hasNext()) {
      val crate = crateIter.next()
      if (crate.y <= originY && abs(crate.x - originX) < colHalfW + 0.25f) {
        primaryX = crate.x
        primaryY = crate.y
        crateIter.remove()
        activateCrate(crate)
        hitSomething = true
        break
      }
    }

    // Check closest enemy or mushroom straight ahead (highest Y below originY)
    if (!hitSomething) {
      var bestY = -1f
      var bestKind = 0 // 1=alien, 2=spider, 3=flea, 4=seg, 5=mush
      var bestMush: Mushroom? = null

      bonusAlien?.let { a ->
        if (a.y <= originY && abs(a.x - originX) < colHalfW + 0.5f && a.y > bestY) {
          bestY = a.y; primaryX = a.x; bestKind = 1
        }
      }
      spider?.let { s ->
        if (s.y <= originY && abs(s.x - originX) < colHalfW + 0.42f && s.y > bestY) {
          bestY = s.y; primaryX = s.x; bestKind = 2
        }
      }
      flea?.let { f ->
        val fx = f.col + 0.5f
        if (f.y <= originY && abs(fx - originX) < colHalfW + 0.35f && f.y > bestY) {
          bestY = f.y; primaryX = fx; bestKind = 3
        }
      }
      for (chain in chains) {
        for (seg in chain.segments) {
          val sx = seg.visualX + 0.5f
          val sy = seg.visualY + 0.5f
          if (sy <= originY && abs(sx - originX) < colHalfW + 0.28f && sy > bestY) {
            bestY = sy; primaryX = sx; bestKind = 4; primarySegId = seg.id
          }
        }
      }
      for (m in mushrooms.values) {
        val mx = m.col + 0.5f
        val my = m.row + 0.5f
        if (my <= originY && abs(mx - originX) < colHalfW + 0.15f && my > bestY) {
          bestY = my; primaryX = mx; bestKind = 5; bestMush = m
        }
      }

      if (bestKind != 0) {
        hitSomething = true
        primaryY = bestY
        when (bestKind) {
          1 -> bonusAlien?.let { damageBonusAlien(it, 1, VfxSheet.THUNDER, additiveVfx = true) }
          2 -> spider?.let { damageSpider(it, 1, VfxSheet.THUNDER, additiveVfx = true) }
          3 -> flea?.let { damageFlea(it, 1, VfxSheet.THUNDER, additiveVfx = true) }
          4 -> destroyCentipedeById(primarySegId, VfxSheet.THUNDER, additiveVfx = true, spawnMushroom = true)
          5 -> bestMush?.let { damageMushroom(it, 1, Color(0xFF9E8CFF), VfxSheet.THUNDER, additiveVfx = true) }
        }
      }
    }

    // Electric blast impact at primary strike point
    addVfx(VfxSheet.THUNDER, primaryX, primaryY, duration = 0.36f, startFrame = 5, endFrame = 7, sizeCells = 2.8f, additive = true)
    addShockwave(primaryX, primaryY, 0.28f, 1.55f, Color(0xFF9E8CFF))

    // Chain-lightning arc to up to 3 nearby targets within 3.6 cells (fast distSq!)
    if (hitSomething) {
      val maxArcDistSq = 3.6f * 3.6f
      var arcsLeft = 3
      var anchorX = primaryX
      var anchorY = primaryY
      reusableSegIds.clear()

      // First jump to nearby centipede segments
      for (chain in chains) {
        for (seg in chain.segments) {
          if (arcsLeft <= 0) break
          if (seg.id == primarySegId || reusableSegIds.contains(seg.id)) continue
          val sx = seg.visualX + 0.5f
          val sy = seg.visualY + 0.5f
          if (FastMath.distSq(sx - anchorX, sy - anchorY) <= maxArcDistSq) {
            addChainArc(anchorX, anchorY, sx, sy)
            reusableSegIds.add(seg.id)
            anchorX = sx
            anchorY = sy
            arcsLeft--
          }
        }
        if (arcsLeft <= 0) break
      }
      for (i in 0 until reusableSegIds.size) {
        destroyCentipedeById(reusableSegIds[i], null, additiveVfx = true, spawnMushroom = false)
      }

      // Arc to nearby Bonus Alien / Spider / Flea
      if (arcsLeft > 0) {
        bonusAlien?.let { a ->
          if (FastMath.distSq(a.x - anchorX, a.y - anchorY) <= maxArcDistSq) {
            addChainArc(anchorX, anchorY, a.x, a.y)
            damageBonusAlien(a, 1, VfxSheet.THUNDER, additiveVfx = true)
            anchorX = a.x; anchorY = a.y; arcsLeft--
          }
        }
      }
      if (arcsLeft > 0) {
        spider?.let { s ->
          if (FastMath.distSq(s.x - anchorX, s.y - anchorY) <= maxArcDistSq) {
            addChainArc(anchorX, anchorY, s.x, s.y)
            damageSpider(s, 1, VfxSheet.THUNDER, additiveVfx = true)
            anchorX = s.x; anchorY = s.y; arcsLeft--
          }
        }
      }
      if (arcsLeft > 0) {
        flea?.let { f ->
          val fx = f.col + 0.5f
          if (FastMath.distSq(fx - anchorX, f.y - anchorY) <= maxArcDistSq) {
            addChainArc(anchorX, anchorY, fx, f.y)
            damageFlea(f, 1, VfxSheet.THUNDER, additiveVfx = true)
            anchorX = fx; anchorY = f.y; arcsLeft--
          }
        }
      }
      // If arcs remain, zap nearby mushrooms (zero-allocation scan)
      if (arcsLeft > 0) {
        reusableMushList.clear()
        for (m in mushrooms.values) {
          val dSq = FastMath.distSq((m.col + 0.5f) - anchorX, (m.row + 0.5f) - anchorY)
          if (dSq in 0.2f..maxArcDistSq) {
            reusableMushList.add(m)
            if (reusableMushList.size >= arcsLeft) break
          }
        }
        for (i in 0 until reusableMushList.size) {
          val m = reusableMushList[i]
          val mx = m.col + 0.5f
          val my = m.row + 0.5f
          addChainArc(anchorX, anchorY, mx, my)
          damageMushroom(m, 1, Color(0xFF9E8CFF), VfxSheet.THUNDER, additiveVfx = true)
          anchorX = mx; anchorY = my
        }
      }
    }

    activeBeam = ActiveBeamVisual(WeaponType.THUNDER_ARC, originX, originY, primaryX, primaryY, age = 0f, duration = 0.26f)
  }

  private fun fireFlameThrower(originX: Float, originY: Float) {
    val flameReach = 7.4f
    val tipY = (originY - flameReach).coerceAtLeast(0.4f)

    // Activate crates touched by the flame cone
    val crateIter = droppedCrates.iterator()
    while (crateIter.hasNext()) {
      val crate = crateIter.next()
      val dy = originY - crate.y
      val coneHalfW = 0.55f + (dy / flameReach).coerceIn(0f, 1f) * 0.95f
      if (dy in 0f..flameReach && abs(crate.x - originX) <= coneHalfW) {
        crateIter.remove()
        activateCrate(crate)
      }
    }

    // Apply 5-second Burn DoT to targets in the cone
    bonusAlien?.let { a ->
      val dy = originY - a.y
      val coneHalfW = 0.65f + (dy / flameReach).coerceIn(0f, 1f) * 1.0f
      if (dy in 0f..flameReach && abs(a.x - originX) <= coneHalfW) {
        a.burnTimer = GameConfig.BURN_DOT_DURATION_SEC
        if (a.burnTick <= 0f) a.burnTick = 0.72f
        if ((nextEntityId % 3) == 0) {
          damageBonusAlien(a, 1, VfxSheet.FLAME, additiveVfx = false)
        } else {
          a.hitFlash = 0.5f
          addVfx(VfxSheet.FLAME, a.x, a.y, duration = 0.26f, startFrame = 5, endFrame = 6, sizeCells = 1.9f, additive = false)
        }
      }
    }

    spider?.let { s ->
      val dy = originY - s.y
      val coneHalfW = 0.65f + (dy / flameReach).coerceIn(0f, 1f) * 1.0f
      if (dy in 0f..flameReach && abs(s.x - originX) <= coneHalfW) {
        s.burnTimer = GameConfig.BURN_DOT_DURATION_SEC
        if (s.burnTick <= 0f) s.burnTick = 0.72f
        damageSpider(s, 1, VfxSheet.FLAME, additiveVfx = false)
      }
    }

    flea?.let { f ->
      val fx = f.col + 0.5f
      val dy = originY - f.y
      val coneHalfW = 0.60f + (dy / flameReach).coerceIn(0f, 1f) * 0.95f
      if (dy in 0f..flameReach && abs(fx - originX) <= coneHalfW) {
        f.burnTimer = GameConfig.BURN_DOT_DURATION_SEC
        if (f.burnTick <= 0f) f.burnTick = 0.72f
        damageFlea(f, 1, VfxSheet.FLAME, additiveVfx = false)
      }
    }

    reusableSegIds.clear()
    for (chain in chains) {
      for (seg in chain.segments) {
        val sx = seg.visualX + 0.5f
        val sy = seg.visualY + 0.5f
        val dy = originY - sy
        val coneHalfW = 0.62f + (dy / flameReach).coerceIn(0f, 1f) * 0.95f
        if (dy in 0f..flameReach && abs(sx - originX) <= coneHalfW) {
          val alreadyBurning = seg.burnTimer > 0f
          seg.burnTimer = GameConfig.BURN_DOT_DURATION_SEC
          if (seg.burnTick <= 0f) seg.burnTick = 0.58f
          seg.hitFlash = 0.7f
          if (alreadyBurning && rng.nextFloat() < 0.35f) {
            reusableSegIds.add(seg.id)
          }
        }
      }
    }
    for (i in 0 until reusableSegIds.size) {
      destroyCentipedeById(reusableSegIds[i], VfxSheet.FLAME, additiveVfx = false, spawnMushroom = true)
    }

    // Ignite mushrooms in flame cone (zero-allocation scan)
    reusableMushList.clear()
    for (m in mushrooms.values) {
      val mx = m.col + 0.5f
      val my = m.row + 0.5f
      val dy = originY - my
      val coneHalfW = 0.55f + (dy / flameReach).coerceIn(0f, 1f) * 0.85f
      if (dy in 0f..flameReach && abs(mx - originX) <= coneHalfW) {
        reusableMushList.add(m)
        if (reusableMushList.size >= 3) break
      }
    }
    for (i in 0 until reusableMushList.size) {
      val m = reusableMushList[i]
      m.burnTimer = GameConfig.BURN_DOT_DURATION_SEC
      if (m.burnTick <= 0f) m.burnTick = 0.95f
      m.hitFlash = 0.45f
      if (rng.nextFloat() < 0.25f) {
        damageMushroom(m, 1, Color(0xFFFF7A26), VfxSheet.FLAME, additiveVfx = false)
      }
    }

    activeBeam = ActiveBeamVisual(WeaponType.FLAME_THROWER, originX, originY, originX, tipY, age = 0f, duration = 0.16f)
  }

  private fun updateBurnDot(dt: Float) {
    // 1. Burning Mushrooms (zero-allocation scratch buffer)
    reusableMushList.clear()
    for (m in mushrooms.values) {
      if (m.burnTimer > 0f) {
        m.burnTimer = (m.burnTimer - dt).coerceAtLeast(0f)
        m.burnTick -= dt
        if (rng.nextFloat() < dt * 2.2f) {
          spawnEmber(m.col + 0.5f, m.row + 0.35f)
        }
        if (m.burnTick <= 0f) {
          m.burnTick = 1.15f
          reusableMushList.add(m)
        }
      }
    }
    for (i in 0 until reusableMushList.size) {
      val m = reusableMushList[i]
      if (mushrooms.containsKey(GridCell(m.col, m.row))) {
        damageMushroom(m, 1, Color(0xFFFF7A26), null, additiveVfx = false)
      }
    }

    // 2. Burning Centipede Segments (zero-allocation scratch buffer)
    reusableSegIds.clear()
    for (chain in chains) {
      for (seg in chain.segments) {
        if (seg.burnTimer > 0f) {
          seg.burnTimer = (seg.burnTimer - dt).coerceAtLeast(0f)
          seg.burnTick -= dt
          if (rng.nextFloat() < dt * 2.8f) {
            spawnEmber(seg.visualX + 0.5f, seg.visualY + 0.5f)
          }
          if (seg.burnTick <= 0f) {
            seg.burnTick = 0.72f
            reusableSegIds.add(seg.id)
          }
        }
      }
    }
    for (i in 0 until reusableSegIds.size) {
      destroyCentipedeById(reusableSegIds[i], VfxSheet.FLAME, additiveVfx = false, spawnMushroom = true)
    }

    // 3. Burning Bonus Alien
    bonusAlien?.let { a ->
      if (a.burnTimer > 0f) {
        a.burnTimer = (a.burnTimer - dt).coerceAtLeast(0f)
        a.burnTick -= dt
        if (rng.nextFloat() < dt * 10f) spawnEmber(a.x, a.y)
        if (a.burnTick <= 0f) {
          a.burnTick = 0.90f
          damageBonusAlien(a, 1, VfxSheet.FLAME, additiveVfx = false)
        }
      }
    }

    // 4. Burning Spider
    spider?.let { s ->
      if (s.burnTimer > 0f) {
        s.burnTimer = (s.burnTimer - dt).coerceAtLeast(0f)
        s.burnTick -= dt
        if (rng.nextFloat() < dt * 10f) spawnEmber(s.x, s.y)
        if (s.burnTick <= 0f) {
          s.burnTick = 0.85f
          damageSpider(s, 1, VfxSheet.FLAME, additiveVfx = false)
        }
      }
    }

    // 5. Burning Flea
    flea?.let { f ->
      if (f.burnTimer > 0f) {
        f.burnTimer = (f.burnTimer - dt).coerceAtLeast(0f)
        f.burnTick -= dt
        if (rng.nextFloat() < dt * 10f) spawnEmber(f.col + 0.5f, f.y)
        if (f.burnTick <= 0f) {
          f.burnTick = 0.85f
          damageFlea(f, 1, VfxSheet.FLAME, additiveVfx = false)
        }
      }
    }
  }

  private fun triggerExplosiveBlast(x: Float, y: Float) {
    val radiusSq = 1.45f * 1.45f
    addVfx(VfxSheet.MG, x, y, duration = 0.28f, startFrame = 6, endFrame = 7, sizeCells = 2.4f, additive = false)
    addShockwave(x, y, 0.26f, 1.65f, PlasmaAmber)
    addScorch(x, y, 2.2f, 0.78f)
    spawnBurst(x, y, PlasmaAmber, count = 5)
    screenShake = (screenShake + 0.18f).coerceAtMost(0.85f)

    // Damage all nearby centipede segments (single main blast VFX already covers the area)
    reusableSegIds.clear()
    for (chain in chains) {
      for (seg in chain.segments) {
        if (FastMath.distSq((seg.visualX + 0.5f) - x, (seg.visualY + 0.5f) - y) <= radiusSq) {
          reusableSegIds.add(seg.id)
        }
      }
    }
    for (i in 0 until reusableSegIds.size) {
      destroyCentipedeById(reusableSegIds[i], null, additiveVfx = false, spawnMushroom = true)
    }

    // Damage nearby bonus alien, spider, flea
    bonusAlien?.let { a ->
      if (FastMath.distSq(a.x - x, a.y - y) <= radiusSq) {
        damageBonusAlien(a, 1, VfxSheet.MG, additiveVfx = false)
      }
    }
    spider?.let { s ->
      if (FastMath.distSq(s.x - x, s.y - y) <= radiusSq) {
        damageSpider(s, 1, VfxSheet.MG, additiveVfx = false)
      }
    }
    flea?.let { f ->
      if (FastMath.distSq((f.col + 0.5f) - x, f.y - y) <= radiusSq) {
        damageFlea(f, 1, VfxSheet.MG, additiveVfx = false)
      }
    }

    // Damage nearby mushrooms (zero-allocation scan)
    reusableMushList.clear()
    for (m in mushrooms.values) {
      if (FastMath.distSq((m.col + 0.5f) - x, (m.row + 0.5f) - y) <= radiusSq) {
        reusableMushList.add(m)
      }
    }
    for (i in 0 until reusableMushList.size) {
      damageMushroom(reusableMushList[i], 1, PlasmaAmber, null, additiveVfx = false)
    }
  }

  private fun updateBolts(dt: Float) {
    val iter = bolts.iterator()
    while (iter.hasNext()) {
      val b = iter.next()
      val updatedY = b.y - b.speed * dt
      val updatedX = b.x + b.vx * dt
      if (updatedY < -0.6f || updatedX < -0.5f || updatedX > GameConfig.GRID_COLS + 0.5f) {
        iter.remove()
      } else {
        b.x = updatedX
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

  private fun updateBonusAlien(dt: Float) {
    val active = bonusAlien
    if (active == null) {
      alienSpawnTimer -= dt
      if (alienSpawnTimer <= 0f) {
        val baseY = 3.4f + rng.nextFloat() * 7.8f
        val speedX = (2.8f + wave * 0.22f).coerceAtMost(4.8f)
        bonusAlien =
          BonusAlien(
            x = -1.1f,
            y = baseY,
            baseY = baseY,
            vx = speedX,
            hp = if (wave >= 4) 4 else 3,
          )
        alienSpawnTimer = 15f + rng.nextFloat() * 9f
      }
      return
    }

    if (active.hitFlash > 0f) active.hitFlash = (active.hitFlash - dt * 7f).coerceAtLeast(0f)
    active.bobPhase += dt * 3.8f
    active.x += active.vx * dt
    active.y = active.baseY + FastMath.sin(active.bobPhase) * 0.65f

    if (active.x > GameConfig.GRID_COLS + 1.3f) {
      bonusAlien = null
    }
  }

  private fun updateDroppedCrates(dt: Float) {
    val iter = droppedCrates.iterator()
    while (iter.hasNext()) {
      val crate = iter.next()
      crate.life -= dt
      crate.bobPhase += dt * 4.2f
      if (crate.hitFlash > 0f) crate.hitFlash = (crate.hitFlash - dt * 6f).coerceAtLeast(0f)
      if (crate.life <= 0f) {
        iter.remove()
      }
    }
  }

  private fun maybeSpawnCrateDrop(x: Float, y: Float) {
    if (droppedCrates.size >= 2) return
    if (rng.nextFloat() > 0.22f) return
    val clampedX = x.coerceIn(1.0f, GameConfig.GRID_COLS - 1.0f)
    val clampedY = y.coerceIn(2.0f, GameConfig.PLAYER_ZONE_START_ROW - 1.0f)
    val roll = rng.nextFloat()
    val type =
      if (shieldPercent < 100) {
        when {
          roll < 0.28f -> CrateType.BONUS_2X
          roll < 0.62f -> CrateType.HEALTH
          else -> CrateType.WEAPON
        }
      } else {
        when {
          roll < 0.36f -> CrateType.BONUS_2X
          roll < 0.56f -> CrateType.HEALTH
          else -> CrateType.WEAPON
        }
      }
    droppedCrates.add(
      DroppedCrate(
        id = nextEntityId++,
        type = type,
        x = clampedX,
        y = clampedY,
        bobPhase = rng.nextFloat() * 6.28f,
        hitFlash = 0.8f,
      )
    )
  }

  private fun activateCrate(crate: DroppedCrate) {
    when (crate.type) {
      CrateType.BONUS_2X -> {
        doubleScoreTimer = 5.0f
        spawnBurst(crate.x, crate.y, PlasmaAmber, count = 20)
        addShockwave(crate.x, crate.y, 0.45f, 2.2f, PlasmaAmber)
        addCallout("2X SCORE! 5S", crate.x, crate.y - 0.65f, 1.35f, PlasmaAmber)
        callbacks.onWaveClear()
      }
      CrateType.HEALTH -> {
        if (shieldPercent < 100) {
          val before = shieldPercent
          shieldPercent = (shieldPercent + 35).coerceAtMost(100)
          val gained = shieldPercent - before
          spawnBurst(crate.x, crate.y, ToxicGreen, count = 20)
          addShockwave(crate.x, crate.y, 0.42f, 2.0f, ToxicGreen)
          addCallout("+$gained% HULL", crate.x, crate.y - 0.65f, 1.25f, ToxicGreen)
        } else {
          val awarded = addScore(250)
          spawnBurst(crate.x, crate.y, ToxicGreen, count = 18)
          addShockwave(crate.x, crate.y, 0.42f, 1.9f, ToxicGreen)
          addCallout("FULL +$awarded", crate.x, crate.y - 0.65f, 1.2f, ToxicGreen)
        }
        callbacks.onWaveClear()
      }
      CrateType.WEAPON -> {
        val lastIdx = specialWeapons.indexOf(lastCrateWeapon)
        val pick =
          if (lastIdx >= 0 && specialWeapons.size > 1) {
            val offset = 1 + rng.nextInt(specialWeapons.size - 1)
            specialWeapons[(lastIdx + offset) % specialWeapons.size]
          } else {
            specialWeapons[rng.nextInt(specialWeapons.size)]
          }
        lastCrateWeapon = pick
        activeWeapon = pick
        weaponTimer = GameConfig.WEAPON_CRATE_DURATION_SEC
        weaponPhaseSec = 0f
        activeBeam = null
        spawnBurst(crate.x, crate.y, pick.accentColor, count = 22)
        addShockwave(crate.x, crate.y, 0.45f, 2.2f, pick.accentColor)
        addCallout("${pick.displayName}! 5S", crate.x, crate.y - 0.65f, 1.35f, pick.accentColor)
        callbacks.onWaveClear()
      }
    }
    screenShake = (screenShake + 0.25f).coerceAtMost(0.9f)
  }

  private fun resolveBoltCollisions() {
    val boltIter = bolts.iterator()
    while (boltIter.hasNext()) {
      val bolt = boltIter.next()
      var consumed = false
      var triggerBlast = false

      // 0. Check shootable dropped crates (2X Bonus / Health Pack / Weapon Crate)
      val crateIter = droppedCrates.iterator()
      while (crateIter.hasNext()) {
        val crate = crateIter.next()
        if (FastMath.distSq(bolt.x - crate.x, bolt.y - crate.y) < 0.72f * 0.72f) {
          crateIter.remove()
          activateCrate(crate)
          consumed = true
          break
        }
      }

      // 1. Check Bonus Brain Alien (flies left to right for bonus score)
      if (!consumed) {
        val alien = bonusAlien
        if (alien != null && FastMath.distSq(bolt.x - alien.x, bolt.y - alien.y) < 0.85f * 0.85f) {
          consumed = true
          triggerBlast = bolt.explosive
          damageBonusAlien(alien, 1, bolt.vfxSheet, additiveVfx = false)
        }
      }

      // 2. Check Cyber-Spider
      if (!consumed) {
        val sp = spider
        if (sp != null && FastMath.distSq(bolt.x - sp.x, bolt.y - sp.y) < 0.65f * 0.65f) {
          consumed = true
          triggerBlast = bolt.explosive
          damageSpider(sp, 1, bolt.vfxSheet, additiveVfx = false)
        }
      }

      // 3. Check Cyber-Flea
      if (!consumed) {
        val fl = flea
        if (fl != null && FastMath.distSq(bolt.x - (fl.col + 0.5f), bolt.y - fl.y) < 0.55f * 0.55f) {
          consumed = true
          triggerBlast = bolt.explosive
          damageFlea(fl, 1, bolt.vfxSheet, additiveVfx = false)
        }
      }

      // 4. Check Cyber-Centipede segments
      if (!consumed) {
        val hit = tryHitCentipede(bolt)
        if (hit) {
          consumed = true
          triggerBlast = bolt.explosive
        }
      }

      // 5. Check Cyber-Mushrooms
      if (!consumed) {
        val col = bolt.x.toInt().coerceIn(0, GameConfig.GRID_COLS - 1)
        val row = bolt.y.toInt().coerceIn(0, GameConfig.GRID_ROWS - 1)
        val cell = GridCell(col, row)
        val mush = mushrooms[cell]
        if (mush != null && bolt.y in row.toFloat()..(row + 0.95f)) {
          consumed = true
          triggerBlast = bolt.explosive
          damageMushroom(mush, 1, variantColor(mush.variant), bolt.vfxSheet, additiveVfx = false)
        }
      }

      if (triggerBlast) {
        triggerExplosiveBlast(bolt.x, bolt.y)
      }
      if (consumed) {
        boltIter.remove()
      }
    }
  }

  private fun damageBonusAlien(alien: BonusAlien, dmg: Int, vfx: VfxSheet?, additiveVfx: Boolean) {
    if (bonusAlien !== alien) return
    alien.hp -= dmg
    alien.hitFlash = 1f
    spawnBurst(alien.x, alien.y, ToxicGreen, count = 10)
    if (alien.hp <= 0) {
      val awarded = addScore(1000)
      spawnBurst(alien.x, alien.y, ToxicGreen, count = 24)
      spawnBurst(alien.x, alien.y, PlasmaAmber, count = 12)
      addShockwave(alien.x, alien.y, 0.48f, 2.5f, ToxicGreen)
      if (vfx != null) {
        addVfx(vfx, alien.x, alien.y, duration = 0.46f, startFrame = 6, endFrame = 7, sizeCells = 3.6f, additive = additiveVfx)
      }
      addCallout("ALIEN +$awarded!", alien.x, alien.y - 0.7f, 1.35f, ToxicGreen)
      screenShake = (screenShake + 0.55f).coerceAtMost(0.95f)
      bonusAlien = null
      callbacks.onExplosion()
    } else {
      callbacks.onMushroomHit()
    }
  }

  private fun damageSpider(sp: CyberSpider, dmg: Int, vfx: VfxSheet?, additiveVfx: Boolean) {
    if (spider !== sp) return
    sp.hp -= dmg
    sp.hitFlash = 1f
    spawnBurst(sp.x, sp.y, NeonCyan, count = 8)
    if (sp.hp <= 0) {
      val dist = abs(sp.y - playerY)
      val basePts = if (dist < 2.2f) 900 else if (dist < 4.2f) 600 else 300
      val pts = addScore(basePts)
      spawnBurst(sp.x, sp.y, NeonMagenta, count = 20)
      spawnBurst(sp.x, sp.y, PlasmaAmber, count = 10)
      if (vfx != null) {
        addVfx(vfx, sp.x, sp.y, duration = 0.42f, startFrame = 6, endFrame = 7, sizeCells = 3.1f, additive = additiveVfx)
      }
      addCallout("+$pts", sp.x, sp.y - 0.65f, 0.95f, PlasmaAmber)
      screenShake = (screenShake + 0.4f).coerceAtMost(0.9f)
      spider = null
      callbacks.onExplosion()
    } else {
      callbacks.onMushroomHit()
    }
  }

  private fun damageFlea(fl: CyberFlea, dmg: Int, vfx: VfxSheet?, additiveVfx: Boolean) {
    if (flea !== fl) return
    fl.hp -= dmg
    fl.hitFlash = 1f
    spawnBurst(fl.col + 0.5f, fl.y, PlasmaAmber, count = 8)
    if (fl.hp <= 0) {
      val pts = addScore(200)
      spawnBurst(fl.col + 0.5f, fl.y, PlasmaAmber, count = 16)
      if (vfx != null) {
        addVfx(vfx, fl.col + 0.5f, fl.y, duration = 0.38f, startFrame = 6, endFrame = 7, sizeCells = 2.6f, additive = additiveVfx)
      }
      addCallout("+$pts", fl.col + 0.5f, fl.y - 0.6f, 0.9f, PlasmaAmber)
      screenShake = (screenShake + 0.3f).coerceAtMost(0.9f)
      flea = null
      callbacks.onExplosion()
    } else {
      callbacks.onMushroomHit()
    }
  }

  private fun damageMushroom(mush: Mushroom, dmg: Int, burstColor: Color, vfx: VfxSheet?, additiveVfx: Boolean) {
    val cell = GridCell(mush.col, mush.row)
    if (mushrooms[cell] !== mush) return
    mush.hp -= dmg
    mush.hitFlash = 1f
    val mx = mush.col + 0.5f
    val my = mush.row + 0.5f
    spawnBurst(mx, my, burstColor, count = if (activeWeapon == WeaponType.TWIN_PLASMA) 5 else 3)
    if (mush.hp <= 0) {
      mushrooms.remove(cell)
      val pts = addScore(15)
      spawnBurst(mx, my, burstColor, count = if (activeWeapon == WeaponType.TWIN_PLASMA) 10 else 5)
      if (vfx != null) {
        addVfx(vfx, mx, my, duration = 0.28f, startFrame = 6, endFrame = 7, sizeCells = 2.0f, additive = additiveVfx)
      }
      if (activeWeapon == WeaponType.TWIN_PLASMA) {
        addCallout("+$pts", mx, mush.row - 0.15f, 0.72f, burstColor)
      }
      callbacks.onExplosion()
    } else {
      val pts = addScore(5)
      if (activeWeapon == WeaponType.TWIN_PLASMA) {
        addCallout("+$pts", mx, mush.row - 0.1f, 0.55f, burstColor)
      }
      callbacks.onMushroomHit()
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
        if (FastMath.distSq(bolt.x - cx, bolt.y - cy) < 0.54f * 0.54f) {
          destroyCentipedeSegmentAt(chainIdx, segIdx, bolt.vfxSheet, additiveVfx = false, spawnMushroom = true)
          return true
        }
      }
    }
    return false
  }

  private fun destroyCentipedeById(segId: Int, vfx: VfxSheet?, additiveVfx: Boolean, spawnMushroom: Boolean): Boolean {
    for (chainIdx in chains.indices) {
      val segs = chains[chainIdx].segments
      for (segIdx in segs.indices) {
        if (segs[segIdx].id == segId) {
          destroyCentipedeSegmentAt(chainIdx, segIdx, vfx, additiveVfx, spawnMushroom)
          return true
        }
      }
    }
    return false
  }

  private fun destroyCentipedeSegmentAt(
    chainIdx: Int,
    segIdx: Int,
    vfx: VfxSheet?,
    additiveVfx: Boolean,
    spawnMushroom: Boolean,
  ) {
    if (chainIdx !in chains.indices) return
    val chain = chains[chainIdx]
    val segs = chain.segments
    if (segIdx !in segs.indices) return
    val seg = segs[segIdx]
    val cx = seg.visualX + 0.5f
    val cy = seg.visualY + 0.5f

    val pts = addScore(if (seg.isHead) 100 else 25)
    spawnBurst(cx, cy, if (seg.isHead) NeonMagenta else NeonPurple, count = 10)
    spawnBurst(cx, cy, PlasmaAmber, count = 5)
    addShockwave(
      x = cx,
      y = cy,
      life = 0.30f,
      maxRadius = if (seg.isHead) 1.7f else 1.3f,
      color = if (seg.isHead) NeonMagenta else PlasmaAmber,
    )
    if (vfx != null) {
      addVfx(vfx, cx, cy, duration = 0.34f, startFrame = 6, endFrame = 7, sizeCells = if (seg.isHead) 2.6f else 2.2f, additive = additiveVfx)
    }
    addScorch(cx, cy, 3.0f, 0.65f)
    screenShake = (screenShake + if (seg.isHead) 0.40f else 0.22f).coerceAtMost(0.95f)

    // Randomly drop a bonus/health/weapon crate among the mushrooms when shooting the centipede
    maybeSpawnCrateDrop(cx, cy)

    if (spawnMushroom) {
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
    }

    val front = if (segIdx > 0) segs.subList(0, segIdx).toMutableList() else null
    val back = if (segIdx + 1 < segs.size) segs.subList(segIdx + 1, segs.size).toMutableList() else null

    chains.removeAt(chainIdx)
    if (front != null && front.isNotEmpty()) {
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
    if (back != null && back.isNotEmpty()) {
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
      if (front != null && front.isNotEmpty()) {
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
  }

  private fun resolvePlayerCollisions() {
    if (invulnTimer > 0f) return

    var collided = false
    for (chain in chains) {
      for (seg in chain.segments) {
        val sx = seg.visualX + 0.5f
        val sy = seg.visualY + 0.5f
        if (FastMath.distSq(sx - playerX, sy - playerY) < 0.72f * 0.72f) {
          collided = true
          break
        }
      }
      if (collided) break
    }

    if (!collided) {
      val sp = spider
      if (sp != null && FastMath.distSq(sp.x - playerX, sp.y - playerY) < 0.76f * 0.76f) {
        collided = true
        spawnBurst(sp.x, sp.y, NeonMagenta, count = 18)
        spider = null
      }
    }

    if (!collided) {
      val fl = flea
      if (fl != null && FastMath.distSq((fl.col + 0.5f) - playerX, fl.y - playerY) < 0.68f * 0.68f) {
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
    addShockwave(playerX, playerY, 0.4f, 2.2f, NeonCyan)
    screenShake = 0.90f
    damageFlash = 1.0f
    callbacks.onShieldHit()

    if (shieldPercent > 0) {
      invulnTimer = 1.6f
      addCallout("SHIELD 50%", playerX, playerY - 0.8f, 0.9f, NeonCyan)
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
    addCallout("SHIP DEPLOYED", playerX, playerY - 0.9f, 1.1f, ToxicGreen)
  }

  private fun addScore(basePoints: Int): Int {
    val awarded = if (doubleScoreTimer > 0f) basePoints * 2 else basePoints
    score += awarded
    if (score > highScore) {
      highScore = score
      isNewHighScore = true
    }
    if (score >= nextExtraLifeAt) {
      nextExtraLifeAt += GameConfig.EXTRA_LIFE_STEP
      if (lives < GameConfig.MAX_LIVES) {
        lives += 1
        addCallout("+1 LIFE", playerX, playerY - 1.1f, 1.2f, ToxicGreen)
      }
    }
    return awarded
  }

  private fun addShockwave(x: Float, y: Float, life: Float, maxRadius: Float, color: Color) {
    if (shockwaves.size >= 4) shockwaves.removeAt(0)
    shockwaves.add(ShockwaveRing(x, y, life, life, maxRadius, color))
  }

  private fun addScorch(x: Float, y: Float, life: Float, radius: Float) {
    if (scorches.size >= 5) scorches.removeAt(0)
    scorches.add(FloorScorch(x, y, life, life, radius))
  }

  private fun addVfx(
    sheet: VfxSheet,
    x: Float,
    y: Float,
    duration: Float,
    startFrame: Int,
    endFrame: Int,
    sizeCells: Float,
    additive: Boolean,
  ) {
    // Deduplicate overlapping VFX of the same sheet so rapid AoE/laser bursts never tank GPU fill-rate
    for (existing in vfxEffects) {
      if (existing.sheet == sheet && existing.startFrame == startFrame && FastMath.distSq(existing.x - x, existing.y - y) < 1.65f * 1.65f) {
        return
      }
    }
    if (vfxEffects.size >= 4) {
      vfxEffects.removeAt(0)
    }
    vfxEffects.add(
      SpriteVfxEffect(
        sheet = sheet,
        x = x,
        y = y,
        age = 0f,
        duration = duration,
        startFrame = startFrame,
        endFrame = endFrame,
        sizeCells = sizeCells,
        additive = additive,
      )
    )
  }

  private fun addChainArc(x1: Float, y1: Float, x2: Float, y2: Float) {
    if (chainArcs.size >= 3) {
      chainArcs.removeAt(0)
    }
    chainArcs.add(ChainArcBeam(x1, y1, x2, y2, life = 0.20f, maxLife = 0.20f, seed = nextEntityId++))
  }

  private fun spawnEmber(x: Float, y: Float) {
    if (particles.size >= 44) return
    particles.add(
      Particle(
        x = x + (rng.nextFloat() - 0.5f) * 0.45f,
        y = y + (rng.nextFloat() - 0.5f) * 0.35f,
        vx = (rng.nextFloat() - 0.5f) * 1.4f,
        vy = -1.6f - rng.nextFloat() * 2.2f,
        life = 0.30f + rng.nextFloat() * 0.22f,
        maxLife = 0.52f,
        size = 0.09f + rng.nextFloat() * 0.08f,
        color = if (rng.nextBoolean()) Color(0xFFFF7A26) else PlasmaAmber,
        isSpark = true,
      )
    )
  }

  private fun updateVfx(dt: Float) {
    activeBeam?.let { beam ->
      beam.age += dt
      if (beam.age >= beam.duration) {
        activeBeam = null
      }
    }

    val vfxIter = vfxEffects.iterator()
    while (vfxIter.hasNext()) {
      val fx = vfxIter.next()
      fx.age += dt
      if (fx.age >= fx.duration) vfxIter.remove()
    }

    val arcIter = chainArcs.iterator()
    while (arcIter.hasNext()) {
      val arc = arcIter.next()
      arc.life -= dt
      if (arc.life <= 0f) arcIter.remove()
    }
  }

  private fun spawnBurst(x: Float, y: Float, color: Color, count: Int) {
    val allowed = (44 - particles.size).coerceAtLeast(0).coerceAtMost(count)
    repeat(allowed) { idx ->
      val angle = rng.nextFloat() * 2f * PI.toFloat()
      val speed = 1.8f + rng.nextFloat() * 6.8f
      val life = 0.22f + rng.nextFloat() * 0.28f
      val shrapnel = idx % 5 == 0
      particles.add(
        Particle(
          x = x,
          y = y,
          vx = FastMath.cos(angle) * speed,
          vy = FastMath.sin(angle) * speed,
          life = life,
          maxLife = life,
          size = if (shrapnel) 0.11f + rng.nextFloat() * 0.10f else 0.08f + rng.nextFloat() * 0.12f,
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
    if (callouts.size >= 8) {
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
    val tier =
      if (activeWeapon != WeaponType.TWIN_PLASMA && weaponTimer > 0f) {
        activeWeapon.hudBadge
      } else {
        when {
          wave >= 4 -> "[MAX]"
          wave >= 2 -> "[MK-II]"
          else -> "[MK-I]"
        }
      }
    return HudSnapshot(
      phase = phase,
      score = score,
      highScore = highScore,
      wave = wave,
      sectorCode = biome.displayName,
      biome = biome,
      lives = lives,
      shieldPercent = shieldPercent,
      weaponLabel = activeWeapon.displayName,
      weaponTier = tier,
      doubleScoreTimeLeft = if (doubleScoreTimer > 0f) kotlin.math.ceil(doubleScoreTimer * 2f) / 2f else 0f,
      weaponTimeLeft = if (weaponTimer > 0f) kotlin.math.ceil(weaponTimer * 2f) / 2f else 0f,
      soundEnabled = soundEnabled,
      isNewHighScore = isNewHighScore,
      showWaveBanner = phase == GamePhase.PLAYING && waveBannerTimer > 0f,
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
