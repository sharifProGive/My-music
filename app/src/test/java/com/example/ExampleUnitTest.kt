package com.example

import com.example.data.model.AppSettings
import com.example.data.model.LrcParser
import com.example.ui.components.PrimaryDestination
import com.example.ui.components.formatDurationMs
import com.example.ui.components.formatFileSize
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun bottomNavigationHasExactFourDestinations() {
        val labels = PrimaryDestination.entries.map { it.label }
        assertEquals(listOf("VIDEO", "MUSIC", "PLAYLIST", "SETTINGS"), labels)
    }

    @Test
    fun defaultSettingsPreserveAmoledDarkAndEmeraldAccent() {
        val defaults = AppSettings()
        assertEquals(ThemeMode.AMOLED, defaults.themeMode)
        assertEquals(AccentPreset.EMERALD_PULSE, defaults.accentPreset)
        assertTrue(defaults.autoScanMediaStore)
        assertEquals(5, defaults.minTrackDurationSec)
    }

    @Test
    fun lrcParserExtractsSortedTimestampedLyrics() {
        val raw = """
            [00:12.50]Second line
            [00:04.00]First line
        """.trimIndent()
        val lines = LrcParser.parse(raw)
        assertEquals(2, lines.size)
        assertEquals(4000L, lines[0].timestampMs)
        assertEquals("First line", lines[0].text)
        assertEquals(12500L, lines[1].timestampMs)
        assertEquals("Second line", lines[1].text)
    }

    @Test
    fun durationAndFileSizeFormattersProduceReadableValues() {
        assertEquals("03:45", formatDurationMs(225_000L))
        assertEquals("1:02:05", formatDurationMs(3_725_000L))
        assertEquals("", formatFileSize(0L))
        assertEquals("1.00MB", formatFileSize(1_048_576L))
    }
}
