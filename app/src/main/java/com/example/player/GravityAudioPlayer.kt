package com.example.player

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Build
import com.example.data.model.EqPreset
import com.example.data.model.RepeatMode
import com.example.data.model.SonicPresets
import com.example.data.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackState(
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val sleepTimerMinutes: Int? = null,
    val sleepTimerRemainingSec: Long? = null,
    val errorMessage: String? = null,
    // Creative Sonic Lab controls
    val speed: Float = 1.0f,
    val pitch: Float = 1.0f,
    val activeVibeId: String = "original",
    val activeEqPresetId: String = "flat",
    val eqGains: List<Float> = listOf(0f, 0f, 0f, 0f, 0f), // -1..1
    val bassBoost: Float = 0f, // 0..1
    val isHardwareFxAvailable: Boolean = true,
    // A-B seamless loop
    val loopStartMs: Long? = null,
    val loopEndMs: Long? = null,
) {
    val currentTrack: Track?
        get() = queue.getOrNull(currentIndex)

    val isLoopActive: Boolean
        get() = loopStartMs != null && loopEndMs != null && loopEndMs > loopStartMs
}

class GravityAudioPlayer(
    private val context: Context,
    private val onTrackStarted: (Track) -> Unit,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var equalizer: Equalizer? = null
    private var bassBoostEffect: BassBoost? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var isPrepared: Boolean = false
    private var pendingSeekMs: Long? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    fun playQueue(
        tracks: List<Track>,
        startIndex: Int = 0,
        shuffle: Boolean = false,
        initialSeekMs: Long? = null,
    ) {
        if (tracks.isEmpty()) return
        val ordered = if (shuffle) {
            val picked = tracks.getOrNull(startIndex)
            val rest = tracks.filterIndexed { idx, _ -> idx != startIndex }.shuffled()
            if (picked != null) listOf(picked) + rest else tracks.shuffled()
        } else {
            tracks
        }
        val targetIndex = if (shuffle) 0 else startIndex.coerceIn(0, ordered.lastIndex)
        pendingSeekMs = initialSeekMs
        _state.update {
            it.copy(
                queue = ordered,
                currentIndex = targetIndex,
                shuffleEnabled = shuffle,
                errorMessage = null,
                loopStartMs = null,
                loopEndMs = null,
            )
        }
        prepareAndPlay(ordered[targetIndex])
    }

    fun playNextInQueue(track: Track) {
        val current = _state.value
        if (current.queue.isEmpty() || current.currentIndex < 0) {
            playQueue(listOf(track), 0)
            return
        }
        val updated = current.queue.toMutableList()
        val insertAt = (current.currentIndex + 1).coerceAtMost(updated.size)
        updated.add(insertAt, track)
        _state.update { it.copy(queue = updated) }
    }

    fun removeFromQueue(index: Int) {
        val current = _state.value
        if (index !in current.queue.indices) return
        val updated = current.queue.toMutableList()
        updated.removeAt(index)
        if (updated.isEmpty()) {
            stopAndRelease()
            _state.update {
                PlaybackState(
                    speed = it.speed,
                    pitch = it.pitch,
                    activeVibeId = it.activeVibeId,
                    activeEqPresetId = it.activeEqPresetId,
                    eqGains = it.eqGains,
                    bassBoost = it.bassBoost,
                )
            }
            return
        }
        val newIndex = when {
            index < current.currentIndex -> current.currentIndex - 1
            index == current.currentIndex -> index.coerceAtMost(updated.lastIndex)
            else -> current.currentIndex
        }
        _state.update { it.copy(queue = updated, currentIndex = newIndex) }
        if (index == current.currentIndex) {
            prepareAndPlay(updated[newIndex])
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer
        val current = _state.value
        if (mp == null || !isPrepared) {
            current.currentTrack?.let { prepareAndPlay(it) }
            return
        }
        if (mp.isPlaying) {
            mp.pause()
            _state.update { it.copy(isPlaying = false) }
            stopProgressUpdates()
        } else {
            applySpeedAndPitch(mp, current.speed, current.pitch)
            mp.start()
            _state.update { it.copy(isPlaying = true, errorMessage = null) }
            startProgressUpdates()
        }
    }

    fun skipToNext() {
        val current = _state.value
        if (current.queue.isEmpty()) return
        val nextIndex = when {
            current.shuffleEnabled && current.queue.size > 1 -> {
                var candidate = current.queue.indices.random()
                while (candidate == current.currentIndex) {
                    candidate = current.queue.indices.random()
                }
                candidate
            }
            current.currentIndex < current.queue.lastIndex -> current.currentIndex + 1
            current.repeatMode == RepeatMode.ALL -> 0
            else -> {
                _state.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                stopProgressUpdates()
                return
            }
        }
        _state.update {
            it.copy(
                currentIndex = nextIndex,
                errorMessage = null,
                loopStartMs = null,
                loopEndMs = null,
            )
        }
        prepareAndPlay(current.queue[nextIndex])
    }

    fun skipToPrevious() {
        val current = _state.value
        if (current.queue.isEmpty()) return
        if (current.positionMs > 3_500L && isPrepared) {
            seekTo(0L)
            return
        }
        val prevIndex = if (current.currentIndex > 0) {
            current.currentIndex - 1
        } else if (current.repeatMode == RepeatMode.ALL) {
            current.queue.lastIndex
        } else {
            0
        }
        _state.update {
            it.copy(
                currentIndex = prevIndex,
                errorMessage = null,
                loopStartMs = null,
                loopEndMs = null,
            )
        }
        prepareAndPlay(current.queue[prevIndex])
    }

    fun skipToQueueIndex(index: Int) {
        val current = _state.value
        if (index !in current.queue.indices) return
        _state.update {
            it.copy(
                currentIndex = index,
                errorMessage = null,
                loopStartMs = null,
                loopEndMs = null,
            )
        }
        prepareAndPlay(current.queue[index])
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        if (!isPrepared) {
            pendingSeekMs = positionMs
            return
        }
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        runCatching { mp.seekTo(clamped.toInt()) }
        _state.update { it.copy(positionMs = clamped) }
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _state.update { current ->
            val next = when (current.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            current.copy(repeatMode = next)
        }
    }

    // --- Sonic Lab: Speed / Pitch / EQ / Bass Boost ---
    fun setSpeedAndPitch(speed: Float, pitch: Float, vibeId: String = "custom") {
        val s = speed.coerceIn(0.65f, 1.40f)
        val p = pitch.coerceIn(0.65f, 1.40f)
        _state.update { it.copy(speed = s, pitch = p, activeVibeId = vibeId) }
        val mp = mediaPlayer
        if (mp != null && isPrepared) {
            applySpeedAndPitch(mp, s, p)
        }
    }

    fun applyEqPreset(preset: EqPreset) {
        _state.update {
            it.copy(
                activeEqPresetId = preset.id,
                eqGains = preset.gains,
                bassBoost = preset.bassBoost,
            )
        }
        applyHardwareAudioEffects()
    }

    fun setEqBand(index: Int, value: Float) {
        _state.update { current ->
            val updated = current.eqGains.toMutableList()
            if (index in updated.indices) {
                updated[index] = value.coerceIn(-1f, 1f)
            }
            current.copy(eqGains = updated, activeEqPresetId = "custom")
        }
        applyHardwareAudioEffects()
    }

    fun setBassBoost(amount: Float) {
        _state.update { it.copy(bassBoost = amount.coerceIn(0f, 1f), activeEqPresetId = "custom") }
        applyHardwareAudioEffects()
    }

    // --- A-B Seamless Loop ---
    fun setLoopPointA() {
        val pos = _state.value.positionMs
        _state.update { current ->
            val end = current.loopEndMs
            if (end != null && end <= pos + 1_000L) {
                current.copy(loopStartMs = pos, loopEndMs = null)
            } else {
                current.copy(loopStartMs = pos)
            }
        }
    }

    fun setLoopPointB() {
        val pos = _state.value.positionMs
        val start = _state.value.loopStartMs
        if (start == null) {
            _state.update {
                it.copy(
                    loopStartMs = (pos - 10_000L).coerceAtLeast(0L),
                    loopEndMs = pos,
                )
            }
        } else if (pos > start + 1_000L) {
            _state.update { it.copy(loopEndMs = pos) }
        }
    }

    fun clearLoop() {
        _state.update { it.copy(loopStartMs = null, loopEndMs = null) }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepTimerMinutes = null, sleepTimerRemainingSec = null) }
            return
        }
        val totalSeconds = minutes * 60L
        _state.update { it.copy(sleepTimerMinutes = minutes, sleepTimerRemainingSec = totalSeconds) }
        sleepTimerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0 && isActive) {
                delay(1_000L)
                remaining--
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            if (isActive) {
                if (mediaPlayer?.isPlaying == true) {
                    mediaPlayer?.pause()
                }
                _state.update {
                    it.copy(
                        isPlaying = false,
                        sleepTimerMinutes = null,
                        sleepTimerRemainingSec = null,
                    )
                }
                stopProgressUpdates()
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun prepareAndPlay(track: Track) {
        stopAndRelease()
        _state.update {
            it.copy(
                isBuffering = true,
                isPlaying = false,
                positionMs = 0L,
                durationMs = track.durationMs.coerceAtLeast(1_000L),
                errorMessage = null,
            )
        }

        val player = MediaPlayer()
        mediaPlayer = player

        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            if (track.isLocal) {
                player.setDataSource(context, Uri.parse(track.audioUri))
            } else {
                player.setDataSource(track.audioUri)
            }
            player.setOnPreparedListener { mp ->
                if (mediaPlayer !== mp) return@setOnPreparedListener
                isPrepared = true
                val actualDuration = mp.duration.toLong()
                    .takeIf { it > 1_000L } ?: track.durationMs.coerceAtLeast(1_000L)

                attachHardwareAudioEffects(mp.audioSessionId)
                val current = _state.value
                applySpeedAndPitch(mp, current.speed, current.pitch)

                val seekTarget = pendingSeekMs?.coerceIn(0L, actualDuration)
                pendingSeekMs = null
                if (seekTarget != null && seekTarget > 0L) {
                    runCatching { mp.seekTo(seekTarget.toInt()) }
                }

                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = true,
                        durationMs = actualDuration,
                        positionMs = seekTarget ?: 0L,
                    )
                }
                mp.start()
                startProgressUpdates()
                onTrackStarted(track)
            }
            player.setOnCompletionListener { mp ->
                if (mediaPlayer !== mp) return@setOnCompletionListener
                if (_state.value.repeatMode == RepeatMode.ONE) {
                    mp.seekTo(0)
                    mp.start()
                    _state.update { it.copy(positionMs = 0L, isPlaying = true) }
                } else {
                    skipToNext()
                }
            }
            player.setOnErrorListener { mp, _, _ ->
                if (mediaPlayer !== mp) return@setOnErrorListener true
                isPrepared = false
                stopProgressUpdates()
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "Unable to stream this track right now.",
                    )
                }
                true
            }
            player.prepareAsync()
        } catch (_: Exception) {
            isPrepared = false
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "Unable to load this track.",
                )
            }
        }
    }

    private fun applySpeedAndPitch(mp: MediaPlayer, speed: Float, pitch: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val params = PlaybackParams()
                    .setSpeed(speed.coerceIn(0.65f, 1.40f))
                    .setPitch(pitch.coerceIn(0.65f, 1.40f))
                mp.playbackParams = params
            }
        }
    }

    private fun attachHardwareAudioEffects(sessionId: Int) {
        releaseHardwareEffects()
        var available = false
        runCatching {
            val eq = Equalizer(0, sessionId).apply { enabled = true }
            equalizer = eq
            available = true
        }
        runCatching {
            val bass = BassBoost(0, sessionId).apply { enabled = true }
            bassBoostEffect = bass
            available = true
        }
        _state.update { it.copy(isHardwareFxAvailable = available) }
        applyHardwareAudioEffects()
    }

    private fun applyHardwareAudioEffects() {
        val current = _state.value
        equalizer?.let { eq ->
            runCatching {
                val range = eq.bandLevelRange
                val minLevel = range[0].toInt()
                val maxLevel = range[1].toInt()
                val bands = eq.numberOfBands.toInt()
                for (i in 0 until bands) {
                    val normIdx = ((i.toFloat() / (bands - 1).coerceAtLeast(1)) * (current.eqGains.lastIndex))
                        .toInt().coerceIn(0, current.eqGains.lastIndex)
                    val gain = current.eqGains[normIdx].coerceIn(-1f, 1f)
                    val level = if (gain >= 0f) {
                        (gain * maxLevel).toInt()
                    } else {
                        (-gain * minLevel).toInt()
                    }.coerceIn(minLevel, maxLevel).toShort()
                    eq.setBandLevel(i.toShort(), level)
                }
            }
        }
        bassBoostEffect?.let { bass ->
            runCatching {
                if (bass.strengthSupported) {
                    bass.setStrength((current.bassBoost * 1000f).toInt().coerceIn(0, 1000).toShort())
                }
            }
        }
    }

    private fun releaseHardwareEffects() {
        runCatching { equalizer?.release() }
        equalizer = null
        runCatching { bassBoostEffect?.release() }
        bassBoostEffect = null
    }

    private fun startProgressUpdates() {
        stopProgressUpdates()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && isPrepared) {
                    val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                    val dur = runCatching { mp.duration.toLong() }.getOrDefault(_state.value.durationMs)
                    val current = _state.value
                    val loopA = current.loopStartMs
                    val loopB = current.loopEndMs
                    if (loopA != null && loopB != null && loopB > loopA && pos >= loopB) {
                        runCatching { mp.seekTo(loopA.toInt()) }
                        _state.update { it.copy(positionMs = loopA) }
                    } else {
                        _state.update {
                            it.copy(
                                positionMs = pos.coerceAtLeast(0L),
                                durationMs = dur.coerceAtLeast(1_000L),
                            )
                        }
                    }
                }
                delay(160L)
            }
        }
    }

    private fun stopProgressUpdates() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun stopAndRelease() {
        stopProgressUpdates()
        releaseHardwareEffects()
        isPrepared = false
        mediaPlayer?.let { mp ->
            runCatching { mp.setOnPreparedListener(null) }
            runCatching { mp.setOnCompletionListener(null) }
            runCatching { mp.setOnErrorListener(null) }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
        mediaPlayer = null
    }

    fun release() {
        sleepTimerJob?.cancel()
        stopAndRelease()
        scope.cancel()
    }
}
