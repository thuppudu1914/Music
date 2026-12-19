package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioCapabilitiesDetector
import com.example.audio.GlobalAudioPlayer
import com.example.audio.PlaybackSnapshot
import com.example.audio.ProceduralAudioSynthesizer
import com.example.data.catalog.GlobalCatalogSeed
import com.example.data.model.Artist
import com.example.data.model.AudioQualityTier
import com.example.data.model.ContentReport
import com.example.data.model.DeviceAudioCapabilities
import com.example.data.model.EqPreset
import com.example.data.model.FavoriteSong
import com.example.data.model.HistoryEntry
import com.example.data.model.LyricLine
import com.example.data.model.Playlist
import com.example.data.model.SleepTimerOption
import com.example.data.model.Song
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.YouTubePlaylistImport
import com.example.data.model.YouTubeQuotaStatus
import com.example.data.model.YouTubeTrack
import com.example.data.repository.AiLyricsRepository
import com.example.data.repository.LocalPreferences
import com.example.data.repository.LyricsLookupRepository
import com.example.data.repository.MusicRepository
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.YouTubeRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MusicViewModel(
    private val appContext: Context,
    val currentUserId: String,
    private val musicRepository: MusicRepository,
    private val prefsRepository: PreferencesRepository,
    private val aiRepository: AiLyricsRepository,
    private val audioPlayer: GlobalAudioPlayer,
    private val youTubeRepository: YouTubeRepository,
    private val lyricsLookupRepository: LyricsLookupRepository
) : ViewModel() {

    val isAdmin: Boolean = musicRepository.isCurrentUserAdmin()

    val playback: StateFlow<PlaybackSnapshot> = audioPlayer.state

    val preferences: StateFlow<LocalPreferences> = prefsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalPreferences())

    private val _audioCapabilities = MutableStateFlow(AudioCapabilitiesDetector.detect(appContext))
    val audioCapabilities: StateFlow<DeviceAudioCapabilities> = _audioCapabilities.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _aiLyricsState = MutableStateFlow<UiState<List<LyricLine>>>(UiState.Idle)
    val aiLyricsState: StateFlow<UiState<List<LyricLine>>> = _aiLyricsState.asStateFlow()

    private val _aiOverriddenLyrics = MutableStateFlow<Map<String, List<LyricLine>>>(emptyMap())
    val aiOverriddenLyrics: StateFlow<Map<String, List<LyricLine>>> = _aiOverriddenLyrics.asStateFlow()

    private val _aiRecommendState = MutableStateFlow<UiState<AiLyricsRepository.AiRecommendation>>(UiState.Idle)
    val aiRecommendState: StateFlow<UiState<AiLyricsRepository.AiRecommendation>> = _aiRecommendState.asStateFlow()

    // --- YouTube Data API v3 Integration State ---
    val ytApiKeyConfigured: Boolean = youTubeRepository.isApiKeyConfigured()

    private val _ytQuotaStatus = MutableStateFlow(youTubeRepository.getQuotaStatus())
    val ytQuotaStatus: StateFlow<YouTubeQuotaStatus> = _ytQuotaStatus.asStateFlow()

    private val _selectedYtLanguage = MutableStateFlow("Trending")
    val selectedYtLanguage: StateFlow<String> = _selectedYtLanguage.asStateFlow()

    private val _ytDiscoveryState = MutableStateFlow<UiState<List<YouTubeTrack>>>(UiState.Idle)
    val ytDiscoveryState: StateFlow<UiState<List<YouTubeTrack>>> = _ytDiscoveryState.asStateFlow()

    private val _ytSearchState = MutableStateFlow<UiState<List<YouTubeTrack>>>(UiState.Idle)
    val ytSearchState: StateFlow<UiState<List<YouTubeTrack>>> = _ytSearchState.asStateFlow()

    private val _ytImportedPlaylists = MutableStateFlow<List<YouTubePlaylistImport>>(emptyList())
    val ytImportedPlaylists: StateFlow<List<YouTubePlaylistImport>> = _ytImportedPlaylists.asStateFlow()

    private val _ytImportingPlaylist = MutableStateFlow(false)
    val ytImportingPlaylist: StateFlow<Boolean> = _ytImportingPlaylist.asStateFlow()

    private val _ytLyricsState = MutableStateFlow<UiState<List<LyricLine>>>(UiState.Idle)
    val ytLyricsState: StateFlow<UiState<List<LyricLine>>> = _ytLyricsState.asStateFlow()

    private val _ytLyricsSource = MutableStateFlow("")
    val ytLyricsSource: StateFlow<String> = _ytLyricsSource.asStateFlow()

    private val _ytAiLyricsState = MutableStateFlow<UiState<List<LyricLine>>>(UiState.Idle)
    val ytAiLyricsState: StateFlow<UiState<List<LyricLine>>> = _ytAiLyricsState.asStateFlow()

    val userProfile: StateFlow<UserProfile?> = musicRepository.observeUserProfile(currentUserId)
        .catch { e -> unwrapFirestoreError(e) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val favorites: StateFlow<List<FavoriteSong>> = musicRepository.observeFavorites(currentUserId)
        .catch { e -> unwrapFirestoreError(e) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val playlists: StateFlow<List<Playlist>> = musicRepository.observePlaylists(currentUserId)
        .catch { e -> unwrapFirestoreError(e) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val history: StateFlow<List<HistoryEntry>> = musicRepository.observeHistory(currentUserId)
        .catch { e -> unwrapFirestoreError(e) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val cloudSongs: StateFlow<List<Song>> = musicRepository.observeCloudSongs(currentUserId)
        .catch { e -> unwrapFirestoreError(e) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val cloudArtists: StateFlow<List<Artist>> = musicRepository.observeCloudArtists(currentUserId)
        .catch { e -> unwrapFirestoreError(e) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val reports: StateFlow<List<ContentReport>> = musicRepository.observeReports(currentUserId, isAdmin)
        .catch { e -> unwrapFirestoreError(e) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allSongs: StateFlow<List<Song>> = cloudSongs
        .map { remote ->
            val map = LinkedHashMap<String, Song>()
            GlobalCatalogSeed.starterSongs.forEach { map[it.id] = it }
            remote.forEach { if (it.id.isNotBlank()) map[it.id] = it }
            map.values.toList()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GlobalCatalogSeed.starterSongs)

    val allArtists: StateFlow<List<Artist>> = cloudArtists
        .map { remote ->
            val map = LinkedHashMap<String, Artist>()
            GlobalCatalogSeed.starterArtists.forEach { map[it.id] = it }
            remote.forEach { if (it.id.isNotBlank()) map[it.id] = it }
            map.values.toList()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GlobalCatalogSeed.starterArtists)

    val favoriteSongIds: StateFlow<Set<String>> = favorites
        .map { list -> list.map { it.songId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    init {
        audioPlayer.onTrackStarted = { song ->
            viewModelScope.launch {
                musicRepository.recordHistory(song)
            }
        }
        viewModelScope.launch {
            musicRepository.ensureUserProfile()
        }
        viewModelScope.launch {
            preferences.collect { pref ->
                audioPlayer.setGaplessEnabled(pref.gaplessEnabled)
                audioPlayer.setNormalizeVolume(pref.normalizeVolume)
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val message = fsError?.message ?: error.message ?: "Cloud sync unavailable."
        Log.w("MusicViewModel", "Firestore stream warning: $message")
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    fun refreshAudioCapabilities() {
        _audioCapabilities.value = AudioCapabilitiesDetector.detect(appContext)
    }

    // --- Playback ---
    fun playSong(song: Song, queue: List<Song> = allSongs.value) {
        audioPlayer.playSong(song, queue)
    }

    fun pauseLocalPlayback() {
        if (playback.value.playing) {
            audioPlayer.togglePlayPause()
        }
    }

    fun togglePlayPause() = audioPlayer.togglePlayPause()
    fun playNext() = audioPlayer.playNext()
    fun playPrevious() = audioPlayer.playPrevious()
    fun seekTo(ms: Long) = audioPlayer.seekTo(ms)
    fun setVolume(vol: Float) = audioPlayer.setVolume(vol)
    fun setSpeed(speed: Float) = audioPlayer.setSpeed(speed)
    fun toggleShuffle() = audioPlayer.toggleShuffle()
    fun cycleRepeatMode() = audioPlayer.cycleRepeatMode()
    fun setEqPreset(preset: EqPreset) = audioPlayer.setEqPreset(preset)
    fun setBandLevel(bandIdx: Int, db: Int) = audioPlayer.setBandLevel(bandIdx, db)
    fun setBassBoost(strength: Int) = audioPlayer.setBassBoost(strength)
    fun setTrebleBoost(db: Int) = audioPlayer.setTrebleBoost(db)
    fun setSleepTimer(option: SleepTimerOption) = audioPlayer.setSleepTimer(option)
    fun clearPlayerError() = audioPlayer.clearError()

    fun setNormalizeVolume(enabled: Boolean) {
        audioPlayer.setNormalizeVolume(enabled)
        viewModelScope.launch { prefsRepository.setNormalizeVolume(enabled) }
    }

    fun setGaplessEnabled(enabled: Boolean) {
        audioPlayer.setGaplessEnabled(enabled)
        viewModelScope.launch { prefsRepository.setGaplessEnabled(enabled) }
    }

    // --- Favorites & Offline ---
    fun toggleFavorite(song: Song) {
        val currentlyFav = favoriteSongIds.value.contains(song.id)
        viewModelScope.launch {
            val res = musicRepository.toggleFavorite(song, currentlyFav)
            res.onSuccess {
                showMessage(if (currentlyFav) "Removed from Favourites" else "Saved to Favourites")
            }.onFailure {
                showMessage(it.message ?: "Could not update favourites.")
            }
        }
    }

    fun toggleOfflineDownload(song: Song) {
        val saved = preferences.value.offlineSongIds.contains(song.id)
        viewModelScope.launch {
            if (!saved) {
                showMessage("Caching licensed track for offline play...")
                withContext(Dispatchers.IO) {
                    ProceduralAudioSynthesizer.getOrCreateTrackWav(appContext, song.id, song.audioPreset)
                }
                prefsRepository.toggleOfflineSong(song.id, true)
                showMessage("Saved \"${song.title}\" offline")
            } else {
                prefsRepository.toggleOfflineSong(song.id, false)
                showMessage("Removed offline copy of \"${song.title}\"")
            }
        }
    }

    // --- Playlists ---
    fun createPlaylist(name: String, description: String, coverKey: String) {
        viewModelScope.launch {
            musicRepository.createPlaylist(name, description, coverKey)
                .onSuccess { showMessage("Created playlist \"$name\"") }
                .onFailure { showMessage(it.message ?: "Failed to create playlist.") }
        }
    }

    fun addSongToPlaylist(playlist: Playlist, song: Song) {
        if (playlist.songIds.contains(song.id)) {
            showMessage("Already in \"${playlist.name}\"")
            return
        }
        viewModelScope.launch {
            musicRepository.updatePlaylistSongs(playlist.id, playlist.songIds + song.id)
                .onSuccess { showMessage("Added to \"${playlist.name}\"") }
                .onFailure { showMessage(it.message ?: "Could not update playlist.") }
        }
    }

    fun removeSongFromPlaylist(playlist: Playlist, songId: String) {
        viewModelScope.launch {
            musicRepository.updatePlaylistSongs(playlist.id, playlist.songIds.filterNot { it == songId })
                .onSuccess { showMessage("Removed track from \"${playlist.name}\"") }
                .onFailure { showMessage(it.message ?: "Could not update playlist.") }
        }
    }

    fun deletePlaylist(playlist: Playlist) {
        viewModelScope.launch {
            musicRepository.deletePlaylist(playlist.id)
                .onSuccess { showMessage("Deleted \"${playlist.name}\"") }
                .onFailure { showMessage(it.message ?: "Could not delete playlist.") }
        }
    }

    // --- Preferences ---
    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setDarkMode(enabled)
            musicRepository.updateUserPreferences(darkMode = enabled)
        }
    }

    fun setLyricsFontScale(scale: Float) {
        viewModelScope.launch {
            prefsRepository.setLyricsFontScale(scale)
            musicRepository.updateUserPreferences(lyricsFontScale = scale.toDouble())
        }
    }

    fun setPreferredLanguage(language: String) {
        viewModelScope.launch {
            prefsRepository.setPreferredLanguage(language)
            musicRepository.updateUserPreferences(preferredLanguage = language)
            showMessage("Preferred language set to $language")
        }
    }

    fun setAudioQuality(tier: AudioQualityTier) {
        val caps = _audioCapabilities.value
        if (tier == AudioQualityTier.SPATIAL && !caps.canPlayGenuineAtmos) {
            showMessage("Dolby Atmos / Spatial decoder unavailable on this output. Stereo fallback stays active.")
            return
        }
        viewModelScope.launch {
            prefsRepository.setAudioQuality(tier)
            musicRepository.updateUserPreferences(audioQuality = tier.key)
            showMessage("Audio quality: ${tier.label}")
        }
    }

    // --- AI Lyrics Translation & Transliteration ---
    fun lyricsForSong(song: Song): List<LyricLine> =
        _aiOverriddenLyrics.value[song.id] ?: song.lyricsLines

    fun translateSongWithAi(song: Song) {
        val lines = song.lyricsLines.map { it.original }.ifEmpty { return }
        _aiLyricsState.value = UiState.Loading
        viewModelScope.launch {
            aiRepository.translateLyricsToTelugu(song.language, lines, playback.value.durationMs)
                .onSuccess { translated ->
                    _aiOverriddenLyrics.value = _aiOverriddenLyrics.value + (song.id to translated)
                    _aiLyricsState.value = UiState.Success(translated)
                    showMessage("AI Telugu lyrics & pronunciation ready!")
                }
                .onFailure { e ->
                    _aiLyricsState.value = UiState.Error(e.localizedMessage ?: "AI translation failed.")
                }
        }
    }

    fun translateCustomLyricsWithAi(songId: String, language: String, rawText: String) {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(30)
        if (lines.isEmpty()) {
            _aiLyricsState.value = UiState.Error("Enter at least one lyric line.")
            return
        }
        _aiLyricsState.value = UiState.Loading
        viewModelScope.launch {
            aiRepository.translateLyricsToTelugu(language, lines, playback.value.durationMs)
                .onSuccess { translated ->
                    _aiOverriddenLyrics.value = _aiOverriddenLyrics.value + (songId to translated)
                    _aiLyricsState.value = UiState.Success(translated)
                    showMessage("Translated ${translated.size} lines to Telugu")
                }
                .onFailure { e ->
                    _aiLyricsState.value = UiState.Error(e.localizedMessage ?: "AI translation failed.")
                }
        }
    }

    fun resetAiLyricsState() {
        _aiLyricsState.value = UiState.Idle
    }

    // --- AI Smart Recommendations ---
    fun askAiRecommendations(mood: String) {
        val catalogSummary = allSongs.value.map { "${it.title} (${it.language}, ${it.category}, by ${it.artist})" }
        _aiRecommendState.value = UiState.Loading
        viewModelScope.launch {
            aiRepository.recommendSongs(mood, preferences.value.preferredLanguage, catalogSummary)
                .onSuccess { rec -> _aiRecommendState.value = UiState.Success(rec) }
                .onFailure { e -> _aiRecommendState.value = UiState.Error(e.localizedMessage ?: "Recommendations unavailable.") }
        }
    }

    // --- Reports ---
    fun submitReport(song: Song, reason: String, details: String) {
        viewModelScope.launch {
            musicRepository.submitReport(song, reason, details)
                .onSuccess { showMessage("Report submitted for admin review") }
                .onFailure { showMessage(it.message ?: "Failed to submit report.") }
        }
    }

    // --- Admin Studio Actions ---
    fun adminSaveSong(song: Song) {
        viewModelScope.launch {
            musicRepository.upsertSong(song)
                .onSuccess { showMessage("Saved \"${song.title}\" to Cloud Catalog") }
                .onFailure { showMessage(it.message ?: "Admin write denied.") }
        }
    }

    fun adminDeleteSong(songId: String) {
        viewModelScope.launch {
            musicRepository.deleteSong(songId)
                .onSuccess { showMessage("Deleted song from Cloud Catalog") }
                .onFailure { showMessage(it.message ?: "Failed to delete song.") }
        }
    }

    fun adminSyncStarterCatalog() {
        viewModelScope.launch {
            showMessage("Syncing starter catalog to Firestore...")
            musicRepository.syncStarterCatalogToCloud()
                .onSuccess { count -> showMessage("Synced $count multilingual songs to Cloud") }
                .onFailure { showMessage(it.message ?: "Catalog sync failed.") }
        }
    }

    fun adminSaveArtist(artist: Artist) {
        viewModelScope.launch {
            musicRepository.upsertArtist(artist)
                .onSuccess { showMessage("Saved artist \"${artist.name}\"") }
                .onFailure { showMessage(it.message ?: "Failed to save artist.") }
        }
    }

    fun adminResolveReport(reportId: String, status: String) {
        viewModelScope.launch {
            musicRepository.resolveReport(reportId, status)
                .onSuccess { showMessage("Report marked $status") }
                .onFailure { showMessage(it.message ?: "Failed to update report.") }
        }
    }

    // --- YouTube Data API v3 Discovery, Search, Playlists & Lyrics ---
    private fun updateYtQuota(cacheHit: Boolean = false) {
        _ytQuotaStatus.value = youTubeRepository.getQuotaStatus(lastCacheHit = cacheHit)
    }

    fun discoverYouTube(language: String, forceRefresh: Boolean = false) {
        _selectedYtLanguage.value = language
        if (!ytApiKeyConfigured) {
            _ytDiscoveryState.value = UiState.Error(
                "Add YOUTUBE_API_KEY in the Secrets panel in AI Studio to enable automatic YouTube discovery."
            )
            return
        }
        _ytDiscoveryState.value = UiState.Loading
        viewModelScope.launch {
            youTubeRepository.discoverMusicByLanguage(language, forceRefresh)
                .onSuccess { (tracks, fromCache) ->
                    updateYtQuota(fromCache)
                    _ytDiscoveryState.value = UiState.Success(tracks)
                }
                .onFailure { e ->
                    updateYtQuota(false)
                    _ytDiscoveryState.value = UiState.Error(e.message ?: "YouTube discovery failed.")
                }
        }
    }

    fun searchYouTube(query: String) {
        if (query.isBlank()) {
            _ytSearchState.value = UiState.Idle
            return
        }
        if (!ytApiKeyConfigured) {
            _ytSearchState.value = UiState.Error(
                "Add YOUTUBE_API_KEY in the Secrets panel in AI Studio to search YouTube music videos."
            )
            return
        }
        _ytSearchState.value = UiState.Loading
        viewModelScope.launch {
            youTubeRepository.searchMusicVideos(query, preferences.value.preferredLanguage)
                .onSuccess { (tracks, fromCache) ->
                    updateYtQuota(fromCache)
                    _ytSearchState.value = UiState.Success(tracks)
                }
                .onFailure { e ->
                    updateYtQuota(false)
                    _ytSearchState.value = UiState.Error(e.message ?: "YouTube search failed.")
                }
        }
    }

    fun importYouTubePlaylist(urlOrId: String) {
        if (!ytApiKeyConfigured) {
            showMessage("Add YOUTUBE_API_KEY in the Secrets panel in AI Studio first.")
            return
        }
        _ytImportingPlaylist.value = true
        viewModelScope.launch {
            youTubeRepository.importPublicPlaylist(urlOrId, preferences.value.preferredLanguage)
                .onSuccess { imported ->
                    updateYtQuota(false)
                    val updated = _ytImportedPlaylists.value
                        .filterNot { it.playlistId == imported.playlistId } + imported
                    _ytImportedPlaylists.value = updated
                    showMessage("Imported \"${imported.title}\" (${imported.tracks.size} tracks)")
                }
                .onFailure { e ->
                    updateYtQuota(false)
                    showMessage(e.message ?: "Could not import public YouTube playlist.")
                }
            _ytImportingPlaylist.value = false
        }
    }

    fun removeImportedYouTubePlaylist(playlistId: String) {
        _ytImportedPlaylists.value = _ytImportedPlaylists.value.filterNot { it.playlistId == playlistId }
    }

    fun fetchLyricsForYouTubeTrack(track: YouTubeTrack) {
        _ytLyricsState.value = UiState.Loading
        _ytAiLyricsState.value = UiState.Idle
        _ytLyricsSource.value = ""
        viewModelScope.launch {
            lyricsLookupRepository.lookupLyrics(track.title, track.artist)
                .onSuccess { fetched ->
                    _ytLyricsSource.value = fetched.source
                    _ytLyricsState.value = UiState.Success(fetched.lines)
                }
                .onFailure { e ->
                    _ytLyricsSource.value = ""
                    _ytLyricsState.value = UiState.Error(
                        e.message ?: "No authorized lyrics found yet. Use Lyric Studio to paste lyrics."
                    )
                }
        }
    }

    fun aiTranslateYouTubeLyrics(track: YouTubeTrack, lines: List<LyricLine>) {
        val raw = lines.map { it.original }.take(30).ifEmpty { return }
        _ytAiLyricsState.value = UiState.Loading
        viewModelScope.launch {
            aiRepository.translateLyricsToTelugu(track.language, raw, 240_000L)
                .onSuccess { translated ->
                    // Preserve original LRCLIB timestamps when line counts match
                    val merged = translated.mapIndexed { idx, aiLine ->
                        val originalTs = lines.getOrNull(idx)?.timeMs ?: aiLine.timeMs
                        aiLine.copy(timeMs = originalTs)
                    }
                    _ytLyricsState.value = UiState.Success(merged)
                    _ytLyricsSource.value = "${_ytLyricsSource.value.ifBlank { "Lyrics" }} · Gemini Telugu"
                    _ytAiLyricsState.value = UiState.Success(merged)
                    showMessage("Telugu translation & pronunciation ready!")
                }
                .onFailure { e ->
                    _ytAiLyricsState.value = UiState.Error(e.localizedMessage ?: "AI translation failed.")
                }
        }
    }

    fun aiTranslateYouTubeCustomLyrics(track: YouTubeTrack, rawText: String) {
        val raw = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(30)
        if (raw.isEmpty()) {
            _ytAiLyricsState.value = UiState.Error("Enter at least one lyric line.")
            return
        }
        _ytAiLyricsState.value = UiState.Loading
        viewModelScope.launch {
            aiRepository.translateLyricsToTelugu(track.language, raw, 240_000L)
                .onSuccess { translated ->
                    _ytLyricsState.value = UiState.Success(translated)
                    _ytLyricsSource.value = "Custom · Gemini Telugu"
                    _ytAiLyricsState.value = UiState.Success(translated)
                    showMessage("Translated ${translated.size} lines to Telugu")
                }
                .onFailure { e ->
                    _ytAiLyricsState.value = UiState.Error(e.localizedMessage ?: "AI translation failed.")
                }
        }
    }

    /** Lightweight reference object only — never copied into Firestore /songs catalog. */
    fun toSongRef(track: YouTubeTrack): Song = Song(
        id = track.songReferenceId,
        title = track.title,
        artist = track.artist,
        album = track.movieOrAlbum,
        movie = track.movieOrAlbum,
        language = track.language,
        category = track.category,
        coverKey = "global_orb",
        sourceFormat = "YouTube Video"
    )

    fun toggleFavoriteYouTube(track: YouTubeTrack) {
        toggleFavorite(toSongRef(track))
    }

    fun recordYouTubeHistory(track: YouTubeTrack) {
        viewModelScope.launch {
            musicRepository.recordHistory(toSongRef(track))
        }
    }

    override fun onCleared() {
        audioPlayer.release()
        super.onCleared()
    }
}
