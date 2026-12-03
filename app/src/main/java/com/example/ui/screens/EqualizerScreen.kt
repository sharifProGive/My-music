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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.EqPreset
import com.example.player.AudioEffectsCapabilities
import com.example.ui.components.SonivraAtmosphericBackground
import com.example.ui.components.SonivraSurfaceCard
import com.example.ui.theme.SonivraThemeTokens
import java.util.Locale

@Composable
fun EqualizerScreen(
    settings: AppSettings,
    capabilities: AudioEffectsCapabilities,
    onBack: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onBandLevelChange: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onTrebleChange: (Int) -> Unit
) {
    val colors = SonivraThemeTokens.colors
    val minMb = capabilities.minBandLevelMb.coerceAtMost(-1200)
    val maxMb = capabilities.maxBandLevelMb.coerceAtLeast(1200)
    val canUseEq = capabilities.equalizerSupported

    SonivraAtmosphericBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("equalizer_screen")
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
                        text = "Audio Equalizer",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.primaryText
                    )
                    Text(
                        text = if (canUseEq) "Hardware AudioEffect Session #${capabilities.audioSessionId}"
                        else "Start audio playback to attach hardware audio effects",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (canUseEq) colors.accentSecondary else colors.warning
                    )
                }
                IconButton(
                    onClick = {
                        onSelectPreset(EqPreset.NORMAL)
                        onBassBoostChange(0)
                        onVirtualizerChange(0)
                        onTrebleChange(0)
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Refresh, "Reset equalizer", tint = colors.secondaryText)
                }
                Switch(
                    checked = settings.eqEnabled && canUseEq,
                    enabled = canUseEq,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = colors.accentPrimary
                    ),
                    modifier = Modifier.testTag("eq_master_switch")
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Frequency response visual curve
                item {
                    SonivraSurfaceCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        FrequencyCurvePreview(
                            bandLevelsMb = settings.eqBandLevelsMb,
                            minMb = minMb,
                            maxMb = maxMb,
                            enabled = settings.eqEnabled && canUseEq,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 18.dp)
                        )
                    }
                }

                // Preset Selector
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Presets",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(EqPreset.entries) { preset ->
                                val selected = settings.eqPreset == preset
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (selected) colors.accentPrimary else colors.cardBg
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) colors.highlight else colors.hairlineBorder,
                                            RoundedCornerShape(16.dp)
                                        )
                                        .clickable(enabled = canUseEq) { onSelectPreset(preset) }
                                        .padding(horizontal = 16.dp, vertical = 9.dp)
                                        .testTag("eq_preset_${preset.name.lowercase()}")
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) Color.White else colors.secondaryText
                                    )
                                }
                            }
                        }
                    }
                }

                // Frequency Band Sliders
                item {
                    SonivraSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Frequency Bands",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primaryText
                            )
                            val bandCount = minOf(settings.eqBandLevelsMb.size, capabilities.bandCenterFreqHz.size)
                            for (i in 0 until bandCount) {
                                val freqHz = capabilities.bandCenterFreqHz[i]
                                val freqLabel = if (freqHz >= 1000) {
                                    String.format(Locale.US, "%.1f kHz", freqHz / 1000f)
                                } else {
                                    "$freqHz Hz"
                                }
                                val levelMb = settings.eqBandLevelsMb[i]
                                val dbText = String.format(Locale.US, "%+.1f dB", levelMb / 100f)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = freqLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.secondaryText,
                                        modifier = Modifier.width(62.dp)
                                    )
                                    Slider(
                                        value = levelMb.toFloat(),
                                        onValueChange = { onBandLevelChange(i, it.toInt()) },
                                        valueRange = minMb.toFloat()..maxMb.toFloat(),
                                        enabled = settings.eqEnabled && canUseEq,
                                        colors = SliderDefaults.colors(
                                            thumbColor = colors.accentSecondary,
                                            activeTrackColor = colors.accentPrimary,
                                            inactiveTrackColor = colors.divider
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = dbText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (settings.eqEnabled && canUseEq) colors.highlight else colors.mutedText,
                                        modifier = Modifier.width(56.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Spatial & Tone Enhancements (only active when supported!)
                item {
                    SonivraSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Tone & Spatial Effects",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primaryText
                            )

                            EffectSliderRow(
                                label = "Bass Boost",
                                valueLabel = if (capabilities.bassBoostSupported) "${settings.bassBoostStrength / 10}%" else "Unsupported",
                                value = settings.bassBoostStrength.toFloat(),
                                range = 0f..1000f,
                                enabled = settings.eqEnabled && capabilities.bassBoostSupported,
                                onValueChange = { onBassBoostChange(it.toInt()) }
                            )

                            EffectSliderRow(
                                label = "Virtualizer (3D)",
                                valueLabel = if (capabilities.virtualizerSupported) "${settings.virtualizerStrength / 10}%" else "Unsupported",
                                value = settings.virtualizerStrength.toFloat(),
                                range = 0f..1000f,
                                enabled = settings.eqEnabled && capabilities.virtualizerSupported,
                                onValueChange = { onVirtualizerChange(it.toInt()) }
                            )

                            EffectSliderRow(
                                label = "Treble Control",
                                valueLabel = if (canUseEq) String.format(Locale.US, "%+.1f dB", settings.trebleBoostLevel / 100f) else "Unavailable",
                                value = settings.trebleBoostLevel.toFloat(),
                                range = -600f..600f,
                                enabled = settings.eqEnabled && canUseEq,
                                onValueChange = { onTrebleChange(it.toInt()) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EffectSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit
) {
    val colors = SonivraThemeTokens.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) colors.primaryText else colors.mutedText
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) colors.accentSecondary else colors.mutedText
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = colors.accentSecondary,
                activeTrackColor = colors.accentPrimary,
                inactiveTrackColor = colors.divider
            )
        )
    }
}

@Composable
private fun FrequencyCurvePreview(
    bandLevelsMb: List<Int>,
    minMb: Int,
    maxMb: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = SonivraThemeTokens.colors
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        // Reference zero dB centerline
        drawLine(
            color = colors.divider,
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1.5f
        )

        if (bandLevelsMb.isEmpty()) return@Canvas
        val span = (maxMb - minMb).coerceAtLeast(1).toFloat()
        val points = bandLevelsMb.mapIndexed { index, level ->
            val x = if (bandLevelsMb.size == 1) w / 2f else (index.toFloat() / (bandLevelsMb.size - 1)) * w
            val norm = ((level - minMb) / span).coerceIn(0f, 1f)
            val y = h - norm * h
            Offset(x, y)
        }

        val curvePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }

        drawPath(
            path = curvePath,
            brush = Brush.horizontalGradient(
                if (enabled) listOf(colors.accentPrimary, colors.highlight, colors.accentSecondary)
                else listOf(colors.mutedText, colors.mutedText)
            ),
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )

        points.forEach { pt ->
            drawCircle(
                color = if (enabled) colors.accentSecondary else colors.mutedText,
                radius = 7f,
                center = pt
            )
        }
    }
}
