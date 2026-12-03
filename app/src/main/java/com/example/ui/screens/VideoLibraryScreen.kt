package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.VideoItem
import com.example.data.model.VideoSortOrder
import com.example.ui.LibraryUiState
import com.example.ui.components.SonivraArtwork
import com.example.ui.components.SonivraEmptyState
import com.example.ui.components.SonivraUnderlineTab
import com.example.ui.components.SonivraVideoCard
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.SonivraThemeTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val videoTabs = listOf("Video", "Folder", "Recent")

@Composable
fun VideoLibraryScreen(
    libraryState: LibraryUiState,
    bottomContentPadding: Dp,
    onOpenVideo: (VideoItem) -> Unit,
    onOpenSearch: () -> Unit,
    onImportVideos: () -> Unit,
    onScanVideos: () -> Unit,
    onClearHistory: () -> Unit,
    onSortChange: (VideoSortOrder, Boolean) -> Unit
) {
    val colors = SonivraThemeTokens.colors
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var isGridView by remember { mutableStateOf(false) }
    var sortMenuOpen by remember { mutableStateOf(false) }

    // Real watch history ONLY — never fabricated
    val historyVideos = remember(libraryState.allVideos) {
        libraryState.allVideos
            .filter { it.lastPlayedAt > 0L || it.resumePositionMs > 0L }
            .sortedByDescending { it.lastPlayedAt }
    }

    val displayedVideos = remember(libraryState.allVideos, selectedTab, selectedFolder) {
        when {
            selectedFolder != null -> libraryState.allVideos.filter { it.folderName == selectedFolder }
            selectedTab == 2 -> libraryState.allVideos
                .filter { it.lastPlayedAt > 0L }
                .sortedByDescending { it.lastPlayedAt }
            else -> libraryState.allVideos
        }
    }

    val groupedByMonth = remember(displayedVideos) {
        val fmt = SimpleDateFormat("MMM", Locale.US)
        displayedVideos.groupBy { video ->
            if (video.dateAddedSec > 0L) fmt.format(Date(video.dateAddedSec * 1000L)) else "Local"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.primaryBg)
            .statusBarsPadding()
            .testTag("video_library_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedFolder != null) {
                IconButton(onClick = { selectedFolder = null }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.primaryText)
                }
                Text(
                    text = selectedFolder.orEmpty(),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.primaryText,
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
                    .testTag("video_search_button")
            ) {
                Icon(Icons.Rounded.Search, "Search", tint = colors.primaryText, modifier = Modifier.size(22.dp))
            }
            IconButton(
                onClick = onImportVideos,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("video_import_button")
            ) {
                Icon(Icons.Rounded.Download, "Import local videos", tint = colors.primaryText, modifier = Modifier.size(22.dp))
            }
            IconButton(
                onClick = onScanVideos,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("video_scan_button")
            ) {
                Icon(Icons.Rounded.Refresh, "Scan Videos", tint = colors.primaryText, modifier = Modifier.size(21.dp))
            }
        }

        if (libraryState.allVideos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 48.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                SonivraEmptyState(
                    icon = Icons.Rounded.VideoLibrary,
                    title = "No videos found",
                    subtitle = "Your local videos will appear here.",
                    primaryActionLabel = "Scan Videos",
                    onPrimaryAction = onScanVideos,
                    secondaryActionLabel = "Import Local Videos",
                    onSecondaryAction = onImportVideos
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding + 16.dp)
            ) {
                // History Strip — rendered only when actual watch history exists
                if (selectedFolder == null && historyVideos.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "History",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                                color = colors.primaryText
                            )
                            IconButton(
                                onClick = onClearHistory,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Clear history",
                                    tint = colors.secondaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(historyVideos, key = { "hist_${it.id}" }) { video ->
                                VideoHistoryThumbCard(
                                    video = video,
                                    onClick = { onOpenVideo(video) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // Underline Tabs (Video | Folder | Recent) + Sort & View Toggle
                if (selectedFolder == null) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(24.dp)
                            ) {
                                videoTabs.forEachIndexed { idx, label ->
                                    SonivraUnderlineTab(
                                        label = label,
                                        selected = selectedTab == idx,
                                        onClick = { selectedTab = idx },
                                        modifier = Modifier.testTag("video_tab_$idx")
                                    )
                                }
                            }
                            Box {
                                IconButton(
                                    onClick = { sortMenuOpen = true },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.SwapVert, "Sort videos", tint = colors.primaryText.copy(alpha = 0.88f), modifier = Modifier.size(20.dp))
                                }
                                DropdownMenu(
                                    expanded = sortMenuOpen,
                                    onDismissRequest = { sortMenuOpen = false },
                                    containerColor = colors.elevatedSurface
                                ) {
                                    VideoSortOrder.entries.forEach { order ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    order.label,
                                                    color = if (libraryState.videoSortOrder == order) colors.accentPrimary else colors.primaryText
                                                )
                                            },
                                            onClick = {
                                                sortMenuOpen = false
                                                onSortChange(order, libraryState.videoSortAscending)
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (libraryState.videoSortAscending) "Order: Ascending" else "Order: Descending",
                                                color = colors.secondaryText
                                            )
                                        },
                                        onClick = {
                                            sortMenuOpen = false
                                            onSortChange(libraryState.videoSortOrder, !libraryState.videoSortAscending)
                                        }
                                    )
                                }
                            }
                            IconButton(
                                onClick = { isGridView = !isGridView },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (isGridView) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                                    contentDescription = "Toggle video layout",
                                    tint = colors.primaryText.copy(alpha = 0.88f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                if (selectedTab == 1 && selectedFolder == null) {
                    val folders = libraryState.allVideos.groupBy { it.folderName }.entries.toList()
                    items(folders, key = { "vf_${it.key}" }) { (folderName, itemsInFolder) ->
                        val folderPath = itemsInFolder.firstOrNull()?.folderPath.orEmpty()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedFolder = folderName }
                                .padding(horizontal = 16.dp, vertical = 11.dp),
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
                                    text = folderName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Normal),
                                    color = colors.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (folderPath.isNotBlank()) "$folderPath  •  ${itemsInFolder.size} videos" else "${itemsInFolder.size} videos",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = colors.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else if (selectedTab == 2 && displayedVideos.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 48.dp, start = 24.dp, end = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No recently watched videos yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.mutedText
                            )
                        }
                    }
                } else if (!isGridView) {
                    groupedByMonth.forEach { (monthLabel, vids) ->
                        item(key = "hdr_$monthLabel") {
                            Text(
                                text = monthLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Medium),
                                color = colors.primaryText,
                                modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 4.dp)
                            )
                        }
                        items(vids, key = { "vid_${it.id}" }) { video ->
                            SonivraVideoCard(
                                title = video.title,
                                folderName = video.folderName,
                                durationMs = video.durationMs,
                                resumePositionMs = video.resumePositionMs,
                                resolution = video.resolution,
                                thumbnailUri = video.thumbnailUri,
                                fileSizeBytes = video.fileSizeBytes,
                                onClick = { onOpenVideo(video) },
                                onMoreClick = { onOpenVideo(video) },
                                testTag = "video_item_${video.id}"
                            )
                        }
                    }
                } else {
                    items(displayedVideos.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { video ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onOpenVideo(video) }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                            .clip(RoundedCornerShape(6.dp))
                                    ) {
                                        SonivraArtwork(
                                            artworkUri = video.thumbnailUri,
                                            contentDescription = video.title,
                                            cornerRadius = 6.dp,
                                            isVideo = true,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Text(
                                            text = formatDurationMs(video.durationMs),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                            color = Color.White,
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(5.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color.Black.copy(alpha = 0.72f))
                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = video.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                                        color = colors.primaryText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoHistoryThumbCard(
    video: VideoItem,
    onClick: () -> Unit
) {
    val colors = SonivraThemeTokens.colors
    val progress = if (video.durationMs > 0L && video.resumePositionMs > 0L) {
        (video.resumePositionMs.toFloat() / video.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = Modifier
            .width(150.dp)
            .height(86.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(colors.cardBg)
            .clickable(onClick = onClick)
    ) {
        SonivraArtwork(
            artworkUri = video.thumbnailUri,
            contentDescription = video.title,
            cornerRadius = 6.dp,
            isVideo = true,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(28.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.76f))))
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(12.dp))
            Text(
                text = formatDurationMs(video.durationMs),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = Color.White
            )
        }
        if (progress > 0.01f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Color.White.copy(alpha = 0.24f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .background(colors.accentPrimary)
                )
            }
        }
    }
}
