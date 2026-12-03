package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ArtworkDetails
import com.example.data.model.AudioTagDetails
import com.example.data.model.AudioTrack
import com.example.data.model.PlaylistModel
import com.example.ui.theme.SonivraThemeTokens

@Composable
fun SleepTimerDialog(
    remainingSec: Int,
    onSelectMinutes: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SonivraThemeTokens.colors
    val presets = listOf(
        0 to "Turn Off",
        5 to "5 Minutes",
        15 to "15 Minutes",
        30 to "30 Minutes",
        45 to "45 Minutes",
        60 to "60 Minutes",
        90 to "90 Minutes"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedSurface,
        icon = { Icon(Icons.Rounded.Timer, null, tint = colors.accentPrimary) },
        title = { Text("Sleep Timer", color = colors.primaryText) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (remainingSec > 0) {
                    Text(
                        text = "Active: ${remainingSec / 60}m ${remainingSec % 60}s remaining",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentPrimary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                presets.forEach { (mins, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectMinutes(mins)
                                onDismiss()
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.primaryText)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = colors.secondaryText)
            }
        }
    )
}

@Composable
fun SongInformationDialog(
    track: AudioTrack,
    onDismiss: () -> Unit
) {
    val colors = SonivraThemeTokens.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedSurface,
        icon = { Icon(Icons.Rounded.Info, null, tint = colors.accentPrimary) },
        title = { Text("Song Information", color = colors.primaryText) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InfoFieldRow("Title", track.title)
                InfoFieldRow("Artist", track.artist)
                InfoFieldRow("Album", track.album)
                InfoFieldRow("Duration", formatDurationMs(track.durationMs))
                InfoFieldRow("Audio Format", track.audioFormat)
                InfoFieldRow("File Size", formatFileSize(track.fileSizeBytes).ifEmpty { "Unavailable" })
                InfoFieldRow("Folder", track.folderName)
                InfoFieldRow("File Location", track.filePath ?: track.uri)
                InfoFieldRow("Plays", track.playCount.toString())
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = colors.accentPrimary)
            }
        }
    )
}

@Composable
fun AudioTagInformationDialog(
    track: AudioTrack,
    tagDetails: AudioTagDetails?,
    onDismiss: () -> Unit
) {
    val colors = SonivraThemeTokens.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedSurface,
        icon = { Icon(Icons.Rounded.Tag, null, tint = colors.accentPrimary) },
        title = { Text("Audio Tag Information", color = colors.primaryText) },
        text = {
            if (tagDetails == null) {
                Text("Reading audio metadata tags...", color = colors.secondaryText)
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InfoFieldRow("Tag Title", tagDetails.title)
                    InfoFieldRow("Artist", tagDetails.artist)
                    InfoFieldRow("Album Artist", tagDetails.albumArtist)
                    InfoFieldRow("Album", tagDetails.album)
                    InfoFieldRow("Genre", tagDetails.genre)
                    InfoFieldRow("Year", tagDetails.year)
                    InfoFieldRow("Track Number", tagDetails.trackNumber)
                    InfoFieldRow("Composer", tagDetails.composer)
                    InfoFieldRow("Bitrate", tagDetails.bitrateKbps)
                    InfoFieldRow("Sample Rate", tagDetails.sampleRateHz)
                    InfoFieldRow("MIME Type", tagDetails.mimeType)
                    InfoFieldRow("Duration", formatDurationMs(track.durationMs))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = colors.accentPrimary)
            }
        }
    )
}

@Composable
fun ArtworkInformationDialog(
    track: AudioTrack,
    artworkDetails: ArtworkDetails?,
    onChangeArtwork: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SonivraThemeTokens.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedSurface,
        icon = { Icon(Icons.Rounded.Image, null, tint = colors.accentPrimary) },
        title = { Text("Artwork Information", color = colors.primaryText) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SonivraArtwork(
                    artworkUri = track.effectiveArtworkUri,
                    contentDescription = track.title,
                    cornerRadius = 14.dp,
                    modifier = Modifier.size(120.dp)
                )
                if (artworkDetails == null) {
                    Text("Inspecting local artwork...", color = colors.secondaryText)
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InfoFieldRow("Source", artworkDetails.source)
                        InfoFieldRow("Dimensions", artworkDetails.dimensions)
                        InfoFieldRow("Location", artworkDetails.location)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onChangeArtwork()
            }) {
                Text("Change Artwork", color = colors.accentPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = colors.secondaryText)
            }
        }
    )
}

@Composable
private fun InfoFieldRow(label: String, value: String) {
    val colors = SonivraThemeTokens.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.mutedText
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.primaryText
        )
    }
}

@Composable
fun PlaylistNameDialog(
    title: String,
    initialValue: String = "",
    confirmLabel: String = "Save",
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SonivraThemeTokens.colors
    var text by remember(initialValue) { mutableStateOf(initialValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevatedSurface,
        title = { Text(title, color = colors.primaryText) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Playlist name", color = colors.mutedText) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentPrimary,
                    unfocusedBorderColor = colors.divider,
                    focusedTextColor = colors.primaryText,
                    unfocusedTextColor = colors.primaryText
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank(),
                onClick = {
                    onConfirm(text.trim())
                    onDismiss()
                }
            ) {
                Text(confirmLabel, color = colors.accentPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.secondaryText)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsSheet(
    track: AudioTrack,
    onDismiss: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleFavorite: () -> Unit,
    onChangeArtwork: () -> Unit,
    onOpenLyrics: () -> Unit,
    onExcludeFolder: () -> Unit
) {
    val colors = SonivraThemeTokens.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.secondaryBg,
        contentColor = colors.primaryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SonivraArtwork(
                    artworkUri = track.effectiveArtworkUri,
                    contentDescription = track.title,
                    cornerRadius = 12.dp,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                    Text("${track.artist}  •  ${track.album}", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = colors.divider)
            SheetOptionRow(Icons.AutoMirrored.Rounded.QueueMusic, "Add to Queue") { onDismiss(); onAddToQueue() }
            SheetOptionRow(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to Playlist") { onDismiss(); onAddToPlaylist() }
            SheetOptionRow(
                if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                if (track.isFavorite) "Remove from Favourites" else "Add to Favourites"
            ) { onDismiss(); onToggleFavorite() }
            SheetOptionRow(Icons.Rounded.Image, "Change Track Artwork") { onDismiss(); onChangeArtwork() }
            SheetOptionRow(Icons.Rounded.Lyrics, "View / Import Lyrics") { onDismiss(); onOpenLyrics() }
            if (track.folderPath.isNotBlank()) {
                SheetOptionRow(Icons.Rounded.FolderOff, "Exclude Folder (${track.folderName})") { onDismiss(); onExcludeFolder() }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    track: AudioTrack,
    playlists: List<PlaylistModel>,
    onDismiss: () -> Unit,
    onCreateNewPlaylist: () -> Unit,
    onSelectPlaylist: (Long) -> Unit
) {
    val colors = SonivraThemeTokens.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.secondaryBg,
        contentColor = colors.primaryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text("Add \"${track.title}\" to Playlist", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
            Spacer(modifier = Modifier.height(12.dp))
            SheetOptionRow(Icons.Rounded.Add, "Create New Playlist") {
                onDismiss()
                onCreateNewPlaylist()
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = colors.divider)
            if (playlists.isEmpty()) {
                Text("No playlists created yet.", style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText, modifier = Modifier.padding(vertical = 16.dp))
            } else {
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    items(playlists, key = { it.id }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectPlaylist(pl.id)
                                    onDismiss()
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = colors.accentPrimary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(pl.name, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                                Text("${pl.trackIds.size} songs", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetOptionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val colors = SonivraThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = colors.accentPrimary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.primaryText)
    }
}
