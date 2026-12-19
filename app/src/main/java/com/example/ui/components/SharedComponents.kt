package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.PlaybackSnapshot
import com.example.data.model.AudioQualityTier
import com.example.data.model.DeviceAudioCapabilities
import com.example.data.model.EqPreset
import com.example.data.model.Playlist
import com.example.data.model.SleepTimerOption
import com.example.data.model.Song
import com.example.data.model.YouTubeTrack
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.MagentaPulse
import com.example.ui.theme.NotoSansTeluguFamily
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.WarmGold

fun coverDrawableFor(coverKey: String): Int = when (coverKey) {
    "telugu_lamps" -> R.drawable.img_cover_telugu
    "global_orb" -> R.drawable.img_cover_global
    "acoustic_rain" -> R.drawable.img_cover_acoustic
    else -> R.drawable.img_hero_global
}

fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}

fun formatPlays(count: Long): String = when {
    count >= 1_000_000 -> "%.1fM".format(count / 1_000_000.0)
    count >= 1_000 -> "%.0fK".format(count / 1_000.0)
    else -> count.toString()
}

@Composable
fun AlbumArtwork(
    coverKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    languageBadge: String? = null,
    cornerRadius: Dp = 14.dp
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Image(
            painter = painterResource(id = coverDrawableFor(coverKey)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                    )
                )
        )
        if (!languageBadge.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = languageBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontFamily = NotoSansTeluguFamily,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun AudioQualityBadge(
    song: Song,
    selectedTier: AudioQualityTier,
    capabilities: DeviceAudioCapabilities,
    modifier: Modifier = Modifier
) {
    val genuineAtmosActive =
        song.atmosAvailable && capabilities.canPlayGenuineAtmos && selectedTier == AudioQualityTier.SPATIAL
    val label = when {
        genuineAtmosActive -> "DOLBY ATMOS"
        selectedTier == AudioQualityTier.LOSSLESS -> "LOSSLESS"
        song.sourceFormat.contains("Hi-Res", ignoreCase = true) -> "HI-RES STEREO"
        else -> "STEREO"
    }
    val tint = when {
        genuineAtmosActive -> CyanSpark
        selectedTier == AudioQualityTier.LOSSLESS -> WarmGold
        else -> MaterialTheme.colorScheme.primary
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = 0.16f))
            .border(0.75.dp, tint.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Icon(
            imageVector = if (genuineAtmosActive) Icons.Rounded.SpatialAudio else Icons.Default.GraphicEq,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(12.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
fun EqualizerWaveform(
    playing: Boolean,
    color: Color = ElectricViolet,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "eq_wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )
    Canvas(modifier = modifier.size(width = 22.dp, height = 16.dp)) {
        val barCount = 4
        val gap = 3.dp.toPx()
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val factor = if (playing) {
                0.35f + 0.65f * kotlin.math.abs(kotlin.math.sin(phase + i * 1.15f))
            } else {
                0.28f + (i % 2) * 0.18f
            }
            val h = size.height * factor
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (barWidth + gap), size.height - h),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun MiniPlayerBar(
    playback: PlaybackSnapshot,
    isFavorite: Boolean,
    onOpenNowPlaying: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val song = playback.currentSong ?: return
    val progress = if (playback.durationMs > 0) {
        (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onOpenNowPlaying() }
            .testTag("mini_player_bar"),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 8.dp,
        shadowElevation = 10.dp
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 6.dp)
            ) {
                AlbumArtwork(
                    coverKey = song.coverKey,
                    contentDescription = song.title,
                    cornerRadius = 10.dp,
                    modifier = Modifier.size(46.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (playback.playing) {
                            Spacer(Modifier.width(6.dp))
                            EqualizerWaveform(playing = true, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Text(
                        text = "${song.artist} · ${song.language}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("mini_player_fav_btn")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove favourite" else "Add favourite",
                        tint = if (isFavorite) MagentaPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("mini_player_play_btn")
                ) {
                    Icon(
                        imageVector = if (playback.playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (playback.playing) "Pause" else "Play",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("mini_player_next_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next song",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(3.dp)
                        .background(
                            Brush.horizontalGradient(listOf(RoyalPurple, ElectricViolet, MagentaPulse))
                        )
                )
            }
        }
    }
}

@Composable
fun SongListRow(
    song: Song,
    isPlayingCurrent: Boolean,
    isFavorite: Boolean,
    rank: Int? = null,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isPlayingCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                else Color.Transparent
            )
            .clickable { onPlay() }
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        if (rank != null) {
            Text(
                text = rank.toString().padStart(2, '0'),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (rank <= 3) WarmGold else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(30.dp)
            )
        }
        AlbumArtwork(
            coverKey = song.coverKey,
            contentDescription = song.title,
            cornerRadius = 10.dp,
            modifier = Modifier.size(54.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isPlayingCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isPlayingCurrent) {
                    Spacer(Modifier.width(6.dp))
                    EqualizerWaveform(playing = true, color = MaterialTheme.colorScheme.primary)
                }
            }
            Text(
                text = "${song.artist} · ${song.language} · ${song.category}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${formatPlays(song.playCount)} plays · ${song.sourceFormat}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove favourite" else "Add favourite",
                tint = if (isFavorite) MagentaPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = onMoreClick) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add to playlist",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    song: Song,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreateNew: (String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newName by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(playlists.isEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
            Text("Add to Playlist", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "\"${song.title}\" · ${song.artist}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            if (showCreate) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("New playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("playlist_name_input")
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onCreateNew(newName.trim(), "Personal multilingual mix")
                            newName = ""
                            showCreate = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Create Playlist")
                }
                Spacer(Modifier.height(12.dp))
            } else {
                TextButton(onClick = { showCreate = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Create new playlist")
                }
            }
            LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                items(playlists, key = { it.id }) { pl ->
                    val alreadyIn = pl.songIds.contains(song.id)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectPlaylist(pl) }
                            .padding(vertical = 10.dp, horizontal = 8.dp)
                    ) {
                        AlbumArtwork(pl.coverKey, pl.name, cornerRadius = 8.dp, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pl.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${pl.songIds.size} songs",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (alreadyIn) {
                            Icon(Icons.Default.Check, contentDescription = "Added", tint = EmeraldLive)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerAndSpatialSheet(
    playback: PlaybackSnapshot,
    selectedQuality: AudioQualityTier,
    capabilities: DeviceAudioCapabilities,
    currentSong: Song?,
    onSelectPreset: (EqPreset) -> Unit,
    onBandChange: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onTrebleChange: (Int) -> Unit,
    onToggleNormalize: (Boolean) -> Unit,
    onToggleGapless: (Boolean) -> Unit,
    onSelectQuality: (AudioQualityTier) -> Unit,
    onRefreshCaps: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bandLabels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text("Audio Engine & Spatial", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Hardware-verified compatibility & studio EQ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close audio settings")
                    }
                }
            }

            // Honest Hardware Dolby Atmos & Spatial Capability Card
            item {
                val activeAtmos = capabilities.canPlayGenuineAtmos && (currentSong?.atmosAvailable == true)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            Brush.horizontalGradient(
                                listOf(
                                    if (activeAtmos) CyanSpark else ElectricViolet,
                                    MagentaPulse
                                )
                            ),
                            RoundedCornerShape(18.dp)
                        )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.SurroundSound,
                                    contentDescription = "Spatial audio status",
                                    tint = if (activeAtmos) CyanSpark else WarmGold
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (activeAtmos) "Spatial / Atmos Ready" else "Stereo Fallback Active",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            TextButton(onClick = onRefreshCaps) {
                                Text("Re-check")
                            }
                        }
                        Text(
                            text = "Output: ${capabilities.connectedOutputLabel}\n" +
                                "System: ${capabilities.androidVersionLabel}\n" +
                                "Spatializer API: ${capabilities.immersiveAudioLevelLabel}\n" +
                                "E-AC-3 JOC Decoder: ${if (capabilities.hasDolbyAtmosDecoder) "Detected" else "Not found"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (activeAtmos)
                                "Licensed spatial content and compatible decoder detected."
                            else
                                "Genuine Dolby Atmos requires licensed E-AC-3 JOC content and compatible hardware. Standard stereo audio is never disguised as Atmos.",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activeAtmos) EmeraldLive else WarmGold
                        )
                    }
                }
            }

            // 5-Tier Audio Quality Selection
            item {
                Text("Streaming Audio Quality", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AudioQualityTier.entries.forEach { tier ->
                        val enabled = !tier.requiresHardwareSupport || capabilities.canPlayGenuineAtmos
                        val selected = selectedQuality == tier
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                )
                                .clickable { onSelectQuality(tier) }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = if (tier == AudioQualityTier.SPATIAL) Icons.Rounded.SpatialAudio else Icons.Default.Headphones,
                                contentDescription = tier.label,
                                tint = when {
                                    selected -> MaterialTheme.colorScheme.primary
                                    !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tier.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (enabled) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                                Text(
                                    text = if (!enabled) "Stereo fallback active · Hardware/license check pending"
                                    else tier.spec,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // Equalizer Presets
            item {
                Text("5-Band Equalizer", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    EqPreset.entries.take(3).forEach { preset ->
                        FilterChip(
                            selected = playback.eqPreset == preset,
                            onClick = { onSelectPreset(preset) },
                            label = { Text(preset.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    EqPreset.entries.drop(3).forEach { preset ->
                        FilterChip(
                            selected = playback.eqPreset == preset,
                            onClick = { onSelectPreset(preset) },
                            label = { Text(preset.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Band Sliders
            item {
                bandLabels.forEachIndexed { idx, label ->
                    val db = playback.bandLevelsDb.getOrElse(idx) { 0 }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(52.dp))
                        Slider(
                            value = db.toFloat(),
                            onValueChange = { onBandChange(idx, it.toInt()) },
                            valueRange = -6f..6f,
                            steps = 11,
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricViolet,
                                activeTrackColor = ElectricViolet
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Text("${if (db > 0) "+" else ""}$db dB", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(44.dp))
                    }
                }
            }

            // Bass Boost & Treble Control
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Bass", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(52.dp))
                    Slider(
                        value = playback.bassBoostStrength.toFloat(),
                        onValueChange = { onBassBoostChange(it.toInt()) },
                        valueRange = 0f..1000f,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${playback.bassBoostStrength / 10}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(44.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Treble", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(52.dp))
                    Slider(
                        value = playback.trebleBoostDb.toFloat(),
                        onValueChange = { onTrebleChange(it.toInt()) },
                        valueRange = -6f..6f,
                        steps = 11,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${if (playback.trebleBoostDb > 0) "+" else ""}${playback.trebleBoostDb} dB", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(44.dp))
                }
            }

            // Normalize & Gapless toggles
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Volume Normalization", style = MaterialTheme.typography.titleSmall)
                        Text("Balance perceived loudness across tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = playback.normalizeVolume, onCheckedChange = onToggleNormalize)
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Gapless Playback", style = MaterialTheme.typography.titleSmall)
                        Text("Seamless transitions between queued tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = playback.gaplessEnabled, onCheckedChange = onToggleGapless)
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(
    currentOption: SleepTimerOption,
    remainingSec: Int,
    onSelect: (SleepTimerOption) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text("Sleep Timer", style = MaterialTheme.typography.headlineMedium)
            if (remainingSec > 0) {
                Text(
                    "Auto-pause in ${remainingSec / 60}m ${remainingSec % 60}s",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(12.dp))
            SleepTimerOption.entries.forEach { option ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onSelect(option)
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Text(option.label, style = MaterialTheme.typography.titleSmall)
                    if (currentOption == option) {
                        Icon(Icons.Default.Check, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportLyricsSheet(
    song: Song,
    onSubmit: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val reasons = listOf("Telugu Translation Fix", "Pronunciation Script Fix", "Lyrics Timing Sync", "Licensing / Audio Issue")
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text("Report Lyrics or Audio", style = MaterialTheme.typography.headlineMedium)
            Text(song.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            reasons.forEach { reason ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { selectedReason = reason }
                        .padding(vertical = 10.dp, horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = if (selectedReason == reason) Icons.Default.Check else Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = if (selectedReason == reason) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(reason, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = details,
                onValueChange = { details = it },
                label = { Text("Details (optional)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    onSubmit(selectedReason, details)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Submit Report")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun YouTubeAttributionBadge(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(CoralAlert.copy(alpha = 0.18f))
            .border(0.6.dp, CoralAlert.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Icon(
            imageVector = Icons.Default.PlayCircle,
            contentDescription = null,
            tint = CoralAlert,
            modifier = Modifier.size(11.dp)
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = "YOUTUBE",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
            color = CoralAlert,
            maxLines = 1
        )
    }
}

@Composable
fun YouTubeTrackRow(
    track: YouTubeTrack,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onPlay() }
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag("youtube_track_row_${track.videoId}")
    ) {
        Box(
            modifier = Modifier
                .size(width = 76.dp, height = 52.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            AsyncImage(
                model = track.thumbnailUrl,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
            ) {
                Icon(
                    imageVector = Icons.Default.PlayCircle,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                YouTubeAttributionBadge()
            }
            Text(
                text = buildString {
                    append(track.artist)
                    if (track.movieOrAlbum.isNotBlank()) append(" · ${track.movieOrAlbum}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = buildString {
                    append("${track.language} · ${track.category}")
                    if (track.viewCount > 0L) append(" · ${formatPlays(track.viewCount)} views")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove favourite" else "Save YouTube favourite",
                tint = if (isFavorite) MagentaPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = onAddToPlaylist) {
            Icon(
                imageVector = Icons.Default.PlaylistAdd,
                contentDescription = "Add YouTube song to playlist",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
