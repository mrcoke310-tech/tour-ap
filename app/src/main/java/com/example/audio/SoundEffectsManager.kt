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

    // Multi-worker pool ensures rapid button clicks never stall behind longer chimes
    private val executor = Executors.newFixedThreadPool(4) { r ->
        Thread(r, "SK-SoundFX").apply { isDaemon = true }
    }

    private const val SAMPLE_RATE = 22050

    /** Crisp double metallic coin-clink & sparkling currency chime when F Coins are credited or won. */
    fun playCoinChime() {
        playSequence(
            listOf(
                ToneSpec(1567.98, 70, 0.30),  // Coin strike 1 (G6 + metallic shimmer)
                ToneSpec(0.0, 14, 0.0),
                ToneSpec(2093.00, 110, 0.32), // Coin strike 2 (C7)
                ToneSpec(2637.02, 260, 0.30)  // Sparkling currency ring (E7)
            ),
            harmonic = true,
            metallicCoin = true
        )
    }

    /** Alias kept cleanly routed to F Coin chime. */
    fun playDiamondChime() = playCoinChime()

    /** Celebratory victory chord for tournament winner & rank rewards. */
    fun playVictoryFanfare() {
        playSequence(
            listOf(
                ToneSpec(523.25, 95, 0.26),   // C5
                ToneSpec(659.25, 95, 0.26),   // E5
                ToneSpec(783.99, 105, 0.28),  // G5
                ToneSpec(1046.50, 290, 0.30)  // C6
            ),
            harmonic = true
        )
    }

    /** Urgent dual alert pulse for match start / important alerts. */
    fun playTournamentAlert() {
        playSequence(
            listOf(
                ToneSpec(880.0, 100, 0.28),
                ToneSpec(0.0, 40, 0.0),
                ToneSpec(880.0, 100, 0.28),
                ToneSpec(1174.66, 230, 0.30)
            ),
            harmonic = false
        )
    }

    /** Crisp positive tick / checkmark sound for successful actions & approvals. */
    fun playSuccess() {
        playSequence(
            listOf(
                ToneSpec(880.00, 65, 0.24),   // A5
                ToneSpec(1318.51, 145, 0.26)  // E6
            ),
            harmonic = true
        )
    }

    /** Distinct descending wrong / cross / failed buzzer tone. */
    fun playError() {
        playSequence(
            listOf(
                ToneSpec(369.99, 110, 0.27),  // F#4
                ToneSpec(0.0, 28, 0.0),
                ToneSpec(246.94, 185, 0.28)   // B3
            ),
            harmonic = false,
            buzzHarmonic = true
        )
    }

    /** Snappy futuristic cyber UI tap for every button, chip, tab, and back press. */
    fun playClick() {
        playSequence(
            listOf(
                ToneSpec(1180.0, 28, 0.16)
            ),
            harmonic = false
        )
    }

    private data class ToneSpec(val freqHz: Double, val durationMs: Int, val volume: Double)

    private fun playSequence(
        tones: List<ToneSpec>,
        harmonic: Boolean,
        buzzHarmonic: Boolean = false,
        metallicCoin: Boolean = false
    ) {
        if (!enabled) return
        executor.execute {
            var track: AudioTrack? = null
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
                            val attackSec = if (metallicCoin) 0.002 else 0.006
                            val attack = (i / (SAMPLE_RATE * attackSec)).coerceAtMost(1.0)
                            val decayRate = if (metallicCoin) 4.2 else 3.4
                            val decay = exp(-decayRate * progress)
                            val env = attack * decay
                            val base = sin(2.0 * PI * tone.freqHz * t)
                            val wave = when {
                                metallicCoin -> 0.52 * base +
                                    0.28 * sin(2.0 * PI * (tone.freqHz * 1.502) * t) +
                                    0.14 * sin(2.0 * PI * (tone.freqHz * 2.0) * t) +
                                    0.06 * sin(2.0 * PI * (tone.freqHz * 2.756) * t)
                                buzzHarmonic -> 0.65 * base + 0.35 * sin(2.0 * PI * (tone.freqHz * 1.5) * t)
                                harmonic -> 0.72 * base + 0.28 * sin(2.0 * PI * (tone.freqHz * 2.0) * t)
                                else -> base
                            }
                            val sample = (wave * env * tone.volume * Short.MAX_VALUE)
                                .toInt()
                                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            buffer[idx] = sample.toShort()
                        }
                    }
                    offset += count
                }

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
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(buffer.size * 2)
                    .build()

                track.write(buffer, 0, buffer.size)
                track.play()
                val playMs = tones.sumOf { it.durationMs }.toLong() + 45L
                Thread.sleep(playMs)
                track.stop()
            } catch (_: Throwable) {
                // Ignore audio hardware limitations cleanly
            } finally {
                runCatching { track?.release() }
            }
        }
    }
}
