package com.example.ui.screens

import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.ArtworkDetails
import com.example.data.model.AudioTagDetails
import com.example.data.model.AudioTrack
import com.example.data.model.RepeatModeState
import com.example.player.AudioVisualizationFrame
import com.example.ui.PlaybackUiState
import com.example.ui.components.ArtworkInformationDialog
import com.example.ui.components.AudioTagInformationDialog
import com.example.ui.components.SongInformationDialog
import com.example.ui.components.SonivraArtwork
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.SonivraThemeTokens
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    visualizationFrame: AudioVisualizationFrame,
    onBack: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenVisualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onPickCustomArtwork: (AudioTrack) -> Unit,
    onLoadAudioTags: suspend (AudioTrack) -> AudioTagDetails,
    onLoadArtworkDetails: suspend (AudioTrack) -> ArtworkDetails,
    onPlayQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit
) {
    val colors = SonivraThemeTokens.colors
    val context = LocalContext.current
    val track = playbackState.currentTrack
    var showQueueSheet by remember { mutableStateOf(false) }
    var topMenuOpen by remember { mutableStateOf(false) }
    var showSongInfo by remember { mutableStateOf(false) }
    var showAudioTagInfo by remember { mutableStateOf(false) }
    var showArtworkInfo by remember { mutableStateOf(false) }
    var loadedTags by remember(track?.id) { mutableStateOf<AudioTagDetails?>(null) }
    var loadedArtwork by remember(track?.id, track?.effectiveArtworkUri) { mutableStateOf<ArtworkDetails?>(null) }

    LaunchedEffect(showAudioTagInfo, track?.id) {
        if (showAudioTagInfo && track != null) {
            loadedTags = onLoadAudioTags(track)
        }
    }

    LaunchedEffect(showArtworkInfo, track?.id, track?.effectiveArtworkUri) {
        if (showArtworkInfo && track != null) {
            loadedArtwork = onLoadArtworkDetails(track)
        }
    }

    val ambientBase = playbackState.ambientPrimary ?: Color(0xFF16271F)
    val ambientMid = playbackState.ambientSecondary ?: Color(0xFF101316)

    val activeLyricLine = remember(playbackState.parsedLyrics, playbackState.positionMs) {
        playbackState.parsedLyrics.lastOrNull { it.timestampMs in 0L..playbackState.positionMs }?.text
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0C0E))
    ) {
        // Dynamically blurred album artwork backdrop matching Reference 3
        val artUri = track?.effectiveArtworkUri
        if (!artUri.isNullOrBlank()) {
            val modelData: Any = if (artUri.startsWith("/")) File(artUri) else Uri.parse(artUri)
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(modelData)
                    .crossfade(280)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(56.dp)
                        else Modifier
                    )
                    .alpha(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.42f else 0.2f)
            )
        }

        // Deep atmospheric vignette scrim for crisp readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ambientBase.copy(alpha = 0.62f),
                            ambientMid.copy(alpha = 0.80f),
                            Color(0xFF0A0B0D).copy(alpha = 0.94f)
                        )
                    )
                )
        )

        if (track == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Text("Select a song to start listening", color = colors.secondaryText)
            }
            return@Box
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("now_playing_screen")
        ) {
            // 1. Minimal Top Bar with Three-Dot Overflow Menu containing all Playback & Metadata Tools
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Three-dot overflow menu with all 8 required tools
                Box {
                    IconButton(
                        onClick = { topMenuOpen = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_more_menu")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Playback tools and track info",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = topMenuOpen,
                        onDismissRequest = { topMenuOpen = false },
                        containerColor = colors.elevatedSurface
                    ) {
                        DropdownMenuItem(
                            text = { Text("Audio Equalizer", color = colors.primaryText) },
                            leadingIcon = { Icon(Icons.Rounded.Tune, null, tint = colors.accentPrimary) },
                            onClick = { topMenuOpen = false; onOpenEqualizer() },
                            modifier = Modifier.testTag("menu_audio_equalizer")
                        )
                        DropdownMenuItem(
                            text = { Text("Live Music Visualizer", color = colors.primaryText) },
                            leadingIcon = { Icon(Icons.Rounded.AutoGraph, null, tint = colors.accentPrimary) },
                            onClick = { topMenuOpen = false; onOpenVisualizer() },
                            modifier = Modifier.testTag("menu_music_visualizer")
                        )
                        DropdownMenuItem(
                            text = {
                                val timerLabel = if (playbackState.sleepTimerRemainingSec > 0) {
                                    "Sleep Timer (${playbackState.sleepTimerRemainingSec / 60}m ${playbackState.sleepTimerRemainingSec % 60}s)"
                                } else "Sleep Timer"
                                Text(timerLabel, color = colors.primaryText)
                            },
                            leadingIcon = { Icon(Icons.Rounded.Timer, null, tint = colors.accentPrimary) },
                            onClick = { topMenuOpen = false; onOpenSleepTimer() },
                            modifier = Modifier.testTag("menu_sleep_timer")
                        )
                        DropdownMenuItem(
                            text = { Text("Lyrics", color = colors.primaryText) },
                            leadingIcon = { Icon(Icons.Rounded.Lyrics, null, tint = colors.accentPrimary) },
                            onClick = { topMenuOpen = false; onOpenLyrics() },
                            modifier = Modifier.testTag("menu_lyrics")
                        )
                        DropdownMenuItem(
                            text = { Text("Playback Queue (${playbackState.queue.size})", color = colors.primaryText) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = colors.accentPrimary) },
                            onClick = { topMenuOpen = false; showQueueSheet = true },
                            modifier = Modifier.testTag("menu_playback_queue")
                        )
                        HorizontalDivider(color = colors.divider.copy(alpha = 0.6f))
                        DropdownMenuItem(
                            text = { Text("Song Information", color = colors.primaryText) },
                            leadingIcon = { Icon(Icons.Rounded.Info, null, tint = colors.secondaryText) },
                            onClick = { topMenuOpen = false; showSongInfo = true },
                            modifier = Modifier.testTag("menu_song_info")
                        )
                        DropdownMenuItem(
                            text = { Text("Audio Tag Information", color = colors.primaryText) },
                            leadingIcon = { Icon(Icons.Rounded.Tag, null, tint = colors.secondaryText) },
                            onClick = { topMenuOpen = false; showAudioTagInfo = true },
                            modifier = Modifier.testTag("menu_audio_tag_info")
                        )
                        DropdownMenuItem(
                            text = { Text("Artwork Information", color = colors.primaryText) },
                            leadingIcon = { Icon(Icons.Rounded.Image, null, tint = colors.secondaryText) },
                            onClick = { topMenuOpen = false; showArtworkInfo = true },
                            modifier = Modifier.testTag("menu_artwork_info")
                        )
                    }
                }
            }

            // 2. Adaptive Centerpiece + Controls
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val isLandscape = maxWidth > maxHeight && maxWidth > 540.dp
                val discCanvasSize = if (isLandscape) {
                    (maxHeight * 0.84f).coerceIn(210.dp, 290.dp)
                } else {
                    (minOf(maxWidth * 0.84f, maxHeight * 0.56f)).coerceIn(250.dp, 336.dp)
                }

                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            SpinningVinylWithRadialVisualizer(
                                track = track,
                                isPlaying = playbackState.isPlaying,
                                frame = visualizationFrame,
                                size = discCanvasSize
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1.1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            NowPlayingControls(
                                track = track,
                                playbackState = playbackState,
                                onToggleFavorite = { onToggleFavorite(track.id) },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                                onOpenQueue = { showQueueSheet = true },
                                onOpenOverflow = { topMenuOpen = true },
                                onSeekTo = onSeekTo,
                                onToggleShuffle = onToggleShuffle,
                                onCycleRepeat = onCycleRepeat,
                                onPrevious = onPrevious,
                                onPlayPause = onPlayPause,
                                onNext = onNext
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            SpinningVinylWithRadialVisualizer(
                                track = track,
                                isPlaying = playbackState.isPlaying,
                                frame = visualizationFrame,
                                size = discCanvasSize
                            )
                        }

                        NowPlayingControls(
                            track = track,
                            playbackState = playbackState,
                            onToggleFavorite = { onToggleFavorite(track.id) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                            onOpenQueue = { showQueueSheet = true },
                            onOpenOverflow = { topMenuOpen = true },
                            onSeekTo = onSeekTo,
                            onToggleShuffle = onToggleShuffle,
                            onCycleRepeat = onCycleRepeat,
                            onPrevious = onPrevious,
                            onPlayPause = onPlayPause,
                            onNext = onNext
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Bottom "Lyrics preview ^" Pill Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 14.dp, bottomEnd = 14.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(
                                    BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f)),
                                    RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 14.dp, bottomEnd = 14.dp)
                                )
                                .clickable(onClick = onOpenLyrics)
                                .testTag("now_playing_lyrics_btn")
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = activeLyricLine ?: "Lyrics preview",
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Open lyrics",
                                tint = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSongInfo && track != null) {
        SongInformationDialog(
            track = track,
            onDismiss = { showSongInfo = false }
        )
    }

    if (showAudioTagInfo && track != null) {
        AudioTagInformationDialog(
            track = track,
            tagDetails = loadedTags,
            onDismiss = { showAudioTagInfo = false }
        )
    }

    if (showArtworkInfo && track != null) {
        ArtworkInformationDialog(
            track = track,
            artworkDetails = loadedArtwork,
            onChangeArtwork = { onPickCustomArtwork(track) },
            onDismiss = { showArtworkInfo = false }
        )
    }

    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            containerColor = colors.secondaryBg,
            contentColor = colors.primaryText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Playing Queue (${playbackState.queue.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.primaryText
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                ) {
                    itemsIndexed(playbackState.queue, key = { idx, item -> "${idx}_${item.id}" }) { index, item ->
                        val isCurrent = index == playbackState.currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isCurrent) colors.accentPrimary.copy(alpha = 0.14f) else Color.Transparent)
                                .clickable { onPlayQueueIndex(index) }
                                .padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SonivraArtwork(
                                artworkUri = item.effectiveArtworkUri,
                                contentDescription = item.title,
                                cornerRadius = 8.dp,
                                modifier = Modifier.size(42.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCurrent) colors.accentPrimary else colors.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (index > 0) {
                                IconButton(onClick = { onMoveQueueItem(index, index - 1) }) {
                                    Icon(Icons.Rounded.ArrowUpward, "Move up", tint = colors.mutedText, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (index < playbackState.queue.lastIndex) {
                                IconButton(onClick = { onMoveQueueItem(index, index + 1) }) {
                                    Icon(Icons.Rounded.ArrowDownward, "Move down", tint = colors.mutedText, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = { onRemoveQueueItem(index) }) {
                                Icon(Icons.Rounded.Close, "Remove", tint = colors.mutedText, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpinningVinylWithRadialVisualizer(
    track: AudioTrack,
    isPlaying: Boolean,
    frame: AudioVisualizationFrame,
    size: Dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "vinylSpin")
    val spinDegrees by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinylRotation"
    )

    val artDiameter = size * 0.56f

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val vinylOuterRadius = this.size.minDimension * 0.37f
            val barStartRadius = vinylOuterRadius + 10f
            val maxBarLen = this.size.minDimension * 0.115f

            val barCount = 72
            val spectrum = frame.spectrum
            for (i in 0 until barCount) {
                val angle = (i.toDouble() / barCount.toDouble()) * (2.0 * PI) - PI / 2.0
                val binIndex = if (spectrum.isNotEmpty()) {
                    val halfIdx = if (i < barCount / 2) i else (barCount - 1 - i)
                    (halfIdx * spectrum.size) / (barCount / 2)
                } else 0
                val mag = if (isPlaying && frame.isLiveSignal && spectrum.isNotEmpty()) {
                    spectrum[binIndex.coerceIn(0, spectrum.lastIndex)].coerceIn(0f, 1f)
                } else 0f

                val barLen = 6f + maxBarLen * mag
                val cosA = cos(angle).toFloat()
                val sinA = sin(angle).toFloat()
                val start = Offset(cx + cosA * barStartRadius, cy + sinA * barStartRadius)
                val end = Offset(cx + cosA * (barStartRadius + barLen), cy + sinA * (barStartRadius + barLen))
                drawLine(
                    color = Color.White.copy(alpha = 0.55f + 0.4f * mag),
                    start = start,
                    end = end,
                    strokeWidth = 4.2f,
                    cap = StrokeCap.Round
                )
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF141517),
                        Color(0xFF282A2E),
                        Color(0xFF17181B),
                        Color(0xFF2E3035),
                        Color(0xFF101113)
                    ),
                    center = Offset(cx, cy),
                    radius = vinylOuterRadius
                ),
                radius = vinylOuterRadius,
                center = Offset(cx, cy)
            )

            for (step in 1..5) {
                val r = vinylOuterRadius * (0.76f + step * 0.042f)
                drawCircle(
                    color = Color.White.copy(alpha = if (step % 2 == 0) 0.09f else 0.04f),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.2f)
                )
            }
        }

        SonivraArtwork(
            artworkUri = track.effectiveArtworkUri,
            contentDescription = "Album artwork for ${track.title}",
            cornerRadius = artDiameter / 2f,
            modifier = Modifier
                .size(artDiameter)
                .clip(CircleShape)
                .border(2.dp, Color.Black.copy(alpha = 0.55f), CircleShape)
                .rotate(if (isPlaying) spinDegrees else 0f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NowPlayingControls(
    track: AudioTrack,
    playbackState: PlaybackUiState,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenOverflow: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit
) {
    val colors = SonivraThemeTokens.colors
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val durationMs = playbackState.durationMs.coerceAtLeast(track.durationMs).coerceAtLeast(1L)
    val liveFraction = (playbackState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    val sliderValue = if (isDragging) dragFraction else liveFraction
    val displayedPosMs = if (isDragging) (dragFraction * durationMs).toLong() else playbackState.positionMs

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        // Frequent Quick Actions Row (advanced tools live in the three-dot overflow menu)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("now_playing_favorite")
            ) {
                Icon(
                    imageVector = if (track.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = "Favourite",
                    tint = if (track.isFavorite) colors.accentPrimary else Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.size(23.dp)
                )
            }

            IconButton(
                onClick = onAddToPlaylist,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("now_playing_add_playlist")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    contentDescription = "Add to playlist",
                    tint = Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.size(23.dp)
                )
            }

            IconButton(
                onClick = onToggleShuffle,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("now_playing_shuffle")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (playbackState.shuffleEnabled) colors.accentPrimary else Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onOpenOverflow,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("now_playing_tools_trigger")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "More tools",
                    tint = Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Inline Time + Reference-3 Ultra-Slim White Scrubber
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatDurationMs(displayedPosMs),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = Color.White.copy(alpha = 0.56f),
                modifier = Modifier.width(38.dp)
            )
            Slider(
                value = sliderValue,
                onValueChange = {
                    isDragging = true
                    dragFraction = it
                },
                onValueChangeFinished = {
                    isDragging = false
                    onSeekTo((dragFraction * durationMs).toLong())
                },
                thumb = {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                },
                track = { sliderState ->
                    val fraction = (sliderState.value - sliderState.valueRange.start) /
                        (sliderState.valueRange.endInclusive - sliderState.valueRange.start).coerceAtLeast(0.0001f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.24f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("now_playing_slider")
            )
            Text(
                text = formatDurationMs(durationMs),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = Color.White.copy(alpha = 0.56f),
                modifier = Modifier.width(38.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Main Transport Row with Pure White Play/Pause Circle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onCycleRepeat,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("now_playing_repeat")
            ) {
                Icon(
                    imageVector = if (playbackState.repeatMode == RepeatModeState.ONE) {
                        Icons.Rounded.RepeatOne
                    } else Icons.Rounded.Repeat,
                    contentDescription = "Repeat mode",
                    tint = if (playbackState.repeatMode != RepeatModeState.OFF) {
                        colors.accentPrimary
                    } else Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onPrevious,
                modifier = Modifier
                    .size(50.dp)
                    .testTag("now_playing_previous")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous track",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onPlayPause)
                    .testTag("now_playing_play_pause"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                    tint = Color(0xFF141618),
                    modifier = Modifier.size(34.dp)
                )
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier
                    .size(50.dp)
                    .testTag("now_playing_next")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next track",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }

            IconButton(
                onClick = onOpenQueue,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("now_playing_queue_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = "Open queue",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(23.dp)
                )
            }
        }
    }
}
