package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class GameAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    @Volatile private var musicVolume: Float = 0.45f
    @Volatile private var sfxVolume: Float = 0.8f
    @Volatile private var battleMode: Boolean = false
    private var musicJob: Job? = null
    private val sampleRate = 22050

    fun updateVolumes(music: Float, sfx: Float) {
        musicVolume = music.coerceIn(0f, 1f)
        sfxVolume = sfx.coerceIn(0f, 1f)
    }

    fun startMusic(isBattle: Boolean) {
        battleMode = isBattle
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            val menuNotes = doubleArrayOf(110.0, 130.81, 146.83, 164.81, 146.83, 130.81)
            val battleNotes = doubleArrayOf(110.0, 110.0, 146.83, 130.81, 164.81, 110.0, 196.0, 164.81)
            var step = 0
            while (isActive) {
                val vol = musicVolume
                if (vol > 0.02f) {
                    val notes = if (battleMode) battleNotes else menuNotes
                    val freq = notes[step % notes.size]
                    val durMs = if (battleMode) 220 else 520
                    playSynthTone(freq, freq * 1.005, durMs, vol * if (battleMode) 0.14f else 0.10f, squareBlend = battleMode)
                }
                step++
                delay(if (battleMode) 240L else 560L)
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    fun playButtonClick() = playSfx(freqStart = 760.0, freqEnd = 1120.0, durationMs = 55, gain = 0.25f)
    fun playLaserShot() = playSfx(freqStart = 1480.0, freqEnd = 220.0, durationMs = 140, gain = 0.35f)
    fun playHitConfirm() = playSfx(freqStart = 580.0, freqEnd = 1180.0, durationMs = 110, gain = 0.36f)
    fun playShieldToggle() = playSfx(freqStart = 240.0, freqEnd = 520.0, durationMs = 190, gain = 0.30f)
    fun playNotification() = playSfx(freqStart = 880.0, freqEnd = 1320.0, durationMs = 130, gain = 0.26f)
    fun playDamageTaken() = playSfx(freqStart = 180.0, freqEnd = 75.0, durationMs = 180, gain = 0.42f)

    fun playCountdownBeep(isGo: Boolean) {
        if (isGo) {
            playSfx(freqStart = 880.0, freqEnd = 1320.0, durationMs = 280, gain = 0.42f)
        } else {
            playSfx(freqStart = 520.0, freqEnd = 520.0, durationMs = 140, gain = 0.34f)
        }
    }

    fun playVictoryFanfare() {
        scope.launch {
            val vol = sfxVolume
            if (vol <= 0.01f) return@launch
            doubleArrayOf(523.25, 659.25, 783.99, 1046.5).forEach { freq ->
                playSynthTone(freq, freq, 170, vol * 0.32f, squareBlend = false)
                delay(120L)
            }
        }
    }

    fun playDefeatSweep() {
        scope.launch {
            val vol = sfxVolume
            if (vol <= 0.01f) return@launch
            doubleArrayOf(392.0, 329.63, 261.63, 196.0).forEach { freq ->
                playSynthTone(freq, freq * 0.94, 210, vol * 0.30f, squareBlend = true)
                delay(160L)
            }
        }
    }

    private fun playSfx(freqStart: Double, freqEnd: Double, durationMs: Int, gain: Float) {
        val vol = sfxVolume
        if (vol <= 0.01f) return
        scope.launch {
            playSynthTone(freqStart, freqEnd, durationMs, vol * gain, squareBlend = false)
        }
    }

    private fun playSynthTone(
        freqStart: Double,
        freqEnd: Double,
        durationMs: Int,
        volume: Float,
        squareBlend: Boolean
    ) {
        try {
            val numSamples = (sampleRate * durationMs) / 1000
            if (numSamples <= 0) return
            val pcm = ShortArray(numSamples)
            var phase = 0.0
            for (i in 0 until numSamples) {
                val t = i.toFloat() / numSamples
                val freq = freqStart + (freqEnd - freqStart) * t
                phase += 2.0 * PI * freq / sampleRate
                val sine = sin(phase)
                val wave = if (squareBlend) {
                    (sine * 0.65) + ((if (sine >= 0) 1.0 else -1.0) * 0.35)
                } else sine
                val env = exp(-3.2 * t) * (1.0 - (1.0 - t).coerceAtMost(0.05) * 0)
                val attack = if (t < 0.04f) t / 0.04f else 1f
                pcm[i] = (wave * env * attack * volume * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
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
            Thread.sleep((durationMs + 40).toLong())
            track.release()
        } catch (_: Exception) {
            // AudioTrack may be unavailable in headless test environments
        }
    }

    fun release() {
        stopMusic()
        scope.cancel()
    }
}
