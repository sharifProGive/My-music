package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AudioTrack
import com.example.data.model.PlaylistModel
import com.example.ui.LibraryUiState
import com.example.ui.components.SonivraArtwork
import com.example.ui.theme.SonivraThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryHubScreen(
    libraryState: LibraryUiState,
    bottomContentPadding: Dp,
    onCreatePlaylist: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onPlayPlaylist: (PlaylistModel) -> Unit,
    onPlayTrack: (AudioTrack, List<AudioTrack>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenSearch: () -> Unit
) {
    val colors = SonivraThemeTokens.colors
    val trackMap = remember(libraryState.allTracks) { libraryState.allTracks.associateBy { it.id } }
    val favouriteTracks = remember(libraryState.allTracks) { libraryState.allTracks.filter { it.isFavorite } }
    val recentTracks = remember(libraryState.allTracks) {
        libraryState.allTracks.filter { it.lastPlayedAt > 0L }.sortedByDescending { it.lastPlayedAt }
    }
    var showFavouritesSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.primaryBg)
            .statusBarsPadding()
            .testTag("library_hub_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Playlists",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = colors.primaryText,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onOpenSearch, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Rounded.Search, "Search", tint = colors.primaryText, modifier = Modifier.size(22.dp))
            }
            IconButton(
                onClick = onCreatePlaylist,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("lib_create_playlist")
            ) {
                Icon(Icons.Rounded.Add, "Create playlist", tint = colors.primaryText, modifier = Modifier.size(23.dp))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = bottomContentPadding + 16.dp)
        ) {
            // All Songs smart row
            item {
                PlaylistTileRow(
                    title = "All",
                    subtitle = "${libraryState.allTracks.size} Songs",
                    icon = Icons.Rounded.Album,
                    iconTint = colors.accentPrimary,
                    gradient = listOf(Color(0xFF153626), Color(0xFF0C1E15)),
                    showPlay = libraryState.allTracks.isNotEmpty(),
                    onClick = {
                        libraryState.allTracks.firstOrNull()?.let { onPlayTrack(it, libraryState.allTracks) }
                    },
                    onPlay = {
                        libraryState.allTracks.firstOrNull()?.let { onPlayTrack(it, libraryState.allTracks) }
                    }
                )
            }

            // Recently Played row (real playback history only)
            item {
                PlaylistTileRow(
                    title = "Recently Played",
                    subtitle = "${recentTracks.size} Songs",
                    icon = Icons.Rounded.History,
                    iconTint = Color(0xFF56B4F9),
                    gradient = listOf(Color(0xFF1A3152), Color(0xFF101C30)),
                    showPlay = recentTracks.isNotEmpty(),
                    onClick = {
                        recentTracks.firstOrNull()?.let { onPlayTrack(it, recentTracks) }
                    },
                    onPlay = {
                        recentTracks.firstOrNull()?.let { onPlayTrack(it, recentTracks) }
                    }
                )
            }

            // Favourites row with explicit empty copy
            item {
                PlaylistTileRow(
                    title = "Favorite",
                    subtitle = if (favouriteTracks.isEmpty()) "No favourite songs yet." else "${favouriteTracks.size} Songs",
                    icon = Icons.Rounded.Star,
                    iconTint = Color(0xFFF6C647),
                    gradient = listOf(Color(0xFF3A341C), Color(0xFF1F1C10)),
                    showPlay = favouriteTracks.isNotEmpty(),
                    modifier = Modifier.testTag("lib_favourites_row"),
                    onClick = { showFavouritesSheet = true },
                    onPlay = {
                        favouriteTracks.firstOrNull()?.let { onPlayTrack(it, favouriteTracks) }
                    }
                )
            }

            if (libraryState.playlists.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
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
                items(libraryState.playlists, key = { it.id }) { playlist ->
                    val firstTrack = playlist.trackIds.firstOrNull()?.let { trackMap[it] }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenPlaylist(playlist.id) }
                            .testTag("lib_playlist_${playlist.id}")
                            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SonivraArtwork(
                            artworkUri = playlist.artworkUri ?: firstTrack?.effectiveArtworkUri,
                            contentDescription = playlist.name,
                            cornerRadius = 6.dp,
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = playlist.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Normal),
                                color = colors.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "${playlist.trackIds.size} Songs",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = colors.mutedText
                            )
                        }
                        if (playlist.trackIds.isNotEmpty()) {
                            IconButton(
                                onClick = { onPlayPlaylist(playlist) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.PlayArrow, "Play playlist", tint = colors.primaryText.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFavouritesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFavouritesSheet = false },
            containerColor = colors.secondaryBg,
            contentColor = colors.primaryText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Favorite (${favouriteTracks.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
                        color = colors.primaryText
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (favouriteTracks.isEmpty()) {
                    Text(
                        text = "No favourite songs yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedText,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(340.dp)) {
                        items(favouriteTracks, key = { it.id }) { track ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showFavouritesSheet = false
                                        onPlayTrack(track, favouriteTracks)
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SonivraArtwork(
                                    artworkUri = track.effectiveArtworkUri,
                                    contentDescription = track.title,
                                    cornerRadius = 6.dp,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.title, style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp), color = colors.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(track.artist, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = colors.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onToggleFavorite(track.id) }) {
                                    Icon(Icons.Rounded.Favorite, "Remove favourite", tint = colors.accentPrimary, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistTileRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    gradient: List<Color>,
    showPlay: Boolean,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SonivraThemeTokens.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Brush.linearGradient(gradient)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(26.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Normal),
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = colors.mutedText
            )
        }
        if (showPlay) {
            IconButton(
                onClick = onPlay,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.PlayArrow, "Play $title", tint = colors.primaryText.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
            }
        }
    }
}
