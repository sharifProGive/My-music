package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VisualizerStyle
import com.example.player.AudioVisualizationFrame
import com.example.ui.PlaybackUiState
import com.example.ui.components.SonivraAtmosphericBackground
import com.example.ui.components.SonivraSurfaceCard
import com.example.ui.theme.SonivraGradients
import com.example.ui.theme.SonivraThemeTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VisualizerScreen(
    playbackState: PlaybackUiState,
    frame: AudioVisualizationFrame,
    selectedStyle: VisualizerStyle,
    onSelectStyle: (VisualizerStyle) -> Unit,
    onBack: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit
) {
    val colors = SonivraThemeTokens.colors
    val liveActive = playbackState.isPlaying && frame.isLiveSignal

    SonivraAtmosphericBackground(
        ambientPrimary = playbackState.ambientPrimary ?: colors.accentPrimary,
        ambientSecondary = playbackState.ambientSecondary ?: colors.accentSecondary,
        intensity = 1.4f
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("visualizer_screen")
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
                        text = "Music Visualizer",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.primaryText
                    )
                    Text(
                        text = if (liveActive) "LIVE PCM AUDIO SIGNAL" else "SIGNAL IDLE — PLAY AUDIO TO REACT",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        color = if (liveActive) colors.success else colors.mutedText
                    )
                }
            }

            // Style Switcher
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(VisualizerStyle.entries) { style ->
                    val selected = style == selectedStyle
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) colors.accentPrimary else colors.cardBg.copy(alpha = 0.85f))
                            .border(
                                1.dp,
                                if (selected) colors.highlight else colors.hairlineBorder,
                                RoundedCornerShape(18.dp)
                            )
                            .clickable { onSelectStyle(style) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("vis_style_${style.name.lowercase()}")
                    ) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Color.White else colors.secondaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main Real-Time PCM Visualization Canvas
            SonivraSurfaceCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(28.dp),
                containerColor = colors.primaryBg.copy(alpha = 0.72f)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    RealTimeVisualizerCanvas(
                        frame = frame,
                        style = selectedStyle,
                        primaryColor = playbackState.ambientPrimary ?: colors.accentPrimary,
                        secondaryColor = colors.accentSecondary,
                        highlightColor = colors.highlight,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (!liveActive) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 18.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.elevatedSurface.copy(alpha = 0.85f))
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Press Play to render live decoded PCM audio",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Track Info & Compact Playback Bar
            SonivraSurfaceCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                shape = RoundedCornerShape(22.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playbackState.currentTrack?.title ?: "No Track Active",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = playbackState.currentTrack?.artist ?: "Select a song to start",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onPrevious) {
                        Icon(Icons.Rounded.SkipPrevious, "Previous", tint = colors.primaryText)
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(SonivraGradients.brandAccent(colors.accentPrimary, colors.accentSecondary))
                            .clickable(onClick = onPlayPause)
                            .testTag("visualizer_play_pause"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.Rounded.SkipNext, "Next", tint = colors.primaryText)
                    }
                }
            }
        }
    }
}

@Composable
private fun RealTimeVisualizerCanvas(
    frame: AudioVisualizationFrame,
    style: VisualizerStyle,
    primaryColor: Color,
    secondaryColor: Color,
    highlightColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        when (style) {
            VisualizerStyle.SPECTRUM_BARS -> {
                val bins = frame.spectrum
                val count = bins.size.coerceAtLeast(1)
                val horizontalPad = w * 0.06f
                val usableW = w - horizontalPad * 2f
                val gap = usableW / (count * 3f)
                val barW = (usableW - gap * (count - 1)) / count
                val baseline = h * 0.84f
                val maxBarH = h * 0.68f

                for (i in bins.indices) {
                    val mag = bins[i].coerceIn(0f, 1f)
                    val barH = (maxBarH * mag).coerceAtLeast(4f)
                    val x = horizontalPad + i * (barW + gap)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(secondaryColor, highlightColor, primaryColor),
                            startY = baseline - barH,
                            endY = baseline
                        ),
                        topLeft = Offset(x, baseline - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }

            VisualizerStyle.WAVEFORM -> {
                val wave = frame.waveform
                if (wave.size < 2) return@Canvas
                val path = Path()
                val padX = w * 0.05f
                val usableW = w - padX * 2f
                val amp = h * 0.36f

                for (i in wave.indices) {
                    val x = padX + (i.toFloat() / (wave.lastIndex)) * usableW
                    val y = cy + wave[i].coerceIn(-1f, 1f) * amp
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }

                // Soft glow under-stroke
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(primaryColor, secondaryColor)),
                    alpha = 0.28f,
                    style = Stroke(width = 16f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(primaryColor, highlightColor, secondaryColor)),
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )
            }

            VisualizerStyle.CIRCULAR_SPECTRUM -> {
                val bins = frame.spectrum
                val baseRadius = minOf(w, h) * 0.22f
                val maxSpike = minOf(w, h) * 0.24f

                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            primaryColor.copy(alpha = 0.25f + frame.bassEnergy * 0.35f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = baseRadius * 1.9f
                    ),
                    radius = baseRadius * 1.9f,
                    center = Offset(cx, cy)
                )

                val count = bins.size.coerceAtLeast(1)
                for (i in bins.indices) {
                    val angle = (i.toFloat() / count) * (2.0 * PI) - PI / 2.0
                    val mag = bins[i].coerceIn(0f, 1f)
                    val r0 = baseRadius
                    val r1 = baseRadius + 8f + maxSpike * mag
                    val start = Offset(cx + (cos(angle) * r0).toFloat(), cy + (sin(angle) * r0).toFloat())
                    val end = Offset(cx + (cos(angle) * r1).toFloat(), cy + (sin(angle) * r1).toFloat())
                    drawLine(
                        brush = Brush.linearGradient(listOf(primaryColor, secondaryColor), start, end),
                        start = start,
                        end = end,
                        strokeWidth = 7f,
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(
                    color = secondaryColor.copy(alpha = 0.65f),
                    radius = baseRadius * (0.86f + frame.rmsEnergy * 0.14f),
                    center = Offset(cx, cy),
                    style = Stroke(width = 3f)
                )
            }

            VisualizerStyle.AUDIO_PULSE -> {
                val maxR = minOf(w, h) * 0.44f
                val bass = frame.bassEnergy.coerceIn(0f, 1f)
                val rms = frame.rmsEnergy.coerceIn(0f, 1f)

                for (ring in 4 downTo 1) {
                    val scale = ring / 4f
                    val dynamicR = maxR * (0.28f + 0.72f * scale * (0.45f + 0.55f * (if (ring % 2 == 0) bass else rms)))
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                primaryColor.copy(alpha = (0.34f / ring) * (0.4f + rms)),
                                secondaryColor.copy(alpha = (0.22f / ring) * (0.4f + bass)),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = dynamicR
                        ),
                        radius = dynamicR,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = if (ring % 2 == 0) secondaryColor.copy(alpha = 0.55f) else highlightColor.copy(alpha = 0.45f),
                        radius = dynamicR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.5f)
                    )
                }
            }

            VisualizerStyle.PARTICLE_WAVES -> {
                val bins = frame.spectrum
                val count = bins.size.coerceAtLeast(1)
                for (i in 0 until count) {
                    val mag = bins[i].coerceIn(0f, 1f)
                    val normX = (i + 0.5f) / count
                    val x = w * 0.08f + normX * w * 0.84f
                    val yOffset = (mag - 0.18f) * h * 0.55f
                    val pRadius = 4f + mag * 14f

                    drawCircle(
                        color = secondaryColor.copy(alpha = 0.35f + mag * 0.65f),
                        radius = pRadius,
                        center = Offset(x, cy - yOffset)
                    )
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.32f + mag * 0.58f),
                        radius = pRadius * 0.78f,
                        center = Offset(x, cy + yOffset * 0.75f)
                    )
                }
            }
        }
    }
}
