package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LyricLine
import com.example.data.model.LyricsDisplayMode
import com.example.data.model.Song
import com.example.data.model.UiState
import com.example.ui.components.formatMs
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MagentaPulse
import com.example.ui.theme.NotoSansTeluguFamily
import com.example.ui.theme.WarmGold

@Composable
fun LyricsView(
    song: Song,
    lines: List<LyricLine>,
    positionMs: Long,
    fontScale: Float,
    aiState: UiState<List<LyricLine>>,
    onSeekTo: (Long) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onAiTranslateSong: () -> Unit,
    onAiTranslateCustom: (String) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var displayMode by remember { mutableStateOf(LyricsDisplayMode.ALL) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var customInput by remember { mutableStateOf("") }

    val activeIndex = remember(lines, positionMs) {
        if (lines.isEmpty()) -1
        else lines.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && activeIndex < lines.size) {
            listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Lyrics Toolbar: Mode pills
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(LyricsDisplayMode.entries) { mode ->
                FilterChip(
                    selected = displayMode == mode,
                    onClick = { displayMode = mode },
                    label = { Text(mode.label, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricViolet,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("lyrics_mode_${mode.name.lowercase()}")
                )
            }
        }

        // Actions bar: AI Translate, Font size A-/A+, Copy, Share
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MagentaPulse.copy(alpha = 0.2f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, MagentaPulse.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .clickable { onAiTranslateSong() }
                        .testTag("lyrics_ai_translate_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        if (aiState is UiState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = MagentaPulse)
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "AI Telugu Translate", tint = MagentaPulse, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (aiState is UiState.Loading) "Translating..." else "AI Telugu",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
                IconButton(onClick = { showCustomDialog = true }) {
                    Icon(Icons.Default.EditNote, contentDescription = "Paste custom lyrics to translate", tint = Color.White.copy(alpha = 0.85f))
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onFontScaleChange((fontScale - 0.1f).coerceAtLeast(0.85f)) }) {
                    Icon(Icons.Default.TextDecrease, contentDescription = "Decrease lyrics font size", tint = Color.White)
                }
                IconButton(onClick = { onFontScaleChange((fontScale + 0.1f).coerceAtMost(1.6f)) }) {
                    Icon(Icons.Default.TextIncrease, contentDescription = "Increase lyrics font size", tint = Color.White)
                }
                IconButton(onClick = {
                    val formatted = buildShareLyricsText(song, lines)
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cb?.setPrimaryClip(ClipData.newPlainText("${song.title} Lyrics", formatted))
                    onMessage("Lyrics copied to clipboard")
                }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy lyrics", tint = Color.White)
                }
                IconButton(onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, buildShareLyricsText(song, lines))
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Lyrics"))
                }) {
                    Icon(Icons.Default.Share, contentDescription = "Share lyrics", tint = Color.White)
                }
            }
        }

        if (aiState is UiState.Error) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.18f),
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ) {
                Text(
                    text = aiState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Language Header Banner
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Language: ${song.language}  ·  Tap any line to sync",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.85f)
            )
            Text(
                text = "తెలుగు",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = NotoSansTeluguFamily,
                color = WarmGold
            )
        }
        Spacer(Modifier.height(10.dp))

        // Synchronized Scrollable Lyrics Lines
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 36.dp),
            modifier = Modifier.fillMaxSize().testTag("synced_lyrics_list")
        ) {
            itemsIndexed(lines) { index, line ->
                val isActive = index == activeIndex
                val cardBg by animateColorAsState(
                    targetValue = if (isActive) ElectricViolet.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.05f),
                    animationSpec = tween(250),
                    label = "lyric_bg"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .then(
                            if (isActive) Modifier.border(
                                1.2.dp,
                                Brush.horizontalGradient(listOf(ElectricViolet, MagentaPulse)),
                                RoundedCornerShape(16.dp)
                            ) else Modifier
                        )
                        .clickable { onSeekTo(line.timeMs) }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = line.original,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = (17f * fontScale).sp,
                                    lineHeight = (24f * fontScale).sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                                ),
                                fontFamily = NotoSansTeluguFamily,
                                color = if (isActive) Color.White else Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = formatMs(line.timeMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) WarmGold else Color.White.copy(alpha = 0.45f)
                            )
                        }

                        if (displayMode == LyricsDisplayMode.ALL || displayMode == LyricsDisplayMode.MEANING) {
                            if (line.teluguTranslation.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "అర్థం: ${line.teluguTranslation}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = (14f * fontScale).sp,
                                        lineHeight = (21f * fontScale).sp
                                    ),
                                    fontFamily = NotoSansTeluguFamily,
                                    color = if (isActive) WarmGold else WarmGold.copy(alpha = 0.7f)
                                )
                            }
                        }

                        if (displayMode == LyricsDisplayMode.ALL || displayMode == LyricsDisplayMode.PRONUNCIATION) {
                            if (line.teluguTransliteration.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "ఉచ్చారణ: ${line.teluguTransliteration}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = (13f * fontScale).sp,
                                        lineHeight = (19f * fontScale).sp
                                    ),
                                    fontFamily = NotoSansTeluguFamily,
                                    color = if (isActive) CyanSpark else CyanSpark.copy(alpha = 0.65f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("AI Telugu Lyric Studio") },
            text = {
                Column {
                    Text(
                        "Paste lines in ${song.language} or any language to get instant Telugu meaning & Telugu script pronunciation.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = customInput,
                        onValueChange = { customInput = it },
                        placeholder = { Text("Paste lyric lines here...") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (customInput.isNotBlank()) {
                        onAiTranslateCustom(customInput)
                        showCustomDialog = false
                    }
                }) {
                    Text("Translate")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private fun buildShareLyricsText(song: Song, lines: List<LyricLine>): String = buildString {
    appendLine("${song.title} — ${song.artist} (${song.language})")
    appendLine("Global Music · Synchronized Telugu Lyrics")
    appendLine()
    lines.forEach { l ->
        appendLine(l.original)
        if (l.teluguTranslation.isNotBlank()) appendLine("అర్థం: ${l.teluguTranslation}")
        if (l.teluguTransliteration.isNotBlank()) appendLine("ఉచ్చారణ: ${l.teluguTransliteration}")
        appendLine()
    }
}
