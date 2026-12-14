package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SoundEffectsManager {
    @Volatile
    var enabled: Boolean = true

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "SK-SoundFX").apply { isDaemon = true }
    }

    private const val SAMPLE_RATE = 22050

    fun playDiamondChime() {
        playSequence(
            listOf(
                ToneSpec(987.77, 85, 0.24),   // B5
                ToneSpec(1244.51, 85, 0.25),  // D#6
                ToneSpec(1479.98, 95, 0.26),  // F#6
                ToneSpec(1975.53, 220, 0.28)  // B6
            ),
            harmonic = true
        )
    }

    fun playCoinChime() {
        playSequence(
            listOf(
                ToneSpec(1318.51, 70, 0.25),  // E6
                ToneSpec(1975.53, 180, 0.26)  // B6
            ),
            harmonic = true
        )
    }

    fun playVictoryFanfare() {
        playSequence(
            listOf(
                ToneSpec(523.25, 100, 0.25),  // C5
                ToneSpec(659.25, 100, 0.25),  // E5
                ToneSpec(783.99, 110, 0.27),  // G5
                ToneSpec(1046.50, 320, 0.30)  // C6
            ),
            harmonic = true
        )
    }

    fun playTournamentAlert() {
        playSequence(
            listOf(
                ToneSpec(880.0, 110, 0.28),
                ToneSpec(0.0, 45, 0.0),
                ToneSpec(880.0, 110, 0.28),
                ToneSpec(1174.66, 260, 0.30)
            ),
            harmonic = false
        )
    }

    fun playSuccess() {
        playSequence(
            listOf(
                ToneSpec(783.99, 80, 0.22),
                ToneSpec(1046.50, 150, 0.24)
            ),
            harmonic = true
        )
    }

    fun playError() {
        playSequence(
            listOf(
                ToneSpec(329.63, 110, 0.22),
                ToneSpec(261.63, 170, 0.22)
            ),
            harmonic = false
        )
    }

    fun playClick() {
        playSequence(
            listOf(
                ToneSpec(920.0, 26, 0.12)
            ),
            harmonic = false
        )
    }

    private data class ToneSpec(val freqHz: Double, val durationMs: Int, val volume: Double)

    private fun playSequence(tones: List<ToneSpec>, harmonic: Boolean) {
        if (!enabled) return
        executor.execute {
            try {
                val totalSamples = tones.sumOf { (SAMPLE_RATE * it.durationMs) / 1000 }
                if (totalSamples <= 0) return@execute
                val buffer = ShortArray(totalSamples)
                var offset = 0

                for (tone in tones) {
                    val count = (SAMPLE_RATE * tone.durationMs) / 1000
                    for (i in 0 until count) {
                        val idx = offset + i
                        if (idx >= buffer.size) break
                        if (tone.freqHz <= 0.0) {
                            buffer[idx] = 0
                        } else {
                            val t = i.toDouble() / SAMPLE_RATE
                            val progress = i.toDouble() / count.coerceAtLeast(1)
                            val attack = (i / (SAMPLE_RATE * 0.008)).coerceAtMost(1.0)
                            val decay = exp(-3.6 * progress)
                            val env = attack * decay
                            val base = sin(2.0 * PI * tone.freqHz * t)
                            val wave = if (harmonic) {
                                0.72 * base + 0.28 * sin(2.0 * PI * (tone.freqHz * 2.0) * t)
                            } else {
                                base
                            }
                            val sample = (wave * env * tone.volume * Short.MAX_VALUE)
                                .toInt()
                                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            buffer[idx] = sample.toShort()
                        }
                    }
                    offset += count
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
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(buffer.size * 2)
                    .build()

                track.write(buffer, 0, buffer.size)
                track.play()
                val playMs = tones.sumOf { it.durationMs }.toLong() + 60L
                Thread.sleep(playMs)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Ignore audio hardware issues cleanly
            }
        }
    }
}
