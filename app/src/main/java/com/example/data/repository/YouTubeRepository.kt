package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.YouTubePlaylistImport
import com.example.data.model.YouTubeQuotaStatus
import com.example.data.model.YouTubeTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "YouTubeRepository"
private const val BASE_URL = "https://www.googleapis.com/youtube/v3"
private const val PLACEHOLDER_KEY = "YOUR_YOUTUBE_DATA_API_V3_KEY"
private const val CACHE_TTL_MS = 30L * 60L * 1000L // 30 minutes cache to conserve quota
private const val SOFT_QUOTA_LIMIT = 8_500

class YouTubeRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val prefs = context.applicationContext.getSharedPreferences("yt_quota_cache", Context.MODE_PRIVATE)

    private data class CacheEntry<T>(val data: T, val timestampMs: Long)

    private val searchCache = LinkedHashMap<String, CacheEntry<List<YouTubeTrack>>>()
    private val playlistCache = LinkedHashMap<String, CacheEntry<YouTubePlaylistImport>>()

    private fun apiKey(): String = BuildConfig.YOUTUBE_API_KEY.trim()

    fun isApiKeyConfigured(): Boolean {
        val key = apiKey()
        return key.isNotEmpty() && !key.equals(PLACEHOLDER_KEY, ignoreCase = true)
    }

    fun getQuotaStatus(lastCacheHit: Boolean = false): YouTubeQuotaStatus {
        val today = todayKey()
        val storedDate = prefs.getString("quota_date", "") ?: ""
        val units = if (storedDate == today) prefs.getInt("quota_units", 0) else 0
        return YouTubeQuotaStatus(dateKey = today, unitsUsed = units, lastCacheHit = lastCacheHit)
    }

    private fun recordQuota(cost: Int) {
        val today = todayKey()
        val storedDate = prefs.getString("quota_date", "") ?: ""
        val current = if (storedDate == today) prefs.getInt("quota_units", 0) else 0
        prefs.edit()
            .putString("quota_date", today)
            .putInt("quota_units", current + cost)
            .apply()
    }

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun ensureQuotaAvailable(cost: Int) {
        if (!isApiKeyConfigured()) {
            throw IllegalStateException(
                "YouTube API key not configured. Add YOUTUBE_API_KEY in the Secrets panel in AI Studio to enable automatic YouTube discovery and search."
            )
        }
        val status = getQuotaStatus()
        if (status.unitsUsed + cost > SOFT_QUOTA_LIMIT) {
            throw IllegalStateException(
                "Daily YouTube API safety quota reached (${status.unitsUsed}/10,000 units). Showing cached results until tomorrow."
            )
        }
    }

    suspend fun discoverMusicByLanguage(
        language: String,
        forceRefresh: Boolean = false
    ): Result<Pair<List<YouTubeTrack>, Boolean>> = withContext(Dispatchers.IO) {
        val cacheKey = "discover_${language.lowercase(Locale.US)}"
        if (!forceRefresh) {
            searchCache[cacheKey]?.let { entry ->
                if (System.currentTimeMillis() - entry.timestampMs < CACHE_TTL_MS) {
                    return@withContext Result.success(entry.data to true)
                }
            }
        }
        val query = when (language.lowercase(Locale.US)) {
            "trending" -> "new official music video"
            "telugu" -> "latest telugu official song video"
            "hindi" -> "latest hindi bollywood official song"
            "tamil" -> "latest tamil official song video"
            "kannada" -> "latest kannada official song video"
            "malayalam" -> "latest malayalam official song video"
            "punjabi" -> "latest punjabi official music video"
            "bengali" -> "latest bengali official song video"
            "marathi" -> "latest marathi official song video"
            "urdu" -> "latest urdu official song ghazal"
            "arabic" -> "latest arabic official music video"
            "korean" -> "latest kpop official music video"
            "japanese" -> "latest jpop official music video"
            "spanish" -> "latest spanish latin official music video"
            "french" -> "latest french official music video"
            else -> "$language official music video"
        }
        val result = if (language.equals("Trending", ignoreCase = true)) {
            fetchTrendingMusicVideos(regionCode = "IN", defaultLanguage = "Multilingual")
        } else {
            executeSearch(query = query, defaultLanguage = language)
        }
        result.map { list ->
            searchCache[cacheKey] = CacheEntry(list, System.currentTimeMillis())
            list to false
        }
    }

    suspend fun searchMusicVideos(
        query: String,
        preferredLanguage: String = "Multilingual"
    ): Result<Pair<List<YouTubeTrack>, Boolean>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext Result.success(emptyList<YouTubeTrack>() to true)
        val cacheKey = "search_${trimmed.lowercase(Locale.US)}"
        searchCache[cacheKey]?.let { entry ->
            if (System.currentTimeMillis() - entry.timestampMs < CACHE_TTL_MS) {
                return@withContext Result.success(entry.data to true)
            }
        }
        executeSearch("$trimmed official audio OR song", preferredLanguage).map { list ->
            searchCache[cacheKey] = CacheEntry(list, System.currentTimeMillis())
            list to false
        }
    }

    private fun fetchTrendingMusicVideos(
        regionCode: String,
        defaultLanguage: String
    ): Result<List<YouTubeTrack>> {
        return try {
            ensureQuotaAvailable(cost = 1)
            val url = "$BASE_URL/videos".toHttpUrl().newBuilder()
                .addQueryParameter("part", "snippet,statistics")
                .addQueryParameter("chart", "mostPopular")
                .addQueryParameter("videoCategoryId", "10") // Music
                .addQueryParameter("regionCode", regionCode)
                .addQueryParameter("maxResults", "15")
                .addQueryParameter("key", apiKey())
                .build()
            val body = executeGet(url.toString())
            recordQuota(1)
            val json = JSONObject(body)
            val items = json.optJSONArray("items") ?: return Result.success(emptyList())
            val list = buildList {
                for (i in 0 until items.length()) {
                    val obj = items.getJSONObject(i)
                    val videoId = obj.optString("id")
                    val snippet = obj.optJSONObject("snippet") ?: continue
                    val stats = obj.optJSONObject("statistics")
                    val views = stats?.optString("viewCount")?.toLongOrNull() ?: 0L
                    if (videoId.isNotBlank()) {
                        add(parseTrack(videoId, snippet, defaultLanguage, views))
                    }
                }
            }
            Result.success(list)
        } catch (e: Exception) {
            Log.e(TAG, "Trending videos fetch failed", e)
            Result.failure(e)
        }
    }

    private fun executeSearch(
        query: String,
        defaultLanguage: String
    ): Result<List<YouTubeTrack>> {
        return try {
            ensureQuotaAvailable(cost = 100)
            val url = "$BASE_URL/search".toHttpUrl().newBuilder()
                .addQueryParameter("part", "snippet")
                .addQueryParameter("type", "video")
                .addQueryParameter("videoCategoryId", "10") // Music
                .addQueryParameter("videoEmbeddable", "true")
                .addQueryParameter("maxResults", "15")
                .addQueryParameter("q", query)
                .addQueryParameter("key", apiKey())
                .build()
            val body = executeGet(url.toString())
            recordQuota(100)
            val json = JSONObject(body)
            val items = json.optJSONArray("items") ?: return Result.success(emptyList())
            val list = buildList {
                for (i in 0 until items.length()) {
                    val obj = items.getJSONObject(i)
                    val videoId = obj.optJSONObject("id")?.optString("videoId").orEmpty()
                    val snippet = obj.optJSONObject("snippet") ?: continue
                    if (videoId.isNotBlank()) {
                        add(parseTrack(videoId, snippet, defaultLanguage, 0L))
                    }
                }
            }
            Result.success(list)
        } catch (e: Exception) {
            Log.e(TAG, "YouTube search failed", e)
            Result.failure(e)
        }
    }

    suspend fun importPublicPlaylist(
        urlOrId: String,
        defaultLanguage: String = "Multilingual"
    ): Result<YouTubePlaylistImport> = withContext(Dispatchers.IO) {
        val playlistId = extractPlaylistId(urlOrId)
            ?: return@withContext Result.failure(IllegalArgumentException("Enter a valid public YouTube playlist URL or ID."))

        playlistCache[playlistId]?.let { entry ->
            if (System.currentTimeMillis() - entry.timestampMs < CACHE_TTL_MS) {
                return@withContext Result.success(entry.data)
            }
        }
        try {
            ensureQuotaAvailable(cost = 2)
            // 1. Playlist metadata
            val metaUrl = "$BASE_URL/playlists".toHttpUrl().newBuilder()
                .addQueryParameter("part", "snippet")
                .addQueryParameter("id", playlistId)
                .addQueryParameter("key", apiKey())
                .build()
            val metaBody = executeGet(metaUrl.toString())
            recordQuota(1)
            val metaItem = JSONObject(metaBody).optJSONArray("items")?.optJSONObject(0)
                ?: return@withContext Result.failure(IllegalStateException("Public playlist not found or private."))
            val metaSnippet = metaItem.getJSONObject("snippet")
            val playlistTitle = metaSnippet.optString("title", "YouTube Playlist")
            val playlistChannel = metaSnippet.optString("channelTitle", "YouTube")

            // 2. Playlist items
            val itemsUrl = "$BASE_URL/playlistItems".toHttpUrl().newBuilder()
                .addQueryParameter("part", "snippet,contentDetails")
                .addQueryParameter("playlistId", playlistId)
                .addQueryParameter("maxResults", "25")
                .addQueryParameter("key", apiKey())
                .build()
            val itemsBody = executeGet(itemsUrl.toString())
            recordQuota(1)
            val itemsArr = JSONObject(itemsBody).optJSONArray("items")
            val tracks = buildList {
                if (itemsArr != null) {
                    for (i in 0 until itemsArr.length()) {
                        val obj = itemsArr.getJSONObject(i)
                        val snippet = obj.optJSONObject("snippet") ?: continue
                        val videoId = obj.optJSONObject("contentDetails")?.optString("videoId")
                            ?: snippet.optJSONObject("resourceId")?.optString("videoId")
                            .orEmpty()
                        if (videoId.isNotBlank() && !snippet.optString("title").equals("Private video", true)) {
                            add(parseTrack(videoId, snippet, defaultLanguage, 0L, playlistId))
                        }
                    }
                }
            }
            val imported = YouTubePlaylistImport(
                playlistId = playlistId,
                title = playlistTitle,
                channelTitle = playlistChannel,
                tracks = tracks
            )
            playlistCache[playlistId] = CacheEntry(imported, System.currentTimeMillis())
            Result.success(imported)
        } catch (e: Exception) {
            Log.e(TAG, "Playlist import failed", e)
            Result.failure(e)
        }
    }

    private fun executeGet(url: String): String {
        val req = Request.Builder().url(url).get().build()
        client.newCall(req).execute().use { res ->
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                val apiMsg = try {
                    JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
                } catch (_: Exception) {
                    ""
                }
                val friendly = when (res.code) {
                    403 -> if (apiMsg.contains("quota", true)) {
                        "YouTube Data API daily quota exceeded. Try again tomorrow."
                    } else {
                        "YouTube API request forbidden (${apiMsg.ifBlank { "verify YOUTUBE_API_KEY permissions" }})."
                    }
                    400 -> "Invalid YouTube API request (${apiMsg.ifBlank { "check key or query" }})."
                    else -> "YouTube API error HTTP ${res.code}"
                }
                throw IllegalStateException(friendly)
            }
            return body
        }
    }

    private fun parseTrack(
        videoId: String,
        snippet: JSONObject,
        defaultLanguage: String,
        views: Long,
        playlistId: String = ""
    ): YouTubeTrack {
        val rawTitle = decodeHtml(snippet.optString("title", "Untitled"))
        val channel = decodeHtml(snippet.optString("channelTitle", "YouTube Artist"))
        val description = snippet.optString("description", "").take(300)
        val publishedAt = snippet.optString("publishedAt", "").take(10)
        val thumbs = snippet.optJSONObject("thumbnails")
        val thumbUrl = thumbs?.optJSONObject("high")?.optString("url")
            ?: thumbs?.optJSONObject("medium")?.optString("url")
            ?: thumbs?.optJSONObject("default")?.optString("url")
            ?: "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

        val (cleanTitle, parsedArtist, movie) = parseVideoTitleMetadata(rawTitle, channel)
        val detectedLang = detectLanguageFromText(rawTitle, description, defaultLanguage)
        val category = detectCategoryFromText(rawTitle, description)

        return YouTubeTrack(
            videoId = videoId,
            title = cleanTitle,
            rawTitle = rawTitle,
            artist = parsedArtist,
            movieOrAlbum = movie,
            channelTitle = channel,
            thumbnailUrl = thumbUrl,
            language = detectedLang,
            category = category,
            publishedAt = publishedAt,
            viewCount = views,
            description = description,
            sourcePlaylistId = playlistId
        )
    }

    private fun parseVideoTitleMetadata(rawTitle: String, channel: String): Triple<String, String, String> {
        val stripped = rawTitle
            .replace(Regex("\\((?:Official|Lyrical|Full|4K|HD|Audio|Video|Music)[^)]*\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\[(?:Official|Lyrical|Full|4K|HD|Audio|Video|Music)[^]]*\\]", RegexOption.IGNORE_CASE), "")
            .trim()
        val segments = stripped.split(Regex("\\s*[|\\-–—]\\s*")).map { it.trim() }.filter { it.isNotEmpty() }
        val cleanTitle = segments.getOrNull(0)?.take(100) ?: rawTitle.take(100)
        val movie = segments.getOrNull(1)?.take(80).orEmpty()
        val artist = segments.getOrNull(2)?.take(80)
            ?: channel.replace(" - Topic", "").replace("VEVO", "", ignoreCase = true).trim().take(80)
        return Triple(cleanTitle.ifBlank { rawTitle }, artist.ifBlank { channel }, movie)
    }

    private fun detectLanguageFromText(title: String, desc: String, fallback: String): String {
        val blob = "$title $desc".lowercase(Locale.US)
        return when {
            "telugu" in blob || blob.any { it in '\u0C00'..'\u0C7F' } -> "Telugu"
            "hindi" in blob || "bollywood" in blob || blob.any { it in '\u0900'..'\u097F' } -> "Hindi"
            "tamil" in blob || blob.any { it in '\u0B80'..'\u0BFF' } -> "Tamil"
            "kannada" in blob || blob.any { it in '\u0C80'..'\u0CFF' } -> "Kannada"
            "malayalam" in blob || blob.any { it in '\u0D00'..'\u0D7F' } -> "Malayalam"
            "punjabi" in blob || blob.any { it in '\u0A00'..'\u0A7F' } -> "Punjabi"
            "bengali" in blob || blob.any { it in '\u0980'..'\u09FF' } -> "Bengali"
            "korean" in blob || "k-pop" in blob || "kpop" in blob || blob.any { it in '\uAC00'..'\uD7AF' } -> "Korean"
            "japanese" in blob || "j-pop" in blob || blob.any { it in '\u3040'..'\u30FF' } -> "Japanese"
            "arabic" in blob || blob.any { it in '\u0600'..'\u06FF' } -> "Arabic"
            "spanish" in blob || "latin" in blob -> "Spanish"
            "french" in blob -> "French"
            fallback != "Trending" && fallback != "Multilingual" -> fallback
            else -> "English"
        }
    }

    private fun detectCategoryFromText(title: String, desc: String): String {
        val blob = "$title $desc".lowercase(Locale.US)
        return when {
            "bhajan" in blob || "mantra" in blob || "devotional" in blob || "suprabhatam" in blob -> "Devotional"
            "love" in blob || "romantic" in blob || "ishq" in blob || "kadhal" in blob || "prema" in blob -> "Romantic"
            "classic" in blob || "old" in blob || "retro" in blob -> "Classic"
            "ost" in blob || "movie" in blob || "film" in blob -> "Movie"
            "melody" in blob || "acoustic" in blob -> "Melody"
            else -> "Pop / Video"
        }
    }

    private fun extractPlaylistId(input: String): String? {
        val trimmed = input.trim()
        val regex = Regex("[?&]list=([a-zA-Z0-9_\\-]+)")
        val fromUrl = regex.find(trimmed)?.groupValues?.getOrNull(1)
        val candidate = fromUrl ?: trimmed
        return candidate.takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{8,64}$")) }
    }

    private fun decodeHtml(input: String): String =
        input.replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
}
