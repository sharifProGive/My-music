package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SonivraThemeTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom geometric SONIVRA emblem: an abstract sculpted musical note seamlessly
 * radiating precision acoustic sound waves. Supports both brand gradient and
 * crisp white monochrome rendering for navigation / system surfaces.
 */
@Composable
fun SonivraLogo(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    monochromeColor: Color? = null,
    showAura: Boolean = false,
    waveProgress: Float = 1f,
    contentDesc: String? = "Sonivra logo"
) {
    val colors = SonivraThemeTokens.colors
    val primary = monochromeColor ?: colors.accentPrimary
    val secondary = monochromeColor ?: colors.accentSecondary
    val highlight = monochromeColor ?: colors.highlight

    Canvas(
        modifier = modifier
            .size(size)
            .then(
                if (contentDesc != null) {
                    Modifier.semantics { contentDescription = contentDesc }
                } else {
                    Modifier
                }
            )
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f

        if (showAura && monochromeColor == null) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.34f * waveProgress),
                        secondary.copy(alpha = 0.14f * waveProgress),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = Offset(cx, cy)
            )
        }

        val brandBrush = if (monochromeColor != null) {
            Brush.linearGradient(listOf(monochromeColor, monochromeColor))
        } else {
            Brush.linearGradient(
                colors = listOf(primary, highlight, secondary),
                start = Offset(w * 0.12f, h * 0.85f),
                end = Offset(w * 0.92f, h * 0.15f)
            )
        }

        val strokeWidth = (w * 0.085f).coerceAtLeast(1.8f)

        // Geometric note head (sculpted tilted oval-ring with inner fill)
        val noteHeadCenter = Offset(w * 0.34f, h * 0.68f)
        val noteHeadRadius = w * 0.145f
        drawCircle(
            brush = brandBrush,
            radius = noteHeadRadius,
            center = noteHeadCenter
        )

        // Inner negative-space acoustic core dot for iconic silhouette recognition at small sizes
        drawCircle(
            color = if (monochromeColor != null) Color.Black.copy(alpha = 0.28f) else colors.primaryBg,
            radius = noteHeadRadius * 0.38f,
            center = noteHeadCenter
        )

        // Sculpted note stem curving gracefully into the top wave crest
        val stemPath = Path().apply {
            moveTo(noteHeadCenter.x + noteHeadRadius * 0.72f, noteHeadCenter.y - noteHeadRadius * 0.1f)
            lineTo(noteHeadCenter.x + noteHeadRadius * 0.72f, h * 0.26f)
            cubicTo(
                noteHeadCenter.x + noteHeadRadius * 0.72f, h * 0.18f,
                w * 0.56f, h * 0.16f,
                w * 0.68f, h * 0.25f
            )
        }
        drawPath(
            path = stemPath,
            brush = brandBrush,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Concentric geometric sound-wave arcs radiating rightwards
        val waveOrigin = Offset(w * 0.46f, h * 0.52f)
        val innerRadius = w * 0.24f
        val outerRadius = w * 0.38f

        val sweep = 104f * waveProgress.coerceIn(0.2f, 1f)
        val startAngle = -sweep / 2f

        drawArc(
            brush = brandBrush,
            startAngle = startAngle,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(waveOrigin.x - innerRadius, waveOrigin.y - innerRadius),
            size = Size(innerRadius * 2f, innerRadius * 2f),
            style = Stroke(width = strokeWidth * 0.85f, cap = StrokeCap.Round)
        )

        drawArc(
            brush = brandBrush,
            startAngle = startAngle + 6f,
            sweepAngle = (sweep - 12f).coerceAtLeast(12f),
            useCenter = false,
            topLeft = Offset(waveOrigin.x - outerRadius, waveOrigin.y - outerRadius),
            size = Size(outerRadius * 2f, outerRadius * 2f),
            alpha = 0.78f * waveProgress,
            style = Stroke(width = strokeWidth * 0.72f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Atmospheric AMOLED background with delicate radial lighting, optional dynamic
 * artwork-extracted ambient colors, and subtle tactile micro-grain texture.
 */
@Composable
fun SonivraAtmosphericBackground(
    modifier: Modifier = Modifier,
    ambientPrimary: Color? = null,
    ambientSecondary: Color? = null,
    intensity: Float = 1f,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = SonivraThemeTokens.colors
    val glowPrimary = ambientPrimary ?: colors.accentPrimary
    val glowSecondary = ambientSecondary ?: colors.accentSecondary

    // Deterministic lightweight noise dots computed once (zero per-frame allocation)
    val grainPoints = remember {
        val pts = ArrayList<Triple<Float, Float, Float>>(120)
        var seed = 42197L
        for (i in 0 until 120) {
            seed = (seed * 6364136223846793005L + 1442695040888963407L)
            val x = ((seed ushr 33).toFloat() / Int.MAX_VALUE.toFloat()).coerceIn(0f, 1f)
            seed = (seed * 6364136223846793005L + 1442695040888963407L)
            val y = ((seed ushr 33).toFloat() / Int.MAX_VALUE.toFloat()).coerceIn(0f, 1f)
            val alpha = 0.012f + (i % 5) * 0.004f
            pts.add(Triple(x, y, alpha))
        }
        pts
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.primaryBg)
    ) {
        if (ambientPrimary != null && colors.isDark && intensity > 0.2f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            glowPrimary.copy(alpha = (0.28f * intensity).coerceAtMost(0.45f)),
                            glowSecondary.copy(alpha = (0.14f * intensity).coerceAtMost(0.24f)),
                            colors.primaryBg
                        )
                    )
                )
                // Delicate subtle starlight dust near the top (matching reference Now Playing mood)
                val grainTint = Color.White
                for (pt in grainPoints) {
                    if (pt.second < 0.34f) {
                        drawCircle(
                            color = grainTint.copy(alpha = pt.third * 7f),
                            radius = 1.6f,
                            center = Offset(pt.first * w, pt.second * h)
                        )
                    }
                }
            }
        }
        content()
    }
}

/**
 * Helper to draw a subtle animated sound wave ribbon for splash or active indicator.
 */
@Composable
fun SonivraSoundWaveIndicator(
    phase: Float,
    modifier: Modifier = Modifier,
    barCount: Int = 5,
    color: Color = SonivraThemeTokens.colors.accentSecondary
) {
    Canvas(modifier = modifier) {
        val barWidth = size.width / (barCount * 2f - 1f)
        val centerY = size.height / 2f
        for (i in 0 until barCount) {
            val normalized = sin((phase * 2f * PI + i * 0.95).toFloat()) * 0.5f + 0.5f
            val barH = (size.height * (0.28f + 0.68f * normalized)).coerceAtLeast(3f)
            val x = i * barWidth * 2f + barWidth * 0.5f
            drawLine(
                color = color,
                start = Offset(x, centerY - barH / 2f),
                end = Offset(x, centerY + barH / 2f),
                strokeWidth = barWidth,
                cap = StrokeCap.Round
            )
        }
    }
}
