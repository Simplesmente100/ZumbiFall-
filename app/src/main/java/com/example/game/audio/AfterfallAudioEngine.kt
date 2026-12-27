package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Zero-asset procedural sound & haptic engine using AudioTrack PCM synthesis:
 * - Geiger counter radiation clicks (frequency proportional to ambient rad rate)
 * - Footstep / harvest / melee impact thuds
 * - UI craft / build / trade confirmation chimes
 * - Optional tactile vibration feedback
 */
class AfterfallAudioEngine(context: Context) {
    private val sampleRate = 22050
    private val rng = Random(42)
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    @Volatile var audioEnabled: Boolean = true
    @Volatile var hapticsEnabled: Boolean = true

    private var geigerAccumSec = 0f

    fun tickGeiger(radRate: Float, dt: Float) {
        if (!audioEnabled || radRate < 0.25f) return
        geigerAccumSec += dt
        val interval = (1.15f / (radRate * 0.85f)).coerceIn(0.08f, 1.4f)
        if (geigerAccumSec >= interval) {
            geigerAccumSec = 0f
            playClick(durationMs = 10, freqHz = 1800f + rng.nextFloat() * 900f, gain = 0.22f)
        }
    }

    fun playHarvestHit() {
        if (audioEnabled) playToneBurst(durationMs = 65, startFreq = 180f, endFreq = 75f, gain = 0.35f)
        vibrate(25L, 90)
    }

    fun playMeleeHit() {
        if (audioEnabled) playToneBurst(durationMs = 90, startFreq = 260f, endFreq = 60f, gain = 0.45f)
        vibrate(45L, 160)
    }

    fun playPlayerHurt() {
        if (audioEnabled) playToneBurst(durationMs = 140, startFreq = 150f, endFreq = 52f, gain = 0.5f)
        vibrate(90L, 220)
    }

    fun playCraftSuccess() {
        if (audioEnabled) playToneBurst(durationMs = 120, startFreq = 520f, endFreq = 860f, gain = 0.26f)
        vibrate(30L, 80)
    }

    fun playBuildPlaced() {
        if (audioEnabled) playToneBurst(durationMs = 110, startFreq = 140f, endFreq = 220f, gain = 0.38f)
        vibrate(40L, 130)
    }

    fun playSaveConfirm() {
        if (audioEnabled) playToneBurst(durationMs = 95, startFreq = 440f, endFreq = 660f, gain = 0.2f)
    }

    private fun vibrate(ms: Long, amplitude: Int) {
        if (!hapticsEnabled) return
        runCatching {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        }
    }

    private fun playClick(durationMs: Int, freqHz: Float, gain: Float) {
        playToneBurst(durationMs, freqHz, freqHz * 0.7f, gain)
    }

    private fun playToneBurst(durationMs: Int, startFreq: Float, endFreq: Float, gain: Float) {
        val count = (sampleRate * durationMs) / 1000
        if (count <= 0) return
        Thread {
            runCatching {
                val pcm = ShortArray(count)
                var phase = 0.0
                for (i in 0 until count) {
                    val t = i.toFloat() / count.toFloat()
                    val freq = startFreq + (endFreq - startFreq) * t
                    phase += (2.0 * PI * freq) / sampleRate
                    val env = (1f - t) * (1f - t)
                    val noise = (rng.nextFloat() * 2f - 1f) * 0.14f
                    val sample = (sin(phase).toFloat() * 0.86f + noise) * env * gain
                    pcm[i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
                }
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(durationMs.toLong() + 40L)
                track.stop()
                track.release()
            }
        }.start()
    }
}
