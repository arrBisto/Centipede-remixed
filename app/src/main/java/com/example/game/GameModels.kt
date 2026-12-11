package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PlasmaAmber
import com.example.ui.theme.ToxicGreen

object GameConfig {
  const val GRID_COLS = 15
  const val GRID_ROWS = 22
  const val PLAYER_ZONE_START_ROW = 17
  const val PLAYER_MIN_X = 0.75f
  const val PLAYER_MAX_X = GRID_COLS - 0.75f
  const val PLAYER_MIN_Y = 17.5f
  const val PLAYER_MAX_Y = GRID_ROWS - 0.85f
  const val INITIAL_LIVES = 3
  const val MAX_LIVES = 4
  const val EXTRA_LIFE_STEP = 15000
}

enum class GamePhase {
  START,
  PLAYING,
  PAUSED,
  WAVE_TRANSITION,
  GAME_OVER,
}

enum class SectorBiome(
  val displayName: String,
  val subtitle: String,
  val primaryColor: Color,
  val secondaryColor: Color,
  val rainColor: Color,
  val zoneColor: Color,
) {
  CYBER_GRID(
    displayName = "CYBER-GRID",
    subtitle = "WET STEEL SECTOR",
    primaryColor = NeonCyan,
    secondaryColor = NeonMagenta,
    rainColor = NeonCyan,
    zoneColor = PlasmaAmber,
  ),
  TOXIC_FOUNDRY(
    displayName = "TOXIC FOUNDRY",
    subtitle = "ACID COOLANT BAY",
    primaryColor = ToxicGreen,
    secondaryColor = PlasmaAmber,
    rainColor = ToxicGreen,
    zoneColor = ToxicGreen,
  ),
  NEON_VAULT(
    displayName = "SYNTH-VAULT",
    subtitle = "HEX MAINFRAME CORE",
    primaryColor = NeonPurple,
    secondaryColor = NeonCyan,
    rainColor = NeonPurple,
    zoneColor = NeonCyan,
  ),
  REACTOR_CORE(
    displayName = "REACTOR CORE",
    subtitle = "THERMAL BLAST DECK",
    primaryColor = PlasmaAmber,
    secondaryColor = AlertCrimson,
    rainColor = PlasmaAmber,
    zoneColor = AlertCrimson,
  );

  companion object {
    fun forWave(wave: Int): SectorBiome {
      val list = entries
      return list[((wave - 1).coerceAtLeast(0)) % list.size]
    }
  }
}

enum class MushroomVariant {
  CYAN,
  GREEN,
  PURPLE,
}

data class GridCell(val col: Int, val row: Int)

data class Mushroom(
  val col: Int,
  val row: Int,
  val variant: MushroomVariant,
  var hp: Int = 4,
  var hitFlash: Float = 0f,
)

data class CentipedeSegment(
  val id: Int,
  var col: Int,
  var row: Int,
  var prevCol: Int,
  var prevRow: Int,
  var dirX: Int,
  var dirY: Int,
  var isHead: Boolean,
  var visualX: Float,
  var visualY: Float,
  var angleDeg: Float,
  var hitFlash: Float = 0f,
)

data class CentipedeChain(
  val id: Int,
  val segments: MutableList<CentipedeSegment>,
  var speedCellsPerSec: Float,
  var stepProgress: Float = 0f,
)

data class PlasmaBolt(
  val id: Int,
  var x: Float,
  var y: Float,
  val prevY: Float,
  val isLeftCannon: Boolean,
)

data class CyberSpider(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  var hp: Int = 2,
  var hitFlash: Float = 0f,
  var legPhase: Float = 0f,
  var dirChangeTimer: Float = 0.7f,
)

data class CyberFlea(
  val col: Int,
  var y: Float,
  var vy: Float,
  var hp: Int = 2,
  var hitFlash: Float = 0f,
  var lastSpawnedRow: Int = -1,
)

data class Particle(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  var life: Float,
  val maxLife: Float,
  val size: Float,
  val color: Color,
  val isSpark: Boolean = true,
  var rotationDeg: Float = 0f,
  val rotSpeed: Float = 0f,
  val isShrapnel: Boolean = false,
)

data class FloatingCallout(
  val text: String,
  var x: Float,
  var y: Float,
  var life: Float,
  val maxLife: Float,
  val color: Color,
)

data class RainStreak(
  var x: Float,
  var y: Float,
  val speed: Float,
  val length: Float,
  val alpha: Float,
)

data class ShockwaveRing(
  val x: Float,
  val y: Float,
  var life: Float,
  val maxLife: Float,
  val maxRadius: Float,
  val color: Color,
)

data class FloorScorch(
  val x: Float,
  val y: Float,
  var life: Float,
  val maxLife: Float,
  val radius: Float,
)

data class FloorGrate(val col: Int, val row: Int, val isVent: Boolean)

data class HudSnapshot(
  val phase: GamePhase = GamePhase.START,
  val score: Int = 0,
  val highScore: Int = 0,
  val wave: Int = 1,
  val sectorCode: String = "CYBER-GRID 01",
  val biome: SectorBiome = SectorBiome.CYBER_GRID,
  val lives: Int = GameConfig.INITIAL_LIVES,
  val shieldPercent: Int = 100,
  val weaponLabel: String = "PLASMA TWIN-CANNONS",
  val weaponTier: String = "MK-I",
  val soundEnabled: Boolean = true,
  val musicEnabled: Boolean = true,
  val nowPlayingTrack: String? = null,
  val isNewHighScore: Boolean = false,
)

data class MusicUiState(
  val sfxVolume: Float = 0.85f,
  val musicEnabled: Boolean = true,
  val musicVolume: Float = 0.7f,
  val shuffleEnabled: Boolean = false,
  val sourceLabel: String = "Built-in Cyber Rain",
  val tracks: List<com.example.audio.MusicTrack> = emptyList(),
  val currentTrackTitle: String? = null,
  val isScanning: Boolean = false,
)
