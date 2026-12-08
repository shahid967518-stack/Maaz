package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

class SoundEffectsManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    @Volatile
    var enabled: Boolean = true

    fun playSwap() {
        if (!enabled) return
        playToneSequence(listOf(420.0 to 45, 560.0 to 55), volume = 0.22f)
    }

    fun playInvalidSwap() {
        if (!enabled) return
        playToneSequence(listOf(280.0 to 60, 210.0 to 80), volume = 0.22f)
    }

    fun playPop(cascadeStep: Int) {
        if (!enabled) return
        val baseFreq = (520.0 + (cascadeStep.coerceAtMost(8) * 75.0))
        playToneSequence(listOf(baseFreq to 55, baseFreq * 1.25 to 70), volume = 0.26f)
    }

    fun playSpecialBlast() {
        if (!enabled) return
        playToneSequence(
            listOf(660.0 to 50, 880.0 to 60, 1175.0 to 90),
            volume = 0.30f
        )
    }

    fun playVictory() {
        if (!enabled) return
        playToneSequence(
            listOf(523.25 to 90, 659.25 to 90, 783.99 to 100, 1046.5 to 180),
            volume = 0.30f
        )
    }

    fun playRewardClaim() {
        if (!enabled) return
        playToneSequence(
            listOf(587.33 to 75, 783.99 to 75, 987.77 to 85, 1174.66 to 160),
            volume = 0.28f
        )
    }

    private fun playToneSequence(notes: List<Pair<Double, Int>>, volume: Float) {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
                if (totalSamples <= 0) return@runCatching
                val buffer = ShortArray(totalSamples)
                var offset = 0
                for ((freq, durationMs) in notes) {
                    val count = (sampleRate * durationMs) / 1000
                    for (i in 0 until count) {
                        val t = i.toDouble() / sampleRate
                        val envelope = when {
                            i < count / 10 -> i.toDouble() / (count / 10).coerceAtLeast(1)
                            i > (count * 7) / 10 -> ((count - i).toDouble() / (count * 3 / 10).coerceAtLeast(1)).coerceIn(0.0, 1.0)
                            else -> 1.0
                        }
                        val wave = sin(2.0 * PI * freq * t) + 0.25 * sin(4.0 * PI * freq * t)
                        val sample = (wave * envelope * volume * Short.MAX_VALUE * 0.75).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        if (offset < buffer.size) {
                            buffer[offset++] = sample.toShort()
                        }
                    }
                }
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(buffer.size * 2)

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
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(buffer, 0, buffer.size)
                track.play()
                val totalMs = notes.sumOf { it.second }.toLong() + 60L
                Thread.sleep(totalMs)
                track.stop()
                track.release()
            }
        }
    }
}
