package com.example.data.model

import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode

data class AudioTrack(
    val id: String,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long = -1L,
    val genre: String = "Unknown",
    val durationMs: Long,
    val dateAddedSec: Long = 0L,
    val folderPath: String = "",
    val folderName: String = "Music",
    val filePath: String? = null,
    val mimeType: String? = null,
    val audioFormat: String = "Audio",
    val artworkUri: String? = null,
    val customArtworkUri: String? = null,
    val artworkSource: String = "None",
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val lastPositionMs: Long = 0L,
    val isFavorite: Boolean = false,
    val fileSizeBytes: Long = 0L,
    val lrcText: String? = null
) {
    val effectiveArtworkUri: String?
        get() = customArtworkUri ?: artworkUri

    val effectiveArtworkSource: String
        get() = if (!customArtworkUri.isNullOrBlank()) "Custom Picked Artwork" else artworkSource
}

data class VideoItem(
    val id: String,
    val uri: String,
    val title: String,
    val folderPath: String = "",
    val folderName: String = "Videos",
    val filePath: String? = null,
    val mimeType: String? = null,
    val durationMs: Long,
    val dateAddedSec: Long = 0L,
    val resolution: String? = null,
    val width: Int = 0,
    val height: Int = 0,
    val thumbnailUri: String? = null,
    val resumePositionMs: Long = 0L,
    val lastPlayedAt: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val subtitleUri: String? = null
)

data class PlaylistModel(
    val id: Long,
    val name: String,
    val artworkUri: String? = null,
    val isFavorite: Boolean = false,
    val createdAt: Long = 0L,
    val lastPlayedAt: Long = 0L,
    val trackIds: List<String> = emptyList()
)

data class LyricsLine(
    val timestampMs: Long,
    val text: String
)

data class AudioTagDetails(
    val title: String,
    val artist: String,
    val albumArtist: String,
    val album: String,
    val genre: String,
    val year: String,
    val trackNumber: String,
    val composer: String,
    val bitrateKbps: String,
    val sampleRateHz: String,
    val mimeType: String
)

data class ArtworkDetails(
    val hasArtwork: Boolean,
    val source: String,
    val dimensions: String,
    val location: String
)

enum class MusicSortOrder(val label: String) {
    TITLE("Name"),
    ARTIST("Artist"),
    DATE_ADDED("Date Added"),
    DURATION("Duration")
}

enum class VideoSortOrder(val label: String) {
    TITLE("Name"),
    DATE_ADDED("Date Added"),
    DURATION("Duration")
}

enum class RepeatModeState(val label: String) {
    OFF("Repeat Off"),
    ALL("Repeat All"),
    ONE("Repeat One")
}

enum class VisualizerStyle(val label: String) {
    SPECTRUM_BARS("Spectrum Bars"),
    WAVEFORM("Waveform"),
    CIRCULAR_SPECTRUM("Circular"),
    AUDIO_PULSE("Audio Pulse"),
    PARTICLE_WAVES("Particle Waves")
}

enum class EqPreset(val label: String, val gainsMb: List<Int>) {
    NORMAL("Normal", listOf(0, 0, 0, 0, 0)),
    POP("Pop", listOf(-100, 250, 400, 250, -100)),
    ROCK("Rock", listOf(450, 200, -150, 250, 450)),
    CLASSICAL("Classical", listOf(350, 200, -50, 200, 350)),
    JAZZ("Jazz", listOf(300, 150, -100, 250, 350)),
    ELECTRONIC("Electronic", listOf(500, 300, 0, 200, 450)),
    ACOUSTIC("Acoustic", listOf(200, 250, 150, 250, 150)),
    VOCAL("Vocal", listOf(-200, 100, 450, 350, 50)),
    CUSTOM("Custom", listOf(0, 0, 0, 0, 0))
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.AMOLED,
    val accentPreset: AccentPreset = AccentPreset.EMERALD_PULSE,
    val dynamicArtworkColors: Boolean = true,
    val gridColumns: Int = 2,
    val musicGridLayout: Boolean = false,
    val gaplessPlayback: Boolean = true,
    val crossfadeSeconds: Int = 0,
    val resumePlayback: Boolean = true,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val eqEnabled: Boolean = false,
    val eqPreset: EqPreset = EqPreset.NORMAL,
    val eqBandLevelsMb: List<Int> = listOf(0, 0, 0, 0, 0),
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val trebleBoostLevel: Int = 0,
    val preferEmbeddedArtwork: Boolean = true,
    val detectDuplicates: Boolean = false,
    val autoScanMediaStore: Boolean = true,
    val minTrackDurationSec: Int = 5,
    val videoPlaybackSpeed: Float = 1.0f,
    val subtitlesEnabled: Boolean = true,
    val subtitleFontSizeSp: Int = 16,
    val videoGesturesEnabled: Boolean = true,
    val resumeVideoPlayback: Boolean = true,
    val lyricsFontSizeSp: Int = 20,
    val visualizerStyle: VisualizerStyle = VisualizerStyle.SPECTRUM_BARS,
    val appLanguage: String = "System Default"
)

object LrcParser {
    private val lineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?](.*)""")

    fun parse(raw: String?): List<LyricsLine> {
        if (raw.isNullOrBlank()) return emptyList()
        val parsed = mutableListOf<LyricsLine>()
        raw.lines().forEach { line ->
            val trimmed = line.trim()
            val match = lineRegex.matchEntire(trimmed)
            if (match != null) {
                val minutes = match.groupValues[1].toLongOrNull() ?: 0L
                val seconds = match.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = match.groupValues[3]
                val millis = when (fracRaw.length) {
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    3 -> fracRaw.toLongOrNull() ?: 0L
                    else -> 0L
                }
                val text = match.groupValues[4].trim()
                if (text.isNotEmpty()) {
                    parsed.add(LyricsLine(minutes * 60_000L + seconds * 1_000L + millis, text))
                }
            } else if (trimmed.isNotEmpty() && !trimmed.startsWith("[")) {
                parsed.add(LyricsLine(-1L, trimmed))
            }
        }
        return if (parsed.any { it.timestampMs >= 0L }) {
            parsed.sortedBy { it.timestampMs }
        } else {
            parsed
        }
    }
}
