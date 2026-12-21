package com.example

import com.example.game.CentipedeChain
import com.example.game.CentipedeSegment
import com.example.game.CyberpedeEngine
import com.example.game.EngineCallbacks
import com.example.game.GameConfig
import com.example.game.GamePhase
import com.example.game.GridCell
import com.example.game.Mushroom
import com.example.game.MushroomVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CyberpedeEngineTest {

  private fun createEngine(onSplit: () -> Unit = {}): CyberpedeEngine =
    CyberpedeEngine(
      object : EngineCallbacks {
        override fun onLaserFired() {}
        override fun onMushroomHit() {}
        override fun onExplosion() {}
        override fun onCentipedeSplit() = onSplit()
        override fun onShieldHit() {}
        override fun onWaveClear() {}
        override fun onFleaSpawn() {}
        override fun onGameOver(finalScore: Int, finalWave: Int) {}
      }
    )

  @Test
  fun startNewGame_initializesGridMushroomsAndCentipede() {
    val engine = createEngine()
    engine.startNewGame()

    assertEquals(GamePhase.PLAYING, engine.phase)
    assertEquals(GameConfig.INITIAL_LIVES, engine.lives)
    assertEquals(100, engine.shieldPercent)
    assertTrue(engine.mushrooms.isNotEmpty())
    assertTrue(engine.chains.isNotEmpty())
    assertTrue(engine.chains.first().segments.size in 10..12)
    assertTrue(engine.chains.first().segments.first().isHead)
  }

  @Test
  fun touchDrag_clampsPlayerInsideLowerZone() {
    val engine = createEngine()
    engine.startNewGame()

    engine.movePlayerByDelta(-100f, -100f)
    assertEquals(GameConfig.PLAYER_MIN_X, engine.playerX, 0.001f)
    assertEquals(GameConfig.PLAYER_MIN_Y, engine.playerY, 0.001f)

    engine.movePlayerByDelta(100f, 100f)
    assertEquals(GameConfig.PLAYER_MAX_X, engine.playerX, 0.001f)
    assertEquals(GameConfig.PLAYER_MAX_Y, engine.playerY, 0.001f)
  }

  @Test
  fun mushroom_takesFourHitsToDestroy() {
    val engine = createEngine()
    engine.startNewGame()
    engine.mushrooms.clear()
    engine.chains.clear()

    // Keep an active centipede off to the left so wave transition does not trigger
    engine.chains.add(
      CentipedeChain(
        id = 900,
        segments =
          mutableListOf(
            CentipedeSegment(
              id = 901,
              col = 0,
              row = 0,
              prevCol = 0,
              prevRow = 0,
              dirX = 1,
              dirY = 1,
              isHead = true,
              visualX = 0f,
              visualY = 0f,
              angleDeg = -90f,
            )
          ),
        speedCellsPerSec = 0.05f,
      )
    )

    val targetCell = GridCell(7, 12)
    engine.mushrooms[targetCell] = Mushroom(7, 12, MushroomVariant.CYAN, hp = 4)

    // Align ship directly under column 7 (twin cannons fire at playerX +- 0.23)
    engine.movePlayerByDelta(7.5f - engine.playerX, 0f)
    repeat(90) {
      engine.step(0.016f)
    }

    assertFalse(engine.mushrooms.containsKey(targetCell))
    assertTrue(engine.score >= 30)
  }

  @Test
  fun centipede_splittingCreatesTwoIndependentChainsAndMushroom() {
    var splitTriggered = false
    val engine = createEngine(onSplit = { splitTriggered = true })
    engine.startNewGame()
    engine.mushrooms.clear()
    engine.chains.clear()

    val segments =
      (0 until 6).map { i ->
        val col = 10 - i
        CentipedeSegment(
          id = 100 + i,
          col = col,
          row = 12,
          prevCol = col - 1,
          prevRow = 12,
          dirX = 1,
          dirY = 1,
          isHead = (i == 0),
          visualX = col.toFloat(),
          visualY = 12f,
          angleDeg = -90f,
        )
      }.toMutableList()

    engine.chains.add(
      CentipedeChain(
        id = 50,
        segments = segments,
        speedCellsPerSec = 0.01f,
      )
    )

    // Position ship right under middle segment (col 7, x ~ 7.5)
    engine.movePlayerByDelta(7.5f - engine.playerX, 0f)
    repeat(30) {
      engine.step(0.016f)
    }

    assertTrue(splitTriggered)
    assertTrue(engine.chains.size >= 2)
    assertTrue(engine.chains.all { it.segments.first().isHead })
    assertTrue(engine.mushrooms.isNotEmpty())
  }

  @Test
  fun biomeTheme_rotatesAcrossWaves() {
    assertEquals(com.example.game.SectorBiome.CYBER_GRID, com.example.game.SectorBiome.forWave(1))
    assertEquals(com.example.game.SectorBiome.TOXIC_FOUNDRY, com.example.game.SectorBiome.forWave(2))
    assertEquals(com.example.game.SectorBiome.NEON_VAULT, com.example.game.SectorBiome.forWave(3))
    assertEquals(com.example.game.SectorBiome.REACTOR_CORE, com.example.game.SectorBiome.forWave(4))
    assertEquals(com.example.game.SectorBiome.CYBER_GRID, com.example.game.SectorBiome.forWave(5))
  }

  @Test
  fun weaponCrate_grantsSpecialWeaponForFiveSeconds() {
    val engine = createEngine()
    engine.startNewGame()
    engine.mushrooms.clear()
    engine.chains.clear()
    engine.chains.add(
      CentipedeChain(
        id = 905,
        segments =
          mutableListOf(
            CentipedeSegment(
              id = 906,
              col = 0,
              row = 0,
              prevCol = 0,
              prevRow = 0,
              dirX = 1,
              dirY = 1,
              isHead = true,
              visualX = 0f,
              visualY = 0f,
              angleDeg = -90f,
            )
          ),
        speedCellsPerSec = 0.01f,
      )
    )

    engine.droppedCrates.add(
      com.example.game.DroppedCrate(
        id = 999,
        type = com.example.game.CrateType.WEAPON,
        x = engine.playerX,
        y = engine.playerY - 3.0f,
      )
    )

    repeat(20) { engine.step(0.02f) }
    assertTrue(engine.activeWeapon != com.example.game.WeaponType.TWIN_PLASMA)
    assertTrue(engine.weaponTimer in 3.5f..GameConfig.WEAPON_CRATE_DURATION_SEC)

    // Advance past 5.0 seconds total to confirm revert to TWIN_PLASMA
    repeat(130) { engine.step(0.04f) }
    assertEquals(com.example.game.WeaponType.TWIN_PLASMA, engine.activeWeapon)
    assertEquals(0f, engine.weaponTimer, 0.001f)
  }

  @Test
  fun allWeaponCrates_stressRunEnforcesCapsAndHandlesNonFiniteInputs() {
    val engine = createEngine()
    engine.startNewGame()

    val seenWeapons = mutableSetOf<com.example.game.WeaponType>()
    repeat(12) { idx ->
      engine.droppedCrates.add(
        com.example.game.DroppedCrate(
          id = 1200 + idx,
          type = com.example.game.CrateType.WEAPON,
          x = engine.playerX,
          y = engine.playerY - 2.2f,
        )
      )
      // Mix in non-finite inputs to verify engine never propagates NaN/Infinity
      engine.movePlayerByDelta(Float.NaN, Float.POSITIVE_INFINITY)
      engine.step(Float.NaN)
      repeat(24) {
        engine.step(0.016f)
        assertTrue(engine.particles.size <= 64)
        assertTrue(engine.shockwaves.size <= 6)
        assertTrue(engine.scorches.size <= 8)
        assertTrue(engine.vfxEffects.size <= 6)
        assertTrue(engine.chainArcs.size <= 4)
        assertTrue(engine.callouts.size <= 24)
        assertTrue(engine.playerX.isFinite() && engine.playerY.isFinite())
      }
      if (engine.activeWeapon != com.example.game.WeaponType.TWIN_PLASMA) {
        seenWeapons.add(engine.activeWeapon)
      }
      // Keep wave alive for further weapon cycling
      if (engine.phase == GamePhase.GAME_OVER) {
        engine.startNewGame()
      }
    }

    assertEquals(setOf(com.example.game.WeaponType.THUNDER_ARC), seenWeapons)
  }
}
