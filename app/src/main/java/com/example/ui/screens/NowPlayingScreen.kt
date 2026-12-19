package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.PlaybackSnapshot
import com.example.data.model.AudioQualityTier
import com.example.data.model.DeviceAudioCapabilities
import com.example.data.model.LyricLine
import com.example.data.model.RepeatMode
import com.example.data.model.Song
import com.example.data.model.UiState
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.AudioQualityBadge
import com.example.ui.components.formatMs
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.MagentaPulse
import com.example.ui.theme.NotoSansTeluguFamily
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.WarmGold

@Composable
fun NowPlayingScreen(
    playback: PlaybackSnapshot,
    lyricsLines: List<LyricLine>,
    lyricsFontScale: Float,
    isFavorite: Boolean,
    isOfflineSaved: Boolean,
    audioQuality: AudioQualityTier,
    audioCapabilities: DeviceAudioCapabilities,
    aiLyricsState: UiState<List<LyricLine>>,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleOffline: () -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenReport: (Song) -> Unit,
    onLyricsFontScaleChange: (Float) -> Unit,
    onAiTranslateSong: (Song) -> Unit,
    onAiTranslateCustom: (Song, String) -> Unit,
    onMessage: (String) -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val song = playback.currentSong ?: return
    var showLyricsMode by remember { mutableStateOf(false) }

    val speedOptions = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    val currentLyricPreview = remember(lyricsLines, playback.positionMs) {
        lyricsLines.lastOrNull { it.timeMs <= playback.positionMs }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF28134A),
                        Color(0xFF120A22),
                        Color(0xFF07050D)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
        ) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("now_playing_close_btn")
                ) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Minimize player", tint = Color.White, modifier = Modifier.size(32.dp))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (showLyricsMode) "SYNCHRONIZED LYRICS" else "NOW PLAYING",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    AudioQualityBadge(
                        song = song,
                        selectedTier = audioQuality,
                        capabilities = audioCapabilities
                    )
                }
                IconButton(
                    onClick = { showLyricsMode = !showLyricsMode },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (showLyricsMode) ElectricViolet else Color.White.copy(alpha = 0.1f))
                        .testTag("toggle_lyrics_mode_btn")
                ) {
                    Icon(Icons.Default.Translate, contentDescription = "Toggle Telugu lyrics", tint = Color.White)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Main Content Area (switches between Cover & Full Synced Lyrics)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(targetState = showLyricsMode, label = "player_mode") { lyricsOpen ->
                    if (lyricsOpen) {
                        LyricsView(
                            song = song,
                            lines = lyricsLines,
                            positionMs = playback.positionMs,
                            fontScale = lyricsFontScale,
                            aiState = aiLyricsState,
                            onSeekTo = onSeekTo,
                            onFontScaleChange = onLyricsFontScaleChange,
                            onAiTranslateSong = { onAiTranslateSong(song) },
                            onAiTranslateCustom = { raw -> onAiTranslateCustom(song, raw) },
                            onMessage = onMessage
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            AlbumArtwork(
                                coverKey = song.coverKey,
                                contentDescription = song.title,
                                languageBadge = "${song.language} · ${song.category}",
                                cornerRadius = 26.dp,
                                modifier = Modifier
                                    .fillMaxWidth(0.84f)
                                    .aspectRatio(1f)
                            )
                            Spacer(Modifier.height(18.dp))

                            // Live 2-line synced Telugu preview card right under album cover
                            if (currentLyricPreview != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.White.copy(alpha = 0.08f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showLyricsMode = true }
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = currentLyricPreview.original,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontFamily = NotoSansTeluguFamily,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (currentLyricPreview.teluguTranslation.isNotBlank()) {
                                            Text(
                                                text = currentLyricPreview.teluguTranslation,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = NotoSansTeluguFamily,
                                                color = WarmGold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (playback.errorMessage != null) {
                Text(
                    text = playback.errorMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            // Song title & Favorite / Playlist
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${song.artist} · ${song.album.ifBlank { song.movie }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Toggle favourite",
                        tint = if (isFavorite) MagentaPulse else Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                IconButton(onClick = { onAddToPlaylist(song) }) {
                    Icon(Icons.Default.PlaylistAdd, contentDescription = "Add to playlist", tint = Color.White, modifier = Modifier.size(26.dp))
                }
            }

            // Progress Scrubber
            Slider(
                value = playback.positionMs.toFloat().coerceIn(0f, playback.durationMs.coerceAtLeast(1L).toFloat()),
                onValueChange = { onSeekTo(it.toLong()) },
                valueRange = 0f..playback.durationMs.coerceAtLeast(1L).toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = ElectricViolet,
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                ),
                modifier = Modifier.fillMaxWidth().testTag("player_progress_slider")
            )
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(formatMs(playback.positionMs), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                Text(song.sourceFormat, style = MaterialTheme.typography.labelSmall, color = WarmGold.copy(alpha = 0.85f))
                Text(formatMs(playback.durationMs), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
            }

            // Transport Controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playback.shuffle) MagentaPulse else Color.White.copy(alpha = 0.6f)
                    )
                }
                IconButton(onClick = onPrev) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(38.dp))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(RoyalPurple, ElectricViolet, MagentaPulse)))
                        .clickable { onTogglePlay() }
                        .testTag("now_playing_play_btn")
                ) {
                    if (playback.buffering) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                    } else {
                        Icon(
                            imageVector = if (playback.playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (playback.playing) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
                IconButton(onClick = onNext) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(38.dp))
                }
                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        imageVector = if (playback.repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        contentDescription = "Repeat mode: ${playback.repeatMode.label}",
                        tint = if (playback.repeatMode == RepeatMode.OFF) Color.White.copy(alpha = 0.6f) else ElectricViolet
                    )
                }
            }

            // Compact Volume Slider
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Volume", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Slider(
                    value = playback.volume,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = MagentaPulse,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            // Playback Speed chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                modifier = Modifier.fillMaxWidth()
            ) {
                speedOptions.forEach { spd ->
                    val selected = kotlin.math.abs(playback.speed - spd) < 0.01f
                    FilterChip(
                        selected = selected,
                        onClick = { onSpeedChange(spd) },
                        label = { Text("${spd}x", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricViolet,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Bottom utility row: EQ/Spatial, Sleep Timer, Offline, Share, Report
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            ) {
                IconButton(onClick = onOpenEqualizer) {
                    Icon(Icons.Default.GraphicEq, contentDescription = "Equalizer and Spatial Audio", tint = Color.White)
                }
                IconButton(onClick = onOpenSleepTimer) {
                    Icon(
                        Icons.Default.Timer,
                        contentDescription = "Sleep Timer",
                        tint = if (playback.sleepRemainingSec > 0) WarmGold else Color.White
                    )
                }
                IconButton(onClick = onToggleOffline) {
                    Icon(
                        imageVector = if (isOfflineSaved) Icons.Default.DownloadDone else Icons.Default.DownloadForOffline,
                        contentDescription = if (isOfflineSaved) "Saved offline" else "Save offline",
                        tint = if (isOfflineSaved) EmeraldLive else Color.White
                    )
                }
                IconButton(onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Listen to \"${song.title}\" by ${song.artist} (${song.language}) with Telugu lyrics on Global Music!")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Song"))
                }) {
                    Icon(Icons.Default.Share, contentDescription = "Share song", tint = Color.White)
                }
                IconButton(onClick = { onOpenReport(song) }) {
                    Icon(Icons.Default.Flag, contentDescription = "Report lyrics issue", tint = Color.White.copy(alpha = 0.8f))
                }
            }
        }
    }
}
