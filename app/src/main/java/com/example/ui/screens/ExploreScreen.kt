package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.catalog.GlobalCatalogSeed
import com.example.data.model.Artist
import com.example.data.model.Song
import com.example.data.model.UiState
import com.example.data.model.YouTubePlaylistImport
import com.example.data.model.YouTubeQuotaStatus
import com.example.data.model.YouTubeTrack
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.SongListRow
import com.example.ui.components.YouTubeAttributionBadge
import com.example.ui.components.YouTubeTrackRow
import com.example.ui.components.formatPlays
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.NotoSansTeluguFamily
import com.example.ui.theme.WarmGold

private val YT_DISCOVERY_LANGUAGES = listOf(
    "Trending", "Telugu", "Hindi", "English", "Tamil", "Kannada",
    "Malayalam", "Punjabi", "Bengali", "Korean", "Japanese", "Spanish", "French", "Arabic"
)

@Composable
fun ExploreScreen(
    songs: List<Song>,
    artists: List<Artist>,
    favoriteIds: Set<String>,
    currentPlayingId: String?,
    ytApiKeyConfigured: Boolean,
    ytQuotaStatus: YouTubeQuotaStatus,
    selectedYtLanguage: String,
    ytDiscoveryState: UiState<List<YouTubeTrack>>,
    ytImportedPlaylists: List<YouTubePlaylistImport>,
    ytImportingPlaylist: Boolean,
    onDiscoverYouTube: (String, Boolean) -> Unit,
    onImportYouTubePlaylist: (String) -> Unit,
    onRemoveImportedPlaylist: (String) -> Unit,
    onPlayYouTubeTrack: (YouTubeTrack) -> Unit,
    onToggleFavoriteYouTube: (YouTubeTrack) -> Unit,
    onAddYouTubeToPlaylist: (YouTubeTrack) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onOpenArtist: (Artist) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedLanguage by remember { mutableStateOf("All") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showImportDialog by remember { mutableStateOf(false) }
    var playlistUrlInput by remember { mutableStateOf("") }
    var showAllYtTracks by remember { mutableStateOf(false) }

    LaunchedEffect(ytApiKeyConfigured) {
        if (ytApiKeyConfigured && ytDiscoveryState is UiState.Idle) {
            onDiscoverYouTube(selectedYtLanguage, false)
        }
    }

    val filteredCharts = remember(songs, selectedLanguage, selectedCategory) {
        songs.filter { s ->
            (selectedLanguage == "All" || s.language.equals(selectedLanguage, true)) &&
                (selectedCategory == "All" || s.category.equals(selectedCategory, true))
        }.sortedByDescending { it.playCount }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 170.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("Explore World Music", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "15+ languages · YouTube Music Discovery · Global Charts",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // YouTube Music Discovery Section (YouTube Data API v3 + IFrame Player)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .border(
                        1.dp,
                        Brush.horizontalGradient(
                            listOf(CoralAlert.copy(alpha = 0.45f), ElectricViolet.copy(alpha = 0.35f))
                        ),
                        RoundedCornerShape(20.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(vertical = 14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("YouTube Discovery", style = MaterialTheme.typography.titleLarge)
                                YouTubeAttributionBadge()
                            }
                            Text(
                                text = "Quota: ${ytQuotaStatus.unitsUsed} / ${ytQuotaStatus.dailyLimit} units" +
                                    if (ytQuotaStatus.lastCacheHit) " · Cached" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ytApiKeyConfigured) EmeraldLive else WarmGold
                            )
                        }
                        IconButton(
                            onClick = { onDiscoverYouTube(selectedYtLanguage, true) },
                            enabled = ytApiKeyConfigured,
                            modifier = Modifier.testTag("yt_refresh_discovery_btn")
                        ) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Refresh YouTube discovery",
                                tint = if (ytApiKeyConfigured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(YT_DISCOVERY_LANGUAGES) { lang ->
                            FilterChip(
                                selected = selectedYtLanguage == lang,
                                onClick = {
                                    showAllYtTracks = false
                                    onDiscoverYouTube(lang, false)
                                },
                                label = { Text(lang) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CoralAlert,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("yt_lang_chip_${lang.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showImportDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            enabled = ytApiKeyConfigured && !ytImportingPlaylist,
                            modifier = Modifier.height(48.dp).testTag("yt_import_playlist_btn")
                        ) {
                            if (ytImportingPlaylist) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("Import Public Playlist")
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (!ytApiKeyConfigured) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(WarmGold.copy(alpha = 0.14f))
                                .padding(12.dp)
                        ) {
                            Icon(Icons.Default.CloudQueue, contentDescription = null, tint = WarmGold)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "YouTube Data API v3 Key Needed",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = WarmGold
                                )
                                Text(
                                    "Add YOUTUBE_API_KEY in the Secrets panel in AI Studio to automatically discover trending & multilingual music videos and import public playlists.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        when (ytDiscoveryState) {
                            is UiState.Loading -> {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                                ) {
                                    CircularProgressIndicator(color = CoralAlert)
                                }
                            }
                            is UiState.Error -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = ytDiscoveryState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CoralAlert
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    TextButton(onClick = { onDiscoverYouTube(selectedYtLanguage, true) }) {
                                        Text("Retry")
                                    }
                                }
                            }
                            is UiState.Success -> {
                                val tracks = ytDiscoveryState.data
                                val visibleTracks = if (showAllYtTracks) tracks else tracks.take(5)
                                if (tracks.isEmpty()) {
                                    Text(
                                        "No music videos found for $selectedYtLanguage.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                } else {
                                    visibleTracks.forEach { track ->
                                        YouTubeTrackRow(
                                            track = track,
                                            isFavorite = favoriteIds.contains(track.songReferenceId),
                                            onPlay = { onPlayYouTubeTrack(track) },
                                            onToggleFavorite = { onToggleFavoriteYouTube(track) },
                                            onAddToPlaylist = { onAddYouTubeToPlaylist(track) },
                                            modifier = Modifier.padding(horizontal = 6.dp)
                                        )
                                    }
                                    if (tracks.size > 5) {
                                        TextButton(
                                            onClick = { showAllYtTracks = !showAllYtTracks },
                                            modifier = Modifier.align(Alignment.CenterHorizontally)
                                        ) {
                                            Icon(
                                                if (showAllYtTracks) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (showAllYtTracks) "Show less" else "Show all ${tracks.size} videos")
                                        }
                                    }
                                }
                            }
                            is UiState.Idle -> {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                                ) {
                                    Button(
                                        onClick = { onDiscoverYouTube(selectedYtLanguage, false) },
                                        colors = ButtonDefaults.buttonColors(containerColor = CoralAlert),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Default.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Load $selectedYtLanguage Music Videos")
                                    }
                                }
                            }
                        }
                    }

                    // Imported Public YouTube Playlists
                    if (ytImportedPlaylists.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Imported Public Playlists",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                        ytImportedPlaylists.forEach { pl ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pl.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "${pl.channelTitle} · ${pl.tracks.size} videos · YouTube Public",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onRemoveImportedPlaylist(pl.playlistId) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Remove imported playlist")
                                        }
                                    }
                                    pl.tracks.take(4).forEach { track ->
                                        YouTubeTrackRow(
                                            track = track,
                                            isFavorite = favoriteIds.contains(track.songReferenceId),
                                            onPlay = { onPlayYouTubeTrack(track) },
                                            onToggleFavorite = { onToggleFavoriteYouTube(track) },
                                            onAddToPlaylist = { onAddYouTubeToPlaylist(track) },
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Powered by official YouTube Data API v3 & IFrame Player. Streams directly from YouTube with no downloading or ad bypassing.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp)
                    )
                }
            }
        }

        // World Languages Grid
        item {
            Text(
                "Languages of the World",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(8.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                GlobalCatalogSeed.supportedLanguages.chunked(3).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        rowItems.forEach { lang ->
                            val selected = selectedLanguage == lang.name
                            val count = songs.count { it.language.equals(lang.name, true) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(lang.accentHex).copy(alpha = if (selected) 0.55f else 0.22f),
                                                MaterialTheme.colorScheme.surfaceContainer
                                            )
                                        )
                                    )
                                    .then(
                                        if (selected) Modifier.border(
                                            1.5.dp,
                                            Color(lang.accentHex),
                                            RoundedCornerShape(14.dp)
                                        ) else Modifier
                                    )
                                    .clickable {
                                        selectedLanguage = if (selected) "All" else lang.name
                                    }
                                    .padding(horizontal = 10.dp, vertical = 12.dp)
                            ) {
                                Column {
                                    Text(
                                        text = lang.nativeScript,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        fontFamily = NotoSansTeluguFamily,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${lang.name} · $count",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        // Category Filter Row
        item {
            Column {
                Text(
                    "Categories",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(6.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val cats = listOf("All") + GlobalCatalogSeed.homeCategories
                    items(cats) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        // Artist Profiles strip
        item {
            Column {
                Text(
                    "Featured Artists",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(artists, key = { it.id }) { artist ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .width(156.dp)
                                .clickable { onOpenArtist(artist) }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                AlbumArtwork(
                                    coverKey = artist.coverKey,
                                    contentDescription = artist.name,
                                    cornerRadius = 36.dp,
                                    modifier = Modifier.size(64.dp).clip(CircleShape)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(artist.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${artist.primaryLanguage} · ${formatPlays(artist.monthlyListeners)}/mo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Charts Header
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                Text(
                    text = if (selectedLanguage == "All") "Top Global Charts" else "$selectedLanguage Chart",
                    style = MaterialTheme.typography.titleLarge
                )
                if (selectedLanguage != "All" || selectedCategory != "All") {
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            selectedLanguage = "All"
                            selectedCategory = "All"
                        }.padding(8.dp)
                    )
                }
            }
        }

        itemsIndexed(filteredCharts, key = { _, s -> "chart_${s.id}" }) { idx, song ->
            SongListRow(
                song = song,
                rank = idx + 1,
                isPlayingCurrent = currentPlayingId == song.id,
                isFavorite = favoriteIds.contains(song.id),
                onPlay = { onPlaySong(song, filteredCharts) },
                onToggleFavorite = { onToggleFavorite(song) },
                onMoreClick = { onAddToPlaylist(song) },
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Public YouTube Playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Paste a public YouTube playlist URL or playlist ID (e.g., PL...). Private playlists are not supported.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = playlistUrlInput,
                        onValueChange = { playlistUrlInput = it },
                        label = { Text("Playlist URL or ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("yt_playlist_url_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (playlistUrlInput.isNotBlank()) {
                            onImportYouTubePlaylist(playlistUrlInput.trim())
                            playlistUrlInput = ""
                            showImportDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAlert)
                ) {
                    Text("Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
