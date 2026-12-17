package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEffectsManager(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var hapticsEnabled: Boolean = true

    fun playDiceRoll() {
        triggerHaptic(35L)
        if (!soundEnabled) return
        scope.launch {
            playToneSequence(
                listOf(280.0 to 45, 360.0 to 45, 440.0 to 45, 520.0 to 70),
                volume = 0.25
            )
        }
    }

    fun playTokenHop() {
        triggerHaptic(18L)
        if (!soundEnabled) return
        scope.launch {
            playToneSequence(listOf(580.0 to 55, 740.0 to 50), volume = 0.22)
        }
    }

    fun playCapture() {
        triggerHaptic(75L)
        if (!soundEnabled) return
        scope.launch {
            playToneSequence(
                listOf(660.0 to 70, 520.0 to 70, 880.0 to 130),
                volume = 0.35
            )
        }
    }

    fun playVictory() {
        triggerHaptic(120L)
        if (!soundEnabled) return
        scope.launch {
            playToneSequence(
                listOf(523.25 to 95, 659.25 to 95, 783.99 to 95, 1046.50 to 260),
                volume = 0.35
            )
        }
    }

    fun playButtonTap() {
        triggerHaptic(12L)
        if (!soundEnabled) return
        scope.launch {
            playToneSequence(listOf(640.0 to 30), volume = 0.14)
        }
    }

    private fun triggerHaptic(durationMs: Long) {
        if (!hapticsEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(
                        VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(durationMs)
                }
            }
        } catch (_: Exception) {
            // Safe fallback on emulators or devices without vibrator hardware
        }
    }

    private fun playToneSequence(notes: List<Pair<Double, Int>>, volume: Double) {
        val sampleRate = 22050
        val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
        if (totalSamples <= 0) return
        val buffer = ShortArray(totalSamples)
        var offset = 0
        for ((freq, durationMs) in notes) {
            val count = (sampleRate * durationMs) / 1000
            for (i in 0 until count) {
                if (offset + i >= buffer.size) break
                val t = i.toDouble() / sampleRate
                val env = exp(-4.5 * i.toDouble() / count.coerceAtLeast(1))
                val sample = sin(2.0 * PI * freq * t) * env * volume
                buffer[offset + i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            offset += count
        }

        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(buffer, 0, buffer.size)
            track.play()
            Thread.sleep((notes.sumOf { it.second } + 40).toLong())
            track.stop()
            track.release()
        } catch (_: Exception) {
            // Ignore audio hardware limitations in headless environments
        }
    }
}
