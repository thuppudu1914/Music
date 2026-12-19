package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MainTab(val label: String) {
    HOME("Home"),
    SEARCH("Search"),
    EXPLORE("Explore"),
    MY_MUSIC("My Music"),
    PROFILE("Profile")
}

enum class SearchScope(val label: String) {
    ALL("All"),
    SONG("Song"),
    SINGER("Singer"),
    MOVIE("Movie"),
    ALBUM("Album"),
    LANGUAGE("Language"),
    LYRICS("Lyrics"),
    DIRECTOR("Director")
}

enum class LyricsDisplayMode(val label: String) {
    ALL("All Layers"),
    MEANING("Meaning"),
    PRONUNCIATION("Telugu Script"),
    ORIGINAL("Original")
}

enum class RepeatMode(val label: String) {
    OFF("Off"),
    ALL("Repeat All"),
    ONE("Repeat One")
}

enum class EqPreset(
    val label: String,
    val bandLevelsDb: List<Int>
) {
    FLAT("Flat", listOf(0, 0, 0, 0, 0)),
    BASS_BOOST("Bass Boost", listOf(5, 4, 1, 0, 1)),
    VOCAL_CLARITY("Vocal", listOf(-1, 1, 4, 3, 1)),
    CLASSICAL("Classical", listOf(2, 1, 0, 2, 3)),
    NIGHT_LOFI("Night Soft", listOf(3, 2, -1, -2, -2))
}

enum class SleepTimerOption(val label: String, val minutes: Int) {
    OFF("Off", 0),
    FIVE("5 min", 5),
    FIFTEEN("15 min", 15),
    THIRTY("30 min", 30),
    SIXTY("60 min", 60)
}

enum class AudioQualityTier(
    val key: String,
    val label: String,
    val spec: String,
    val requiresHardwareSupport: Boolean = false
) {
    NORMAL("Normal", "Normal Quality", "96 kbps AAC · Data Saver"),
    HIGH("High", "High Quality", "160 kbps AAC · Balanced"),
    VERY_HIGH("Very High", "Very High Quality", "320 kbps AAC · Studio"),
    LOSSLESS("Lossless", "Lossless Audio", "24-bit / 48 kHz PCM · Master"),
    SPATIAL("Spatial", "Dolby Atmos / Spatial", "E-AC-3 JOC · Compatible Hardware Only", true)
}

data class DeviceAudioCapabilities(
    val hasSpatializerApi: Boolean = false,
    val spatializerAvailable: Boolean = false,
    val spatializerEnabled: Boolean = false,
    val immersiveAudioLevelLabel: String = "Unavailable",
    val hasDolbyAtmosDecoder: Boolean = false,
    val connectedOutputLabel: String = "Built-in Speaker",
    val outputIsHeadphonesOrTheater: Boolean = false,
    val androidVersionLabel: String = ""
) {
    val canPlayGenuineAtmos: Boolean
        get() = hasDolbyAtmosDecoder && (spatializerAvailable || outputIsHeadphonesOrTheater)
}

@Keep
@IgnoreExtraProperties
data class LyricLine(
    val timeMs: Long = 0L,
    val original: String = "",
    val teluguTranslation: String = "",
    val teluguTransliteration: String = ""
)

@Keep
@IgnoreExtraProperties
data class Song(
    @DocumentId val id: String = "",
    val ownerId: String = "global_catalog",
    val visibility: String = "PUBLIC",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val movie: String = "",
    val musicDirector: String = "",
    val language: String = "Telugu",
    val category: String = "Melody",
    val durationMs: Long = 60000L,
    val coverKey: String = "telugu_lamps",
    val streamUrl: String = "",
    val audioPreset: String = "telugu_raga",
    val playCount: Long = 0L,
    val releaseYear: Long = 2025L,
    val atmosAvailable: Boolean = false,
    val sourceFormat: String = "Stereo PCM · 44.1 kHz",
    val lyricsLines: List<LyricLine> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Artist(
    @DocumentId val id: String = "",
    val ownerId: String = "global_catalog",
    val visibility: String = "PUBLIC",
    val name: String = "",
    val primaryLanguage: String = "Telugu",
    val bio: String = "",
    val coverKey: String = "telugu_lamps",
    val monthlyListeners: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Listener",
    val email: String = "",
    val photoUrl: String = "",
    val preferredLanguage: String = "Telugu",
    val lyricsFontScale: Double = 1.0,
    val darkMode: Boolean = true,
    val audioQuality: String = "High",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteSong(
    @DocumentId val id: String = "",
    val songId: String = "",
    val title: String = "",
    val artist: String = "",
    val language: String = "Telugu",
    @ServerTimestamp val addedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Playlist(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val coverKey: String = "global_orb",
    val songIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HistoryEntry(
    @DocumentId val id: String = "",
    val songId: String = "",
    val title: String = "",
    val artist: String = "",
    val language: String = "Telugu",
    val coverKey: String = "telugu_lamps",
    @ServerTimestamp val playedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val songId: String = "",
    val songTitle: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class LanguageInfo(
    val name: String,
    val nativeScript: String,
    val accentHex: Long
)
