package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.util.Log
import com.example.R
import java.util.concurrent.Executors
import kotlin.random.Random

class CyberAudioEngine(private val context: Context) {

  companion object {
    private const val TAG = "CyberAudioEngine"
    const val TRACK_VOID_MENU = "THE VOID MENU"
    const val TRACK_NEON_ARMORY = "NEON ARMORY"
  }

  private val soundPool: SoundPool
  private val sfxExecutor =
    Executors.newSingleThreadExecutor { runnable ->
      Thread(runnable, "cyber-sfx").apply { isDaemon = true }
    }
  private val laserId: Int
  private val mushroomHitId: Int
  private val explosionId: Int
  private val splitId: Int
  private val shieldHitId: Int
  private val waveClearId: Int
  private val powerStartId: Int
  private val fleaDropId: Int

  private var menuPlayer: MediaPlayer? = null
  private var gameBuiltInPlayer: MediaPlayer? = null
  private var customPlayer: MediaPlayer? = null

  @Volatile private var menuPrepared: Boolean = false
  @Volatile private var gamePrepared: Boolean = false
  @Volatile private var customPrepared: Boolean = false

  private var customPlaylist: List<MusicTrack> = emptyList()
  private var currentTrackIndex: Int = 0
  private var isForeground: Boolean = true
  private var isMenuMode: Boolean = true

  @Volatile
  var sfxEnabled: Boolean = true

  @Volatile
  var sfxVolume: Float = 0.85f

  @Volatile
  var musicEnabled: Boolean = true
    set(value) {
      field = value
      syncMusicPlayback()
    }

  @Volatile
  var musicVolume: Float = 0.7f
    set(value) {
      field = value.coerceIn(0f, 1f)
      applyVolumes()
    }

  @Volatile
  var shuffleEnabled: Boolean = false

  var onTrackChanged: ((String?) -> Unit)? = null

  @Volatile private var lastLaserMs: Long = 0L
  @Volatile private var lastHitMs: Long = 0L
  @Volatile private var lastExplosionMs: Long = 0L
  @Volatile private var lastSplitMs: Long = 0L

  init {
    val sfxAttrs =
      AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    soundPool = SoundPool.Builder().setMaxStreams(10).setAudioAttributes(sfxAttrs).build()
    laserId = soundPool.load(context, R.raw.sfx_laser, 1)
    mushroomHitId = soundPool.load(context, R.raw.sfx_mushroom_hit, 1)
    explosionId = soundPool.load(context, R.raw.sfx_explosion, 1)
    splitId = soundPool.load(context, R.raw.sfx_split, 1)
    shieldHitId = soundPool.load(context, R.raw.sfx_shield_hit, 1)
    waveClearId = soundPool.load(context, R.raw.sfx_wave_clear, 1)
    powerStartId = soundPool.load(context, R.raw.sfx_power_start, 1)
    fleaDropId = soundPool.load(context, R.raw.sfx_flea_drop, 1)

    prepareBuiltInMenuPlayer()
    prepareBuiltInGamePlayer()
    notifyActiveTrack()
  }

  private fun musicAudioAttributes(): AudioAttributes =
    AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_MEDIA)
      .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
      .build()

  private fun prepareBuiltInMenuPlayer() {
    releaseMenuPlayer()
    menuPlayer =
      createAsyncRawPlayer(
        resId = R.raw.music_void_menu,
        label = TRACK_VOID_MENU,
        onPrepared = { mp ->
          menuPrepared = true
          val vol = musicVolume.coerceIn(0f, 1f)
          mp.setVolume(vol, vol)
          Log.d(TAG, "Prepared $TRACK_VOID_MENU (duration=${mp.duration}ms)")
          syncMusicPlayback()
        },
        onError = {
          menuPrepared = false
          releaseMenuPlayer()
        },
      )
  }

  private fun prepareBuiltInGamePlayer() {
    releaseGamePlayer()
    gameBuiltInPlayer =
      createAsyncRawPlayer(
        resId = R.raw.music_neon_armory,
        label = TRACK_NEON_ARMORY,
        onPrepared = { mp ->
          gamePrepared = true
          val vol = musicVolume.coerceIn(0f, 1f)
          mp.setVolume(vol, vol)
          Log.d(TAG, "Prepared $TRACK_NEON_ARMORY (duration=${mp.duration}ms)")
          syncMusicPlayback()
        },
        onError = {
          gamePrepared = false
          releaseGamePlayer()
        },
      )
  }

  private fun createAsyncRawPlayer(
    resId: Int,
    label: String,
    onPrepared: (MediaPlayer) -> Unit,
    onError: () -> Unit,
  ): MediaPlayer? {
    val player = MediaPlayer()
    return try {
      player.setAudioAttributes(musicAudioAttributes())
      player.isLooping = true
      val afd = context.resources.openRawResourceFd(resId)
      try {
        player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
      } finally {
        afd.close()
      }
      player.setOnPreparedListener { mp ->
        onPrepared(mp)
      }
      player.setOnErrorListener { _, what, extra ->
        Log.e(TAG, "MediaPlayer error for $label: what=$what extra=$extra")
        onError()
        true
      }
      player.prepareAsync()
      player
    } catch (e: Exception) {
      Log.e(TAG, "Failed to initialize MediaPlayer for $label", e)
      try {
        player.release()
      } catch (_: Exception) {
      }
      null
    }
  }

  fun setMenuMode(menu: Boolean) {
    if (isMenuMode == menu) {
      syncMusicPlayback()
      return
    }
    isMenuMode = menu
    if (menu) {
      if (menuPlayer == null) prepareBuiltInMenuPlayer()
      try {
        if (menuPrepared && menuPlayer?.isPlaying == false) {
          menuPlayer?.seekTo(0)
        }
      } catch (_: IllegalStateException) {
      }
    } else if (customPlaylist.isEmpty()) {
      if (gameBuiltInPlayer == null) prepareBuiltInGamePlayer()
      try {
        if (gamePrepared && gameBuiltInPlayer?.isPlaying == false) {
          gameBuiltInPlayer?.seekTo(0)
        }
      } catch (_: IllegalStateException) {
      }
    }
    syncMusicPlayback()
    notifyActiveTrack()
  }

  fun setForegroundActive(active: Boolean) {
    isForeground = active
    if (active) {
      if (menuPlayer == null) prepareBuiltInMenuPlayer()
      if (gameBuiltInPlayer == null) prepareBuiltInGamePlayer()
    }
    syncMusicPlayback()
  }

  fun setCustomPlaylist(tracks: List<MusicTrack>, startPlaying: Boolean = true) {
    val sameList = customPlaylist.map { it.uri } == tracks.map { it.uri }
    if (sameList && customPlayer != null) return

    customPlaylist = tracks
    currentTrackIndex = 0
    releaseCustomPlayer()

    if (tracks.isEmpty()) {
      syncMusicPlayback()
      notifyActiveTrack()
      return
    }

    if (startPlaying) {
      loadAndPlayCustomTrack(0)
    } else {
      notifyActiveTrack()
    }
  }

  fun nextTrack() {
    if (customPlaylist.isEmpty()) return
    currentTrackIndex =
      if (shuffleEnabled && customPlaylist.size > 1) {
        val candidate = Random.nextInt(customPlaylist.size)
        if (candidate == currentTrackIndex) (candidate + 1) % customPlaylist.size else candidate
      } else {
        (currentTrackIndex + 1) % customPlaylist.size
      }
    loadAndPlayCustomTrack(currentTrackIndex)
  }

  fun previousTrack() {
    if (customPlaylist.isEmpty()) return
    currentTrackIndex = (currentTrackIndex - 1 + customPlaylist.size) % customPlaylist.size
    loadAndPlayCustomTrack(currentTrackIndex)
  }

  fun playTrackAt(index: Int) {
    if (index !in customPlaylist.indices) return
    currentTrackIndex = index
    loadAndPlayCustomTrack(index)
  }

  fun currentTrackTitle(): String =
    when {
      isMenuMode -> TRACK_VOID_MENU
      customPlaylist.isNotEmpty() -> customPlaylist.getOrNull(currentTrackIndex)?.title ?: TRACK_NEON_ARMORY
      else -> TRACK_NEON_ARMORY
    }

  private fun notifyActiveTrack() {
    onTrackChanged?.invoke(currentTrackTitle())
  }

  private fun loadAndPlayCustomTrack(index: Int) {
    val track = customPlaylist.getOrNull(index) ?: return
    releaseCustomPlayer()

    val player = MediaPlayer()
    try {
      player.setAudioAttributes(musicAudioAttributes())
      player.setDataSource(context, track.uri)
      player.setOnPreparedListener { mp ->
        customPlayer = mp
        customPrepared = true
        applyVolumes()
        syncMusicPlayback()
        notifyActiveTrack()
      }
      player.setOnCompletionListener {
        nextTrack()
      }
      player.setOnErrorListener { _, what, extra ->
        Log.e(TAG, "Custom track error (${track.title}): what=$what extra=$extra")
        releaseCustomPlayer()
        if (customPlaylist.size > 1) {
          nextTrack()
        } else {
          customPlaylist = emptyList()
          syncMusicPlayback()
          notifyActiveTrack()
        }
        true
      }
      customPlayer = player
      player.prepareAsync()
      notifyActiveTrack()
    } catch (e: Exception) {
      Log.e(TAG, "Failed to load custom track ${track.title}", e)
      try {
        player.release()
      } catch (_: Exception) {
      }
      customPlayer = null
      customPrepared = false
      syncMusicPlayback()
    }
  }

  private fun applyVolumes() {
    val vol = musicVolume.coerceIn(0f, 1f)
    try {
      if (menuPrepared) menuPlayer?.setVolume(vol, vol)
    } catch (_: IllegalStateException) {
    }
    try {
      if (gamePrepared) gameBuiltInPlayer?.setVolume(vol, vol)
    } catch (_: IllegalStateException) {
    }
    try {
      if (customPrepared) customPlayer?.setVolume(vol, vol)
    } catch (_: IllegalStateException) {
    }
  }

  private fun syncMusicPlayback() {
    val shouldPlayMusic = musicEnabled && isForeground
    val useCustom = !isMenuMode && customPlaylist.isNotEmpty() && customPrepared && customPlayer != null

    applyVolumes()

    // Splash / Menu track ("The Void Menu")
    menuPlayer?.let { mp ->
      if (menuPrepared) {
        try {
          if (shouldPlayMusic && isMenuMode) {
            if (!mp.isPlaying) {
              mp.start()
              Log.d(TAG, "Started $TRACK_VOID_MENU")
            }
          } else if (mp.isPlaying) {
            mp.pause()
          }
        } catch (e: IllegalStateException) {
          Log.w(TAG, "Menu playback state error", e)
        }
      }
    }

    // Built-in Gameplay track ("Neon Armory")
    gameBuiltInPlayer?.let { gp ->
      if (gamePrepared) {
        try {
          if (shouldPlayMusic && !isMenuMode && !useCustom) {
            if (!gp.isPlaying) {
              gp.start()
              Log.d(TAG, "Started $TRACK_NEON_ARMORY")
            }
          } else if (gp.isPlaying) {
            gp.pause()
          }
        } catch (e: IllegalStateException) {
          Log.w(TAG, "Game playback state error", e)
        }
      }
    }

    // Custom MP3 override during gameplay
    customPlayer?.let { cp ->
      if (customPrepared) {
        try {
          if (shouldPlayMusic && useCustom) {
            if (!cp.isPlaying) cp.start()
          } else if (cp.isPlaying) {
            cp.pause()
          }
        } catch (e: IllegalStateException) {
          Log.w(TAG, "Custom playback state error", e)
        }
      }
    }
  }

  private fun releaseMenuPlayer() {
    menuPrepared = false
    try {
      menuPlayer?.release()
    } catch (_: Exception) {
    }
    menuPlayer = null
  }

  private fun releaseGamePlayer() {
    gamePrepared = false
    try {
      gameBuiltInPlayer?.release()
    } catch (_: Exception) {
    }
    gameBuiltInPlayer = null
  }

  private fun releaseCustomPlayer() {
    customPrepared = false
    try {
      customPlayer?.release()
    } catch (_: Exception) {
    }
    customPlayer = null
  }

  private fun safePlay(soundId: Int, volume: Float, priority: Int, rate: Float = 1.0f) {
    if (soundId == 0) return
    val v = volume.coerceIn(0f, 1f)
    if (v <= 0.005f) return
    try {
      sfxExecutor.execute {
        try {
          soundPool.play(soundId, v, v, priority, 0, rate)
        } catch (e: Exception) {
          Log.w(TAG, "SoundPool play failed (id=$soundId)", e)
        }
      }
    } catch (_: Exception) {
    }
  }

  fun playLaser() {
    if (!sfxEnabled || sfxVolume <= 0.01f) return
    val now = System.currentTimeMillis()
    if (now - lastLaserMs < 95L) return
    lastLaserMs = now
    safePlay(laserId, 0.28f * sfxVolume, priority = 1, rate = 0.98f + (now % 5) * 0.01f)
  }

  fun playMushroomHit() {
    if (!sfxEnabled || sfxVolume <= 0.01f) return
    val now = System.currentTimeMillis()
    if (now - lastHitMs < 48L) return
    lastHitMs = now
    safePlay(mushroomHitId, 0.45f * sfxVolume, priority = 1, rate = 0.96f + (now % 9) * 0.01f)
  }

  fun playExplosion() {
    if (!sfxEnabled || sfxVolume <= 0.01f) return
    val now = System.currentTimeMillis()
    if (now - lastExplosionMs < 90L) return
    lastExplosionMs = now
    safePlay(explosionId, 0.72f * sfxVolume, priority = 2)
  }

  fun playSplit() {
    if (!sfxEnabled || sfxVolume <= 0.01f) return
    val now = System.currentTimeMillis()
    if (now - lastSplitMs < 100L) return
    lastSplitMs = now
    safePlay(splitId, 0.65f * sfxVolume, priority = 2)
  }

  fun playShieldHit() {
    if (!sfxEnabled || sfxVolume <= 0.01f) return
    safePlay(shieldHitId, 0.85f * sfxVolume, priority = 3)
  }

  fun playWaveClear() {
    if (!sfxEnabled || sfxVolume <= 0.01f) return
    safePlay(waveClearId, 0.78f * sfxVolume, priority = 3)
  }

  fun playPowerStart() {
    if (!sfxEnabled || sfxVolume <= 0.01f) return
    safePlay(powerStartId, 0.82f * sfxVolume, priority = 3)
  }

  fun playFleaDrop() {
    if (!sfxEnabled || sfxVolume <= 0.01f) return
    safePlay(fleaDropId, 0.55f * sfxVolume, priority = 2)
  }

  fun release() {
    releaseCustomPlayer()
    releaseMenuPlayer()
    releaseGamePlayer()
    try {
      sfxExecutor.shutdownNow()
    } catch (_: Exception) {
    }
    soundPool.release()
  }
}
