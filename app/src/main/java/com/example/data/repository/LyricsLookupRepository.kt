package com.example.data.repository

import android.util.Log
import com.example.data.model.LyricLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "LyricsLookupRepo"
private const val LRCLIB_BASE = "https://lrclib.net/api"

data class FetchedLyrics(
    val source: String,
    val lines: List<LyricLine>,
    val synced: Boolean
)

/**
 * Authorized public lyrics metadata client backed by LRCLIB (lrclib.net).
 * Retrieves timestamped LRC or plain lyrics by cleaned song title and artist.
 */
class LyricsLookupRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val cache = LinkedHashMap<String, FetchedLyrics>()

    suspend fun lookupLyrics(title: String, artist: String): Result<FetchedLyrics> = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        val cleanArtist = artist.trim()
        val key = "${cleanTitle.lowercase()}|${cleanArtist.lowercase()}"
        cache[key]?.let { return@withContext Result.success(it) }

        try {
            // 1. Try exact lookup
            val exactUrl = "$LRCLIB_BASE/get".toHttpUrl().newBuilder()
                .addQueryParameter("track_name", cleanTitle)
                .addQueryParameter("artist_name", cleanArtist)
                .build()
            val exactResult = fetchJson(exactUrl.toString())
            val fromExact = exactResult?.let { parseItem(JSONObject(it)) }
            if (fromExact != null && fromExact.lines.isNotEmpty()) {
                cache[key] = fromExact
                return@withContext Result.success(fromExact)
            }

            // 2. Fallback to search
            val searchUrl = "$LRCLIB_BASE/search".toHttpUrl().newBuilder()
                .addQueryParameter("q", "$cleanTitle $cleanArtist".trim())
                .build()
            val searchBody = fetchJson(searchUrl.toString())
            if (searchBody != null) {
                val arr = JSONArray(searchBody)
                for (i in 0 until arr.length()) {
                    val parsed = parseItem(arr.getJSONObject(i))
                    if (parsed.lines.isNotEmpty()) {
                        cache[key] = parsed
                        return@withContext Result.success(parsed)
                    }
                }
            }
            Result.failure(NoSuchElementException("No authorized lyrics found yet for \"$cleanTitle\". Use AI Telugu or paste lyrics below."))
        } catch (e: Exception) {
            Log.w(TAG, "Lyrics lookup failed for $cleanTitle", e)
            Result.failure(e)
        }
    }

    private fun fetchJson(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "GlobalMusicAndroid/1.0")
            .get()
            .build()
        client.newCall(req).execute().use { res ->
            return if (res.isSuccessful) res.body?.string() else null
        }
    }

    private fun parseItem(obj: JSONObject): FetchedLyrics {
        val synced = obj.optString("syncedLyrics", "").trim()
        if (synced.isNotEmpty()) {
            val lines = parseLrc(synced)
            if (lines.isNotEmpty()) {
                return FetchedLyrics(source = "LRCLIB Synced", lines = lines, synced = true)
            }
        }
        val plain = obj.optString("plainLyrics", "").trim()
        val plainLines = plain.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(80)
        return FetchedLyrics(
            source = "LRCLIB Plain",
            lines = plainLines.mapIndexed { idx, txt ->
                LyricLine(timeMs = idx * 4500L, original = txt)
            },
            synced = false
        )
    }

    private fun parseLrc(lrc: String): List<LyricLine> {
        val regex = Regex("\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?]\\s*(.*)")
        return lrc.lines().mapNotNull { line ->
            val match = regex.matchEntire(line.trim()) ?: return@mapNotNull null
            val min = match.groupValues[1].toLongOrNull() ?: 0L
            val sec = match.groupValues[2].toLongOrNull() ?: 0L
            val fracRaw = match.groupValues[3]
            val ms = when (fracRaw.length) {
                0 -> 0L
                1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                else -> fracRaw.take(3).toLongOrNull() ?: 0L
            }
            val text = match.groupValues[4].trim()
            if (text.isEmpty()) null
            else LyricLine(timeMs = (min * 60_000L) + (sec * 1_000L) + ms, original = text)
        }.sortedBy { it.timeMs }
    }
}
