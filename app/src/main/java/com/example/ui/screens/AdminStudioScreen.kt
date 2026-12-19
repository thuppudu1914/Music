package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Artist
import com.example.data.model.ContentReport
import com.example.data.model.LyricLine
import com.example.data.model.Song
import com.example.ui.components.formatPlays
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.WarmGold

private enum class AdminTab(val label: String) {
    OVERVIEW("Analytics"),
    SONGS("Songs & Lyrics"),
    ARTISTS("Artists"),
    REPORTS("Reports")
}

@Composable
fun AdminStudioScreen(
    isAdmin: Boolean,
    songs: List<Song>,
    artists: List<Artist>,
    reports: List<ContentReport>,
    onBack: () -> Unit,
    onSaveSong: (Song) -> Unit,
    onDeleteSong: (String) -> Unit,
    onSyncStarterCatalog: () -> Unit,
    onSaveArtist: (Artist) -> Unit,
    onResolveReport: (String, String) -> Unit
) {
    BackHandler { onBack() }

    var activeTab by remember { mutableStateOf(AdminTab.OVERVIEW) }
    var editingSong by remember { mutableStateOf<Song?>(null) }
    var showAddSong by remember { mutableStateOf(false) }
    var showAddArtist by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Admin Studio", style = MaterialTheme.typography.headlineMedium)
                Text(
                    if (isAdmin) "Catalog, Telugu Lyrics & Moderation" else "Read-Only Preview (Admin role required to save)",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isAdmin) EmeraldLive else WarmGold
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        ) {
            AdminTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        when (activeTab) {
            AdminTab.OVERVIEW -> {
                val totalPlays = songs.sumOf { it.playCount }
                val languagesCount = songs.map { it.language }.distinct().size
                val openReports = reports.count { it.status == "OPEN" }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AnalyticsCard("Total Tracks", songs.size.toString(), Modifier.weight(1f))
                            AnalyticsCard("Languages", languagesCount.toString(), Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AnalyticsCard("Total Streams", formatPlays(totalPlays), Modifier.weight(1f))
                            AnalyticsCard("Open Reports", openReports.toString(), Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            AnalyticsCard("Artists", artists.size.toString(), Modifier.weight(1f))
                            AnalyticsCard("Telugu Lines", songs.sumOf { s -> s.lyricsLines.count { it.teluguTranslation.isNotBlank() } }.toString(), Modifier.weight(1f))
                        }
                    }
                    item {
                        Button(
                            onClick = onSyncStarterCatalog,
                            enabled = isAdmin,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Sync Starter Catalog to Cloud Firestore")
                        }
                    }
                }
            }

            AdminTab.SONGS -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Button(
                            onClick = { showAddSong = true },
                            enabled = isAdmin,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add Song with Telugu Lyrics")
                        }
                    }
                    items(songs, key = { it.id }) { song ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(song.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${song.artist} · ${song.language} · ${song.lyricsLines.size} lyric lines",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { editingSong = song }, enabled = isAdmin) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit song")
                                }
                                IconButton(onClick = { onDeleteSong(song.id) }, enabled = isAdmin) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete song", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.ARTISTS -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Button(
                            onClick = { showAddArtist = true },
                            enabled = isAdmin,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add Artist Profile")
                        }
                    }
                    items(artists, key = { it.id }) { artist ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(artist.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${artist.primaryLanguage} · ${formatPlays(artist.monthlyListeners)} monthly",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            AdminTab.REPORTS -> {
                if (reports.isEmpty()) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text("No open content or lyrics reports.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(reports, key = { it.id }) { report ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${report.songTitle} · ${report.reason}", style = MaterialTheme.typography.titleSmall)
                                        if (report.details.isNotBlank()) {
                                            Text(report.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(
                                            report.status,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (report.status == "RESOLVED") EmeraldLive else WarmGold
                                        )
                                    }
                                    if (isAdmin && report.status == "OPEN") {
                                        IconButton(onClick = { onResolveReport(report.id, "RESOLVED") }) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = "Mark resolved", tint = EmeraldLive)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSong || editingSong != null) {
        val base = editingSong
        var title by remember { mutableStateOf(base?.title.orEmpty()) }
        var artist by remember { mutableStateOf(base?.artist.orEmpty()) }
        var language by remember { mutableStateOf(base?.language ?: "Telugu") }
        var category by remember { mutableStateOf(base?.category ?: "Melody") }
        var movie by remember { mutableStateOf(base?.movie.orEmpty()) }
        var director by remember { mutableStateOf(base?.musicDirector.orEmpty()) }
        var streamUrl by remember { mutableStateOf(base?.streamUrl.orEmpty()) }
        var originalLine by remember { mutableStateOf(base?.lyricsLines?.firstOrNull()?.original.orEmpty()) }
        var teluguMeaning by remember { mutableStateOf(base?.lyricsLines?.firstOrNull()?.teluguTranslation.orEmpty()) }
        var teluguTranslit by remember { mutableStateOf(base?.lyricsLines?.firstOrNull()?.teluguTransliteration.orEmpty()) }
        var atmosLicensed by remember { mutableStateOf(base?.atmosAvailable ?: false) }

        AlertDialog(
            onDismissRequest = {
                showAddSong = false
                editingSong = null
            },
            title = { Text(if (base == null) "New Catalog Song" else "Edit Song") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true) }
                    item { OutlinedTextField(artist, { artist = it }, label = { Text("Singer / Artist") }, singleLine = true) }
                    item { OutlinedTextField(language, { language = it }, label = { Text("Language") }, singleLine = true) }
                    item { OutlinedTextField(category, { category = it }, label = { Text("Category") }, singleLine = true) }
                    item { OutlinedTextField(movie, { movie = it }, label = { Text("Movie / Album") }, singleLine = true) }
                    item { OutlinedTextField(director, { director = it }, label = { Text("Music Director") }, singleLine = true) }
                    item { OutlinedTextField(streamUrl, { streamUrl = it }, label = { Text("Licensed HTTPS URL (optional)") }, singleLine = true) }
                    item { OutlinedTextField(originalLine, { originalLine = it }, label = { Text("Sample Original Lyric Line") }) }
                    item { OutlinedTextField(teluguMeaning, { teluguMeaning = it }, label = { Text("Telugu Translation") }) }
                    item { OutlinedTextField(teluguTranslit, { teluguTranslit = it }, label = { Text("Telugu Pronunciation Script") }) }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Licensed Dolby Atmos Master", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = atmosLicensed, onCheckedChange = { atmosLicensed = it })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() && artist.isNotBlank()) {
                        val lines = if (originalLine.isNotBlank()) {
                            listOf(LyricLine(0L, originalLine, teluguMeaning, teluguTranslit)) +
                                (base?.lyricsLines?.drop(1) ?: emptyList())
                        } else {
                            base?.lyricsLines ?: emptyList()
                        }
                        onSaveSong(
                            (base ?: Song()).copy(
                                title = title.trim(),
                                artist = artist.trim(),
                                language = language.trim(),
                                category = category.trim(),
                                movie = movie.trim(),
                                album = movie.trim(),
                                musicDirector = director.trim(),
                                streamUrl = streamUrl.trim(),
                                atmosAvailable = atmosLicensed,
                                sourceFormat = if (atmosLicensed) "Dolby Atmos · E-AC-3 JOC" else "Stereo PCM · 44.1 kHz",
                                lyricsLines = lines
                            )
                        )
                        showAddSong = false
                        editingSong = null
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddSong = false
                    editingSong = null
                }) { Text("Cancel") }
            }
        )
    }

    if (showAddArtist) {
        var name by remember { mutableStateOf("") }
        var lang by remember { mutableStateOf("Telugu") }
        var bio by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddArtist = false },
            title = { Text("New Artist Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Artist Name") }, singleLine = true)
                    OutlinedTextField(lang, { lang = it }, label = { Text("Primary Language") }, singleLine = true)
                    OutlinedTextField(bio, { bio = it }, label = { Text("Short Bio") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onSaveArtist(Artist(name = name.trim(), primaryLanguage = lang.trim(), bio = bio.trim()))
                        showAddArtist = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddArtist = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AnalyticsCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
