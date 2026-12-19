package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.catalog.GlobalCatalogSeed
import com.example.data.model.Artist
import com.example.data.model.ContentReport
import com.example.data.model.FavoriteSong
import com.example.data.model.HistoryEntry
import com.example.data.model.Playlist
import com.example.data.model.Song
import com.example.data.model.UserProfile
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val ADMIN_EMAIL = "srinuthuppudu19@gmail.com"

class MusicRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun safeFirestoreCatch(uid: String, op: OperationType, path: String, error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // --- User Profile ---
    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid).snapshots()
                .map { doc ->
                    if (doc.exists()) doc.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .catch { e ->
                    safeFirestoreCatch(uid, OperationType.GET, path, e)
                    throw e
                }
        )
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        var path = "users/unknown"
        return try {
            val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
            val uid = user.uid
            val ref = db.collection("users").document(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to (user.displayName?.take(80)?.ifBlank { "Global Listener" } ?: "Global Listener"),
                    "email" to (user.email.orEmpty().take(120)),
                    "photoUrl" to (user.photoUrl?.toString().orEmpty().take(500)),
                    "preferredLanguage" to "Telugu",
                    "lyricsFontScale" to 1.0,
                    "darkMode" to true,
                    "audioQuality" to "High",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        preferredLanguage: String? = null,
        lyricsFontScale: Double? = null,
        darkMode: Boolean? = null,
        audioQuality: String? = null
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            preferredLanguage?.let { updates["preferredLanguage"] = it.take(40) }
            lyricsFontScale?.let { updates["lyricsFontScale"] = it.coerceIn(0.8, 1.8) }
            darkMode?.let { updates["darkMode"] = it }
            audioQuality?.let { updates["audioQuality"] = it }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Favorites ---
    fun observeFavorites(uid: String): Flow<List<FavoriteSong>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/favorites"
        emitAll(
            db.collection("users").document(uid).collection("favorites").snapshots()
                .map { snap -> snap.toObjects(FavoriteSong::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { e ->
                    safeFirestoreCatch(uid, OperationType.LIST, path, e)
                    throw e
                }
        )
    }

    suspend fun toggleFavorite(song: Song, currentlyFavorite: Boolean): Result<Unit> {
        var path = "users/unknown/favorites/${song.id}"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeDocId(song.id)
            val ref = db.collection("users").document(uid).collection("favorites").document(safeId)
            path = ref.path
            if (currentlyFavorite) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "songId" to safeId,
                        "title" to song.title.take(120).ifBlank { "Untitled" },
                        "artist" to song.artist.take(120).ifBlank { "Unknown" },
                        "language" to song.language.take(40).ifBlank { "Telugu" },
                        "addedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Playlists ---
    fun observePlaylists(uid: String): Flow<List<Playlist>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/playlists"
        emitAll(
            db.collection("users").document(uid).collection("playlists").snapshots()
                .map { snap -> snap.toObjects(Playlist::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { e ->
                    safeFirestoreCatch(uid, OperationType.LIST, path, e)
                    throw e
                }
        )
    }

    suspend fun createPlaylist(name: String, description: String, coverKey: String): Result<Unit> {
        var path = "users/unknown/playlists"
        return try {
            val uid = requireUserId()
            val trimmed = name.trim().take(80)
            require(trimmed.isNotEmpty()) { "Playlist name cannot be empty." }
            val ref = db.collection("users").document(uid).collection("playlists").document()
            path = ref.path
            ref.set(
                mapOf(
                    "name" to trimmed,
                    "description" to description.trim().take(300),
                    "coverKey" to coverKey.take(60).ifBlank { "global_orb" },
                    "songIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlaylistSongs(playlistId: String, songIds: List<String>): Result<Unit> {
        var path = "users/unknown/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("playlists").document(playlistId)
            path = ref.path
            ref.update(
                mapOf(
                    "songIds" to songIds.distinct().take(100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        var path = "users/unknown/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("playlists").document(playlistId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Recently Played History ---
    fun observeHistory(uid: String): Flow<List<HistoryEntry>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/history"
        emitAll(
            db.collection("users").document(uid).collection("history").snapshots()
                .map { snap ->
                    snap.toObjects(HistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.playedAt?.toDate()?.time ?: 0L }
                        .take(30)
                }
                .catch { e ->
                    safeFirestoreCatch(uid, OperationType.LIST, path, e)
                    throw e
                }
        )
    }

    suspend fun recordHistory(song: Song): Result<Unit> {
        var path = "users/unknown/history"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeDocId(song.id)
            val ref = db.collection("users").document(uid).collection("history").document(safeId)
            path = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "title" to song.title.take(120),
                        "artist" to song.artist.take(120),
                        "language" to song.language.take(40),
                        "coverKey" to song.coverKey.take(60),
                        "playedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "songId" to safeId,
                        "title" to song.title.take(120),
                        "artist" to song.artist.take(120),
                        "language" to song.language.take(40),
                        "coverKey" to song.coverKey.take(60),
                        "playedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Global Song Catalog (Aligned with rule: whereEqualTo("visibility", "PUBLIC")) ---
    fun observeCloudSongs(uid: String): Flow<List<Song>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "songs"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap -> snap.toObjects(Song::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { e ->
                    safeFirestoreCatch(uid, OperationType.LIST, path, e)
                    emit(emptyList())
                }
        )
    }

    suspend fun upsertSong(song: Song): Result<Unit> {
        var path = "songs"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeDocId(song.id.ifBlank { "song_${System.currentTimeMillis()}" })
            val ref = db.collection("songs").document(safeId)
            path = ref.path
            val existing = ref.get().await()
            val lyricsMaps = song.lyricsLines.take(200).map { line ->
                mapOf(
                    "timeMs" to line.timeMs,
                    "original" to line.original.take(260),
                    "teluguTranslation" to line.teluguTranslation.take(260),
                    "teluguTransliteration" to line.teluguTransliteration.take(260)
                )
            }
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "visibility" to song.visibility.ifBlank { "PUBLIC" },
                        "title" to song.title.trim().take(120),
                        "artist" to song.artist.trim().take(120),
                        "album" to song.album.trim().take(120),
                        "movie" to song.movie.trim().take(120),
                        "musicDirector" to song.musicDirector.trim().take(120),
                        "language" to song.language.trim().take(40),
                        "category" to song.category.trim().take(40),
                        "durationMs" to song.durationMs.coerceIn(1000L, 3_600_000L),
                        "coverKey" to song.coverKey.trim().take(60),
                        "streamUrl" to song.streamUrl.trim().take(500),
                        "audioPreset" to song.audioPreset.trim().take(60),
                        "playCount" to song.playCount.coerceAtLeast(0L),
                        "releaseYear" to song.releaseYear.coerceIn(1900L, 2100L),
                        "atmosAvailable" to song.atmosAvailable,
                        "sourceFormat" to song.sourceFormat.take(40),
                        "lyricsLines" to lyricsMaps,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "ownerId" to uid,
                        "visibility" to "PUBLIC",
                        "title" to song.title.trim().take(120),
                        "artist" to song.artist.trim().take(120),
                        "album" to song.album.trim().take(120),
                        "movie" to song.movie.trim().take(120),
                        "musicDirector" to song.musicDirector.trim().take(120),
                        "language" to song.language.trim().take(40),
                        "category" to song.category.trim().take(40),
                        "durationMs" to song.durationMs.coerceIn(1000L, 3_600_000L),
                        "coverKey" to song.coverKey.trim().take(60),
                        "streamUrl" to song.streamUrl.trim().take(500),
                        "audioPreset" to song.audioPreset.trim().take(60),
                        "playCount" to song.playCount.coerceAtLeast(0L),
                        "releaseYear" to song.releaseYear.coerceIn(1900L, 2100L),
                        "atmosAvailable" to song.atmosAvailable,
                        "sourceFormat" to song.sourceFormat.take(40),
                        "lyricsLines" to lyricsMaps,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSong(songId: String): Result<Unit> {
        var path = "songs/$songId"
        return try {
            requireUserId()
            val ref = db.collection("songs").document(songId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncStarterCatalogToCloud(): Result<Int> {
        var synced = 0
        for (song in GlobalCatalogSeed.starterSongs) {
            val res = upsertSong(song)
            if (res.isSuccess) synced++ else return Result.failure(res.exceptionOrNull() ?: Exception("Sync failed"))
        }
        return Result.success(synced)
    }

    // --- Artists ---
    fun observeCloudArtists(uid: String): Flow<List<Artist>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "artists"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap -> snap.toObjects(Artist::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { e ->
                    safeFirestoreCatch(uid, OperationType.LIST, path, e)
                    emit(emptyList())
                }
        )
    }

    suspend fun upsertArtist(artist: Artist): Result<Unit> {
        var path = "artists"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeDocId(artist.id.ifBlank { "art_${System.currentTimeMillis()}" })
            val ref = db.collection("artists").document(safeId)
            path = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "visibility" to artist.visibility.ifBlank { "PUBLIC" },
                        "name" to artist.name.trim().take(100),
                        "primaryLanguage" to artist.primaryLanguage.trim().take(40),
                        "bio" to artist.bio.trim().take(600),
                        "coverKey" to artist.coverKey.trim().take(60),
                        "monthlyListeners" to artist.monthlyListeners.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "ownerId" to uid,
                        "visibility" to "PUBLIC",
                        "name" to artist.name.trim().take(100),
                        "primaryLanguage" to artist.primaryLanguage.trim().take(40),
                        "bio" to artist.bio.trim().take(600),
                        "coverKey" to artist.coverKey.trim().take(60),
                        "monthlyListeners" to artist.monthlyListeners.coerceAtLeast(0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Reports ---
    fun observeReports(uid: String, isAdmin: Boolean): Flow<List<ContentReport>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "reports"
        val query = if (isAdmin) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ContentReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { e ->
                    safeFirestoreCatch(uid, OperationType.LIST, path, e)
                    emit(emptyList())
                }
        )
    }

    suspend fun submitReport(song: Song, reason: String, details: String): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            val ref = db.collection("reports").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "songId" to sanitizeDocId(song.id),
                    "songTitle" to song.title.take(120),
                    "reason" to reason.trim().take(80).ifBlank { "Lyrics Correction" },
                    "details" to details.trim().take(600),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveReport(reportId: String, status: String): Result<Unit> {
        var path = "reports/$reportId"
        return try {
            requireUserId()
            val ref = db.collection("reports").document(reportId)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to if (status == "RESOLVED") "RESOLVED" else "OPEN",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "item_${System.currentTimeMillis()}" }
    }
}
