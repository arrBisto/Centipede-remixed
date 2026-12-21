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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

  val frameTickProvider = androidx.compose.runtime.remember(viewModel) { { viewModel.frameTick } }
  val elapsedSecProvider = androidx.compose.runtime.remember(viewModel) { { viewModel.engine.elapsedSec } }
  val onDragCells = androidx.compose.runtime.remember(viewModel) { { dx: Float, dy: Float -> viewModel.onDragMove(dx, dy) } }
  val onPause = androidx.compose.runtime.remember(viewModel) { { viewModel.pauseGame() } }
  val onResume = androidx.compose.runtime.remember(viewModel) { { viewModel.resumeGame() } }
  val onStart = androidx.compose.runtime.remember(viewModel) { { viewModel.startNewGame() } }
  val onReturnMenu = androidx.compose.runtime.remember(viewModel) { { viewModel.returnToMenu() } }
  val onOpenSettings = androidx.compose.runtime.remember(viewModel) { { viewModel.openSettings() } }
  val onCloseSettings = androidx.compose.runtime.remember(viewModel) { { viewModel.closeSettings() } }
  val onToggleSound = androidx.compose.runtime.remember(viewModel) { { viewModel.toggleSound() } }
  val onSplashTap = androidx.compose.runtime.remember(viewModel) { { viewModel.triggerSplashPulse() } }

  Box(modifier = Modifier.fillMaxSize().background(CyberVoid)) {
    if (hud.phase == GamePhase.START) {
      CyberSplashScreen(
        hud = hud,
        elapsedSecProvider = elapsedSecProvider,
        frameTickProvider = frameTickProvider,
        onStartClick = onStart,
        onToggleSound = onToggleSound,
        onOpenSettings = onOpenSettings,
        onSplashTapHaptic = onSplashTap,
      )
    } else {
      Column(modifier = Modifier.fillMaxSize()) {
        TopCyberHud(
          hud = hud,
          onPauseClick = onPause,
          onOpenSettings = onOpenSettings,
        )

        Box(modifier = Modifier.weight(1f)) {
          CyberArenaCanvas(
            engine = viewModel.engine,
            biome = hud.biome,
            frameTickProvider = frameTickProvider,
            onDragCells = onDragCells,
            modifier = Modifier.fillMaxSize(),
          )

          // Industrial metallic frame overlay around the outer edge of the game arena (non-blocking)
          ArenaEdgeFrame(modifier = Modifier.fillMaxSize())

          // Brief wave announcement alert panel framed with ui_panel_alert
          androidx.compose.animation.AnimatedVisibility(
            visible = hud.showWaveBanner,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 22.dp),
          ) {
            Box(
              modifier = Modifier.width(232.dp).aspectRatio(219f / 165f * 1.48f),
              contentAlignment = Alignment.Center,
            ) {
              Image(
                painter = painterResource(R.drawable.ui_panel_alert),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
              )
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 18.dp, bottom = 12.dp, start = 20.dp, end = 20.dp),
              ) {
                Text(
                  text = "WAVE ${hud.wave}",
                  style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Black, letterSpacing = 1.8.sp),
                  color = hud.biome.primaryColor,
                  textAlign = TextAlign.Center,
                )
                Text(
                  text = hud.biome.displayName,
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold),
                  color = hud.biome.secondaryColor,
                  textAlign = TextAlign.Center,
                  maxLines = 1,
                )
              }
            }
          }
        }

        BottomCyberHud(hud = hud)
      }
    }

    PauseOverlay(
      hud = hud,
      onResume = onResume,
      onRestart = onStart,
      onOpenSettings = onOpenSettings,
      onAbortToMenu = onReturnMenu,
    )

    GameOverOverlay(
      hud = hud,
      onRestart = onStart,
      onMainMenu = onReturnMenu,
    )

    CyberSettingsOverlay(
      visible = settingsOpen,
      sfxEnabled = hud.soundEnabled,
      musicState = musicState,
      onToggleSfx = onToggleSound,
      onSetSfxVolume = viewModel::setSfxVolume,
      onSetMusicEnabled = viewModel::setMusicEnabled,
      onSetMusicVolume = viewModel::setMusicVolume,
      onSetShuffle = viewModel::setShuffleMusic,
      onSetHapticsEnabled = viewModel::setHapticsEnabled,
      onFolderPicked = viewModel::onMusicFolderPicked,
      onFilesPicked = viewModel::onMusicFilesPicked,
      onClearCustomMusic = viewModel::clearCustomMusic,
      onPrevTrack = viewModel::previousTrack,
      onNextTrack = viewModel::nextTrack,
      onSelectTrack = viewModel::playTrackAt,
      onClose = onCloseSettings,
    )
  }
}

@Composable
private fun ArenaEdgeFrame(modifier: Modifier = Modifier) {
  Box(modifier = modifier) {
    // Left vertical industrial rail
    Image(
      painter = painterResource(R.drawable.ui_rail_vertical),
      contentDescription = null,
      contentScale = ContentScale.FillBounds,
      modifier =
        Modifier
          .align(Alignment.CenterStart)
          .fillMaxHeight()
          .width(12.dp)
          .padding(vertical = 22.dp),
    )
    // Right vertical industrial rail (mirrored)
    Image(
      painter = painterResource(R.drawable.ui_rail_vertical),
      contentDescription = null,
      contentScale = ContentScale.FillBounds,
      modifier =
        Modifier
          .align(Alignment.CenterEnd)
          .fillMaxHeight()
          .width(12.dp)
          .padding(vertical = 22.dp)
          .graphicsLayer { scaleX = -1f },
    )
    // Top horizontal hazard rail
    Row(
      modifier =
        Modifier
          .align(Alignment.TopCenter)
          .fillMaxWidth()
          .height(10.dp)
          .padding(horizontal = 24.dp),
    ) {
      Image(
        painter = painterResource(R.drawable.ui_rail_hazard_top),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      Image(
        painter = painterResource(R.drawable.ui_rail_hazard_top),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier.weight(1f).fillMaxHeight().graphicsLayer { scaleX = -1f },
      )
    }
    // Bottom horizontal hazard rail
    Row(
      modifier =
        Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .height(10.dp)
          .padding(horizontal = 24.dp),
    ) {
      Image(
        painter = painterResource(R.drawable.ui_rail_hazard_top),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier.weight(1f).fillMaxHeight().graphicsLayer { scaleY = -1f },
      )
      Image(
        painter = painterResource(R.drawable.ui_rail_hazard_top),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier.weight(1f).fillMaxHeight().graphicsLayer { scaleX = -1f; scaleY = -1f },
      )
    }
    // 4 industrial riveted corner brackets (green left / red right LEDs)
    val cornerSize = 36.dp
    Image(
      painter = painterResource(R.drawable.ui_corner_tl),
      contentDescription = null,
      contentScale = ContentScale.Fit,
      modifier = Modifier.align(Alignment.TopStart).size(cornerSize),
    )
    Image(
      painter = painterResource(R.drawable.ui_corner_tr),
      contentDescription = null,
      contentScale = ContentScale.Fit,
      modifier = Modifier.align(Alignment.TopEnd).size(cornerSize),
    )
    Image(
      painter = painterResource(R.drawable.ui_corner_bl),
      contentDescription = null,
      contentScale = ContentScale.Fit,
      modifier = Modifier.align(Alignment.BottomStart).size(cornerSize),
    )
    Image(
      painter = painterResource(R.drawable.ui_corner_br),
      contentDescription = null,
      contentScale = ContentScale.Fit,
      modifier = Modifier.align(Alignment.BottomEnd).size(cornerSize),
    )
  }
}
