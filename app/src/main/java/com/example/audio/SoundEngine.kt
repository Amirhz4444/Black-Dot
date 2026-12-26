package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural sound synthesizer for BLACK DOT.
 * Generates crisp, subtle minimalist audio buffers once at initialization so the APK
 * ships zero external audio files and gameplay produces zero per-frame allocations.
 */
class SoundEngine {

    private val sampleRate = 22050
    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    var isMuted: Boolean = false

    private val shootPcm: ShortArray by lazy { synthesizeShoot() }
    private val collisionPcm: ShortArray by lazy { synthesizeCollision() }
    private val successPcm: ShortArray by lazy { synthesizeSuccess() }
    private val hitPcmLow: ShortArray by lazy { synthesizeHit(520.0) }
    private val hitPcmMid: ShortArray by lazy { synthesizeHit(620.0) }
    private val hitPcmHigh: ShortArray by lazy { synthesizeHit(740.0) }

    fun playShoot() {
        if (isMuted) return
        playAsync(shootPcm, volume = 0.28f)
    }

    fun playHit(progressFraction: Float) {
        if (isMuted) return
        val pcm = when {
            progressFraction < 0.35f -> hitPcmLow
            progressFraction < 0.72f -> hitPcmMid
            else -> hitPcmHigh
        }
        playAsync(pcm, volume = 0.34f)
    }

    fun playCollision() {
        if (isMuted) return
        playAsync(collisionPcm, volume = 0.45f)
    }

    fun playSuccess() {
        if (isMuted) return
        playAsync(successPcm, volume = 0.36f)
    }

    private fun playAsync(pcm: ShortArray, volume: Float) {
        try {
            executor.execute {
                var track: AudioTrack? = null
                try {
                    val byteCount = pcm.size * 2
                    track = AudioTrack.Builder()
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
                        .setBufferSizeInBytes(byteCount)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    track.setVolume(volume)
                    track.write(pcm, 0, pcm.size)
                    track.play()
                    val durationMs = ((pcm.size * 1000L) / sampleRate) + 40L
                    Thread.sleep(durationMs)
                } catch (_: Throwable) {
                    // Fail silently on headless / restricted audio environments
                } finally {
                    try {
                        track?.stop()
                    } catch (_: Throwable) {
                    }
                    try {
                        track?.release()
                    } catch (_: Throwable) {
                    }
                }
            }
        } catch (_: Throwable) {
            // Executor already shut down
        }
    }

    fun release() {
        executor.shutdownNow()
    }

    private fun synthesizeShoot(): ShortArray {
        val count = (sampleRate * 0.048).toInt()
        val out = ShortArray(count)
        val rng = Random(7)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 88.0)
            val freq = 980.0 - t * 6500.0
            val tone = sin(2.0 * PI * freq * t)
            val click = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 220.0) * 0.28
            val sample = (tone * 0.72 + click) * env
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.65).toInt().toShort()
        }
        return out
    }

    private fun synthesizeHit(baseFreq: Double): ShortArray {
        val count = (sampleRate * 0.095).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 42.0)
            val attack = (t / 0.004).coerceAtMost(1.0)
            val fundamental = sin(2.0 * PI * baseFreq * t)
            val overtone = sin(2.0 * PI * baseFreq * 2.02 * t) * 0.22 * exp(-t * 68.0)
            val sample = (fundamental * 0.8 + overtone) * env * attack
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.75).toInt().toShort()
        }
        return out
    }

    private fun synthesizeCollision(): ShortArray {
        val count = (sampleRate * 0.22).toInt()
        val out = ShortArray(count)
        val rng = Random(99)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 16.0)
            val dropFreq = 165.0 * exp(-t * 7.5) + 46.0
            val thud = sin(2.0 * PI * dropFreq * t)
            val crunch = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 45.0) * 0.35
            val sample = (thud * 0.85 + crunch) * env
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.85).toInt().toShort()
        }
        return out
    }

    private fun synthesizeSuccess(): ShortArray {
        val count = (sampleRate * 0.34).toInt()
        val out = ShortArray(count)
        val note1 = 523.25 // C5
        val note2 = 783.99 // G5
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            if (t < 0.22) {
                val env1 = exp(-t * 16.0) * (t / 0.005).coerceAtMost(1.0)
                sample += sin(2.0 * PI * note1 * t) * env1 * 0.6
            }
            if (t >= 0.085) {
                val t2 = t - 0.085
                val env2 = exp(-t2 * 11.0) * (t2 / 0.005).coerceAtMost(1.0)
                sample += sin(2.0 * PI * note2 * t2) * env2 * 0.72
            }
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.72).toInt().toShort()
        }
        return out
    }
}
