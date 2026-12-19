package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.catalog.GlobalCatalogSeed
import com.example.data.model.SearchScope
import com.example.data.model.Song
import com.example.data.model.UiState
import com.example.data.model.YouTubeQuotaStatus
import com.example.data.model.YouTubeTrack
import com.example.ui.components.SongListRow
import com.example.ui.components.YouTubeTrackRow
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.NotoSansTeluguFamily
import com.example.ui.theme.WarmGold

private val QUICK_YT_QUERIES = listOf("Telugu Hits", "Hindi Romantic", "English Pop", "Tamil Melody", "K-Pop", "Devotional")

@Composable
fun SearchScreen(
    songs: List<Song>,
    favoriteIds: Set<String>,
    currentPlayingId: String?,
    ytApiKeyConfigured: Boolean,
    ytQuotaStatus: YouTubeQuotaStatus,
    ytSearchState: UiState<List<YouTubeTrack>>,
    onSearchYouTube: (String) -> Unit,
    onPlayYouTubeTrack: (YouTubeTrack) -> Unit,
    onToggleFavoriteYouTube: (YouTubeTrack) -> Unit,
    onAddYouTubeToPlaylist: (YouTubeTrack) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf(SearchScope.ALL) }
    var searchYouTubeMode by remember { mutableStateOf(false) }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                query = spoken
                if (searchYouTubeMode) {
                    onSearchYouTube(spoken)
                }
            }
        }
    }

    val filtered = remember(songs, query, scope) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) songs
        else songs.filter { s ->
            when (scope) {
                SearchScope.ALL -> s.title.lowercase().contains(q) ||
                    s.artist.lowercase().contains(q) ||
                    s.movie.lowercase().contains(q) ||
                    s.album.lowercase().contains(q) ||
                    s.language.lowercase().contains(q) ||
                    s.musicDirector.lowercase().contains(q) ||
                    s.lyricsLines.any {
                        it.original.lowercase().contains(q) ||
                            it.teluguTranslation.lowercase().contains(q) ||
                            it.teluguTransliteration.lowercase().contains(q)
                    }
                SearchScope.SONG -> s.title.lowercase().contains(q)
                SearchScope.SINGER -> s.artist.lowercase().contains(q)
                SearchScope.MOVIE -> s.movie.lowercase().contains(q)
                SearchScope.ALBUM -> s.album.lowercase().contains(q)
                SearchScope.LANGUAGE -> s.language.lowercase().contains(q)
                SearchScope.DIRECTOR -> s.musicDirector.lowercase().contains(q)
                SearchScope.LYRICS -> s.lyricsLines.any {
                    it.original.lowercase().contains(q) ||
                        it.teluguTranslation.lowercase().contains(q) ||
                        it.teluguTransliteration.lowercase().contains(q)
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Text("Search", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Global catalog, Telugu lyrics & live YouTube music search",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        if (searchYouTubeMode) "Search YouTube music videos..."
                        else "Search song, lyrics or Telugu word..."
                    )
                },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        if (searchYouTubeMode && query.isNotBlank()) {
                            onSearchYouTube(query)
                        }
                    }
                ),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("search_input")
            )
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = {
                    try {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a song, singer, language or lyric")
                        }
                        voiceLauncher.launch(intent)
                    } catch (_: Exception) {
                        onMessage("Voice recognition is unavailable on this device.")
                    }
                },
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(if (searchYouTubeMode) CoralAlert else MaterialTheme.colorScheme.primary)
                    .testTag("voice_search_button")
            ) {
                Icon(Icons.Default.Mic, contentDescription = "Voice search", tint = Color.White)
            }
        }

        Spacer(Modifier.height(10.dp))

        // Source Toggle: Catalog vs YouTube
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = !searchYouTubeMode,
                onClick = { searchYouTubeMode = false },
                leadingIcon = {
                    Icon(Icons.Default.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text("Catalog") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White
                ),
                modifier = Modifier.testTag("search_source_catalog_chip")
            )
            FilterChip(
                selected = searchYouTubeMode,
                onClick = {
                    searchYouTubeMode = true
                    if (query.isNotBlank()) onSearchYouTube(query)
                },
                leadingIcon = {
                    Icon(Icons.Default.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text("YouTube") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CoralAlert,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White
                ),
                modifier = Modifier.testTag("search_source_youtube_chip")
            )
            Spacer(Modifier.weight(1f))
            if (searchYouTubeMode) {
                Text(
                    text = "${ytQuotaStatus.unitsUsed}/10k units",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (!searchYouTubeMode) {
            // Catalog Filter scope chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SearchScope.entries) { item ->
                    FilterChip(
                        selected = scope == item,
                        onClick = { scope = item },
                        label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (query.isBlank()) {
                Text(
                    "Browse Languages",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GlobalCatalogSeed.supportedLanguages.take(10)) { lang ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(lang.accentHex).copy(alpha = 0.2f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    scope = SearchScope.LANGUAGE
                                    query = lang.name
                                }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(
                                    text = lang.nativeScript,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    fontFamily = NotoSansTeluguFamily,
                                    color = Color(lang.accentHex)
                                )
                                Text(
                                    text = lang.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Text(
                text = "${filtered.size} tracks found",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            if (filtered.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize().padding(bottom = 140.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("No matching tracks", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Try another keyword or switch to the YouTube tab.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 170.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { song ->
                        SongListRow(
                            song = song,
                            isPlayingCurrent = currentPlayingId == song.id,
                            isFavorite = favoriteIds.contains(song.id),
                            onPlay = { onPlaySong(song, filtered) },
                            onToggleFavorite = { onToggleFavorite(song) },
                            onMoreClick = { onAddToPlaylist(song) }
                        )
                    }
                }
            }
        } else {
            // YouTube Music Video Search Mode
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { onSearchYouTube(query) },
                    enabled = query.isNotBlank() && ytApiKeyConfigured,
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAlert),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp).testTag("yt_search_submit_btn")
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Search YouTube")
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QUICK_YT_QUERIES) { chip ->
                    FilterChip(
                        selected = query.equals(chip, ignoreCase = true),
                        onClick = {
                            query = chip
                            onSearchYouTube(chip)
                        },
                        label = { Text(chip) }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (!ytApiKeyConfigured) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = WarmGold.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(Icons.Default.CloudQueue, contentDescription = null, tint = WarmGold)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("YouTube API Key Missing", style = MaterialTheme.typography.titleSmall, color = WarmGold)
                            Text(
                                "Add YOUTUBE_API_KEY in the Secrets panel in AI Studio to search live YouTube music videos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                when (ytSearchState) {
                    is UiState.Loading -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize().padding(bottom = 140.dp)
                        ) {
                            CircularProgressIndicator(color = CoralAlert)
                        }
                    }
                    is UiState.Error -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize().padding(bottom = 140.dp)
                        ) {
                            Text(ytSearchState.message, style = MaterialTheme.typography.bodySmall, color = CoralAlert)
                            Spacer(Modifier.height(8.dp))
                            TextButton(onClick = { onSearchYouTube(query) }) {
                                Text("Retry Search")
                            }
                        }
                    }
                    is UiState.Success -> {
                        val tracks = ytSearchState.data
                        Text(
                            text = "${tracks.size} YouTube videos",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 170.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(tracks, key = { it.videoId }) { track ->
                                YouTubeTrackRow(
                                    track = track,
                                    isFavorite = favoriteIds.contains(track.songReferenceId),
                                    onPlay = { onPlayYouTubeTrack(track) },
                                    onToggleFavorite = { onToggleFavoriteYouTube(track) },
                                    onAddToPlaylist = { onAddYouTubeToPlaylist(track) }
                                )
                            }
                        }
                    }
                    is UiState.Idle -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize().padding(bottom = 140.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.PlayCircle,
                                    contentDescription = null,
                                    tint = CoralAlert.copy(alpha = 0.7f),
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text("Search YouTube Music", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Type a song or tap a quick language chip above.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
