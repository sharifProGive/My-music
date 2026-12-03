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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AudioTrack
import com.example.data.model.PlaylistModel
import com.example.data.model.VideoItem
import com.example.ui.LibraryUiState
import com.example.ui.PlaybackUiState
import com.example.ui.components.SonivraAtmosphericBackground
import com.example.ui.components.SonivraEmptyState
import com.example.ui.components.SonivraSectionHeader
import com.example.ui.components.SonivraSurfaceCard
import com.example.ui.components.SonivraTrackRow
import com.example.ui.components.SonivraVideoCard
import com.example.ui.theme.SonivraThemeTokens

private val searchCategories = listOf("All", "Songs", "Artists", "Albums", "Playlists", "Videos", "Folders")

@Composable
fun SearchScreen(
    libraryState: LibraryUiState,
    playbackState: PlaybackUiState,
    onBack: () -> Unit,
    onSaveSearch: (String) -> Unit,
    onRemoveRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onPlayTrack: (AudioTrack, List<AudioTrack>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onTrackMoreClick: (AudioTrack) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenVideo: (VideoItem) -> Unit
) {
    val colors = SonivraThemeTokens.colors
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    val matchingSongs = remember(query, libraryState.allTracks) {
        if (query.isBlank()) emptyList()
        else libraryState.allTracks.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.album.contains(query, ignoreCase = true)
        }
    }
    val matchingArtists = remember(query, libraryState.allTracks) {
        if (query.isBlank()) emptyList()
        else libraryState.allTracks.map { it.artist }.distinct()
            .filter { it.contains(query, ignoreCase = true) }
    }
    val matchingAlbums = remember(query, libraryState.allTracks) {
        if (query.isBlank()) emptyList()
        else libraryState.allTracks.map { it.album }.distinct()
            .filter { it.contains(query, ignoreCase = true) }
    }
    val matchingPlaylists = remember(query, libraryState.playlists) {
        if (query.isBlank()) emptyList()
        else libraryState.playlists.filter { it.name.contains(query, ignoreCase = true) }
    }
    val matchingVideos = remember(query, libraryState.allVideos) {
        if (query.isBlank()) emptyList()
        else libraryState.allVideos.filter {
            it.title.contains(query, ignoreCase = true) || it.folderName.contains(query, ignoreCase = true)
        }
    }
    val matchingFolders = remember(query, libraryState.allTracks) {
        if (query.isBlank()) emptyList()
        else libraryState.allTracks.map { it.folderName }.distinct()
            .filter { it.contains(query, ignoreCase = true) }
    }

    val totalMatches = matchingSongs.size + matchingArtists.size + matchingAlbums.size +
        matchingPlaylists.size + matchingVideos.size + matchingFolders.size

    SonivraAtmosphericBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("search_screen")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.primaryText)
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search songs, artists, videos, folders...", color = colors.mutedText) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = colors.accentSecondary) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, "Clear search", tint = colors.mutedText)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.cardBg,
                        unfocusedContainerColor = colors.cardBg.copy(alpha = 0.85f),
                        focusedBorderColor = colors.accentPrimary,
                        unfocusedBorderColor = colors.hairlineBorder,
                        focusedTextColor = colors.primaryText,
                        unfocusedTextColor = colors.primaryText
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                        .testTag("universal_search_input")
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(searchCategories) { cat ->
                    val selected = selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) colors.accentPrimary else colors.cardBg)
                            .border(
                                1.dp,
                                if (selected) colors.highlight else colors.hairlineBorder,
                                RoundedCornerShape(18.dp)
                            )
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Color.White else colors.secondaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (query.isBlank()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (libraryState.recentSearches.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Recent Searches", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                TextButton(onClick = onClearRecentSearches) {
                                    Text("Clear All", color = colors.accentSecondary)
                                }
                            }
                        }
                        items(libraryState.recentSearches, key = { it }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { query = item }
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.History, null, tint = colors.mutedText, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(item, style = MaterialTheme.typography.bodyLarge, color = colors.primaryText, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onRemoveRecentSearch(item) }) {
                                    Icon(Icons.Rounded.Close, "Remove recent search", tint = colors.mutedText, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    } else {
                        item {
                            Spacer(modifier = Modifier.height(24.dp))
                            SonivraEmptyState(
                                icon = Icons.Rounded.Search,
                                title = "Universal Offline Search",
                                subtitle = "Instantly filter local songs, artists, albums, playlists, videos, and folders — 100% on-device.",
                                primaryActionLabel = "Browse Songs",
                                onPrimaryAction = onBack
                            )
                        }
                    }
                }
            } else if (totalMatches == 0) {
                Box(modifier = Modifier.padding(top = 36.dp)) {
                    SonivraEmptyState(
                        icon = Icons.Rounded.Search,
                        title = "No Local Matches",
                        subtitle = "No offline tracks, playlists, folders, or videos match \"$query\".",
                        primaryActionLabel = "Clear Search",
                        onPrimaryAction = { query = "" }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if ((selectedCategory == "All" || selectedCategory == "Songs") && matchingSongs.isNotEmpty()) {
                        item { SonivraSectionHeader(title = "Songs (${matchingSongs.size})") }
                        items(matchingSongs, key = { "ss_${it.id}" }) { track ->
                            SonivraTrackRow(
                                title = track.title,
                                artist = track.artist,
                                durationMs = track.durationMs,
                                artworkUri = track.effectiveArtworkUri,
                                isPlaying = playbackState.currentTrack?.id == track.id && playbackState.isPlaying,
                                isCurrent = playbackState.currentTrack?.id == track.id,
                                isFavorite = track.isFavorite,
                                onClick = {
                                    onSaveSearch(query)
                                    onPlayTrack(track, matchingSongs)
                                },
                                onFavoriteClick = { onToggleFavorite(track.id) },
                                onMoreClick = { onTrackMoreClick(track) }
                            )
                        }
                    }

                    if ((selectedCategory == "All" || selectedCategory == "Artists") && matchingArtists.isNotEmpty()) {
                        item { SonivraSectionHeader(title = "Artists (${matchingArtists.size})") }
                        items(matchingArtists, key = { "sa_$it" }) { artist ->
                            val tracks = libraryState.allTracks.filter { it.artist == artist }
                            SearchEntityCard(
                                title = artist,
                                subtitle = "${tracks.size} songs",
                                icon = Icons.Rounded.Person,
                                onClick = {
                                    onSaveSearch(query)
                                    tracks.firstOrNull()?.let { onPlayTrack(it, tracks) }
                                }
                            )
                        }
                    }

                    if ((selectedCategory == "All" || selectedCategory == "Albums") && matchingAlbums.isNotEmpty()) {
                        item { SonivraSectionHeader(title = "Albums (${matchingAlbums.size})") }
                        items(matchingAlbums, key = { "sal_$it" }) { album ->
                            val tracks = libraryState.allTracks.filter { it.album == album }
                            SearchEntityCard(
                                title = album,
                                subtitle = "${tracks.firstOrNull()?.artist ?: ""}  •  ${tracks.size} songs",
                                icon = Icons.Rounded.Album,
                                onClick = {
                                    onSaveSearch(query)
                                    tracks.firstOrNull()?.let { onPlayTrack(it, tracks) }
                                }
                            )
                        }
                    }

                    if ((selectedCategory == "All" || selectedCategory == "Playlists") && matchingPlaylists.isNotEmpty()) {
                        item { SonivraSectionHeader(title = "Playlists (${matchingPlaylists.size})") }
                        items(matchingPlaylists, key = { "sp_${it.id}" }) { pl: PlaylistModel ->
                            SearchEntityCard(
                                title = pl.name,
                                subtitle = "${pl.trackIds.size} songs",
                                icon = Icons.Rounded.Album,
                                onClick = {
                                    onSaveSearch(query)
                                    onOpenPlaylist(pl.id)
                                }
                            )
                        }
                    }

                    if ((selectedCategory == "All" || selectedCategory == "Videos") && matchingVideos.isNotEmpty()) {
                        item { SonivraSectionHeader(title = "Videos (${matchingVideos.size})") }
                        items(matchingVideos, key = { "sv_${it.id}" }) { video ->
                            SonivraVideoCard(
                                title = video.title,
                                folderName = video.folderName,
                                durationMs = video.durationMs,
                                resumePositionMs = video.resumePositionMs,
                                resolution = video.resolution,
                                thumbnailUri = video.thumbnailUri,
                                fileSizeBytes = video.fileSizeBytes,
                                onClick = {
                                    onSaveSearch(query)
                                    onOpenVideo(video)
                                },
                                onMoreClick = { onOpenVideo(video) }
                            )
                        }
                    }

                    if ((selectedCategory == "All" || selectedCategory == "Folders") && matchingFolders.isNotEmpty()) {
                        item { SonivraSectionHeader(title = "Folders (${matchingFolders.size})") }
                        items(matchingFolders, key = { "sf_$it" }) { folder ->
                            val tracks = libraryState.allTracks.filter { it.folderName == folder }
                            SearchEntityCard(
                                title = folder,
                                subtitle = "${tracks.size} audio files",
                                icon = Icons.Rounded.Folder,
                                onClick = {
                                    onSaveSearch(query)
                                    tracks.firstOrNull()?.let { onPlayTrack(it, tracks) }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchEntityCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val colors = SonivraThemeTokens.colors
    SonivraSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(16.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = colors.highlight, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
            }
        }
    }
}
