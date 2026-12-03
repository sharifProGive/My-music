package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AudioTrack
import com.example.data.model.PlaylistModel
import com.example.ui.components.SonivraArtwork
import com.example.ui.components.SonivraAtmosphericBackground
import com.example.ui.components.SonivraEmptyState
import com.example.ui.components.SonivraSurfaceCard
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.SonivraThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    playlist: PlaylistModel?,
    allTracks: List<AudioTrack>,
    currentTrackId: String?,
    onBack: () -> Unit,
    onPlayPlaylist: (PlaylistModel, String?) -> Unit,
    onShufflePlaylist: (List<AudioTrack>) -> Unit,
    onToggleFavorite: (PlaylistModel) -> Unit,
    onRenameClick: (PlaylistModel) -> Unit,
    onPickArtworkClick: (Long) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddTrack: (Long, String) -> Unit,
    onRemoveTrack: (Long, String) -> Unit,
    onReorderTrack: (Long, List<String>, Int, Int) -> Unit
) {
    val colors = SonivraThemeTokens.colors
    var menuOpen by remember { mutableStateOf(false) }
    var showAddSongsSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    SonivraAtmosphericBackground {
        if (playlist == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Text("Playlist not found", color = colors.secondaryText)
            }
            return@SonivraAtmosphericBackground
        }

        val trackMap = remember(allTracks) { allTracks.associateBy { it.id } }
        val playlistTracks = remember(playlist.trackIds, trackMap) {
            playlist.trackIds.mapNotNull { trackMap[it] }
        }
        val totalDurationMs = remember(playlistTracks) { playlistTracks.sumOf { it.durationMs } }
        val coverTrack = playlistTracks.firstOrNull()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("playlist_detail_screen")
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.primaryText)
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = { onToggleFavorite(playlist) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (playlist.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favourite playlist",
                        tint = if (playlist.isFavorite) colors.error else colors.secondaryText
                    )
                }
                IconButton(
                    onClick = { showAddSongsSheet = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("playlist_add_songs_btn")
                ) {
                    Icon(Icons.Rounded.Add, "Add songs", tint = colors.accentSecondary)
                }
                Box {
                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.MoreVert, "Playlist options", tint = colors.primaryText)
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = colors.elevatedSurface
                    ) {
                        DropdownMenuItem(
                            text = { Text("Rename Playlist", color = colors.primaryText) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = colors.highlight) },
                            onClick = { menuOpen = false; onRenameClick(playlist) }
                        )
                        DropdownMenuItem(
                            text = { Text("Change Artwork", color = colors.primaryText) },
                            leadingIcon = { Icon(Icons.Rounded.Image, null, tint = colors.accentSecondary) },
                            onClick = { menuOpen = false; onPickArtworkClick(playlist.id) }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Playlist", color = colors.error) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = colors.error) },
                            onClick = { menuOpen = false; showDeleteConfirm = true }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                // Hero Artwork Header
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        SonivraArtwork(
                            artworkUri = playlist.artworkUri ?: coverTrack?.effectiveArtworkUri,
                            contentDescription = playlist.name,
                            cornerRadius = 24.dp,
                            modifier = Modifier
                                .size(196.dp)
                                .clickable { onPickArtworkClick(playlist.id) }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.primaryText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${playlistTracks.size} tracks  •  ${formatDurationMs(totalDurationMs)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { onPlayPlaylist(playlist, null) },
                                enabled = playlistTracks.isNotEmpty(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accentPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play All", color = Color.White)
                            }
                            OutlinedButton(
                                onClick = { onShufflePlaylist(playlistTracks.shuffled()) },
                                enabled = playlistTracks.isNotEmpty(),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, colors.divider),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Shuffle, null, tint = colors.accentSecondary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Shuffle", color = colors.primaryText)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                if (playlistTracks.isEmpty()) {
                    item {
                        SonivraEmptyState(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            title = "Playlist is Empty",
                            subtitle = "Add songs from your offline library and reorder them anytime.",
                            primaryActionLabel = "Add Songs",
                            onPrimaryAction = { showAddSongsSheet = true }
                        )
                    }
                } else {
                    itemsIndexed(playlistTracks, key = { idx, t -> "${idx}_${t.id}" }) { index, track ->
                        SonivraSurfaceCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(16.dp),
                            onClick = { onPlayPlaylist(playlist, track.id) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SonivraArtwork(
                                    artworkUri = track.effectiveArtworkUri,
                                    contentDescription = track.title,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (currentTrackId == track.id) colors.highlight else colors.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${track.artist}  •  ${formatDurationMs(track.durationMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (index > 0) {
                                    IconButton(onClick = {
                                        onReorderTrack(playlist.id, playlist.trackIds, index, index - 1)
                                    }) {
                                        Icon(Icons.Rounded.ArrowUpward, "Move up", tint = colors.mutedText, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (index < playlistTracks.lastIndex) {
                                    IconButton(onClick = {
                                        onReorderTrack(playlist.id, playlist.trackIds, index, index + 1)
                                    }) {
                                        Icon(Icons.Rounded.ArrowDownward, "Move down", tint = colors.mutedText, modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(onClick = { onRemoveTrack(playlist.id, track.id) }) {
                                    Icon(Icons.Rounded.Close, "Remove song", tint = colors.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAddSongsSheet) {
            ModalBottomSheet(
                onDismissRequest = { showAddSongsSheet = false },
                containerColor = colors.secondaryBg,
                contentColor = colors.primaryText
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Add Songs to \"${playlist.name}\"",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.primaryText
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    val available = allTracks.filter { it.id !in playlist.trackIds }
                    if (available.isEmpty()) {
                        Text(
                            text = "All available tracks are already in this playlist.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.secondaryText,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    } else {
                        LazyColumn(modifier = Modifier.height(340.dp)) {
                            items(available, key = { it.id }) { track ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onAddTrack(playlist.id, track.id) }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SonivraArtwork(
                                        artworkUri = track.effectiveArtworkUri,
                                        contentDescription = track.title,
                                        cornerRadius = 10.dp,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(track.title, style = MaterialTheme.typography.titleSmall, color = colors.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(track.artist, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Icon(Icons.Rounded.Add, "Add", tint = colors.accentSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showDeleteConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                containerColor = colors.elevatedSurface,
                title = { Text("Delete Playlist?", color = colors.primaryText) },
                text = { Text("Remove \"${playlist.name}\"? Your local audio files will not be deleted.", color = colors.secondaryText) },
                confirmButton = {
                    TextButton(onClick = {
                        showDeleteConfirm = false
                        onDeletePlaylist(playlist.id)
                        onBack()
                    }) {
                        Text("Delete", color = colors.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) {
                        Text("Cancel", color = colors.secondaryText)
                    }
                }
            )
        }
    }
}
