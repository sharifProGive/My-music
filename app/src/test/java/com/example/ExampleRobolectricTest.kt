package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppSettings
import com.example.data.model.LrcParser
import com.example.data.scanner.LocalMediaScanner
import com.example.ui.components.PrimaryDestination
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Sonivra branding`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Sonivra", context.getString(R.string.app_name))
    }

    @Test
    fun `bottom navigation has exact four destinations`() {
        val labels = PrimaryDestination.entries.map { it.label }
        assertEquals(listOf("VIDEO", "MUSIC", "PLAYLIST", "SETTINGS"), labels)
    }

    @Test
    fun `default theme preserves AMOLED dark and emerald green accent`() {
        val defaults = AppSettings()
        assertEquals(ThemeMode.AMOLED, defaults.themeMode)
        assertEquals(AccentPreset.EMERALD_PULSE, defaults.accentPreset)
    }

    @Test
    fun `scanner returns zero items when local MediaStore is empty`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scanner = LocalMediaScanner(context)
        val audio = scanner.scanDeviceAudio()
        val videos = scanner.scanAccessibleVideos()
        assertTrue("Expected zero demo audio tracks", audio.isEmpty())
        assertTrue("Expected zero demo video items", videos.isEmpty())
    }

    @Test
    fun `lrc parser extracts sorted timestamped lyrics`() {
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
}
