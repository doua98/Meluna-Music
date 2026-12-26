package com.example.player

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

data class SoundscapeState(
    val rainLevel: Float = 0f,
    val vinylLevel: Float = 0f,
    val droneLevel: Float = 0f,
    val breezeLevel: Float = 0f,
) {
    val isAnyActive: Boolean
        get() = rainLevel > 0.01f || vinylLevel > 0.01f || droneLevel > 0.01f || breezeLevel > 0.01f

    val activeCount: Int
        get() = listOf(rainLevel, vinylLevel, droneLevel, breezeLevel).count { it > 0.01f }
}

/**
 * Real-time procedural DSP ambient soundscape synthesizer built on Android AudioTrack.
 * Layers soothing rain, vinyl crackle, deep cosmic drone, and night breeze directly
 * over any playing song — 100% offline with zero bundled audio files.
 */
class SoundscapeEngine {
    private val sampleRate = 22_050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var synthJob: Job? = null
    private var audioTrack: AudioTrack? = null

    private val _state = MutableStateFlow(SoundscapeState())
    val state: StateFlow<SoundscapeState> = _state.asStateFlow()

    @Volatile private var targetRain = 0f
    @Volatile private var targetVinyl = 0f
    @Volatile private var targetDrone = 0f
    @Volatile private var targetBreeze = 0f

    fun setRain(level: Float) = updateLevels(rain = level.coerceIn(0f, 1f))
    fun setVinyl(level: Float) = updateLevels(vinyl = level.coerceIn(0f, 1f))
    fun setDrone(level: Float) = updateLevels(drone = level.coerceIn(0f, 1f))
    fun setBreeze(level: Float) = updateLevels(breeze = level.coerceIn(0f, 1f))

    fun applyPreset(rain: Float, vinyl: Float, drone: Float, breeze: Float) {
        updateLevels(
            rain = rain.coerceIn(0f, 1f),
            vinyl = vinyl.coerceIn(0f, 1f),
            drone = drone.coerceIn(0f, 1f),
            breeze = breeze.coerceIn(0f, 1f),
        )
    }

    fun clearAll() = applyPreset(0f, 0f, 0f, 0f)

    private fun updateLevels(
        rain: Float = targetRain,
        vinyl: Float = targetVinyl,
        drone: Float = targetDrone,
        breeze: Float = targetBreeze,
    ) {
        targetRain = rain
        targetVinyl = vinyl
        targetDrone = drone
        targetBreeze = breeze

        val newState = SoundscapeState(rain, vinyl, drone, breeze)
        _state.value = newState

        if (newState.isAnyActive) {
            ensureRunning()
        } else {
            stopEngine()
        }
    }

    private fun ensureRunning() {
        if (synthJob?.isActive == true) return

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(2_048)

        val bufferSamples = (minBuf / 2).coerceAtLeast(1_024)
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSamples * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        audioTrack = track
        runCatching { track.play() }

        synthJob = scope.launch {
            val pcm = ShortArray(bufferSamples)
            val rng = Random(42)

            // Filter states
            var rainLp1 = 0f
            var rainLp2 = 0f
            var breezeLp = 0f
            var vinylHiss = 0f
            var crackleDecay = 0f
            var smoothRain = 0f
            var smoothVinyl = 0f
            var smoothDrone = 0f
            var smoothBreeze = 0f

            var phase1 = 0.0
            var phase2 = 0.0
            var phase3 = 0.0
            var lfoPhase = 0.0

            val twoPi = 2.0 * PI
            val invRate = 1.0 / sampleRate

            while (isActive) {
                for (i in 0 until bufferSamples) {
                    smoothRain += (targetRain - smoothRain) * 0.002f
                    smoothVinyl += (targetVinyl - smoothVinyl) * 0.002f
                    smoothDrone += (targetDrone - smoothDrone) * 0.002f
                    smoothBreeze += (targetBreeze - smoothBreeze) * 0.002f

                    val white = rng.nextFloat() * 2f - 1f

                    // 1. Soft Rain: double low-pass filtered noise + tiny random droplet pings
                    rainLp1 += (white - rainLp1) * 0.24f
                    rainLp2 += (rainLp1 - rainLp2) * 0.16f
                    val droplet = if (rng.nextInt(1_400) == 0) (rng.nextFloat() * 0.65f) else 0f
                    val rainSample = (rainLp2 * 0.72f + droplet) * smoothRain * 0.52f

                    // 2. Vinyl Warmth: delicate soft hiss + occasional organic crackle pops
                    vinylHiss += (white - vinylHiss) * 0.42f
                    if (rng.nextInt(4_200) == 0) {
                        crackleDecay = 0.45f + rng.nextFloat() * 0.5f
                    }
                    val pop = crackleDecay * (rng.nextFloat() * 2f - 1f)
                    crackleDecay *= 0.86f
                    val vinylSample = (vinylHiss * 0.08f + pop * 0.36f) * smoothVinyl * 0.55f

                    // 3. Cosmic Drone: lush slow-breathing harmonic pad (A2 + E3 + B3)
                    lfoPhase += twoPi * 0.14 * invRate
                    if (lfoPhase > twoPi) lfoPhase -= twoPi
                    val lfo = 0.75 + 0.25 * sin(lfoPhase)

                    phase1 += twoPi * 110.0 * invRate
                    phase2 += twoPi * 164.81 * invRate
                    phase3 += twoPi * 246.94 * invRate
                    if (phase1 > twoPi) phase1 -= twoPi
                    if (phase2 > twoPi) phase2 -= twoPi
                    if (phase3 > twoPi) phase3 -= twoPi

                    val pad = (sin(phase1) * 0.45 + sin(phase2) * 0.32 + sin(phase3) * 0.23) * lfo
                    val droneSample = pad.toFloat() * smoothDrone * 0.26f

                    // 4. Night Breeze: deep airy wind sweep
                    breezeLp += (white - breezeLp) * 0.032f
                    val windSwell = 0.55f + 0.45f * sin(lfoPhase * 0.7).toFloat()
                    val breezeSample = breezeLp * windSwell * smoothBreeze * 0.95f

                    val mixed = (rainSample + vinylSample + droneSample + breezeSample)
                        .coerceIn(-0.92f, 0.92f)
                    pcm[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
                }
                val written = runCatching { track.write(pcm, 0, pcm.size) }.getOrDefault(-1)
                if (written < 0) break
            }
        }
    }

    private fun stopEngine() {
        synthJob?.cancel()
        synthJob = null
        audioTrack?.let { t ->
            runCatching { t.pause() }
            runCatching { t.flush() }
            runCatching { t.release() }
        }
        audioTrack = null
    }

    fun release() {
        stopEngine()
        scope.cancel()
    }
}
