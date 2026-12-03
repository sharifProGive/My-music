package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.model.AudioTrack
import com.example.data.model.PlaylistModel
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.PlaylistNameDialog
import com.example.ui.components.PrimaryDestination
import com.example.ui.components.SleepTimerDialog
import com.example.ui.components.SonivraBottomNavBar
import com.example.ui.components.SonivraMiniPlayer
import com.example.ui.components.SonivraNavigationRail
import com.example.ui.components.TrackOptionsSheet
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.LibraryHubScreen
import com.example.ui.screens.LyricsScreen
import com.example.ui.screens.MusicLibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.VideoLibraryScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.screens.VisualizerScreen
import com.example.ui.theme.SonivraTheme
import com.example.ui.theme.SonivraThemeTokens
import kotlinx.serialization.Serializable

@Serializable data object SplashRoute
@Serializable data object VideosRoute
@Serializable data object MusicRoute
@Serializable data object LibraryRoute
@Serializable data object SettingsRoute
@Serializable data object NowPlayingRoute
@Serializable data object EqualizerRoute
@Serializable data object VisualizerRoute
@Serializable data object LyricsRoute
@Serializable data object SearchRoute
@Serializable data class PlaylistDetailRoute(val playlistId: Long)
@Serializable data class VideoPlayerRoute(val videoId: String)

@Composable
fun SonivraApp(viewModel: SonivraViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val eqCapabilities by viewModel.audioEffectsCapabilities.collectAsStateWithLifecycle()
    val visFrame by viewModel.visualizationFrame.collectAsStateWithLifecycle()

    SonivraTheme(
        themeMode = settings.themeMode,
        accentPreset = settings.accentPreset
    ) {
        val colors = SonivraThemeTokens.colors
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentDestinationRoute = backStackEntry?.destination?.route ?: ""

        var musicInitialTab by remember { mutableIntStateOf(0) }
        var musicInitialAlbum by remember { mutableStateOf<String?>(null) }
        var audioPermissionDenied by remember { mutableStateOf(false) }

        var showSleepTimer by remember { mutableStateOf(false) }
        var showCreatePlaylistDialog by remember { mutableStateOf(false) }
        var createPlaylistInitialTrackId by remember { mutableStateOf<String?>(null) }
        var renamingPlaylist by remember { mutableStateOf<PlaylistModel?>(null) }
        var optionsTrack by remember { mutableStateOf<AudioTrack?>(null) }
        var addToPlaylistTrack by remember { mutableStateOf<AudioTrack?>(null) }

        var pendingArtTrackId by remember { mutableStateOf<String?>(null) }
        var pendingArtPlaylistId by remember { mutableStateOf<Long?>(null) }
        var pendingLrcTrackId by remember { mutableStateOf<String?>(null) }
        var pendingSubtitleVideoId by remember { mutableStateOf<String?>(null) }

        val audioPermissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            audioPermissionDenied = !granted
            if (granted) {
                viewModel.scanMusicLibrary(silent = false)
            }
        }

        val triggerAudioScan: () -> Unit = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val hasPerm = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) {
                    audioPermissionDenied = false
                    viewModel.scanMusicLibrary(silent = false)
                } else {
                    audioPermissionLauncher.launch(Manifest.permission.READ_MEDIA_AUDIO)
                }
            } else {
                audioPermissionDenied = false
                viewModel.scanMusicLibrary(silent = false)
            }
        }

        val importAudioLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenMultipleDocuments()
        ) { uris -> viewModel.importLocalAudio(uris) }

        val importVideoLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25)
        ) { uris -> viewModel.importLocalVideos(uris) }

        val artworkPickerLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            pendingArtTrackId?.let { viewModel.setCustomTrackArtwork(it, uri) }
            pendingArtPlaylistId?.let { viewModel.setPlaylistArtwork(it, uri) }
            pendingArtTrackId = null
            pendingArtPlaylistId = null
        }

        val lrcPickerLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            val trackId = pendingLrcTrackId
            if (uri != null && trackId != null) {
                viewModel.importLyricsForTrack(trackId, uri)
            }
            pendingLrcTrackId = null
        }

        val subtitlePickerLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            val videoId = pendingSubtitleVideoId
            if (uri != null && videoId != null) {
                val existingPos = libraryState.allVideos.firstOrNull { it.id == videoId }?.resumePositionMs ?: 0L
                viewModel.saveVideoProgress(videoId, existingPos, subtitleUri = uri.toString())
            }
            pendingSubtitleVideoId = null
        }

        val activePrimaryRoute = when {
            currentDestinationRoute.contains("VideosRoute") -> PrimaryDestination.VIDEOS.route
            currentDestinationRoute.contains("MusicRoute") -> PrimaryDestination.MUSIC.route
            currentDestinationRoute.contains("LibraryRoute") -> PrimaryDestination.LIBRARY.route
            currentDestinationRoute.contains("SettingsRoute") -> PrimaryDestination.SETTINGS.route
            else -> null
        }

        val showPrimaryChrome = activePrimaryRoute != null
        val hasMiniPlayer = showPrimaryChrome && playbackState.currentTrack != null

        val navigatePrimary: (PrimaryDestination) -> Unit = { dest ->
            val targetRoute: Any = when (dest) {
                PrimaryDestination.VIDEOS -> VideosRoute
                PrimaryDestination.MUSIC -> MusicRoute
                PrimaryDestination.LIBRARY -> LibraryRoute
                PrimaryDestination.SETTINGS -> SettingsRoute
            }
            navController.navigate(targetRoute) {
                popUpTo(MusicRoute) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.primaryBg)
        ) {
            val useNavigationRail = maxWidth >= 660.dp
            val bottomContentPadding = when {
                !showPrimaryChrome -> 0.dp
                useNavigationRail && hasMiniPlayer -> 72.dp
                useNavigationRail -> 16.dp
                hasMiniPlayer -> 136.dp
                else -> 76.dp
            }

            Row(modifier = Modifier.fillMaxSize()) {
                if (showPrimaryChrome && useNavigationRail) {
                    SonivraNavigationRail(
                        currentRoute = activePrimaryRoute ?: PrimaryDestination.MUSIC.route,
                        onSelect = navigatePrimary,
                        modifier = Modifier.fillMaxHeight()
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = SplashRoute,
                        enterTransition = { fadeIn(tween(200)) },
                        exitTransition = { fadeOut(tween(150)) },
                        popEnterTransition = { fadeIn(tween(180)) },
                        popExitTransition = { fadeOut(tween(150)) }
                    ) {
                        composable<SplashRoute> {
                            SplashScreen(
                                onFinished = {
                                    navController.navigate(MusicRoute) {
                                        popUpTo(SplashRoute) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable<VideosRoute> {
                            VideoLibraryScreen(
                                libraryState = libraryState,
                                bottomContentPadding = bottomContentPadding,
                                onOpenVideo = { video ->
                                    viewModel.pauseAudioForVideo()
                                    navController.navigate(VideoPlayerRoute(video.id))
                                },
                                onOpenSearch = { navController.navigate(SearchRoute) },
                                onImportVideos = {
                                    importVideoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                onScanVideos = { viewModel.scanVideoLibrary(silent = false) },
                                onClearHistory = { viewModel.clearVideoHistory() },
                                onSortChange = { order, asc -> viewModel.updateVideoSort(order, asc) }
                            )
                        }

                        composable<MusicRoute> {
                            MusicLibraryScreen(
                                libraryState = libraryState,
                                playbackState = playbackState,
                                settings = settings,
                                audioPermissionDenied = audioPermissionDenied,
                                initialTabIndex = musicInitialTab,
                                initialAlbumFilter = musicInitialAlbum,
                                bottomContentPadding = bottomContentPadding,
                                onPlayTrack = { track, queue -> viewModel.playTrack(track, queue) },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onTrackMoreClick = { optionsTrack = it },
                                onOpenPlaylist = { navController.navigate(PlaylistDetailRoute(it)) },
                                onCreatePlaylistClick = {
                                    createPlaylistInitialTrackId = null
                                    showCreatePlaylistDialog = true
                                },
                                onSortChange = { order, asc -> viewModel.updateMusicSort(order, asc) },
                                onOpenSearch = { navController.navigate(SearchRoute) },
                                onScanDeviceMusic = triggerAudioScan,
                                onImportAudio = { importAudioLauncher.launch(arrayOf("audio/*")) }
                            )
                        }

                        composable<LibraryRoute> {
                            LibraryHubScreen(
                                libraryState = libraryState,
                                bottomContentPadding = bottomContentPadding,
                                onCreatePlaylist = {
                                    createPlaylistInitialTrackId = null
                                    showCreatePlaylistDialog = true
                                },
                                onOpenPlaylist = { navController.navigate(PlaylistDetailRoute(it)) },
                                onPlayPlaylist = { viewModel.playPlaylist(it) },
                                onPlayTrack = { track, queue -> viewModel.playTrack(track, queue) },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onOpenSearch = { navController.navigate(SearchRoute) }
                            )
                        }

                        composable<SettingsRoute> {
                            SettingsScreen(
                                settings = settings,
                                libraryState = libraryState,
                                bottomContentPadding = bottomContentPadding,
                                onThemeModeChange = { viewModel.setThemeMode(it) },
                                onAccentPresetChange = { viewModel.setAccentPreset(it) },
                                onIncludeFolder = { viewModel.includeFolder(it) },
                                onAutoScanChange = { viewModel.setAutoScanMediaStore(it) },
                                onLanguageChange = { viewModel.setAppLanguage(it) },
                                onClearCache = { viewModel.clearArtworkCache() }
                            )
                        }

                        composable<NowPlayingRoute>(
                            enterTransition = { slideInVertically(tween(260)) { it / 4 } + fadeIn(tween(220)) },
                            popExitTransition = { slideOutVertically(tween(220)) { it / 4 } + fadeOut(tween(180)) }
                        ) {
                            NowPlayingScreen(
                                playbackState = playbackState,
                                visualizationFrame = visFrame,
                                onBack = { navController.popBackStack() },
                                onPlayPause = { viewModel.togglePlayPause() },
                                onNext = { viewModel.skipNext() },
                                onPrevious = { viewModel.skipPrevious() },
                                onSeekTo = { viewModel.seekTo(it) },
                                onToggleShuffle = { viewModel.toggleShuffle() },
                                onCycleRepeat = { viewModel.cycleRepeatMode() },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onOpenEqualizer = { navController.navigate(EqualizerRoute) },
                                onOpenLyrics = { navController.navigate(LyricsRoute) },
                                onOpenVisualizer = { navController.navigate(VisualizerRoute) },
                                onOpenSleepTimer = { showSleepTimer = true },
                                onAddToPlaylist = { addToPlaylistTrack = it },
                                onPickCustomArtwork = { track ->
                                    pendingArtTrackId = track.id
                                    pendingArtPlaylistId = null
                                    artworkPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onLoadAudioTags = { viewModel.loadAudioTagDetails(it) },
                                onLoadArtworkDetails = { viewModel.loadArtworkDetails(it) },
                                onPlayQueueIndex = { viewModel.playQueueIndex(it) },
                                onMoveQueueItem = { from, to -> viewModel.moveQueueItem(from, to) },
                                onRemoveQueueItem = { viewModel.removeFromQueue(it) }
                            )
                        }

                        composable<EqualizerRoute> {
                            EqualizerScreen(
                                settings = settings,
                                capabilities = eqCapabilities,
                                onBack = { navController.popBackStack() },
                                onToggleEnabled = { viewModel.setEqEnabled(it) },
                                onSelectPreset = { viewModel.setEqPreset(it) },
                                onBandLevelChange = { idx, mb -> viewModel.setEqBandLevel(idx, mb) },
                                onBassBoostChange = { viewModel.setBassBoost(it) },
                                onVirtualizerChange = { viewModel.setVirtualizer(it) },
                                onTrebleChange = { viewModel.setTrebleBoost(it) }
                            )
                        }

                        composable<VisualizerRoute> {
                            VisualizerScreen(
                                playbackState = playbackState,
                                frame = visFrame,
                                selectedStyle = settings.visualizerStyle,
                                onSelectStyle = { viewModel.setVisualizerStyle(it) },
                                onBack = { navController.popBackStack() },
                                onPlayPause = { viewModel.togglePlayPause() },
                                onNext = { viewModel.skipNext() },
                                onPrevious = { viewModel.skipPrevious() }
                            )
                        }

                        composable<LyricsRoute> {
                            LyricsScreen(
                                playbackState = playbackState,
                                fontSizeSp = settings.lyricsFontSizeSp,
                                onFontSizeChange = { viewModel.setLyricsFontSize(it) },
                                onSeekTo = { viewModel.seekTo(it) },
                                onImportLrcClick = { trackId ->
                                    pendingLrcTrackId = trackId
                                    lrcPickerLauncher.launch(arrayOf("text/*", "application/octet-stream", "*/*"))
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable<SearchRoute> {
                            SearchScreen(
                                libraryState = libraryState,
                                playbackState = playbackState,
                                onBack = { navController.popBackStack() },
                                onSaveSearch = { viewModel.saveRecentSearch(it) },
                                onRemoveRecentSearch = { viewModel.removeRecentSearch(it) },
                                onClearRecentSearches = { viewModel.clearRecentSearches() },
                                onPlayTrack = { track, queue ->
                                    viewModel.playTrack(track, queue)
                                    navController.navigate(NowPlayingRoute)
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onTrackMoreClick = { optionsTrack = it },
                                onOpenPlaylist = { navController.navigate(PlaylistDetailRoute(it)) },
                                onOpenVideo = { video ->
                                    viewModel.pauseAudioForVideo()
                                    navController.navigate(VideoPlayerRoute(video.id))
                                }
                            )
                        }

                        composable<PlaylistDetailRoute> { entry ->
                            val route = entry.toRoute<PlaylistDetailRoute>()
                            val playlist = libraryState.playlists.firstOrNull { it.id == route.playlistId }
                            PlaylistDetailScreen(
                                playlist = playlist,
                                allTracks = libraryState.allTracks,
                                currentTrackId = playbackState.currentTrack?.id,
                                onBack = { navController.popBackStack() },
                                onPlayPlaylist = { pl, trackId -> viewModel.playPlaylist(pl, trackId) },
                                onShufflePlaylist = { tracks ->
                                    tracks.firstOrNull()?.let { viewModel.playTrack(it, tracks) }
                                },
                                onToggleFavorite = { viewModel.togglePlaylistFavorite(it) },
                                onRenameClick = { renamingPlaylist = it },
                                onPickArtworkClick = { plId ->
                                    pendingArtPlaylistId = plId
                                    pendingArtTrackId = null
                                    artworkPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                onAddTrack = { plId, trackId -> viewModel.addTrackToPlaylist(plId, trackId) },
                                onRemoveTrack = { plId, trackId -> viewModel.removeTrackFromPlaylist(plId, trackId) },
                                onReorderTrack = { plId, ids, from, to ->
                                    viewModel.reorderPlaylistTrack(plId, ids, from, to)
                                }
                            )
                        }

                        composable<VideoPlayerRoute> { entry ->
                            val route = entry.toRoute<VideoPlayerRoute>()
                            val video = libraryState.allVideos.firstOrNull { it.id == route.videoId }
                            if (video != null) {
                                VideoPlayerScreen(
                                    video = video,
                                    settings = settings,
                                    onSpeedChange = { viewModel.setVideoSpeed(it) },
                                    onToggleSubtitles = { viewModel.setSubtitlesEnabled(it) },
                                    onAttachSubtitleClick = {
                                        pendingSubtitleVideoId = video.id
                                        subtitlePickerLauncher.launch(arrayOf("text/*", "application/x-subrip", "*/*"))
                                    },
                                    onSaveProgress = { pos -> viewModel.saveVideoProgress(video.id, pos) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }

                    // Flush Mini Player + 4-Tab Bottom Nav (VIDEO | MUSIC | PLAYLIST | SETTINGS)
                    if (showPrimaryChrome) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .then(if (useNavigationRail) Modifier.navigationBarsPadding() else Modifier)
                        ) {
                            AnimatedVisibility(
                                visible = playbackState.currentTrack != null,
                                enter = slideInVertically(tween(200)) { it } + fadeIn(tween(180)),
                                exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(150))
                            ) {
                                val activeTrack = playbackState.currentTrack
                                if (activeTrack != null) {
                                    val dur = playbackState.durationMs.coerceAtLeast(activeTrack.durationMs).coerceAtLeast(1L)
                                    SonivraMiniPlayer(
                                        title = activeTrack.title,
                                        artist = activeTrack.artist,
                                        artworkUri = activeTrack.effectiveArtworkUri,
                                        isPlaying = playbackState.isPlaying,
                                        progress = (playbackState.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                                        onExpand = { navController.navigate(NowPlayingRoute) },
                                        onPlayPause = { viewModel.togglePlayPause() },
                                        onNext = { viewModel.skipNext() },
                                        onOpenQueue = { navController.navigate(NowPlayingRoute) },
                                        onDismiss = { viewModel.dismissMiniPlayer() }
                                    )
                                }
                            }

                            if (!useNavigationRail) {
                                SonivraBottomNavBar(
                                    currentRoute = activePrimaryRoute ?: PrimaryDestination.MUSIC.route,
                                    onSelect = navigatePrimary
                                )
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = libraryState.statusBanner != null,
                        enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { -it },
                        exit = fadeOut(tween(160)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 10.dp, start = 20.dp, end = 20.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.elevatedSurface)
                                .border(1.dp, colors.accentPrimary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = libraryState.statusBanner.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.primaryText
                            )
                        }
                    }
                }
            }

            if (showSleepTimer) {
                SleepTimerDialog(
                    remainingSec = playbackState.sleepTimerRemainingSec,
                    onSelectMinutes = { viewModel.setSleepTimerMinutes(it) },
                    onDismiss = { showSleepTimer = false }
                )
            }

            if (showCreatePlaylistDialog) {
                PlaylistNameDialog(
                    title = "Create Playlist",
                    confirmLabel = "Create",
                    onConfirm = { name -> viewModel.createPlaylist(name, createPlaylistInitialTrackId) },
                    onDismiss = {
                        showCreatePlaylistDialog = false
                        createPlaylistInitialTrackId = null
                    }
                )
            }

            renamingPlaylist?.let { pl ->
                PlaylistNameDialog(
                    title = "Rename Playlist",
                    initialValue = pl.name,
                    confirmLabel = "Rename",
                    onConfirm = { newName -> viewModel.renamePlaylist(pl.id, newName) },
                    onDismiss = { renamingPlaylist = null }
                )
            }

            optionsTrack?.let { track ->
                TrackOptionsSheet(
                    track = track,
                    onDismiss = { optionsTrack = null },
                    onAddToQueue = { viewModel.addToQueue(track) },
                    onAddToPlaylist = { addToPlaylistTrack = track },
                    onToggleFavorite = { viewModel.toggleFavorite(track.id) },
                    onChangeArtwork = {
                        pendingArtTrackId = track.id
                        pendingArtPlaylistId = null
                        artworkPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onOpenLyrics = {
                        if (playbackState.currentTrack?.id != track.id) viewModel.playTrack(track)
                        navController.navigate(LyricsRoute)
                    },
                    onExcludeFolder = { viewModel.excludeFolder(track.folderPath) }
                )
            }

            addToPlaylistTrack?.let { track ->
                AddToPlaylistSheet(
                    track = track,
                    playlists = libraryState.playlists,
                    onDismiss = { addToPlaylistTrack = null },
                    onCreateNewPlaylist = {
                        createPlaylistInitialTrackId = track.id
                        showCreatePlaylistDialog = true
                    },
                    onSelectPlaylist = { playlistId ->
                        viewModel.addTrackToPlaylist(playlistId, track.id)
                    }
                )
            }
        }
    }
}
