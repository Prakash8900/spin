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
import kotlin.random.Random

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

    fun playTap() = playSegments(listOf(Segment(680.0, 540.0, 32, 0.20f, decay = 9.5)))

    fun playCoin() = playSegments(
        listOf(
            Segment(987.77, 987.77, 60, 0.26f, decay = 6.0, overtoneRatio = 2.0, overtoneMix = 0.22),
            Segment(1318.51, 1318.51, 125, 0.28f, decay = 5.0, overtoneRatio = 2.0, overtoneMix = 0.22)
        )
    )

    // --- 1. Coin Flip: metallic flick + spinning wobble + bright coin ring settle ---
    fun playCoinToss() = playSegments(
        listOf(
            Segment(2100.0, 3600.0, 48, 0.24f, decay = 5.5, overtoneRatio = 1.62, overtoneMix = 0.45, noiseMix = 0.14),
            Segment(2800.0, 3250.0, 36, 0.16f, decay = 7.5, overtoneRatio = 2.41, overtoneMix = 0.38)
        )
    )

    fun playCoinSpinTick() = playSegments(
        listOf(Segment(2600.0, 3150.0, 22, 0.11f, decay = 13.0, overtoneRatio = 1.54, overtoneMix = 0.35))
    )

    fun playCoinLand() = playSegments(
        listOf(
            Segment(2450.0, 2400.0, 65, 0.26f, decay = 6.0, overtoneRatio = 2.38, overtoneMix = 0.42, noiseMix = 0.08),
            Segment(3100.0, 3050.0, 110, 0.20f, decay = 5.0, overtoneRatio = 1.72, overtoneMix = 0.35)
        )
    )

    // --- 2. Spin Wheel: crisp wooden ratchet/peg click ---
    fun playWheelPegTick() = playSegments(
        listOf(
            Segment(860.0, 320.0, 20, 0.24f, decay = 15.0, noiseMix = 0.35)
        )
    )

    fun playSpinTick() = playWheelPegTick()

    // --- 3. Roulette: light ivory ball click & brass fret bounce ---
    fun playRouletteSpinTick() = playSegments(
        listOf(Segment(1950.0, 1300.0, 18, 0.17f, decay = 17.0, noiseMix = 0.25))
    )

    fun playRouletteBallBounce() = playSegments(
        listOf(
            Segment(1850.0, 1250.0, 28, 0.22f, decay = 12.0, noiseMix = 0.22),
            Segment(0.0, 0.0, 52, 0f),
            Segment(1680.0, 1180.0, 24, 0.16f, decay = 13.0, noiseMix = 0.18),
            Segment(0.0, 0.0, 42, 0f),
            Segment(1520.0, 1100.0, 20, 0.11f, decay = 14.0, noiseMix = 0.15)
        )
    )

    // --- 4. Slots: mechanical reel clunk & casino bell jackpot ---
    fun playSlotReelTick() = playSegments(
        listOf(
            Segment(360.0, 190.0, 28, 0.24f, decay = 11.0, noiseMix = 0.32),
            Segment(1250.0, 1100.0, 16, 0.10f, decay = 16.0)
        )
    )

    fun playSlotJackpot() = playSegments(
        listOf(
            Segment(1046.50, 1046.50, 75, 0.30f, decay = 4.0, overtoneRatio = 2.0, overtoneMix = 0.32),
            Segment(1318.51, 1318.51, 75, 0.30f, decay = 4.0, overtoneRatio = 2.0, overtoneMix = 0.32),
            Segment(1567.98, 1567.98, 75, 0.32f, decay = 3.8, overtoneRatio = 2.0, overtoneMix = 0.35),
            Segment(2093.00, 2093.00, 110, 0.34f, decay = 3.0, overtoneRatio = 1.5, overtoneMix = 0.28),
            Segment(1567.98, 1567.98, 70, 0.26f, decay = 4.0, overtoneRatio = 2.0, overtoneMix = 0.30),
            Segment(2093.00, 2093.00, 260, 0.34f, decay = 2.4, overtoneRatio = 1.5, overtoneMix = 0.32)
        )
    )

    // --- 5. Scratch Card: crisp metallic foil scrape ---
    fun playScratchFoil() = playSegments(
        listOf(
            Segment(3400.0, 2600.0, 42, 0.16f, decay = 4.5, noiseMix = 0.90)
        )
    )

    // --- 6. Dice Roll & 7 Up 7 Down: wooden dice tumble clicks ---
    fun playDiceRattle() {
        val base = 560.0 + Random.nextDouble(-140.0, 240.0)
        playSegments(
            listOf(
                Segment(base, base * 0.52, 22, 0.22f, decay = 13.0, noiseMix = 0.42),
                Segment(0.0, 0.0, 16, 0f),
                Segment(base * 1.18, base * 0.62, 18, 0.17f, decay = 14.0, noiseMix = 0.38)
            )
        )
    }

    // --- 7. Color Prediction: bright glass pop reveal chime ---
    fun playColorChime(step: Int = 0) {
        val notes = listOf(523.25, 587.33, 659.25, 783.99, 880.00, 1046.50)
        val f = notes[step.coerceAtLeast(0) % notes.size]
        playSegments(
            listOf(Segment(f, f * 1.03, 46, 0.20f, decay = 8.5, overtoneRatio = 2.5, overtoneMix = 0.20))
        )
    }

    // --- 8. Rocket (Crash Aviator & Limbo): rising thruster blip & crash boom ---
    fun playRocketTick(multiplier: Double) {
        val pitch = (280.0 + (multiplier.coerceIn(1.0, 15.0) - 1.0) * 95.0).coerceAtMost(1650.0)
        playSegments(
            listOf(Segment(pitch, pitch * 1.14, 42, 0.15f, decay = 7.5, overtoneRatio = 1.5, overtoneMix = 0.18, noiseMix = 0.14))
        )
    }

    fun playRocketCrash() = playSegments(
        listOf(
            Segment(420.0, 68.0, 220, 0.36f, decay = 3.2, noiseMix = 0.62),
            Segment(130.0, 44.0, 240, 0.30f, decay = 3.8, noiseMix = 0.45)
        )
    )

    // --- 9. Mines & Tower Climb: crystal gem discovery & punchy bomb/trap boom ---
    fun playGemDiscover(streak: Int = 0) {
        val semitones = (streak.coerceIn(0, 10))
        val freq = 783.99 * Math.pow(2.0, semitones / 12.0)
        playSegments(
            listOf(
                Segment(freq, freq, 55, 0.24f, decay = 5.5, overtoneRatio = 2.0, overtoneMix = 0.30),
                Segment(freq * 1.25, freq * 1.25, 115, 0.26f, decay = 4.2, overtoneRatio = 2.0, overtoneMix = 0.28)
            )
        )
    }

    fun playBombExplosion() = playSegments(
        listOf(
            Segment(150.0, 38.0, 180, 0.42f, decay = 3.4, noiseMix = 0.72),
            Segment(88.0, 32.0, 240, 0.30f, decay = 3.8, noiseMix = 0.55)
        )
    )

    // --- 10. Plinko: ascending marimba/xylophone peg bounce ---
    fun playPlinkoPeg(step: Int) {
        val scale = listOf(440.0, 493.88, 523.25, 587.33, 659.25, 783.99, 880.0, 987.77, 1046.50)
        val f = scale[step.coerceIn(0, scale.lastIndex)]
        playSegments(
            listOf(Segment(f, f * 0.99, 68, 0.24f, decay = 8.0, overtoneRatio = 3.0, overtoneMix = 0.14))
        )
    }

    // --- 11. Keno Draw: air-blower ball pop ascending bell ---
    fun playKenoBallPop(index: Int) {
        val f = 523.25 + (index.coerceIn(0, 6) * 95.0)
        playSegments(
            listOf(
                Segment(260.0, f * 0.95, 28, 0.22f, decay = 10.0, noiseMix = 0.20),
                Segment(f, f, 95, 0.26f, decay = 5.2, overtoneRatio = 2.0, overtoneMix = 0.24)
            )
        )
    }

    // --- 12. Card Games (Dragon Tiger, Andar Bahar, Blackjack, Hi-Lo): crisp paper slide & snap ---
    fun playCardSlide() = playSegments(
        listOf(
            Segment(1900.0, 820.0, 46, 0.18f, decay = 6.5, noiseMix = 0.85),
            Segment(620.0, 420.0, 18, 0.16f, decay = 12.0, noiseMix = 0.35)
        )
    )

    fun playCardFlip() = playCardSlide()

    // --- 13. Cash-Out: bright cash-register cha-ching ---
    fun playCashOut() = playSegments(
        listOf(
            Segment(1318.51, 1318.51, 65, 0.28f, decay = 5.0, overtoneRatio = 2.0, overtoneMix = 0.32),
            Segment(1760.00, 1760.00, 65, 0.28f, decay = 5.0, overtoneRatio = 2.0, overtoneMix = 0.34),
            Segment(2637.02, 2637.02, 210, 0.32f, decay = 3.2, overtoneRatio = 1.5, overtoneMix = 0.28)
        )
    )

    fun playWin() = playSegments(
        listOf(
            Segment(523.25, 523.25, 85, 0.30f, decay = 4.5, overtoneRatio = 2.0, overtoneMix = 0.18), // C5
            Segment(659.25, 659.25, 85, 0.30f, decay = 4.5, overtoneRatio = 2.0, overtoneMix = 0.18), // E5
            Segment(783.99, 783.99, 100, 0.32f, decay = 4.0, overtoneRatio = 2.0, overtoneMix = 0.18), // G5
            Segment(1046.50, 1046.50, 220, 0.34f, decay = 3.2, overtoneRatio = 2.0, overtoneMix = 0.20) // C6
        )
    )

    fun playBigWin() = playSegments(
        listOf(
            Segment(523.25, 523.25, 75, 0.32f, decay = 4.0, overtoneRatio = 2.0, overtoneMix = 0.22),
            Segment(659.25, 659.25, 75, 0.32f, decay = 4.0, overtoneRatio = 2.0, overtoneMix = 0.22),
            Segment(783.99, 783.99, 75, 0.32f, decay = 4.0, overtoneRatio = 2.0, overtoneMix = 0.22),
            Segment(1046.50, 1046.50, 110, 0.34f, decay = 3.5, overtoneRatio = 2.0, overtoneMix = 0.25),
            Segment(783.99, 783.99, 70, 0.28f, decay = 4.5, overtoneRatio = 2.0, overtoneMix = 0.20),
            Segment(1046.50, 1046.50, 120, 0.36f, decay = 3.0, overtoneRatio = 2.0, overtoneMix = 0.25),
            Segment(1318.51, 1318.51, 280, 0.36f, decay = 2.6, overtoneRatio = 2.0, overtoneMix = 0.28)
        )
    )

    fun playLoss() = playSegments(
        listOf(
            Segment(349.23, 330.0, 115, 0.24f, decay = 4.5), // F4
            Segment(293.66, 275.0, 135, 0.22f, decay = 4.0), // D4
            Segment(220.00, 195.0, 230, 0.20f, decay = 3.2)  // A3
        )
    )

    fun playAdReward() = playSegments(
        listOf(
            Segment(659.25, 659.25, 70, 0.26f, decay = 4.5, overtoneRatio = 2.0, overtoneMix = 0.20),
            Segment(880.00, 880.00, 75, 0.28f, decay = 4.5, overtoneRatio = 2.0, overtoneMix = 0.22),
            Segment(1174.66, 1174.66, 190, 0.30f, decay = 3.5, overtoneRatio = 2.0, overtoneMix = 0.24)
        )
    )

    private data class Segment(
        val startFreqHz: Double,
        val endFreqHz: Double,
        val durationMs: Int,
        val volume: Float,
        val decay: Double = 5.0,
        val overtoneRatio: Double = 2.0,
        val overtoneMix: Double = 0.14,
        val noiseMix: Double = 0.0
    )

    private fun playSegments(segments: List<Segment>) {
        if (!_sfxEnabled.value) return
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val totalSamples = segments.sumOf { (sampleRate * it.durationMs) / 1000 }
                if (totalSamples <= 0) return@launch
                val pcm = ShortArray(totalSamples)
                var cursor = 0
                val rng = java.util.Random()
                var smoothNoise = 0.0
                for (seg in segments) {
                    val count = (sampleRate * seg.durationMs) / 1000
                    if (seg.volume <= 0f || (seg.startFreqHz <= 0.0 && seg.noiseMix <= 0.0)) {
                        cursor += count
                        continue
                    }
                    var phase = 0.0
                    for (i in 0 until count) {
                        if (cursor >= totalSamples) break
                        val progress = i.toDouble() / count.coerceAtLeast(1)
                        val attack = (i / (sampleRate * 0.003)).coerceIn(0.0, 1.0)
                        val env = attack * exp(-seg.decay * progress)
                        val freq = seg.startFreqHz + (seg.endFreqHz - seg.startFreqHz) * progress
                        phase += (2.0 * PI * freq) / sampleRate
                        val toneMix = (1.0 - seg.noiseMix).coerceIn(0.0, 1.0)
                        val baseTone = sin(phase) * (1.0 - seg.overtoneMix) +
                            sin(phase * seg.overtoneRatio) * seg.overtoneMix
                        val rawNoise = rng.nextDouble() * 2.0 - 1.0
                        // Light smoothing for rounder noise (less harsh hiss)
                        smoothNoise = smoothNoise * 0.45 + rawNoise * 0.55
                        val wave = baseTone * toneMix + smoothNoise * seg.noiseMix
                        val sample = (wave * env * seg.volume * Short.MAX_VALUE).toInt()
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
