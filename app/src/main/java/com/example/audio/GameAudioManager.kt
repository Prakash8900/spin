package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight procedural sound effects and ambient lounge music engine.
 * Synthesizes clean PCM waveforms in memory with zero external assets or network calls.
 */
class GameAudioManager private constructor(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("spinearn_audio_prefs", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _sfxEnabled = MutableStateFlow(prefs.getBoolean(KEY_SFX, true))
    val sfxEnabled: StateFlow<Boolean> = _sfxEnabled.asStateFlow()

    private val _musicEnabled = MutableStateFlow(prefs.getBoolean(KEY_MUSIC, false))
    val musicEnabled: StateFlow<Boolean> = _musicEnabled.asStateFlow()

    private var musicJob: Job? = null
    private var appInForeground = true

    fun toggleSfx() {
        val next = !_sfxEnabled.value
        _sfxEnabled.value = next
        prefs.edit().putBoolean(KEY_SFX, next).apply()
        if (next) playTap()
    }

    fun toggleMusic() {
        val next = !_musicEnabled.value
        _musicEnabled.value = next
        prefs.edit().putBoolean(KEY_MUSIC, next).apply()
        if (next && appInForeground) {
            startMusicLoop()
        } else {
            stopMusicLoop()
        }
    }

    fun onForeground() {
        appInForeground = true
        if (_musicEnabled.value) startMusicLoop()
    }

    fun onBackground() {
        appInForeground = false
        stopMusicLoop()
    }

    fun playTap() = playToneSequence(listOf(Tone(680.0, 35, 0.22f, decay = 9.0)))

    fun playCoin() = playToneSequence(
        listOf(
            Tone(987.77, 65, 0.28f, decay = 6.0),
            Tone(1318.51, 130, 0.30f, decay = 5.0)
        )
    )

    fun playSpinTick() = playToneSequence(listOf(Tone(1120.0, 22, 0.16f, decay = 14.0)))

    fun playCardFlip() = playToneSequence(
        listOf(
            Tone(420.0, 28, 0.18f, decay = 12.0),
            Tone(660.0, 32, 0.18f, decay = 10.0)
        )
    )

    fun playWin() = playToneSequence(
        listOf(
            Tone(523.25, 85, 0.30f, decay = 4.5), // C5
            Tone(659.25, 85, 0.30f, decay = 4.5), // E5
            Tone(783.99, 100, 0.32f, decay = 4.0), // G5
            Tone(1046.50, 220, 0.34f, decay = 3.2) // C6
        )
    )

    fun playBigWin() = playToneSequence(
        listOf(
            Tone(523.25, 75, 0.32f, decay = 4.0),
            Tone(659.25, 75, 0.32f, decay = 4.0),
            Tone(783.99, 75, 0.32f, decay = 4.0),
            Tone(1046.50, 110, 0.34f, decay = 3.5),
            Tone(783.99, 70, 0.28f, decay = 4.5),
            Tone(1046.50, 120, 0.36f, decay = 3.0),
            Tone(1318.51, 280, 0.36f, decay = 2.6)
        )
    )

    fun playLoss() = playToneSequence(
        listOf(
            Tone(349.23, 120, 0.24f, decay = 4.5), // F4
            Tone(293.66, 140, 0.22f, decay = 4.0), // D4
            Tone(220.00, 240, 0.20f, decay = 3.2)  // A3
        )
    )

    fun playAdReward() = playToneSequence(
        listOf(
            Tone(659.25, 70, 0.26f, decay = 4.5),
            Tone(880.00, 75, 0.28f, decay = 4.5),
            Tone(1174.66, 190, 0.30f, decay = 3.5)
        )
    )

    private data class Tone(
        val freqHz: Double,
        val durationMs: Int,
        val volume: Float,
        val decay: Double = 5.0
    )

    private fun playToneSequence(tones: List<Tone>) {
        if (!_sfxEnabled.value) return
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val totalSamples = tones.sumOf { (sampleRate * it.durationMs) / 1000 }
                if (totalSamples <= 0) return@launch
                val pcm = ShortArray(totalSamples)
                var cursor = 0
                for (tone in tones) {
                    val count = (sampleRate * tone.durationMs) / 1000
                    val phaseStep = 2.0 * PI * tone.freqHz / sampleRate
                    for (i in 0 until count) {
                        if (cursor >= totalSamples) break
                        val progress = i.toDouble() / count.coerceAtLeast(1)
                        val attack = (i / (sampleRate * 0.004)).coerceIn(0.0, 1.0)
                        val env = attack * exp(-tone.decay * progress)
                        val wave = sin(phaseStep * i) * 0.78 + sin(phaseStep * i * 2.0) * 0.16
                        val sample = (wave * env * tone.volume * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        pcm[cursor++] = sample.toShort()
                    }
                }
                playPcmBuffer(pcm, sampleRate)
            }
        }
    }

    private fun startMusicLoop() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            // Soft warm lounge arpeggio chords (C -> Am -> F -> G)
            val chords = listOf(
                listOf(261.63, 329.63, 392.00, 493.88), // Cmaj7
                listOf(220.00, 261.63, 329.63, 392.00), // Am7
                listOf(174.61, 220.00, 261.63, 349.23), // Fmaj7
                listOf(196.00, 246.94, 293.66, 392.00)  // G6
            )
            var chordIndex = 0
            while (isActive && _musicEnabled.value && appInForeground) {
                runCatching {
                    val notes = chords[chordIndex % chords.size]
                    val sampleRate = 22050
                    val noteMs = 460
                    val noteSamples = (sampleRate * noteMs) / 1000
                    val pcm = ShortArray(noteSamples * notes.size)
                    var cursor = 0
                    for (freq in notes) {
                        val step = 2.0 * PI * freq / sampleRate
                        for (i in 0 until noteSamples) {
                            val p = i.toDouble() / noteSamples
                            val attack = (i / (sampleRate * 0.04)).coerceIn(0.0, 1.0)
                            val env = attack * exp(-2.6 * p)
                            val wave = sin(step * i) * 0.85 + sin(step * i * 0.5) * 0.15
                            val sample = (wave * env * 0.09 * Short.MAX_VALUE).toInt()
                                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            pcm[cursor++] = sample.toShort()
                        }
                    }
                    playPcmBuffer(pcm, sampleRate)
                }
                chordIndex++
                delay(120)
            }
        }
    }

    private fun stopMusicLoop() {
        musicJob?.cancel()
        musicJob = null
    }

    private fun playPcmBuffer(pcm: ShortArray, sampleRate: Int) {
        val byteSize = pcm.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(byteSize)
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
        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            val durationMs = ((pcm.size.toLong() * 1000L) / sampleRate).coerceAtLeast(25L)
            Thread.sleep(durationMs + 20L)
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    companion object {
        private const val KEY_SFX = "sfx_enabled"
        private const val KEY_MUSIC = "music_enabled"

        @Volatile
        private var INSTANCE: GameAudioManager? = null

        fun getInstance(context: Context): GameAudioManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: GameAudioManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
