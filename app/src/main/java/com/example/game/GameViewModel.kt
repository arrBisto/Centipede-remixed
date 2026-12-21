package com.example.game

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.CustomMusicScanner
import com.example.audio.CyberAudioEngine
import com.example.audio.CyberHaptics
import com.example.data.ScoreRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GameViewModel(application: Application) : AndroidViewModel(application), EngineCallbacks {

  private val appContext = application.applicationContext
  private val scoreRepository = ScoreRepository(appContext)
  private val audioEngine = CyberAudioEngine(appContext)
  private val haptics = CyberHaptics(appContext)

  val engine = CyberpedeEngine(this)

  private val _hudState = MutableStateFlow(HudSnapshot())
  val hudState: StateFlow<HudSnapshot> = _hudState.asStateFlow()

  private val _settingsOpen = MutableStateFlow(false)
  val settingsOpen: StateFlow<Boolean> = _settingsOpen.asStateFlow()

  private val _musicState = MutableStateFlow(MusicUiState())
  val musicState: StateFlow<MusicUiState> = _musicState.asStateFlow()

  private var soundEnabled = true
  private var lastLoadedSourceKey: String? = null

  var frameTick by mutableLongStateOf(0L)
    private set

  init {
    audioEngine.onTrackChanged = { title ->
      _musicState.value = _musicState.value.copy(currentTrackTitle = title)
      publishHud()
    }
    audioEngine.setMenuMode(true)

    viewModelScope.launch {
      scoreRepository.statsFlow.collect { stats ->
        soundEnabled = stats.soundEnabled
        audioEngine.sfxEnabled = stats.soundEnabled
        audioEngine.sfxVolume = stats.sfxVolume
        audioEngine.musicEnabled = stats.musicEnabled
        audioEngine.musicVolume = stats.musicVolume
        audioEngine.shuffleEnabled = stats.shuffleMusic
        haptics.enabled = stats.hapticsEnabled
        engine.syncHighScore(stats.highScore)

        _musicState.value =
          _musicState.value.copy(
            sfxVolume = stats.sfxVolume,
            musicEnabled = stats.musicEnabled,
            musicVolume = stats.musicVolume,
            shuffleEnabled = stats.shuffleMusic,
            hapticsEnabled = stats.hapticsEnabled,
          )

        val sourceKey =
          when {
            stats.musicFolderUri != null -> "folder:${stats.musicFolderUri}"
            stats.customFileUris.isNotEmpty() -> "files:${stats.customFileUris.joinToString("|")}"
            else -> "builtin"
          }
        if (sourceKey != lastLoadedSourceKey) {
          lastLoadedSourceKey = sourceKey
          loadCustomSourceFromStats(stats.musicFolderUri, stats.customFileUris)
        }

        publishHud()
      }
    }
  }

  private fun loadCustomSourceFromStats(folderUriStr: String?, fileUriStrs: List<String>) {
    viewModelScope.launch {
      when {
        folderUriStr != null -> {
          val treeUri = Uri.parse(folderUriStr)
          val label = CustomMusicScanner.extractFolderLabel(treeUri)
          _musicState.value = _musicState.value.copy(isScanning = true, sourceLabel = "Folder: $label")
          val tracks = withContext(Dispatchers.IO) { CustomMusicScanner.scanFolderForAudio(appContext, treeUri) }
          audioEngine.setCustomPlaylist(tracks, startPlaying = true)
          _musicState.value =
            _musicState.value.copy(
              isScanning = false,
              tracks = tracks,
              sourceLabel = if (tracks.isEmpty()) "Folder: $label (No MP3s)" else "Folder: $label",
              currentTrackTitle = audioEngine.currentTrackTitle(),
            )
        }
        fileUriStrs.isNotEmpty() -> {
          _musicState.value = _musicState.value.copy(isScanning = true, sourceLabel = "Selected Tracks")
          val tracks =
            withContext(Dispatchers.IO) {
              fileUriStrs.mapNotNull { str -> CustomMusicScanner.resolveSingleFileTrack(appContext, Uri.parse(str)) }
            }
          audioEngine.setCustomPlaylist(tracks, startPlaying = true)
          _musicState.value =
            _musicState.value.copy(
              isScanning = false,
              tracks = tracks,
              sourceLabel = "Selected MP3s (${tracks.size})",
              currentTrackTitle = audioEngine.currentTrackTitle(),
            )
        }
        else -> {
          audioEngine.setCustomPlaylist(emptyList(), startPlaying = false)
          _musicState.value =
            _musicState.value.copy(
              isScanning = false,
              tracks = emptyList(),
              sourceLabel = "Built-in: Neon Armory",
              currentTrackTitle = audioEngine.currentTrackTitle(),
            )
        }
      }
      publishHud()
    }
  }

  fun stepFrame(dtSec: Float) {
    if (!_settingsOpen.value) {
      engine.step(dtSec)
      frameTick += 1L
      publishHud()
    }
  }

  fun startNewGame() {
    haptics.startImpact()
    audioEngine.playPowerStart()
    audioEngine.setMenuMode(false)
    engine.startNewGame()
    publishHud()
  }

  fun triggerUiTap() = haptics.uiTap()

  fun triggerSplashPulse() = haptics.splashPulse()

  fun setForegroundActive(active: Boolean) {
    audioEngine.setForegroundActive(active)
    if (!active && engine.score > 0) {
      viewModelScope.launch { scoreRepository.recordRunResult(engine.score, engine.wave) }
    }
  }

  fun pauseGame() {
    haptics.uiTap()
    engine.pauseGame()
    publishHud()
  }

  fun resumeGame() {
    haptics.uiTap()
    engine.resumeGame()
    publishHud()
  }

  fun returnToMenu() {
    haptics.uiTap()
    if (engine.score > 0) {
      viewModelScope.launch { scoreRepository.recordRunResult(engine.score, engine.wave) }
    }
    engine.returnToMenu()
    audioEngine.setMenuMode(true)
    publishHud()
  }

  fun openSettings() {
    haptics.uiTap()
    if (engine.phase == GamePhase.PLAYING || engine.phase == GamePhase.WAVE_TRANSITION) {
      engine.pauseGame()
      publishHud()
    }
    _settingsOpen.value = true
  }

  fun closeSettings() {
    haptics.uiTap()
    _settingsOpen.value = false
  }

  fun toggleSound() {
    haptics.uiTap()
    val next = !soundEnabled
    soundEnabled = next
    audioEngine.sfxEnabled = next
    viewModelScope.launch { scoreRepository.setSoundEnabled(next) }
    publishHud()
  }

  fun setSfxVolume(volume: Float) {
    val clamped = volume.coerceIn(0f, 1f)
    audioEngine.sfxVolume = clamped
    _musicState.value = _musicState.value.copy(sfxVolume = clamped)
    viewModelScope.launch { scoreRepository.setSfxVolume(clamped) }
  }

  fun setMusicEnabled(enabled: Boolean) {
    haptics.uiTap()
    audioEngine.musicEnabled = enabled
    _musicState.value = _musicState.value.copy(musicEnabled = enabled)
    viewModelScope.launch { scoreRepository.setMusicEnabled(enabled) }
    publishHud()
  }

  fun setMusicVolume(volume: Float) {
    val clamped = volume.coerceIn(0f, 1f)
    audioEngine.musicVolume = clamped
    _musicState.value = _musicState.value.copy(musicVolume = clamped)
    viewModelScope.launch { scoreRepository.setMusicVolume(clamped) }
  }

  fun setShuffleMusic(shuffle: Boolean) {
    haptics.uiTap()
    audioEngine.shuffleEnabled = shuffle
    _musicState.value = _musicState.value.copy(shuffleEnabled = shuffle)
    viewModelScope.launch { scoreRepository.setShuffleMusic(shuffle) }
  }

  fun setHapticsEnabled(enabled: Boolean) {
    haptics.enabled = enabled
    if (enabled) haptics.uiTap()
    _musicState.value = _musicState.value.copy(hapticsEnabled = enabled)
    viewModelScope.launch { scoreRepository.setHapticsEnabled(enabled) }
  }

  fun onMusicFolderPicked(treeUri: Uri) {
    haptics.uiTap()
    CustomMusicScanner.takePersistableFolderPermission(appContext, treeUri)
    viewModelScope.launch { scoreRepository.setMusicFolderUri(treeUri.toString()) }
  }

  fun onMusicFilesPicked(fileUris: List<Uri>) {
    if (fileUris.isEmpty()) return
    haptics.uiTap()
    fileUris.forEach { CustomMusicScanner.takePersistableFilePermission(appContext, it) }
    viewModelScope.launch { scoreRepository.setCustomFileUris(fileUris.map { it.toString() }) }
  }

  fun clearCustomMusic() {
    haptics.uiTap()
    viewModelScope.launch { scoreRepository.clearCustomMusic() }
  }

  fun nextTrack() {
    haptics.uiTap()
    audioEngine.nextTrack()
  }

  fun previousTrack() {
    haptics.uiTap()
    audioEngine.previousTrack()
  }

  fun playTrackAt(index: Int) {
    haptics.uiTap()
    audioEngine.playTrackAt(index)
  }

  fun onDragMove(dxCells: Float, dyCells: Float) {
    engine.movePlayerByDelta(dxCells, dyCells)
  }

  private fun publishHud() {
    val cur = _hudState.value
    val track = _musicState.value.currentTrackTitle ?: audioEngine.currentTrackTitle()
    val musicOn = _musicState.value.musicEnabled
    val dblLeft = if (engine.doubleScoreTimer > 0f) kotlin.math.ceil(engine.doubleScoreTimer * 2f) / 2f else 0f
    val wepLeft = if (engine.weaponTimer > 0f) kotlin.math.ceil(engine.weaponTimer * 2f) / 2f else 0f
    val banner = engine.phase == GamePhase.PLAYING && engine.waveBannerTimer > 0f
    val wepLabel = engine.activeWeapon.displayName
    val unchanged =
      cur.phase == engine.phase &&
        cur.score == engine.score &&
        cur.highScore == engine.highScore &&
        cur.wave == engine.wave &&
        cur.lives == engine.lives &&
        cur.shieldPercent == engine.shieldPercent &&
        cur.weaponLabel == wepLabel &&
        cur.doubleScoreTimeLeft == dblLeft &&
        cur.weaponTimeLeft == wepLeft &&
        cur.soundEnabled == soundEnabled &&
        cur.musicEnabled == musicOn &&
        cur.nowPlayingTrack == track &&
        cur.isNewHighScore == engine.isNewHighScore &&
        cur.showWaveBanner == banner
    if (unchanged) return

    _hudState.value =
      engine
        .hudSnapshot(soundEnabled)
        .copy(
          musicEnabled = musicOn,
          nowPlayingTrack = track,
        )
  }

  override fun onLaserFired() {
    audioEngine.playLaser()
    haptics.laserTick()
  }

  override fun onMushroomHit() {
    audioEngine.playMushroomHit()
    haptics.mushroomHit()
  }

  override fun onExplosion() {
    audioEngine.playExplosion()
    haptics.explosion()
  }

  override fun onCentipedeSplit() {
    audioEngine.playSplit()
    haptics.centipedeSplit()
  }

  override fun onShieldHit() {
    audioEngine.playShieldHit()
    haptics.shieldHit()
  }

  override fun onWaveClear() {
    audioEngine.playWaveClear()
    haptics.waveClear()
  }

  override fun onFleaSpawn() {
    audioEngine.playFleaDrop()
    haptics.fleaSpawn()
  }

  override fun onGameOver(finalScore: Int, finalWave: Int) {
    haptics.gameOver()
    viewModelScope.launch { scoreRepository.recordRunResult(finalScore, finalWave) }
  }

  override fun onCleared() {
    super.onCleared()
    audioEngine.release()
  }
}
