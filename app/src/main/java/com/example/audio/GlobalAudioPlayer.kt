package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.util.Log
import com.example.data.model.EqPreset
import com.example.data.model.RepeatMode
import com.example.data.model.SleepTimerOption
import com.example.data.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlaybackSnapshot(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val playing: Boolean = false,
    val buffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 52_000L,
    val volume: Float = 0.85f,
    val speed: Float = 1.0f,
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val eqPreset: EqPreset = EqPreset.FLAT,
    val bandLevelsDb: List<Int> = listOf(0, 0, 0, 0, 0),
    val bassBoostStrength: Int = 0, // 0..1000
    val trebleBoostDb: Int = 0, // -6..6
    val normalizeVolume: Boolean = false,
    val gaplessEnabled: Boolean = true,
    val sleepTimer: SleepTimerOption = SleepTimerOption.OFF,
    val sleepRemainingSec: Int = 0,
    val errorMessage: String? = null
)

class GlobalAudioPlayer(private val context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaPlayer: MediaPlayer? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private var positionJob: Job? = null
    private var sleepJob: Job? = null
    private var loadJob: Job? = null

    private val _state = MutableStateFlow(PlaybackSnapshot())
    val state: StateFlow<PlaybackSnapshot> = _state.asStateFlow()

    var onTrackStarted: ((Song) -> Unit)? = null

    init {
        MusicPlaybackService.onActionCallback = { action ->
            when (action) {
                MusicPlaybackService.ACTION_PLAY_PAUSE -> togglePlayPause()
                MusicPlaybackService.ACTION_NEXT -> playNext()
                MusicPlaybackService.ACTION_PREV -> playPrevious()
            }
        }
    }

    fun playSong(song: Song, queue: List<Song> = _state.value.queue.ifEmpty { listOf(song) }) {
        val currentQueue = if (queue.any { it.id == song.id }) queue else listOf(song) + queue
        _state.value = _state.value.copy(
            currentSong = song,
            queue = currentQueue,
            buffering = true,
            positionMs = 0L,
            durationMs = song.durationMs.coerceAtLeast(1000L),
            errorMessage = null
        )
        loadJob?.cancel()
        loadJob = scope.launch {
            try {
                val streamUrl = song.streamUrl.trim()
                val sourcePath = if (streamUrl.startsWith("https://")) {
                    streamUrl
                } else {
                    withContext(Dispatchers.IO) {
                        ProceduralAudioSynthesizer.getOrCreateTrackWav(
                            appContext,
                            song.id.ifBlank { "track" },
                            song.audioPreset
                        ).absolutePath
                    }
                }
                prepareAndStartPlayer(sourcePath, song)
                onTrackStarted?.invoke(song)
            } catch (e: Exception) {
                Log.e("GlobalAudioPlayer", "Failed to load track ${song.title}", e)
                _state.value = _state.value.copy(
                    buffering = false,
                    playing = false,
                    errorMessage = "Audio playback error: ${e.localizedMessage ?: "Unsupported source"}"
                )
            }
        }
    }

    private fun prepareAndStartPlayer(sourcePath: String, song: Song) {
        releaseEffectsAndPlayer()
        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setDataSource(sourcePath)
            setOnPreparedListener { mp ->
                val actualDur = mp.duration.toLong().takeIf { it > 1000L } ?: song.durationMs
                mp.setVolume(_state.value.volume, _state.value.volume)
                applyPlaybackSpeed(mp, _state.value.speed)
                attachAudioEffects(mp.audioSessionId)
                mp.start()
                _state.value = _state.value.copy(
                    playing = true,
                    buffering = false,
                    durationMs = actualDur,
                    positionMs = 0L
                )
                startPositionTicker()
                updateForegroundNotification()
            }
            setOnCompletionListener {
                handleTrackCompletion()
            }
            setOnErrorListener { _, what, extra ->
                Log.e("GlobalAudioPlayer", "MediaPlayer error what=$what extra=$extra")
                _state.value = _state.value.copy(
                    playing = false,
                    buffering = false,
                    errorMessage = "Unable to decode audio stream (code $what)."
                )
                true
            }
            prepareAsync()
        }
        mediaPlayer = player
    }

    private fun attachAudioEffects(sessionId: Int) {
        try {
            equalizer = Equalizer(0, sessionId).apply {
                enabled = true
            }
            applyEqBandsToEngine()
        } catch (e: Exception) {
            Log.w("GlobalAudioPlayer", "Equalizer unavailable: ${e.message}")
        }
        try {
            bassBoost = BassBoost(0, sessionId).apply {
                if (strengthSupported) {
                    setStrength(_state.value.bassBoostStrength.coerceIn(0, 1000).toShort())
                    enabled = _state.value.bassBoostStrength > 0
                }
            }
        } catch (e: Exception) {
            Log.w("GlobalAudioPlayer", "BassBoost unavailable: ${e.message}")
        }
        try {
            loudnessEnhancer = LoudnessEnhancer(sessionId).apply {
                setTargetGain(if (_state.value.normalizeVolume) 260 else 0)
                enabled = _state.value.normalizeVolume
            }
        } catch (e: Exception) {
            Log.w("GlobalAudioPlayer", "LoudnessEnhancer unavailable: ${e.message}")
        }
    }

    private fun applyEqBandsToEngine() {
        val eq = equalizer ?: return
        try {
            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            val numBands = eq.numberOfBands.toInt()
            val levels = _state.value.bandLevelsDb
            val trebleDb = _state.value.trebleBoostDb
            for (band in 0 until numBands) {
                val baseDb = levels.getOrElse(band) { 0 }
                val adjustedDb = if (band >= numBands - 1) baseDb + trebleDb else baseDb
                val millibels = (adjustedDb * 100).coerceIn(minMb, maxMb).toShort()
                eq.setBandLevel(band.toShort(), millibels)
            }
        } catch (_: Exception) {
        }
    }

    private fun handleTrackCompletion() {
        val s = _state.value
        when (s.repeatMode) {
            RepeatMode.ONE -> {
                mediaPlayer?.seekTo(0)
                mediaPlayer?.start()
                _state.value = s.copy(positionMs = 0L, playing = true)
            }
            RepeatMode.ALL -> playNext(auto = true)
            RepeatMode.OFF -> {
                val idx = s.queue.indexOfFirst { it.id == s.currentSong?.id }
                if (idx >= 0 && idx < s.queue.lastIndex) {
                    playNext(auto = true)
                } else {
                    _state.value = s.copy(playing = false, positionMs = s.durationMs)
                    updateForegroundNotification()
                }
            }
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer
        val current = _state.value.currentSong
        if (mp == null) {
            if (current != null) playSong(current, _state.value.queue)
            return
        }
        try {
            if (mp.isPlaying) {
                mp.pause()
                _state.value = _state.value.copy(playing = false)
            } else {
                mp.start()
                _state.value = _state.value.copy(playing = true)
                startPositionTicker()
            }
            updateForegroundNotification()
        } catch (e: Exception) {
            Log.e("GlobalAudioPlayer", "Toggle play/pause error", e)
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        try {
            mediaPlayer?.seekTo(clamped.toInt())
        } catch (_: Exception) {
        }
        _state.value = _state.value.copy(positionMs = clamped)
    }

    fun playNext(auto: Boolean = false) {
        val s = _state.value
        if (s.queue.isEmpty()) return
        val currentIdx = s.queue.indexOfFirst { it.id == s.currentSong?.id }
        val nextSong = if (s.shuffle && s.queue.size > 1) {
            s.queue.filter { it.id != s.currentSong?.id }.random()
        } else {
            val nextIdx = if (currentIdx < 0) 0 else (currentIdx + 1) % s.queue.size
            s.queue[nextIdx]
        }
        if (auto && s.gaplessEnabled) {
            playSong(nextSong, s.queue)
        } else {
            playSong(nextSong, s.queue)
        }
    }

    fun playPrevious() {
        val s = _state.value
        if (s.queue.isEmpty()) return
        if (s.positionMs > 3500L) {
            seekTo(0L)
            return
        }
        val currentIdx = s.queue.indexOfFirst { it.id == s.currentSong?.id }
        val prevIdx = if (currentIdx <= 0) s.queue.lastIndex else currentIdx - 1
        playSong(s.queue[prevIdx], s.queue)
    }

    fun setVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        try {
            mediaPlayer?.setVolume(v, v)
        } catch (_: Exception) {
        }
        _state.value = _state.value.copy(volume = v)
    }

    fun setSpeed(speed: Float) {
        val s = speed.coerceIn(0.5f, 2.0f)
        mediaPlayer?.let { applyPlaybackSpeed(it, s) }
        _state.value = _state.value.copy(speed = s)
    }

    private fun applyPlaybackSpeed(mp: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val params: PlaybackParams = mp.playbackParams
                params.speed = speed
                mp.playbackParams = params
            } catch (e: Exception) {
                Log.w("GlobalAudioPlayer", "Playback speed change ignored: ${e.message}")
            }
        }
    }

    fun toggleShuffle() {
        _state.value = _state.value.copy(shuffle = !_state.value.shuffle)
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _state.value = _state.value.copy(repeatMode = next)
    }

    fun setEqPreset(preset: EqPreset) {
        _state.value = _state.value.copy(
            eqPreset = preset,
            bandLevelsDb = preset.bandLevelsDb
        )
        applyEqBandsToEngine()
    }

    fun setBandLevel(bandIndex: Int, levelDb: Int) {
        val updated = _state.value.bandLevelsDb.toMutableList()
        if (bandIndex in updated.indices) {
            updated[bandIndex] = levelDb.coerceIn(-6, 6)
            _state.value = _state.value.copy(bandLevelsDb = updated)
            applyEqBandsToEngine()
        }
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _state.value = _state.value.copy(bassBoostStrength = clamped)
        try {
            bassBoost?.let {
                if (it.strengthSupported) {
                    it.setStrength(clamped.toShort())
                    it.enabled = clamped > 0
                }
            }
        } catch (_: Exception) {
        }
    }

    fun setTrebleBoost(db: Int) {
        val clamped = db.coerceIn(-6, 6)
        _state.value = _state.value.copy(trebleBoostDb = clamped)
        applyEqBandsToEngine()
    }

    fun setNormalizeVolume(enabled: Boolean) {
        _state.value = _state.value.copy(normalizeVolume = enabled)
        try {
            loudnessEnhancer?.let {
                it.setTargetGain(if (enabled) 260 else 0)
                it.enabled = enabled
            }
        } catch (_: Exception) {
        }
    }

    fun setGaplessEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(gaplessEnabled = enabled)
    }

    fun setSleepTimer(option: SleepTimerOption) {
        sleepJob?.cancel()
        if (option == SleepTimerOption.OFF) {
            _state.value = _state.value.copy(sleepTimer = option, sleepRemainingSec = 0)
            return
        }
        val totalSec = option.minutes * 60
        _state.value = _state.value.copy(sleepTimer = option, sleepRemainingSec = totalSec)
        sleepJob = scope.launch {
            var remaining = totalSec
            while (isActive && remaining > 0) {
                delay(1000L)
                remaining--
                _state.value = _state.value.copy(sleepRemainingSec = remaining)
            }
            if (remaining <= 0) {
                if (_state.value.playing) togglePlayPause()
                _state.value = _state.value.copy(sleepTimer = SleepTimerOption.OFF, sleepRemainingSec = 0)
            }
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    private fun startPositionTicker() {
        positionJob?.cancel()
        positionJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && _state.value.playing) {
                    try {
                        _state.value = _state.value.copy(positionMs = mp.currentPosition.toLong())
                    } catch (_: Exception) {
                    }
                }
                delay(120L)
            }
        }
    }

    private fun updateForegroundNotification() {
        val s = _state.value
        val song = s.currentSong ?: return
        MusicPlaybackService.updateNotification(
            appContext,
            title = song.title,
            artist = song.artist,
            language = song.language,
            isPlaying = s.playing
        )
    }

    private fun releaseEffectsAndPlayer() {
        positionJob?.cancel()
        try {
            loudnessEnhancer?.release()
        } catch (_: Exception) {
        }
        loudnessEnhancer = null
        try {
            bassBoost?.release()
        } catch (_: Exception) {
        }
        bassBoost = null
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    fun release() {
        loadJob?.cancel()
        sleepJob?.cancel()
        releaseEffectsAndPlayer()
        MusicPlaybackService.onActionCallback = null
        MusicPlaybackService.stopService(appContext)
        scope.cancel()
    }
}
