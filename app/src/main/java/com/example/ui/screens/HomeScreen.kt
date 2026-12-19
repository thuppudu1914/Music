package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Artist
import com.example.data.model.AudioQualityTier
import com.example.data.model.DeviceAudioCapabilities
import com.example.data.model.HistoryEntry
import com.example.data.model.Song
import com.example.data.model.UiState
import com.example.data.repository.AiLyricsRepository
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.formatPlays
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MagentaPulse
import com.example.ui.theme.NotoSansTeluguFamily
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.WarmGold
import java.util.Calendar

@Composable
fun HomeScreen(
    displayName: String,
    songs: List<Song>,
    artists: List<Artist>,
    history: List<HistoryEntry>,
    favoriteIds: Set<String>,
    currentPlayingId: String?,
    audioQuality: AudioQualityTier,
    audioCapabilities: DeviceAudioCapabilities,
    aiRecommendState: UiState<AiLyricsRepository.AiRecommendation>,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onOpenAudioSettings: () -> Unit,
    onOpenArtist: (Artist) -> Unit,
    onAskAiMood: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 4..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val featuredSong = remember(songs) { songs.firstOrNull { it.language == "Telugu" } ?: songs.firstOrNull() }
    val trending = remember(songs) { songs.sortedByDescending { it.playCount } }
    val recentlyPlayed = remember(history, songs) {
        val byId = songs.associateBy { it.id }
        history.mapNotNull { byId[it.songId] }.distinctBy { it.id }
    }
    val newReleases = remember(songs) { songs.sortedByDescending { it.releaseYear } }
    val teluguSongs = remember(songs) { songs.filter { it.language.equals("Telugu", ignoreCase = true) } }
    val romantic = remember(songs) { songs.filter { it.category.equals("Romantic", true) } }
    val devotional = remember(songs) { songs.filter { it.category.equals("Devotional", true) } }
    val melody = remember(songs) { songs.filter { it.category.equals("Melody", true) } }
    val classic = remember(songs) { songs.filter { it.category.equals("Classic", true) } }
    val movie = remember(songs) { songs.filter { it.category.equals("Movie", true) } }
    val indie = remember(songs) { songs.filter { it.category.equals("Independent", true) } }

    var selectedMood by remember { mutableStateOf("Peaceful rain melody") }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 170.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Header greeting & spatial audio status button
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$greeting, ${displayName.substringBefore(" ")}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Music for everyone · ప్రపంచ సంగీతం",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = NotoSansTeluguFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onOpenAudioSettings,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .testTag("home_audio_settings_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.SurroundSound,
                        contentDescription = "Audio quality and spatial settings",
                        tint = if (audioCapabilities.canPlayGenuineAtmos && audioQuality == AudioQualityTier.SPATIAL)
                            CyanSpark else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Hero Banner Card
        if (featuredSong != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(210.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { onPlaySong(featuredSong, songs) }
                        .testTag("home_hero_card")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_global),
                        contentDescription = "Featured multilingual showcase",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF0A0614).copy(alpha = 0.90f),
                                        Color(0xFF28124D).copy(alpha = 0.65f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(WarmGold.copy(alpha = 0.2f))
                                .border(0.75.dp, WarmGold.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Translate, contentDescription = null, tint = WarmGold, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "TELUGU LYRICS SPOTLIGHT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = WarmGold
                            )
                        }
                        Column {
                            Text(
                                text = featuredSong.title,
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${featuredSong.artist} · ${featuredSong.language} · ${featuredSong.sourceFormat}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onPlaySong(featuredSong, songs) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .background(
                                            Brush.horizontalGradient(listOf(RoyalPurple, ElectricViolet, MagentaPulse)),
                                            RoundedCornerShape(24.dp)
                                        )
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Play Now", color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = onOpenAudioSettings,
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(
                                        text = if (audioCapabilities.canPlayGenuineAtmos) "Spatial Ready" else "Stereo Hi-Fi",
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick 2-Column Picks Grid
        item {
            val quickPicks = trending.take(6)
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                quickPicks.chunked(2).forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pair.forEach { song ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .clickable { onPlaySong(song, songs) }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AlbumArtwork(
                                        coverKey = song.coverKey,
                                        contentDescription = song.title,
                                        cornerRadius = 0.dp,
                                        modifier = Modifier.size(58.dp)
                                    )
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 10.dp)
                                    ) {
                                        Text(
                                            text = song.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (currentPlayingId == song.id) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = song.language,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // AI Daily Mood Mix Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .border(
                        1.dp,
                        Brush.horizontalGradient(listOf(ElectricViolet.copy(alpha = 0.6f), MagentaPulse.copy(alpha = 0.6f))),
                        RoundedCornerShape(20.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MagentaPulse, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Recommended For You · AI Mood", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val moods = listOf("Peaceful rain melody", "Late night romantic", "High energy pop", "Morning devotional", "Global classics")
                        items(moods) { mood ->
                            val selected = selectedMood == mood
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        selectedMood = mood
                                        onAskAiMood(mood)
                                    }
                            ) {
                                Text(
                                    text = mood,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    when (aiRecommendState) {
                        is UiState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                                Text("Curating your multilingual mix...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is UiState.Success -> {
                            val rec = aiRecommendState.data
                            Text(rec.headline, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Text(
                                rec.teluguNote,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = NotoSansTeluguFamily,
                                color = WarmGold
                            )
                            Spacer(Modifier.height(8.dp))
                            val matchedSongs = songs.filter { s ->
                                rec.recommendedTitles.any { t -> s.title.equals(t, true) || s.title.contains(t, true) }
                            }.ifEmpty { songs.take(3) }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(matchedSongs, key = { "rec_${it.id}" }) { song ->
                                    CompactSongCard(song, onPlay = { onPlaySong(song, matchedSongs) })
                                }
                            }
                        }
                        is UiState.Error -> {
                            Text(
                                text = aiRecommendState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        UiState.Idle -> {
                            Text(
                                text = "Tap any mood above for live multilingual picks with Telugu notes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Recently Played
        if (recentlyPlayed.isNotEmpty()) {
            item {
                HorizontalSongSection("Recently Played", recentlyPlayed, onPlaySong)
            }
        }

        // All Requested Home Dashboard Carousels
        item { HorizontalSongSection("Trending Songs", trending, onPlaySong) }
        item { HorizontalSongSection("Popular Telugu Songs · తెలుగు హిట్స్", teluguSongs, onPlaySong) }
        item {
            Column {
                SectionHeader("Top 50 Global Songs", "Ranked worldwide")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(trending.take(10), key = { _, s -> "top_${s.id}" }) { idx, song ->
                        RankedSongCard(rank = idx + 1, song = song, onPlay = { onPlaySong(song, trending) })
                    }
                }
            }
        }
        item { HorizontalSongSection("New Releases", newReleases, onPlaySong) }
        if (romantic.isNotEmpty()) item { HorizontalSongSection("Romantic Songs", romantic, onPlaySong) }
        if (devotional.isNotEmpty()) item { HorizontalSongSection("Devotional Songs", devotional, onPlaySong) }
        if (melody.isNotEmpty()) item { HorizontalSongSection("Melody Songs", melody, onPlaySong) }
        if (classic.isNotEmpty()) item { HorizontalSongSection("Old Classic Songs", classic, onPlaySong) }
        if (movie.isNotEmpty()) item { HorizontalSongSection("Movie Songs", movie, onPlaySong) }
        if (indie.isNotEmpty()) item { HorizontalSongSection("Independent Music", indie, onPlaySong) }

        // Featured Artists Row
        item {
            Column {
                SectionHeader("Global Artists", "Tap to view profile & tracks")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(artists, key = { it.id }) { artist ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(92.dp)
                                .clickable { onOpenArtist(artist) }
                        ) {
                            AlbumArtwork(
                                coverKey = artist.coverKey,
                                contentDescription = artist.name,
                                cornerRadius = 46.dp,
                                modifier = Modifier
                                    .size(84.dp)
                                    .border(1.5.dp, ElectricViolet.copy(alpha = 0.5f), CircleShape)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = artist.name,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = artist.primaryLanguage,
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
}

@Composable
private fun SectionHeader(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontFamily = NotoSansTeluguFamily,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HorizontalSongSection(
    title: String,
    items: List<Song>,
    onPlaySong: (Song, List<Song>) -> Unit
) {
    if (items.isEmpty()) return
    Column {
        SectionHeader(title)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { "${title}_${it.id}" }) { song ->
                CompactSongCard(song = song, onPlay = { onPlaySong(song, items) })
            }
        }
    }
}

@Composable
private fun CompactSongCard(
    song: Song,
    onPlay: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(142.dp)
            .clickable { onPlay() }
    ) {
        AlbumArtwork(
            coverKey = song.coverKey,
            contentDescription = song.title,
            languageBadge = song.language,
            cornerRadius = 16.dp,
            modifier = Modifier.size(142.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = song.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = song.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RankedSongCard(
    rank: Int,
    song: Song,
    onPlay: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .width(168.dp)
            .clickable { onPlay() }
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box {
                AlbumArtwork(
                    coverKey = song.coverKey,
                    contentDescription = song.title,
                    cornerRadius = 12.dp,
                    modifier = Modifier.fillMaxWidth().height(118.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (rank <= 3) WarmGold else Color.White
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(song.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = "${song.language} · ${formatPlays(song.playCount)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
