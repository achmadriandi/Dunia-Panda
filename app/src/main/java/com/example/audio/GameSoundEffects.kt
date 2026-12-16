package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight, 100% offline synthesized sound effects engine using PCM AudioTrack.
 * Generates crisp Roblox-inspired arcade sounds (jump, coin, bounce, checkpoint,
 * upgrade, hit, victory, and UI tap) without requiring external audio assets.
 */
object GameSoundEffects {
    private const val SAMPLE_RATE = 22050
    private val soundScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    var isMuted by mutableStateOf(false)

    private val jumpPcm: ShortArray by lazy {
        synthSweep(startHz = 290f, endHz = 680f, durationMs = 150, volume = 0.28f)
    }

    private val bouncePcm: ShortArray by lazy {
        synthSweep(startHz = 240f, endHz = 980f, durationMs = 260, volume = 0.34f)
    }

    private val coinPcm: ShortArray by lazy {
        synthNotes(
            notes = listOf(988f to 75, 1319f to 160),
            volume = 0.32f,
            harmonic = true
        )
    }

    private val checkpointPcm: ShortArray by lazy {
        synthNotes(
            notes = listOf(523f to 80, 659f to 80, 784f to 170),
            volume = 0.32f,
            harmonic = true
        )
    }

    private val upgradePcm: ShortArray by lazy {
        synthNotes(
            notes = listOf(440f to 65, 554f to 65, 659f to 80, 880f to 190),
            volume = 0.32f,
            harmonic = true
        )
    }

    private val hitPcm: ShortArray by lazy {
        synthSweep(startHz = 240f, endHz = 75f, durationMs = 240, volume = 0.36f, squareBlend = 0.45f)
    }

    private val victoryPcm: ShortArray by lazy {
        synthNotes(
            notes = listOf(523f to 90, 659f to 90, 784f to 90, 1047f to 260),
            volume = 0.36f,
            harmonic = true
        )
    }

    private val tapPcm: ShortArray by lazy {
        synthSweep(startHz = 620f, endHz = 460f, durationMs = 55, volume = 0.18f)
    }

    fun toggleMute() {
        isMuted = !isMuted
        if (!isMuted) playTap()
    }

    fun playJump() = playAsync(jumpPcm)
    fun playBounce() = playAsync(bouncePcm)
    fun playCoin() = playAsync(coinPcm)
    fun playCheckpoint() = playAsync(checkpointPcm)
    fun playUpgrade() = playAsync(upgradePcm)
    fun playHit() = playAsync(hitPcm)
    fun playVictory() = playAsync(victoryPcm)
    fun playTap() = playAsync(tapPcm)

    private fun playAsync(pcm: ShortArray) {
        if (isMuted) return
        soundScope.launch {
            runCatching {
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val durationMs = (pcm.size * 1000L) / SAMPLE_RATE
                kotlinx.coroutines.delay(durationMs + 80L)
                track.stop()
                track.release()
            }
        }
    }

    private fun synthSweep(
        startHz: Float,
        endHz: Float,
        durationMs: Int,
        volume: Float,
        squareBlend: Float = 0f
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count.coerceAtLeast(1)
            val freq = startHz + (endHz - startHz) * t
            phase += (2.0 * PI * freq) / SAMPLE_RATE
            val sine = sin(phase).toFloat()
            val square = if (sine >= 0f) 1f else -1f
            val wave = sine * (1f - squareBlend) + square * squareBlend
            val env = (1f - t) * (1f - exp((-t * 28f).toDouble()).toFloat())
            out[i] = (wave * env * volume * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthNotes(
        notes: List<Pair<Float, Int>>,
        volume: Float,
        harmonic: Boolean
    ): ShortArray {
        val totalSamples = notes.sumOf { (SAMPLE_RATE * it.second) / 1000 }
        val out = ShortArray(totalSamples)
        var cursor = 0
        for ((freq, durMs) in notes) {
            val nSamples = (SAMPLE_RATE * durMs) / 1000
            var phase = 0.0
            for (i in 0 until nSamples) {
                if (cursor >= totalSamples) break
                val t = i.toFloat() / nSamples.coerceAtLeast(1)
                phase += (2.0 * PI * freq) / SAMPLE_RATE
                val base = sin(phase).toFloat()
                val overtone = if (harmonic) 0.25f * sin(phase * 2.0).toFloat() else 0f
                val env = (1f - t * 0.72f) * (1f - exp((-t * 36f).toDouble()).toFloat())
                out[cursor++] = ((base + overtone) * env * volume * Short.MAX_VALUE)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
        }
        return out
    }
}
