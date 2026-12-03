package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.AudioTrack
import com.example.data.model.MusicSortOrder
import com.example.data.model.PlaylistModel
import com.example.ui.LibraryUiState
import com.example.ui.PlaybackUiState
import com.example.ui.components.SonivraArtwork
import com.example.ui.components.SonivraEmptyState
import com.example.ui.components.SonivraTrackRow
import com.example.ui.components.SonivraUnderlineTab
import com.example.ui.theme.SonivraThemeTokens

private val cleanMusicTabs = listOf(
    "All Songs",
    "Playlist",
    "Folder",
    "Album",
    "Artist"
)

@Composable
fun MusicLibraryScreen(
    libraryState: LibraryUiState,
    playbackState: PlaybackUiState,
    settings: AppSettings,
    audioPermissionDenied: Boolean,
    initialTabIndex: Int,
    initialAlbumFilter: String?,
    bottomContentPadding: Dp,
    onPlayTrack: (AudioTrack, List<AudioTrack>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onTrackMoreClick: (AudioTrack) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onSortChange: (MusicSortOrder, Boolean) -> Unit,
    onOpenSearch: () -> Unit,
    onScanDeviceMusic: () -> Unit,
    onImportAudio: () -> Unit
) {
    val colors = SonivraThemeTokens.colors
    var selectedTab by remember { mutableIntStateOf(initialTabIndex.coerceIn(0, cleanMusicTabs.lastIndex)) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var drillTitle by remember { mutableStateOf<String?>(initialAlbumFilter) }
    var drillFilterType by remember { mutableStateOf(if (initialAlbumFilter != null) "album" else "") }

    LaunchedEffect(initialTabIndex) {
        if (initialTabIndex in cleanMusicTabs.indices) selectedTab = initialTabIndex
    }

    val drilledTracks = remember(libraryState.allTracks, drillTitle, drillFilterType) {
        val title = drillTitle ?: return@remember emptyList()
        when (drillFilterType) {
            "album" -> libraryState.allTracks.filter { it.album == title }
            "artist" -> libraryState.allTracks.filter { it.artist == title }
            "folder" -> libraryState.allTracks.filter { it.folderName == title }
            "recent" -> libraryState.allTracks.filter { it.lastPlayedAt > 0L }.sortedByDescending { it.lastPlayedAt }
            "favorite" -> libraryState.allTracks.filter { it.isFavorite }
            else -> emptyList()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.primaryBg)
            .statusBarsPadding()
            .testTag("music_library_screen")
    ) {
        // Minimal Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (drillTitle != null) {
                IconButton(onClick = { drillTitle = null; drillFilterType = "" }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.primaryText)
                }
                Text(
                    text = drillTitle.orEmpty(),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Text(
                    text = "SONIVRA",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    ),
                    color = colors.primaryText,
                    modifier = Modifier.weight(1f)
                )
            }

            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("music_search_button")
            ) {
                Icon(Icons.Rounded.Search, "Search music", tint = colors.primaryText, modifier = Modifier.size(22.dp))
            }
            IconButton(
                onClick = onImportAudio,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("music_import_button")
            ) {
                Icon(Icons.Rounded.Download, "Import local audio", tint = colors.primaryText, modifier = Modifier.size(22.dp))
            }
            IconButton(
                onClick = onScanDeviceMusic,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("music_scan_button")
            ) {
                Icon(Icons.Rounded.Refresh, "Scan Music", tint = colors.primaryText, modifier = Modifier.size(21.dp))
            }
        }

        // Clean Plain-Text Sub-Tabs (All Songs | Playlist | Folder | Album | Artist)
        if (drillTitle == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                cleanMusicTabs.forEachIndexed { idx, label ->
                    SonivraUnderlineTab(
                        label = label,
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        modifier = Modifier.testTag("music_tab_$idx")
                    )
                }
            }
        }

        if (libraryState.allTracks.isEmpty() && selectedTab != 1) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 48.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                if (audioPermissionDenied) {
                    SonivraEmptyState(
                        icon = Icons.Rounded.Lock,
                        title = "Audio Permission Required",
                        subtitle = "Allow access to local audio files so SONIVRA can scan music stored on your device, or import audio files manually.",
                        primaryActionLabel = "Grant Permission & Scan",
                        onPrimaryAction = onScanDeviceMusic,
                        secondaryActionLabel = "Import Audio Files",
                        onSecondaryAction = onImportAudio
                    )
                } else {
                    SonivraEmptyState(
                        icon = Icons.Rounded.LibraryMusic,
                        title = "No music found",
                        subtitle = "Your device music will appear here after scanning.",
                        primaryActionLabel = "Scan Music",
                        onPrimaryAction = onScanDeviceMusic,
                        secondaryActionLabel = "Import Audio Files",
                        onSecondaryAction = onImportAudio
                    )
                }
            }
        } else if (drillTitle != null) {
            if (drilledTracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 56.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Text(
                        text = if (drillFilterType == "favorite") "No favourite songs yet." else "No songs in this list.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedText
                    )
                }
            } else {
                SongsCollectionList(
                    tracks = drilledTracks,
                    playbackState = playbackState,
                    isGridLayout = settings.musicGridLayout,
                    gridColumns = settings.gridColumns,
                    sortOrder = libraryState.musicSortOrder,
                    sortAscending = libraryState.musicSortAscending,
                    sortMenuOpen = sortMenuOpen,
                    onSortMenuOpenChange = { sortMenuOpen = it },
                    onSortChange = onSortChange,
                    bottomContentPadding = bottomContentPadding,
                    onPlayTrack = onPlayTrack,
                    onToggleFavorite = onToggleFavorite,
                    onTrackMoreClick = onTrackMoreClick
                )
            }
        } else {
            when (selectedTab) {
                0 -> SongsCollectionList(
                    tracks = libraryState.allTracks,
                    playbackState = playbackState,
                    isGridLayout = settings.musicGridLayout,
                    gridColumns = settings.gridColumns,
                    sortOrder = libraryState.musicSortOrder,
                    sortAscending = libraryState.musicSortAscending,
                    sortMenuOpen = sortMenuOpen,
                    onSortMenuOpenChange = { sortMenuOpen = it },
                    onSortChange = onSortChange,
                    bottomContentPadding = bottomContentPadding,
                    onPlayTrack = onPlayTrack,
                    onToggleFavorite = onToggleFavorite,
                    onTrackMoreClick = onTrackMoreClick
                )
                1 -> CleanPlaylistsList(
                    playlists = libraryState.playlists,
                    allTracks = libraryState.allTracks,
                    isPlayingAny = playbackState.isPlaying,
                    bottomContentPadding = bottomContentPadding,
                    onOpenAllSongs = { selectedTab = 0 },
                    onOpenRecent = { drillFilterType = "recent"; drillTitle = "Recently Played" },
                    onOpenFavorites = { drillFilterType = "favorite"; drillTitle = "Favorite" },
                    onOpenPlaylist = onOpenPlaylist,
                    onPlayTracks = { list -> list.firstOrNull()?.let { onPlayTrack(it, list) } },
                    onCreatePlaylist = onCreatePlaylistClick
                )
                2 -> CleanFolderList(
                    folders = libraryState.allTracks.groupBy { it.folderName }.entries.toList(),
                    bottomContentPadding = bottomContentPadding,
                    onSelect = { name -> drillFilterType = "folder"; drillTitle = name },
                    onScanAgain = onScanDeviceMusic
                )
                3 -> CleanAlbumList(
                    albums = libraryState.allTracks.groupBy { it.album }.entries.toList(),
                    bottomContentPadding = bottomContentPadding,
                    onSelect = { name -> drillFilterType = "album"; drillTitle = name }
                )
                else -> CleanArtistList(
                    artists = libraryState.allTracks.groupBy { it.artist }.entries.toList(),
                    bottomContentPadding = bottomContentPadding,
                    onSelect = { name -> drillFilterType = "artist"; drillTitle = name }
                )
            }
        }
    }
}

@Composable
private fun SongsCollectionList(
    tracks: List<AudioTrack>,
    playbackState: PlaybackUiState,
    isGridLayout: Boolean,
    gridColumns: Int,
    sortOrder: MusicSortOrder,
    sortAscending: Boolean,
    sortMenuOpen: Boolean,
    onSortMenuOpenChange: (Boolean) -> Unit,
    onSortChange: (MusicSortOrder, Boolean) -> Unit,
    bottomContentPadding: Dp,
    onPlayTrack: (AudioTrack, List<AudioTrack>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onTrackMoreClick: (AudioTrack) -> Unit
) {
    val colors = SonivraThemeTokens.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomContentPadding + 12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = tracks.isNotEmpty()) {
                        val shuffled = tracks.shuffled()
                        onPlayTrack(shuffled.first(), shuffled)
                    }
                    .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 8.dp)
                    .testTag("music_shuffle_all"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(colors.accentPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color(0xFF06160C),
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Shuffle all(${tracks.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.primaryText,
                    modifier = Modifier.weight(1f)
                )
                Box {
                    IconButton(
                        onClick = { onSortMenuOpenChange(true) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("music_sort_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = "Sort tracks",
                            tint = colors.primaryText.copy(alpha = 0.88f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuOpen,
                        onDismissRequest = { onSortMenuOpenChange(false) },
                        containerColor = colors.elevatedSurface
                    ) {
                        MusicSortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        order.label,
                                        color = if (sortOrder == order) colors.accentPrimary else colors.primaryText
                                    )
                                },
                                onClick = {
                                    onSortMenuOpenChange(false)
                                    onSortChange(order, sortAscending)
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (sortAscending) "Order: Ascending" else "Order: Descending",
                                    color = colors.secondaryText
                                )
                            },
                            onClick = {
                                onSortMenuOpenChange(false)
                                onSortChange(sortOrder, !sortAscending)
                            }
                        )
                    }
                }
            }
        }

        if (isGridLayout) {
            val cols = gridColumns.coerceIn(2, 3)
            items(tracks.chunked(cols)) { rowTracks ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowTracks.forEach { track ->
                        val isCurrent = playbackState.currentTrack?.id == track.id
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onPlayTrack(track, tracks) }
                        ) {
                            SonivraArtwork(
                                artworkUri = track.effectiveArtworkUri,
                                contentDescription = track.title,
                                cornerRadius = 8.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                                color = if (isCurrent) colors.accentPrimary else colors.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    repeat(cols - rowTracks.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            itemsIndexed(tracks, key = { _, t -> "track_${t.id}" }) { index, track ->
                SonivraTrackRow(
                    title = track.title,
                    artist = track.artist,
                    durationMs = track.durationMs,
                    artworkUri = track.effectiveArtworkUri,
                    isPlaying = playbackState.currentTrack?.id == track.id && playbackState.isPlaying,
                    isCurrent = playbackState.currentTrack?.id == track.id,
                    isFavorite = track.isFavorite,
                    indexNumber = index + 1,
                    subtitleOverride = "${track.artist}-${track.album}",
                    onClick = { onPlayTrack(track, tracks) },
                    onFavoriteClick = { onToggleFavorite(track.id) },
                    onMoreClick = { onTrackMoreClick(track) },
                    testTag = "music_track_${track.id}"
                )
            }
        }
    }
}

@Composable
private fun CleanPlaylistsList(
    playlists: List<PlaylistModel>,
    allTracks: List<AudioTrack>,
    isPlayingAny: Boolean,
    bottomContentPadding: Dp,
    onOpenAllSongs: () -> Unit,
    onOpenRecent: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onPlayTracks: (List<AudioTrack>) -> Unit,
    onCreatePlaylist: () -> Unit
) {
    val colors = SonivraThemeTokens.colors
    val trackMap = remember(allTracks) { allTracks.associateBy { it.id } }
    val recentTracks = remember(allTracks) {
        allTracks.filter { it.lastPlayedAt > 0L }.sortedByDescending { it.lastPlayedAt }
    }
    val favoriteTracks = remember(allTracks) { allTracks.filter { it.isFavorite } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = bottomContentPadding + 16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Playlist(${playlists.size + 3})",
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.primaryText
                )
                IconButton(
                    onClick = onCreatePlaylist,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("music_create_playlist_btn")
                ) {
                    Icon(Icons.Rounded.Add, "Create Playlist", tint = colors.primaryText, modifier = Modifier.size(22.dp))
                }
            }
        }

        // System smart playlists matching Reference Screenshot 3 (100% real counts)
        item {
            SmartPlaylistFlatRow(
                title = "All",
                subtitle = "${allTracks.size} Songs",
                accentTint = colors.accentPrimary,
                tileGradient = listOf(Color(0xFF153626), Color(0xFF0C1E15)),
                icon = Icons.Rounded.Album,
                highlighted = isPlayingAny && allTracks.isNotEmpty(),
                showPlayButton = allTracks.isNotEmpty(),
                onClick = onOpenAllSongs,
                onPlay = { onPlayTracks(allTracks) }
            )
            SmartPlaylistFlatRow(
                title = "Recently Played",
                subtitle = "${recentTracks.size} Songs",
                accentTint = Color(0xFF56B4F9),
                tileGradient = listOf(Color(0xFF1A3152), Color(0xFF101C30)),
                icon = Icons.Rounded.History,
                highlighted = false,
                showPlayButton = recentTracks.isNotEmpty(),
                onClick = onOpenRecent,
                onPlay = { onPlayTracks(recentTracks) }
            )
            SmartPlaylistFlatRow(
                title = "Favorite",
                subtitle = "${favoriteTracks.size} Songs",
                accentTint = Color(0xFFF6C647),
                tileGradient = listOf(Color(0xFF3A341C), Color(0xFF1F1C10)),
                icon = Icons.Rounded.Star,
                highlighted = false,
                showPlayButton = favoriteTracks.isNotEmpty(),
                onClick = onOpenFavorites,
                onPlay = { onPlayTracks(favoriteTracks) }
            )
        }

        if (playlists.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No playlists created yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(onClick = onCreatePlaylist) {
                        Text(
                            text = "Create Playlist",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                            color = colors.accentPrimary
                        )
                    }
                }
            }
        } else {
            items(playlists, key = { it.id }) { pl ->
                val plTracks = pl.trackIds.mapNotNull { trackMap[it] }
                val sample = plTracks.firstOrNull()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPlaylist(pl.id) }
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SonivraArtwork(
                        artworkUri = pl.artworkUri ?: sample?.effectiveArtworkUri,
                        contentDescription = pl.name,
                        cornerRadius = 6.dp,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pl.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Normal),
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "${pl.trackIds.size} Songs",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = colors.mutedText
                        )
                    }
                    if (plTracks.isNotEmpty()) {
                        IconButton(
                            onClick = { onPlayTracks(plTracks) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.PlayArrow, "Play ${pl.name}", tint = colors.primaryText.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartPlaylistFlatRow(
    title: String,
    subtitle: String,
    accentTint: Color,
    tileGradient: List<Color>,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlighted: Boolean,
    showPlayButton: Boolean,
    onClick: () -> Unit,
    onPlay: () -> Unit
) {
    val colors = SonivraThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Brush.linearGradient(tileGradient)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = accentTint, modifier = Modifier.size(26.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Normal),
                color = if (highlighted) colors.accentPrimary else colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = if (highlighted) colors.accentPrimary.copy(alpha = 0.85f) else colors.mutedText
            )
        }
        if (highlighted) {
            IconButton(onClick = onPlay, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Rounded.GraphicEq, "Playing", tint = colors.accentPrimary, modifier = Modifier.size(20.dp))
            }
        } else if (showPlayButton) {
            IconButton(onClick = onPlay, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Rounded.PlayArrow, "Play $title", tint = colors.primaryText.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun CleanFolderList(
    folders: List<Map.Entry<String, List<AudioTrack>>>,
    bottomContentPadding: Dp,
    onSelect: (String) -> Unit,
    onScanAgain: () -> Unit
) {
    val colors = SonivraThemeTokens.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = bottomContentPadding + 16.dp)
    ) {
        items(folders, key = { it.key }) { (name, tracks) ->
            val path = tracks.firstOrNull()?.folderPath.orEmpty().ifBlank { "${tracks.size} Songs" }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(name) }
                    .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = colors.mutedText.copy(alpha = 0.85f),
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Normal),
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = path,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { onSelect(name) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Open folder $name",
                        tint = colors.secondaryText.copy(alpha = 0.75f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 32.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Folder not found?",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                    color = colors.mutedText
                )
                TextButton(onClick = onScanAgain) {
                    Text(
                        text = "Scan device folders",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Normal),
                        color = colors.accentPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun CleanAlbumList(
    albums: List<Map.Entry<String, List<AudioTrack>>>,
    bottomContentPadding: Dp,
    onSelect: (String) -> Unit
) {
    val colors = SonivraThemeTokens.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 10.dp, bottom = bottomContentPadding + 16.dp)
    ) {
        items(albums, key = { it.key }) { (name, tracks) ->
            val sample = tracks.first()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(name) }
                    .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Square cover + subtle peeking vinyl disc matching Reference Screenshot 5
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(54.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(46.dp)
                            .align(Alignment.CenterEnd)
                    ) {
                        val r = size.minDimension / 2f
                        drawCircle(color = Color(0xFF24262A), radius = r, center = Offset(r, r))
                        drawCircle(color = Color(0xFF121316), radius = r * 0.72f, center = Offset(r, r))
                        drawCircle(color = colors.accentPrimary.copy(alpha = 0.55f), radius = r * 0.28f, center = Offset(r, r))
                        drawCircle(color = Color.Black, radius = r * 0.1f, center = Offset(r, r))
                    }
                    SonivraArtwork(
                        artworkUri = sample.effectiveArtworkUri,
                        contentDescription = name,
                        cornerRadius = 6.dp,
                        modifier = Modifier.size(54.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Normal),
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${tracks.size} Songs",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = colors.mutedText,
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.mutedText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun CleanArtistList(
    artists: List<Map.Entry<String, List<AudioTrack>>>,
    bottomContentPadding: Dp,
    onSelect: (String) -> Unit
) {
    val colors = SonivraThemeTokens.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = bottomContentPadding + 16.dp)
    ) {
        items(artists, key = { it.key }) { (name, tracks) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(name) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Normal),
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "${tracks.size} Songs",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = colors.mutedText,
                            maxLines = 1
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.mutedText,
                        modifier = Modifier.size(20.dp)
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = colors.divider.copy(alpha = 0.45f),
                    thickness = 0.5.dp
                )
            }
        }
    }
}
