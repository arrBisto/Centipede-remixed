package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cyberpedeDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "cyberpede_prefs")

data class PersistentStats(
  val highScore: Int = 0,
  val highestWave: Int = 1,
  val soundEnabled: Boolean = true,
  val sfxVolume: Float = 0.85f,
  val musicEnabled: Boolean = true,
  val musicVolume: Float = 0.7f,
  val shuffleMusic: Boolean = false,
  val hapticsEnabled: Boolean = true,
  val musicFolderUri: String? = null,
  val customFileUris: List<String> = emptyList(),
)

class ScoreRepository(private val context: Context) {

  private object Keys {
    val HIGH_SCORE = intPreferencesKey("high_score")
    val HIGHEST_WAVE = intPreferencesKey("highest_wave")
    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    val SFX_VOLUME = floatPreferencesKey("sfx_volume")
    val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
    val MUSIC_VOLUME = floatPreferencesKey("music_volume")
    val SHUFFLE_MUSIC = booleanPreferencesKey("shuffle_music")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    val MUSIC_FOLDER_URI = stringPreferencesKey("music_folder_uri")
    val CUSTOM_FILE_URIS = stringPreferencesKey("custom_file_uris")
  }

  val statsFlow: Flow<PersistentStats> =
    context.cyberpedeDataStore.data.map { prefs ->
      val rawFiles = prefs[Keys.CUSTOM_FILE_URIS].orEmpty()
      val fileList = if (rawFiles.isBlank()) emptyList() else rawFiles.split("\n").filter { it.isNotBlank() }
      PersistentStats(
        highScore = prefs[Keys.HIGH_SCORE] ?: 0,
        highestWave = prefs[Keys.HIGHEST_WAVE] ?: 1,
        soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
        sfxVolume = prefs[Keys.SFX_VOLUME] ?: 0.85f,
        musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
        musicVolume = prefs[Keys.MUSIC_VOLUME] ?: 0.7f,
        shuffleMusic = prefs[Keys.SHUFFLE_MUSIC] ?: false,
        hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
        musicFolderUri = prefs[Keys.MUSIC_FOLDER_URI],
        customFileUris = fileList,
      )
    }

  suspend fun recordRunResult(score: Int, wave: Int) {
    context.cyberpedeDataStore.edit { prefs ->
      val currentBest = prefs[Keys.HIGH_SCORE] ?: 0
      if (score > currentBest) {
        prefs[Keys.HIGH_SCORE] = score
      }
      val currentWave = prefs[Keys.HIGHEST_WAVE] ?: 1
      if (wave > currentWave) {
        prefs[Keys.HIGHEST_WAVE] = wave
      }
    }
  }

  suspend fun setSoundEnabled(enabled: Boolean) {
    context.cyberpedeDataStore.edit { prefs -> prefs[Keys.SOUND_ENABLED] = enabled }
  }

  suspend fun setSfxVolume(volume: Float) {
    context.cyberpedeDataStore.edit { prefs -> prefs[Keys.SFX_VOLUME] = volume.coerceIn(0f, 1f) }
  }

  suspend fun setMusicEnabled(enabled: Boolean) {
    context.cyberpedeDataStore.edit { prefs -> prefs[Keys.MUSIC_ENABLED] = enabled }
  }

  suspend fun setMusicVolume(volume: Float) {
    context.cyberpedeDataStore.edit { prefs -> prefs[Keys.MUSIC_VOLUME] = volume.coerceIn(0f, 1f) }
  }

  suspend fun setShuffleMusic(shuffle: Boolean) {
    context.cyberpedeDataStore.edit { prefs -> prefs[Keys.SHUFFLE_MUSIC] = shuffle }
  }

  suspend fun setHapticsEnabled(enabled: Boolean) {
    context.cyberpedeDataStore.edit { prefs -> prefs[Keys.HAPTICS_ENABLED] = enabled }
  }

  suspend fun setMusicFolderUri(uri: String?) {
    context.cyberpedeDataStore.edit { prefs ->
      if (uri == null) {
        prefs.remove(Keys.MUSIC_FOLDER_URI)
      } else {
        prefs[Keys.MUSIC_FOLDER_URI] = uri
        prefs.remove(Keys.CUSTOM_FILE_URIS)
      }
    }
  }

  suspend fun setCustomFileUris(uris: List<String>) {
    context.cyberpedeDataStore.edit { prefs ->
      if (uris.isEmpty()) {
        prefs.remove(Keys.CUSTOM_FILE_URIS)
      } else {
        prefs[Keys.CUSTOM_FILE_URIS] = uris.joinToString("\n")
        prefs.remove(Keys.MUSIC_FOLDER_URI)
      }
    }
  }

  suspend fun clearCustomMusic() {
    context.cyberpedeDataStore.edit { prefs ->
      prefs.remove(Keys.MUSIC_FOLDER_URI)
      prefs.remove(Keys.CUSTOM_FILE_URIS)
    }
  }
}
