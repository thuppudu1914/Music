package com.example.data.model

data class YouTubeTrack(
    val videoId: String,
    val title: String,
    val rawTitle: String,
    val artist: String,
    val movieOrAlbum: String = "",
    val channelTitle: String,
    val thumbnailUrl: String,
    val language: String,
    val category: String = "Music Video",
    val publishedAt: String = "",
    val viewCount: Long = 0L,
    val description: String = "",
    val sourcePlaylistId: String = ""
) {
    val songReferenceId: String
        get() = "yt_${videoId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)}"

    val youtubeUrl: String
        get() = "https://www.youtube.com/watch?v=$videoId"
}

data class YouTubePlaylistImport(
    val playlistId: String,
    val title: String,
    val channelTitle: String,
    val tracks: List<YouTubeTrack>
)

data class YouTubeQuotaStatus(
    val dateKey: String,
    val unitsUsed: Int,
    val dailyLimit: Int = 10_000,
    val lastCacheHit: Boolean = false
) {
    val remainingUnits: Int
        get() = (dailyLimit - unitsUsed).coerceAtLeast(0)
}
