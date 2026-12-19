package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.data.model.LyricLine
import com.example.data.model.UiState
import com.example.data.model.YouTubeTrack
import com.example.ui.components.YouTubeIFramePlayer
import com.example.ui.components.YouTubePlayerController
import com.example.ui.components.formatPlays
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MagentaPulse
import com.example.ui.theme.WarmGold

@Composable
fun YouTubePlayerScreen(
    track: YouTubeTrack,
    lyricsState: UiState<List<LyricLine>>,
    lyricsSourceLabel: String,
    lyricsFontScale: Float,
    isFavorite: Boolean,
    aiTranslateState: UiState<List<LyricLine>>,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onFetchLyrics: (YouTubeTrack) -> Unit,
    onAiTranslateLyrics: (YouTubeTrack, List<LyricLine>) -> Unit,
    onAiTranslateCustom: (YouTubeTrack, String) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onMessage: (String) -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val ytController = remember(track.videoId) { YouTubePlayerController() }
    var positionMs by remember(track.videoId) { mutableLongStateOf(0L) }
    var durationMs by remember(track.videoId) { mutableLongStateOf(0L) }
    var playerState by remember(track.videoId) { mutableIntStateOf(-1) }
    var embedErrorCode by remember(track.videoId) { mutableStateOf<Int?>(null) }

    LaunchedEffect(track.videoId) {
        onFetchLyrics(track)
    }

    val openExternally = {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(track.youtubeUrl))
            context.startActivity(intent)
        } catch (_: Exception) {
            onMessage("No app available to open YouTube URL.")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF210A1E), Color(0xFF0E091A), Color(0xFF07050D))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            // Top bar with honest YouTube attribution
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Close YouTube player", tint = Color.White, modifier = Modifier.size(30.dp))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(CoralAlert.copy(alpha = 0.2f))
                        .border(0.75.dp, CoralAlert.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "YOUTUBE MUSIC VIDEO",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                IconButton(
                    onClick = openExternally,
                    modifier = Modifier.testTag("open_original_youtube_btn")
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = "Open original YouTube video", tint = Color.White)
                }
            }

            Spacer(Modifier.height(6.dp))

            // Official YouTube IFrame Embed Player
            YouTubeIFramePlayer(
                videoId = track.videoId,
                controller = ytController,
                onTimeUpdate = { pos, dur ->
                    positionMs = pos
                    if (dur > 0) durationMs = dur
                },
                onPlayerStateChanged = { state -> playerState = state },
                onPlayerError = { code -> embedErrorCode = code }
            )

            if (embedErrorCode != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CoralAlert.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Text(
                            text = "Playback restricted by video owner (code $embedErrorCode).",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = openExternally,
                            colors = ButtonDefaults.buttonColors(containerColor = CoralAlert)
                        ) {
                            Text("Watch on YouTube")
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Track Metadata & Actions
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(track.artist)
                            if (track.movieOrAlbum.isNotBlank()) append(" · ${track.movieOrAlbum}")
                            append(" · ${track.language}")
                            if (track.viewCount > 0L) append(" · ${formatPlays(track.viewCount)} views")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Save YouTube favourite",
                        tint = if (isFavorite) MagentaPulse else Color.White
                    )
                }
                IconButton(onClick = onAddToPlaylist) {
                    Icon(Icons.Default.PlaylistAdd, contentDescription = "Add to playlist", tint = Color.White)
                }
                IconButton(onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Watch \"${track.title}\" by ${track.artist} on YouTube: ${track.youtubeUrl}")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share YouTube Song"))
                }) {
                    Icon(Icons.Default.Share, contentDescription = "Share link", tint = Color.White)
                }
            }

            // Authorized Quick Transport Controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (playerState == 1) ytController.pause() else ytController.play()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(
                        if (playerState == 1) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(if (playerState == 1) "Pause" else "Play", color = Color.White)
                }
                OutlinedButton(
                    onClick = openExternally,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("YouTube App", color = Color.White)
                }
                Spacer(Modifier.weight(1f))
                if (lyricsSourceLabel.isNotBlank()) {
                    Text(
                        text = lyricsSourceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmGold
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Synchronized Lyrics + Telugu Translation & Pronunciation Panel
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val fakeSongForView = remember(track, durationMs) {
                    com.example.data.model.Song(
                        id = track.songReferenceId,
                        title = track.title,
                        artist = track.artist,
                        language = track.language,
                        durationMs = if (durationMs > 0) durationMs else 240_000L
                    )
                }
                when (lyricsState) {
                    is UiState.Loading -> {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = ElectricViolet)
                                Spacer(Modifier.height(10.dp))
                                Text("Identifying track & fetching authorized lyrics...", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    is UiState.Success -> {
                        LyricsView(
                            song = fakeSongForView,
                            lines = lyricsState.data,
                            positionMs = positionMs,
                            fontScale = lyricsFontScale,
                            aiState = aiTranslateState,
                            onSeekTo = { target -> ytController.seekToMs(target) },
                            onFontScaleChange = onFontScaleChange,
                            onAiTranslateSong = { onAiTranslateLyrics(track, lyricsState.data) },
                            onAiTranslateCustom = { raw -> onAiTranslateCustom(track, raw) },
                            onMessage = onMessage
                        )
                    }
                    is UiState.Error, UiState.Idle -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize().padding(16.dp)
                        ) {
                            Icon(Icons.Default.Translate, contentDescription = null, tint = ElectricViolet, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = (lyricsState as? UiState.Error)?.message
                                    ?: "Lyrics ready when found on LRCLIB.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { onFetchLyrics(track) },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet)
                            ) {
                                Text("Retry Lyrics Lookup")
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Tip: Paste lyrics in the Lyric Studio inside the lyrics toolbar for instant Telugu meaning & pronunciation.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.55f)
                            )
                        }
                    }
                }
            }
        }
    }
}
