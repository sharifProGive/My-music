package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.PlaybackUiState
import com.example.ui.components.SonivraAtmosphericBackground
import com.example.ui.components.SonivraEmptyState
import com.example.ui.theme.SonivraThemeTokens

@Composable
fun LyricsScreen(
    playbackState: PlaybackUiState,
    fontSizeSp: Int,
    onFontSizeChange: (Int) -> Unit,
    onSeekTo: (Long) -> Unit,
    onImportLrcClick: (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = SonivraThemeTokens.colors
    val track = playbackState.currentTrack
    val lines = playbackState.parsedLyrics
    val listState = rememberLazyListState()

    val activeLineIndex = remember(lines, playbackState.positionMs) {
        if (lines.isEmpty() || lines.none { it.timestampMs >= 0L }) -1
        else lines.indexOfLast { it.timestampMs in 0L..playbackState.positionMs }
    }

    LaunchedEffect(activeLineIndex) {
        if (activeLineIndex >= 0) {
            listState.animateScrollToItem((activeLineIndex - 2).coerceAtLeast(0))
        }
    }

    SonivraAtmosphericBackground(
        ambientPrimary = playbackState.ambientPrimary,
        ambientSecondary = playbackState.ambientSecondary,
        intensity = 1.25f
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("lyrics_screen")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.primaryText)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track?.title ?: "Lyrics",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track?.artist ?: "Offline Lyrics Reader",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { onFontSizeChange((fontSizeSp - 2).coerceAtLeast(14)) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.TextDecrease, "Decrease text size", tint = colors.secondaryText)
                }
                IconButton(
                    onClick = { onFontSizeChange((fontSizeSp + 2).coerceAtMost(30)) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.TextIncrease, "Increase text size", tint = colors.secondaryText)
                }
                if (track != null) {
                    IconButton(
                        onClick = { onImportLrcClick(track.id) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lyrics_import_lrc")
                    ) {
                        Icon(Icons.Rounded.UploadFile, "Import local LRC file", tint = colors.accentSecondary)
                    }
                }
            }

            if (lines.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 36.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    SonivraEmptyState(
                        icon = Icons.Rounded.Lyrics,
                        title = "No Offline Lyrics Found",
                        subtitle = "Sonivra reads embedded lyrics and local .lrc files automatically without requiring any internet service.",
                        primaryActionLabel = if (track != null) "Import Local .LRC File" else "Go Back",
                        onPrimaryAction = {
                            if (track != null) onImportLrcClick(track.id) else onBack()
                        }
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    itemsIndexed(lines) { index, line ->
                        val isActive = index == activeLineIndex
                        val lineColor by animateColorAsState(
                            targetValue = when {
                                isActive -> colors.primaryText
                                activeLineIndex >= 0 && index < activeLineIndex -> colors.mutedText.copy(alpha = 0.72f)
                                else -> colors.secondaryText.copy(alpha = 0.85f)
                            },
                            animationSpec = tween(220),
                            label = "lyricLineColor"
                        )

                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = (if (isActive) fontSizeSp + 3 else fontSizeSp).sp,
                                lineHeight = ((if (isActive) fontSizeSp + 3 else fontSizeSp) * 1.38f).sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = lineColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = line.timestampMs >= 0L) {
                                    if (line.timestampMs >= 0L) onSeekTo(line.timestampMs)
                                }
                                .padding(vertical = 4.dp)
                        )
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }
}
