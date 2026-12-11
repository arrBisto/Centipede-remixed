package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.example.R
import kotlin.random.Random

class CyberAudioEngine(private val context: Context) {

  private val soundPool: SoundPool
  private val laserId: Int
  private val mushroomHitId: Int
  private val explosionId: Int
  private val splitId: Int
  private val shieldHitId: Int
  private val waveClearId: Int
  private val powerStartId: Int
  private val fleaDropId: Int

  private var ambientPlayer: MediaPlayer? = null
  private var customPlayer: MediaPlayer? = null

  private var customPlaylist: List<MusicTrack> = emptyList()
  private var currentTrackIndex: Int = 0
  private var isForeground: Boolean = true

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

  private var lastLaserMs: Long = 0L
  private var lastHitMs: Long = 0L

  init {
    val attrs =
      AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    soundPool = SoundPool.Builder().setMaxStreams(12).setAudioAttributes(attrs).build()
    laserId = soundPool.load(context, R.raw.sfx_laser, 1)
    mushroomHitId = soundPool.load(context, R.raw.sfx_mushroom_hit, 1)
    explosionId = soundPool.load(context, R.raw.sfx_explosion, 1)
    splitId = soundPool.load(context, R.raw.sfx_split, 1)
    shieldHitId = soundPool.load(context, R.raw.sfx_shield_hit, 1)
    waveClearId = soundPool.load(context, R.raw.sfx_wave_clear, 1)
    powerStartId = soundPool.load(context, R.raw.sfx_power_start, 1)
    fleaDropId = soundPool.load(context, R.raw.sfx_flea_drop, 1)

    ambientPlayer =
      MediaPlayer.create(context, R.raw.ambient_cyber_rain)?.apply {
        isLooping = true
        setVolume(0.24f * musicVolume, 0.24f * musicVolume)
      }
    syncMusicPlayback()
  }

  fun setForegroundActive(active: Boolean) {
    isForeground = active
    syncMusicPlayback()
  }

  fun setCustomPlaylist(tracks: List<MusicTrack>, startPlaying: Boolean = true) {
    val sameList = customPlaylist.map { it.uri } == tracks.map { it.uri }
    if (sameList && customPlayer != null) return

    customPlaylist = tracks
    currentTrackIndex = 0
    releaseCustomPlayer()

    if (tracks.isEmpty()) {
      onTrackChanged?.invoke(null)
      syncMusicPlayback()
      return
    }

    if (startPlaying) {
      loadAndPlayCustomTrack(0)
    } else {
      onTrackChanged?.invoke(tracks.firstOrNull()?.title)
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

  fun currentTrackTitle(): String? = customPlaylist.getOrNull(currentTrackIndex)?.title

  private fun loadAndPlayCustomTrack(index: Int) {
    val track = customPlaylist.getOrNull(index) ?: return
    releaseCustomPlayer()

    val player = MediaPlayer()
    try {
      player.setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_GAME)
          .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
          .build()
      )
      player.setDataSource(context, track.uri)
      player.setOnPreparedListener { mp ->
        customPlayer = mp
        applyVolumes()
        if (musicEnabled && isForeground) {
          mp.start()
        }
        syncMusicPlayback()
      }
      player.setOnCompletionListener {
        nextTrack()
      }
      player.setOnErrorListener { _, _, _ ->
        releaseCustomPlayer()
        if (customPlaylist.size > 1) {
          nextTrack()
        } else {
          customPlaylist = emptyList()
          onTrackChanged?.invoke(null)
          syncMusicPlayback()
        }
        true
      }
      player.prepareAsync()
      onTrackChanged?.invoke(track.title)
    } catch (_: Exception) {
      try {
        player.release()
      } catch (_: Exception) {
      }
      syncMusicPlayback()
    }
  }

  private fun applyVolumes() {
    val vol = musicVolume.coerceIn(0f, 1f)
    try {
      customPlayer?.setVolume(vol, vol)
      val ambientGain = if (customPlaylist.isNotEmpty() && customPlayer != null) 0.08f else 0.26f
      ambientPlayer?.setVolume(ambientGain * vol, ambientGain * vol)
    } catch (_: IllegalStateException) {
    }
  }

  private fun syncMusicPlayback() {
    applyVolumes()
    val shouldPlayMusic = musicEnabled && isForeground
    val hasCustom = customPlaylist.isNotEmpty() && customPlayer != null

    try {
      if (hasCustom) {
        val cp = customPlayer!!
        if (shouldPlayMusic) {
          if (!cp.isPlaying) cp.start()
        } else {
          if (cp.isPlaying) cp.pause()
        }
        // Keep subtle rain bed underneath if SFX is enabled, or pause if music disabled
        val ap = ambientPlayer
        if (ap != null) {
          if (sfxEnabled && isForeground) {
            if (!ap.isPlaying) ap.start()
          } else {
            if (ap.isPlaying) ap.pause()
          }
        }
      } else {
        val ap = ambientPlayer
        if (ap != null) {
          if ((musicEnabled || sfxEnabled) && isForeground) {
            if (!ap.isPlaying) ap.start()
          } else {
            if (ap.isPlaying) ap.pause()
          }
        }
      }
    } catch (_: IllegalStateException) {
    }
  }

  private fun releaseCustomPlayer() {
    try {
      customPlayer?.stop()
      customPlayer?.release()
    } catch (_: Exception) {
    }
    customPlayer = null
  }

  fun playLaser() {
    if (!sfxEnabled || sfxVolume <= 0.01f) return
    val now = System.currentTimeMillis()
    if (now - lastLaserMs < 90L) return
    lastLaserMs = now
    val v = 0.30f * sfxVolume
    soundPool.play(laserId, v, v, 1, 0, 0.98f + (now % 5) * 0.01f)
  }

  fun playMushroomHit() {
    if (!sfxEnabled || sfxVolume <= 0.01f) return
    val now = System.currentTimeMillis()
    if (now - lastHitMs < 42L) return
    lastHitMs = now
    val v = 0.45f * sfxVolume
    soundPool.play(mushroomHitId, v, v, 1, 0, 0.96f + (now % 9) * 0.01f)
  }

  fun playExplosion() {
    if (!sfxEnabled || sfxVolume <= 0.01f) return
    val v = 0.72f * sfxVolume
    soundPool.play(explosionId, v, v, 2, 0, 1.0f)
  }

  fun playSplit() {
    if (!sfxEnabled || sfxVolume <= 0.01f) return
    val v = 0.65f * sfxVolume
    soundPool.play(splitId, v, v, 2, 0, 1.0f)
  }

  fun playShieldHit() {
    if (!sfxEnabled || sfxVolume <= 0.01f) return
    val v = 0.85f * sfxVolume
    soundPool.play(shieldHitId, v, v, 3, 0, 1.0f)
  }

  fun playWaveClear() {
    if (!sfxEnabled || sfxVolume <= 0.01f) return
    val v = 0.78f * sfxVolume
    soundPool.play(waveClearId, v, v, 3, 0, 1.0f)
  }

  fun playPowerStart() {
    if (!sfxEnabled || sfxVolume <= 0.01f) return
    val v = 0.78f * sfxVolume
    soundPool.play(powerStartId, v, v, 3, 0, 1.0f)
  }

  fun playFleaDrop() {
    if (!sfxEnabled || sfxVolume <= 0.01f) return
    val v = 0.55f * sfxVolume
    soundPool.play(fleaDropId, v, v, 2, 0, 1.0f)
  }

  fun release() {
    releaseCustomPlayer()
    try {
      ambientPlayer?.stop()
      ambientPlayer?.release()
    } catch (_: Exception) {
    }
    ambientPlayer = null
    soundPool.release()
  }
}
