package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.HistoryEntry
import com.example.data.model.Playlist
import com.example.data.model.Song
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.SongListRow
import com.example.ui.theme.EmeraldLive

private enum class LibraryTab(val label: String) {
    FAVOURITES("Favourites"),
    PLAYLISTS("Playlists"),
    OFFLINE("Offline"),
    HISTORY("History")
}

@Composable
fun MyMusicScreen(
    songs: List<Song>,
    favoriteIds: Set<String>,
    playlists: List<Playlist>,
    offlineIds: Set<String>,
    history: List<HistoryEntry>,
    currentPlayingId: String?,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onCreatePlaylist: (String, String, String) -> Unit,
    onDeletePlaylist: (Playlist) -> Unit,
    onRemoveFromPlaylist: (Playlist, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(LibraryTab.FAVOURITES) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedPlaylist by remember { mutableStateOf<Playlist?>(null) }

    val songMap = remember(songs) { songs.associateBy { it.id } }
    val favSongs = remember(songs, favoriteIds) { songs.filter { favoriteIds.contains(it.id) } }
    val offlineSongs = remember(songs, offlineIds) { songs.filter { offlineIds.contains(it.id) } }
    val historySongs = remember(history, songMap) { history.mapNotNull { songMap[it.songId] } }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text("My Music", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "${favSongs.size} favourites · ${playlists.size} playlists · ${offlineSongs.size} offline",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .testTag("create_playlist_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create playlist", tint = Color.White)
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            LibraryTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = {
                        activeTab = tab
                        selectedPlaylist = null
                    },
                    label = { Text(tab.label, maxLines = 1, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        when (activeTab) {
            LibraryTab.FAVOURITES -> {
                if (favSongs.isEmpty()) {
                    EmptyLibraryCard(Icons.Default.Favorite, "No favourites yet", "Tap the heart on any song to keep it synced across your devices.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 170.dp)) {
                        items(favSongs, key = { it.id }) { song ->
                            SongListRow(
                                song = song,
                                isPlayingCurrent = currentPlayingId == song.id,
                                isFavorite = true,
                                onPlay = { onPlaySong(song, favSongs) },
                                onToggleFavorite = { onToggleFavorite(song) },
                                onMoreClick = { onAddToPlaylist(song) }
                            )
                        }
                    }
                }
            }

            LibraryTab.PLAYLISTS -> {
                val openPl = selectedPlaylist?.let { cur -> playlists.firstOrNull { it.id == cur.id } }
                if (openPl != null) {
                    val plSongs = openPl.songIds.mapNotNull { songMap[it] }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(openPl.name, style = MaterialTheme.typography.titleLarge)
                            Text("${plSongs.size} songs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { selectedPlaylist = null }) { Text("Back") }
                    }
                    LazyColumn(contentPadding = PaddingValues(bottom = 170.dp)) {
                        items(plSongs, key = { "${openPl.id}_${it.id}" }) { song ->
                            SongListRow(
                                song = song,
                                isPlayingCurrent = currentPlayingId == song.id,
                                isFavorite = favoriteIds.contains(song.id),
                                onPlay = { onPlaySong(song, plSongs) },
                                onToggleFavorite = { onToggleFavorite(song) },
                                onMoreClick = { onRemoveFromPlaylist(openPl, song.id) }
                            )
                        }
                    }
                } else if (playlists.isEmpty()) {
                    EmptyLibraryCard(Icons.Default.QueueMusic, "Create your first playlist", "Tap + to build multilingual playlists synced to Firestore.")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 170.dp)
                    ) {
                        items(playlists, key = { it.id }) { pl ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedPlaylist = pl }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    AlbumArtwork(pl.coverKey, pl.name, cornerRadius = 12.dp, modifier = Modifier.size(58.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${pl.songIds.size} songs · ${pl.description.ifBlank { "Personal Mix" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onDeletePlaylist(pl) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete playlist", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LibraryTab.OFFLINE -> {
                if (offlineSongs.isEmpty()) {
                    EmptyLibraryCard(
                        Icons.Default.DownloadDone,
                        "No offline licensed tracks",
                        "Open any song in the player and tap Download to cache royalty-free audio locally."
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldLive.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    ) {
                        Text(
                            "Stored locally · Licensed tracks only",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldLive,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    LazyColumn(contentPadding = PaddingValues(bottom = 170.dp)) {
                        items(offlineSongs, key = { it.id }) { song ->
                            SongListRow(
                                song = song,
                                isPlayingCurrent = currentPlayingId == song.id,
                                isFavorite = favoriteIds.contains(song.id),
                                onPlay = { onPlaySong(song, offlineSongs) },
                                onToggleFavorite = { onToggleFavorite(song) },
                                onMoreClick = { onAddToPlaylist(song) }
                            )
                        }
                    }
                }
            }

            LibraryTab.HISTORY -> {
                if (historySongs.isEmpty()) {
                    EmptyLibraryCard(Icons.Default.History, "Listening history empty", "Songs you stream appear here automatically.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 170.dp)) {
                        items(historySongs, key = { "hist_${it.id}" }) { song ->
                            SongListRow(
                                song = song,
                                isPlayingCurrent = currentPlayingId == song.id,
                                isFavorite = favoriteIds.contains(song.id),
                                onPlay = { onPlaySong(song, historySongs) },
                                onToggleFavorite = { onToggleFavorite(song) },
                                onMoreClick = { onAddToPlaylist(song) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Playlist name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onCreatePlaylist(name.trim(), desc.trim(), "global_orb")
                        showCreateDialog = false
                    }
                }) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun EmptyLibraryCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(bottom = 140.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f), modifier = Modifier.size(52.dp))
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
