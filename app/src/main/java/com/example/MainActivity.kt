package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.GlobalAudioPlayer
import com.example.data.model.Artist
import com.example.data.model.MainTab
import com.example.data.model.Song
import com.example.data.model.YouTubeTrack
import com.example.data.repository.AiLyricsRepository
import com.example.data.repository.LyricsLookupRepository
import com.example.data.repository.MusicRepository
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.YouTubeRepository
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.EqualizerAndSpatialSheet
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.ReportLyricsSheet
import com.example.ui.components.SleepTimerSheet
import com.example.ui.components.SongListRow
import com.example.ui.components.formatPlays
import com.example.ui.screens.AdminStudioScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyMusicScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.YouTubePlayerScreen
import com.example.ui.theme.GlobalMusicTheme
import com.example.ui.viewmodel.MusicViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory App Check init with launch intent before UI / ViewModels / Firebase
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val prefsRepo = remember { PreferencesRepository(context.applicationContext) }
            val prefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = com.example.data.repository.LocalPreferences()
            )

            GlobalMusicTheme(darkTheme = prefs.darkMode) {
                GlobalMusicRoot(prefsRepo = prefsRepo)
            }
        }
    }
}

@Composable
private fun GlobalMusicRoot(prefsRepo: PreferencesRepository) {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            val context = LocalContext.current
            val vm: MusicViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val appCtx = context.applicationContext
                        MusicViewModel(
                            appContext = appCtx,
                            currentUserId = uid,
                            musicRepository = MusicRepository(appCtx),
                            prefsRepository = prefsRepo,
                            aiRepository = AiLyricsRepository(),
                            audioPlayer = GlobalAudioPlayer(appCtx),
                            youTubeRepository = YouTubeRepository(appCtx),
                            lyricsLookupRepository = LyricsLookupRepository()
                        )
                    }
                }
            )
            AuthenticatedMusicApp(user = user, viewModel = vm)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedMusicApp(
    user: FirebaseUser,
    viewModel: MusicViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val audioCaps by viewModel.audioCapabilities.collectAsStateWithLifecycle()
    val songs by viewModel.allSongs.collectAsStateWithLifecycle()
    val artists by viewModel.allArtists.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val aiLyricsState by viewModel.aiLyricsState.collectAsStateWithLifecycle()
    val aiRecommendState by viewModel.aiRecommendState.collectAsStateWithLifecycle()
    val aiOverriddenLyrics by viewModel.aiOverriddenLyrics.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val ytQuotaStatus by viewModel.ytQuotaStatus.collectAsStateWithLifecycle()
    val selectedYtLanguage by viewModel.selectedYtLanguage.collectAsStateWithLifecycle()
    val ytDiscoveryState by viewModel.ytDiscoveryState.collectAsStateWithLifecycle()
    val ytSearchState by viewModel.ytSearchState.collectAsStateWithLifecycle()
    val ytImportedPlaylists by viewModel.ytImportedPlaylists.collectAsStateWithLifecycle()
    val ytImportingPlaylist by viewModel.ytImportingPlaylist.collectAsStateWithLifecycle()
    val ytLyricsState by viewModel.ytLyricsState.collectAsStateWithLifecycle()
    val ytLyricsSource by viewModel.ytLyricsSource.collectAsStateWithLifecycle()
    val ytAiLyricsState by viewModel.ytAiLyricsState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var showAdminStudio by remember { mutableStateOf(false) }
    var activeYouTubeTrack by remember { mutableStateOf<YouTubeTrack?>(null) }
    var playlistTargetSong by remember { mutableStateOf<Song?>(null) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var reportTargetSong by remember { mutableStateOf<Song?>(null) }
    var selectedArtist by remember { mutableStateOf<Artist?>(null) }

    val openYouTubeTrack: (YouTubeTrack) -> Unit = { track ->
        viewModel.pauseLocalPlayback()
        viewModel.recordYouTubeHistory(track)
        showNowPlaying = false
        activeYouTubeTrack = track
    }

    val navItems = listOf(
        Triple(MainTab.HOME, Icons.Filled.Home, Icons.Outlined.Home),
        Triple(MainTab.SEARCH, Icons.Filled.Search, Icons.Outlined.Search),
        Triple(MainTab.EXPLORE, Icons.Filled.Explore, Icons.Outlined.Explore),
        Triple(MainTab.MY_MUSIC, Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
        Triple(MainTab.PROFILE, Icons.Filled.Person, Icons.Outlined.Person)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail && !showNowPlaying && !showAdminStudio && activeYouTubeTrack == null) {
                    Column {
                        MiniPlayerBar(
                            playback = playback,
                            isFavorite = playback.currentSong?.id?.let { favoriteIds.contains(it) } ?: false,
                            onOpenNowPlaying = { showNowPlaying = true },
                            onTogglePlay = { viewModel.togglePlayPause() },
                            onNext = { viewModel.playNext() },
                            onToggleFavorite = { playback.currentSong?.let { viewModel.toggleFavorite(it) } }
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            navItems.forEach { (tab, filledIcon, outlinedIcon) ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) filledIcon else outlinedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail && !showNowPlaying && !showAdminStudio && activeYouTubeTrack == null) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        navItems.forEach { (tab, filledIcon, outlinedIcon) ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = { Icon(if (selected) filledIcon else outlinedIcon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        MainTab.HOME -> HomeScreen(
                            displayName = user.displayName ?: "Listener",
                            songs = songs,
                            artists = artists,
                            history = history,
                            favoriteIds = favoriteIds,
                            currentPlayingId = playback.currentSong?.id,
                            audioQuality = preferences.audioQuality,
                            audioCapabilities = audioCaps,
                            aiRecommendState = aiRecommendState,
                            onPlaySong = { song, q -> viewModel.playSong(song, q) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onOpenAudioSettings = {
                                viewModel.refreshAudioCapabilities()
                                showEqualizerSheet = true
                            },
                            onOpenArtist = { selectedArtist = it },
                            onAskAiMood = { viewModel.askAiRecommendations(it) }
                        )
                        MainTab.SEARCH -> SearchScreen(
                            songs = songs,
                            favoriteIds = favoriteIds,
                            currentPlayingId = playback.currentSong?.id,
                            ytApiKeyConfigured = viewModel.ytApiKeyConfigured,
                            ytQuotaStatus = ytQuotaStatus,
                            ytSearchState = ytSearchState,
                            onSearchYouTube = { viewModel.searchYouTube(it) },
                            onPlayYouTubeTrack = openYouTubeTrack,
                            onToggleFavoriteYouTube = { viewModel.toggleFavoriteYouTube(it) },
                            onAddYouTubeToPlaylist = { playlistTargetSong = viewModel.toSongRef(it) },
                            onPlaySong = { song, q -> viewModel.playSong(song, q) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onAddToPlaylist = { playlistTargetSong = it },
                            onMessage = { viewModel.showMessage(it) }
                        )
                        MainTab.EXPLORE -> ExploreScreen(
                            songs = songs,
                            artists = artists,
                            favoriteIds = favoriteIds,
                            currentPlayingId = playback.currentSong?.id,
                            ytApiKeyConfigured = viewModel.ytApiKeyConfigured,
                            ytQuotaStatus = ytQuotaStatus,
                            selectedYtLanguage = selectedYtLanguage,
                            ytDiscoveryState = ytDiscoveryState,
                            ytImportedPlaylists = ytImportedPlaylists,
                            ytImportingPlaylist = ytImportingPlaylist,
                            onDiscoverYouTube = { lang, refresh -> viewModel.discoverYouTube(lang, refresh) },
                            onImportYouTubePlaylist = { viewModel.importYouTubePlaylist(it) },
                            onRemoveImportedPlaylist = { viewModel.removeImportedYouTubePlaylist(it) },
                            onPlayYouTubeTrack = openYouTubeTrack,
                            onToggleFavoriteYouTube = { viewModel.toggleFavoriteYouTube(it) },
                            onAddYouTubeToPlaylist = { playlistTargetSong = viewModel.toSongRef(it) },
                            onPlaySong = { song, q -> viewModel.playSong(song, q) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onAddToPlaylist = { playlistTargetSong = it },
                            onOpenArtist = { selectedArtist = it }
                        )
                        MainTab.MY_MUSIC -> MyMusicScreen(
                            songs = songs,
                            favoriteIds = favoriteIds,
                            playlists = playlists,
                            offlineIds = preferences.offlineSongIds,
                            history = history,
                            currentPlayingId = playback.currentSong?.id,
                            onPlaySong = { song, q -> viewModel.playSong(song, q) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onAddToPlaylist = { playlistTargetSong = it },
                            onCreatePlaylist = { n, d, c -> viewModel.createPlaylist(n, d, c) },
                            onDeletePlaylist = { viewModel.deletePlaylist(it) },
                            onRemoveFromPlaylist = { pl, sid -> viewModel.removeSongFromPlaylist(pl, sid) }
                        )
                        MainTab.PROFILE -> ProfileScreen(
                            displayName = user.displayName ?: "Global Listener",
                            email = user.email.orEmpty(),
                            photoUrl = user.photoUrl?.toString(),
                            isAdmin = viewModel.isAdmin,
                            favoritesCount = favoriteIds.size,
                            playlistsCount = playlists.size,
                            historyCount = history.size,
                            preferences = preferences,
                            audioCapabilities = audioCaps,
                            ytApiKeyConfigured = viewModel.ytApiKeyConfigured,
                            ytQuotaStatus = ytQuotaStatus,
                            onToggleDarkMode = { viewModel.setDarkMode(it) },
                            onLyricsFontScaleChange = { viewModel.setLyricsFontScale(it) },
                            onSelectPreferredLanguage = { viewModel.setPreferredLanguage(it) },
                            onOpenAudioSettings = {
                                viewModel.refreshAudioCapabilities()
                                showEqualizerSheet = true
                            },
                            onOpenSleepTimer = { showSleepSheet = true },
                            onOpenAdminStudio = { showAdminStudio = true },
                            onSignOut = {
                                signOutUser(credentialManager, scope)
                            }
                        )
                    }

                    if (useRail && playback.currentSong != null && !showNowPlaying && !showAdminStudio && activeYouTubeTrack == null) {
                        MiniPlayerBar(
                            playback = playback,
                            isFavorite = playback.currentSong?.id?.let { favoriteIds.contains(it) } ?: false,
                            onOpenNowPlaying = { showNowPlaying = true },
                            onTogglePlay = { viewModel.togglePlayPause() },
                            onNext = { viewModel.playNext() },
                            onToggleFavorite = { playback.currentSong?.let { viewModel.toggleFavorite(it) } },
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)
                        )
                    }
                }
            }
        }

        // Full-screen Now Playing & Synchronized Lyrics overlay
        AnimatedVisibility(
            visible = showNowPlaying && playback.currentSong != null,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            val activeSong = playback.currentSong
            if (activeSong != null) {
                val activeLyrics = aiOverriddenLyrics[activeSong.id] ?: activeSong.lyricsLines
                NowPlayingScreen(
                    playback = playback,
                    lyricsLines = activeLyrics,
                    lyricsFontScale = preferences.lyricsFontScale,
                    isFavorite = favoriteIds.contains(activeSong.id),
                    isOfflineSaved = preferences.offlineSongIds.contains(activeSong.id),
                    audioQuality = preferences.audioQuality,
                    audioCapabilities = audioCaps,
                    aiLyricsState = aiLyricsState,
                    onDismiss = {
                        viewModel.resetAiLyricsState()
                        showNowPlaying = false
                    },
                    onTogglePlay = { viewModel.togglePlayPause() },
                    onNext = { viewModel.playNext() },
                    onPrev = { viewModel.playPrevious() },
                    onSeekTo = { viewModel.seekTo(it) },
                    onVolumeChange = { viewModel.setVolume(it) },
                    onSpeedChange = { viewModel.setSpeed(it) },
                    onToggleShuffle = { viewModel.toggleShuffle() },
                    onCycleRepeat = { viewModel.cycleRepeatMode() },
                    onToggleFavorite = { viewModel.toggleFavorite(activeSong) },
                    onToggleOffline = { viewModel.toggleOfflineDownload(activeSong) },
                    onAddToPlaylist = { playlistTargetSong = it },
                    onOpenEqualizer = {
                        viewModel.refreshAudioCapabilities()
                        showEqualizerSheet = true
                    },
                    onOpenSleepTimer = { showSleepSheet = true },
                    onOpenReport = { reportTargetSong = it },
                    onLyricsFontScaleChange = { viewModel.setLyricsFontScale(it) },
                    onAiTranslateSong = { viewModel.translateSongWithAi(it) },
                    onAiTranslateCustom = { s, raw -> viewModel.translateCustomLyricsWithAi(s.id, s.language, raw) },
                    onMessage = { viewModel.showMessage(it) }
                )
            }
        }

        // Full-screen YouTube IFrame Player + Synchronized Telugu Lyrics overlay
        AnimatedVisibility(
            visible = activeYouTubeTrack != null,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            val ytTrack = activeYouTubeTrack
            if (ytTrack != null) {
                YouTubePlayerScreen(
                    track = ytTrack,
                    lyricsState = ytLyricsState,
                    lyricsSourceLabel = ytLyricsSource,
                    lyricsFontScale = preferences.lyricsFontScale,
                    isFavorite = favoriteIds.contains(ytTrack.songReferenceId),
                    aiTranslateState = ytAiLyricsState,
                    onDismiss = { activeYouTubeTrack = null },
                    onToggleFavorite = { viewModel.toggleFavoriteYouTube(ytTrack) },
                    onAddToPlaylist = { playlistTargetSong = viewModel.toSongRef(ytTrack) },
                    onFetchLyrics = { viewModel.fetchLyricsForYouTubeTrack(it) },
                    onAiTranslateLyrics = { tr, lines -> viewModel.aiTranslateYouTubeLyrics(tr, lines) },
                    onAiTranslateCustom = { tr, raw -> viewModel.aiTranslateYouTubeCustomLyrics(tr, raw) },
                    onFontScaleChange = { viewModel.setLyricsFontScale(it) },
                    onMessage = { viewModel.showMessage(it) }
                )
            }
        }

        // Full-screen Admin Studio overlay
        AnimatedVisibility(
            visible = showAdminStudio,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            AdminStudioScreen(
                isAdmin = viewModel.isAdmin,
                songs = songs,
                artists = artists,
                reports = reports,
                onBack = { showAdminStudio = false },
                onSaveSong = { viewModel.adminSaveSong(it) },
                onDeleteSong = { viewModel.adminDeleteSong(it) },
                onSyncStarterCatalog = { viewModel.adminSyncStarterCatalog() },
                onSaveArtist = { viewModel.adminSaveArtist(it) },
                onResolveReport = { id, status -> viewModel.adminResolveReport(id, status) }
            )
        }
    }

    // Sheets
    playlistTargetSong?.let { song ->
        AddToPlaylistSheet(
            song = song,
            playlists = playlists,
            onDismiss = { playlistTargetSong = null },
            onSelectPlaylist = { pl ->
                viewModel.addSongToPlaylist(pl, song)
                playlistTargetSong = null
            },
            onCreateNew = { name, desc ->
                viewModel.createPlaylist(name, desc, song.coverKey)
            }
        )
    }

    if (showEqualizerSheet) {
        EqualizerAndSpatialSheet(
            playback = playback,
            selectedQuality = preferences.audioQuality,
            capabilities = audioCaps,
            currentSong = playback.currentSong,
            onSelectPreset = { viewModel.setEqPreset(it) },
            onBandChange = { idx, db -> viewModel.setBandLevel(idx, db) },
            onBassBoostChange = { viewModel.setBassBoost(it) },
            onTrebleChange = { viewModel.setTrebleBoost(it) },
            onToggleNormalize = { viewModel.setNormalizeVolume(it) },
            onToggleGapless = { viewModel.setGaplessEnabled(it) },
            onSelectQuality = { viewModel.setAudioQuality(it) },
            onRefreshCaps = { viewModel.refreshAudioCapabilities() },
            onDismiss = { showEqualizerSheet = false }
        )
    }

    if (showSleepSheet) {
        SleepTimerSheet(
            currentOption = playback.sleepTimer,
            remainingSec = playback.sleepRemainingSec,
            onSelect = { viewModel.setSleepTimer(it) },
            onDismiss = { showSleepSheet = false }
        )
    }

    reportTargetSong?.let { song ->
        ReportLyricsSheet(
            song = song,
            onSubmit = { reason, details -> viewModel.submitReport(song, reason, details) },
            onDismiss = { reportTargetSong = null }
        )
    }

    selectedArtist?.let { artist ->
        val artistSongs = songs.filter {
            it.artist.contains(artist.name, ignoreCase = true) ||
                it.language.equals(artist.primaryLanguage, ignoreCase = true)
        }
        ModalBottomSheet(
            onDismissRequest = { selectedArtist = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AlbumArtwork(artist.coverKey, artist.name, cornerRadius = 32.dp, modifier = Modifier.size(64.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(artist.name, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "${artist.primaryLanguage} · ${formatPlays(artist.monthlyListeners)} monthly listeners",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(artist.bio, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                Text("Tracks", style = MaterialTheme.typography.titleMedium)
                LazyColumn(modifier = Modifier.height(240.dp)) {
                    items(artistSongs, key = { it.id }) { song ->
                        SongListRow(
                            song = song,
                            isPlayingCurrent = playback.currentSong?.id == song.id,
                            isFavorite = favoriteIds.contains(song.id),
                            onPlay = {
                                viewModel.playSong(song, artistSongs)
                                selectedArtist = null
                            },
                            onToggleFavorite = { viewModel.toggleFavorite(song) },
                            onMoreClick = { playlistTargetSong = song }
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
