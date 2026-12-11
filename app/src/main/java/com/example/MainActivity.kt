package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.GamePhase
import com.example.game.GameViewModel
import com.example.ui.BottomCyberHud
import com.example.ui.CyberArenaCanvas
import com.example.ui.CyberSettingsOverlay
import com.example.ui.CyberSplashScreen
import com.example.ui.GameOverOverlay
import com.example.ui.PauseOverlay
import com.example.ui.TopCyberHud
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.CyberpedeTheme
import com.example.ui.theme.NeonCyan

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )
    setContent {
      CyberpedeTheme {
        CyberpedeScreen()
      }
    }
  }
}

@Composable
fun CyberpedeScreen(viewModel: GameViewModel = viewModel()) {
  val hud by viewModel.hudState.collectAsStateWithLifecycle()
  val settingsOpen by viewModel.settingsOpen.collectAsStateWithLifecycle()
  val musicState by viewModel.musicState.collectAsStateWithLifecycle()
  val lifecycleOwner = LocalLifecycleOwner.current

  // Auto-pause and sync ambient audio when app goes to background/foreground
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> viewModel.setForegroundActive(true)
        Lifecycle.Event.ON_PAUSE -> {
          viewModel.setForegroundActive(false)
          viewModel.pauseGame()
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  // Smooth 60 FPS frame-paced simulation loop
  LaunchedEffect(Unit) {
    var lastFrameNanos = withFrameNanos { it }
    while (true) {
      withFrameNanos { nowNanos ->
        val dtSec = (nowNanos - lastFrameNanos) / 1_000_000_000f
        lastFrameNanos = nowNanos
        viewModel.stepFrame(dtSec)
      }
    }
  }

  Box(modifier = Modifier.fillMaxSize().background(CyberVoid)) {
    if (hud.phase == GamePhase.START) {
      CyberSplashScreen(
        hud = hud,
        elapsedSec = viewModel.engine.elapsedSec,
        frameTick = viewModel.frameTick,
        onStartClick = { viewModel.startNewGame() },
        onToggleSound = { viewModel.toggleSound() },
        onOpenSettings = { viewModel.openSettings() },
      )
    } else {
      Column(modifier = Modifier.fillMaxSize()) {
        TopCyberHud(
          hud = hud,
          onPauseClick = { viewModel.pauseGame() },
          onOpenSettings = { viewModel.openSettings() },
        )

        Box(modifier = Modifier.weight(1f)) {
          CyberArenaCanvas(
            engine = viewModel.engine,
            frameTick = viewModel.frameTick,
            onDragCells = { dx, dy -> viewModel.onDragMove(dx, dy) },
            modifier = Modifier.fillMaxSize(),
          )

          // Brief wave announcement banner at sector start
          androidx.compose.animation.AnimatedVisibility(
            visible = hud.phase == GamePhase.PLAYING && viewModel.engine.waveBannerTimer > 0f,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp),
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier =
                Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(CyberVoid.copy(alpha = 0.88f))
                  .border(1.2.dp, hud.biome.primaryColor.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                  .padding(horizontal = 18.dp, vertical = 7.dp)
            ) {
              Text(
                text = "WAVE ${hud.wave} // ${hud.biome.displayName}",
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.6.sp),
                color = hud.biome.primaryColor,
              )
              Text(
                text = hud.biome.subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 1.8.sp),
                color = hud.biome.secondaryColor.copy(alpha = 0.9f),
              )
            }
          }
        }

        BottomCyberHud(hud = hud)
      }
    }

    PauseOverlay(
      hud = hud,
      onResume = { viewModel.resumeGame() },
      onRestart = { viewModel.startNewGame() },
      onOpenSettings = { viewModel.openSettings() },
      onAbortToMenu = { viewModel.returnToMenu() },
    )

    GameOverOverlay(
      hud = hud,
      onRestart = { viewModel.startNewGame() },
      onMainMenu = { viewModel.returnToMenu() },
    )

    CyberSettingsOverlay(
      visible = settingsOpen,
      sfxEnabled = hud.soundEnabled,
      musicState = musicState,
      onToggleSfx = { viewModel.toggleSound() },
      onSetSfxVolume = { viewModel.setSfxVolume(it) },
      onSetMusicEnabled = { viewModel.setMusicEnabled(it) },
      onSetMusicVolume = { viewModel.setMusicVolume(it) },
      onSetShuffle = { viewModel.setShuffleMusic(it) },
      onFolderPicked = { viewModel.onMusicFolderPicked(it) },
      onFilesPicked = { viewModel.onMusicFilesPicked(it) },
      onClearCustomMusic = { viewModel.clearCustomMusic() },
      onPrevTrack = { viewModel.previousTrack() },
      onNextTrack = { viewModel.nextTrack() },
      onSelectTrack = { viewModel.playTrackAt(it) },
      onClose = { viewModel.closeSettings() },
    )
  }
}
