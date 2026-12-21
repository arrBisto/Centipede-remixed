package com.example.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.Executors

class CyberHaptics(context: Context) {

  private val vibrator: Vibrator? =
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }
    } catch (_: Exception) {
      null
    }

  private val executor =
    Executors.newSingleThreadExecutor { runnable ->
      Thread(runnable, "cyber-haptics").apply { isDaemon = true }
    }

  @Volatile
  var enabled: Boolean = true

  @Volatile
  private var lastHitHapticMs = 0L

  @Volatile
  private var lastExplosionHapticMs = 0L

  @Volatile
  private var lastSplitHapticMs = 0L

  fun uiTap() {
    if (!enabled) return
    oneShot(durationMs = 14L, amplitude = 115)
  }

  fun splashPulse() {
    if (!enabled) return
    waveform(
      timings = longArrayOf(0L, 18L, 35L, 28L),
      amplitudes = intArrayOf(0, 95, 0, 150),
    )
  }

  fun startImpact() {
    if (!enabled) return
    waveform(
      timings = longArrayOf(0L, 32L, 28L, 48L, 24L, 70L),
      amplitudes = intArrayOf(0, 160, 0, 215, 0, 255),
    )
  }

  // Disabled during continuous auto-fire to prevent frame-pacing stalls from binder IPC spam.
  fun laserTick() = Unit

  fun mushroomHit() {
    if (!enabled) return
    val now = System.currentTimeMillis()
    if (now - lastHitHapticMs < 110L) return
    lastHitHapticMs = now
    oneShot(durationMs = 14L, amplitude = 105)
  }

  fun explosion() {
    if (!enabled) return
    val now = System.currentTimeMillis()
    if (now - lastExplosionHapticMs < 170L) return
    lastExplosionHapticMs = now
    waveform(
      timings = longArrayOf(0L, 28L, 18L, 36L),
      amplitudes = intArrayOf(0, 215, 0, 140),
    )
  }

  fun centipedeSplit() {
    if (!enabled) return
    val now = System.currentTimeMillis()
    if (now - lastSplitHapticMs < 190L) return
    lastSplitHapticMs = now
    waveform(
      timings = longArrayOf(0L, 22L, 22L, 34L, 18L, 24L),
      amplitudes = intArrayOf(0, 180, 0, 240, 0, 130),
    )
  }

  fun shieldHit() {
    if (!enabled) return
    waveform(
      timings = longArrayOf(0L, 65L, 45L, 85L),
      amplitudes = intArrayOf(0, 245, 0, 255),
    )
  }

  fun fleaSpawn() {
    if (!enabled) return
    waveform(
      timings = longArrayOf(0L, 16L, 40L, 22L),
      amplitudes = intArrayOf(0, 95, 0, 120),
    )
  }

  fun waveClear() {
    if (!enabled) return
    waveform(
      timings = longArrayOf(0L, 28L, 36L, 36L, 36L, 65L),
      amplitudes = intArrayOf(0, 120, 0, 185, 0, 245),
    )
  }

  fun gameOver() {
    if (!enabled) return
    waveform(
      timings = longArrayOf(0L, 110L, 55L, 130L, 65L, 180L),
      amplitudes = intArrayOf(0, 255, 0, 200, 0, 135),
    )
  }

  private fun oneShot(durationMs: Long, amplitude: Int) {
    val vib = vibrator ?: return
    try {
      executor.execute {
        try {
          if (!vib.hasVibrator()) return@execute
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val amp = if (vib.hasAmplitudeControl()) amplitude.coerceIn(1, 255) else VibrationEffect.DEFAULT_AMPLITUDE
            vib.vibrate(VibrationEffect.createOneShot(durationMs, amp))
          } else {
            @Suppress("DEPRECATION")
            vib.vibrate(durationMs)
          }
        } catch (_: Exception) {
        }
      }
    } catch (_: Exception) {
    }
  }

  private fun waveform(timings: LongArray, amplitudes: IntArray) {
    val vib = vibrator ?: return
    try {
      executor.execute {
        try {
          if (!vib.hasVibrator()) return@execute
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (vib.hasAmplitudeControl()) {
              vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
              vib.vibrate(VibrationEffect.createWaveform(timings, -1))
            }
          } else {
            @Suppress("DEPRECATION")
            vib.vibrate(timings, -1)
          }
        } catch (_: Exception) {
        }
      }
    } catch (_: Exception) {
    }
  }
}
