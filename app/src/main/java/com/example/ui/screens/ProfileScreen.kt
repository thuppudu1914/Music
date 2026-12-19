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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.catalog.GlobalCatalogSeed
import com.example.data.model.AudioQualityTier
import com.example.data.model.DeviceAudioCapabilities
import com.example.data.model.YouTubeQuotaStatus
import com.example.data.repository.LocalPreferences
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.MagentaPulse
import com.example.ui.theme.NotoSansTeluguFamily
import com.example.ui.theme.WarmGold

@Composable
fun ProfileScreen(
    displayName: String,
    email: String,
    photoUrl: String?,
    isAdmin: Boolean,
    favoritesCount: Int,
    playlistsCount: Int,
    historyCount: Int,
    preferences: LocalPreferences,
    audioCapabilities: DeviceAudioCapabilities,
    ytApiKeyConfigured: Boolean,
    ytQuotaStatus: YouTubeQuotaStatus,
    onToggleDarkMode: (Boolean) -> Unit,
    onLyricsFontScaleChange: (Float) -> Unit,
    onSelectPreferredLanguage: (String) -> Unit,
    onOpenAudioSettings: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenAdminStudio: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 170.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Text("Profile & Studio", style = MaterialTheme.typography.headlineLarge)
        }

        // User card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        Brush.horizontalGradient(listOf(ElectricViolet.copy(alpha = 0.55f), MagentaPulse.copy(alpha = 0.4f))),
                        RoundedCornerShape(22.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp).clip(CircleShape)
                            )
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(ElectricViolet, MagentaPulse)))
                            ) {
                                Text(
                                    text = displayName.firstOrNull()?.uppercase() ?: "G",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(displayName, style = MaterialTheme.typography.titleLarge)
                            Text(email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isAdmin) WarmGold.copy(alpha = 0.2f) else ElectricViolet.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = if (isAdmin) "ADMIN STUDIO ACCESS" else "GLOBAL LISTENER",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isAdmin) WarmGold else ElectricViolet,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                        StatChip("Favourites", favoritesCount.toString())
                        StatChip("Playlists", playlistsCount.toString())
                        StatChip("History", historyCount.toString())
                    }
                }
            }
        }

        // Dolby Atmos & Spatial Audio Section (honest hardware compatibility)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenAudioSettings() }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.SurroundSound,
                                contentDescription = null,
                                tint = if (audioCapabilities.canPlayGenuineAtmos) CyanSpark else WarmGold
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Dolby Atmos & Spatial Audio", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Quality: ${preferences.audioQuality.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(Icons.Default.GraphicEq, contentDescription = "Open equalizer", tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (audioCapabilities.canPlayGenuineAtmos)
                            "Compatible spatial decoder detected (${audioCapabilities.connectedOutputLabel})."
                        else
                            "Output: ${audioCapabilities.connectedOutputLabel} · Genuine Atmos decoder not active — honest Stereo fallback enabled.",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (audioCapabilities.canPlayGenuineAtmos) EmeraldLive else WarmGold
                    )
                }
            }
        }

        // YouTube Data API v3 Status & Compliance Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().testTag("profile_youtube_status_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PlayCircle, contentDescription = null, tint = CoralAlert)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("YouTube Data API v3", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Daily Quota: ${ytQuotaStatus.unitsUsed} / ${ytQuotaStatus.dailyLimit} units",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = (if (ytApiKeyConfigured) EmeraldLive else WarmGold).copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = if (ytApiKeyConfigured) "ACTIVE" else "KEY NEEDED",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (ytApiKeyConfigured) EmeraldLive else WarmGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (ytApiKeyConfigured)
                            "Official YouTube IFrame Player active with 30-min discovery caching. No downloading, audio extraction, or ad bypassing."
                        else
                            "Add YOUTUBE_API_KEY in the Secrets panel in AI Studio to enable automatic YouTube discovery, search & public playlist import.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Preferred Language Selector
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Preferred Language & Lyrics", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(GlobalCatalogSeed.supportedLanguages) { lang ->
                            FilterChip(
                                selected = preferences.preferredLanguage == lang.name,
                                onClick = { onSelectPreferredLanguage(lang.name) },
                                label = { Text("${lang.nativeScript} (${lang.name})", fontFamily = NotoSansTeluguFamily) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        // Appearance & Lyrics Size
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Dark Theme", style = MaterialTheme.typography.titleSmall)
                                Text("Obsidian & purple accent mode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = preferences.darkMode, onCheckedChange = onToggleDarkMode)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Lyrics Font Size (${(preferences.lyricsFontScale * 100).toInt()}%)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Slider(
                        value = preferences.lyricsFontScale,
                        onValueChange = onLyricsFontScaleChange,
                        valueRange = 0.85f..1.6f
                    )
                }
            }
        }

        // Quick Controls: Equalizer & Sleep Timer
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onOpenAudioSettings,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Equalizer")
                }
                OutlinedButton(
                    onClick = onOpenSleepTimer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sleep Timer")
                }
            }
        }

        // Admin Studio Button
        item {
            Button(
                onClick = onOpenAdminStudio,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isAdmin) WarmGold else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (isAdmin) Color(0xFF1F1600) else MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("open_admin_studio_btn")
            ) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isAdmin) "Open Admin Studio Dashboard" else "View Admin Studio (Read-Only Demo)")
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
