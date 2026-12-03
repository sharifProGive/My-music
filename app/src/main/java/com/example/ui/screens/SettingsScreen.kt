package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.ui.LibraryUiState
import com.example.ui.components.formatFileSize
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.SonivraThemeTokens
import com.example.ui.theme.ThemeMode

private val supportedLanguages = listOf(
    "System Default",
    "English",
    "বাংলা (Bengali)",
    "हिन्दी (Hindi)",
    "Español (Spanish)"
)

/**
 * Minimal plain-text application Settings screen (4th bottom navigation tab).
 * Contains only essential Appearance, Library, and General settings.
 * All playback tools belong in the Now Playing three-dot menu.
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    libraryState: LibraryUiState,
    bottomContentPadding: Dp,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentPresetChange: (AccentPreset) -> Unit,
    onIncludeFolder: (String) -> Unit,
    onAutoScanChange: (Boolean) -> Unit,
    onLanguageChange: (String) -> Unit,
    onClearCache: () -> Unit
) {
    val colors = SonivraThemeTokens.colors

    var showThemeDialog by remember { mutableStateOf(false) }
    var showAccentDialog by remember { mutableStateOf(false) }
    var showExcludedDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showStorageDialog by remember { mutableStateOf(false) }
    var infoDialogTitle by remember { mutableStateOf<String?>(null) }
    var infoDialogBody by remember { mutableStateOf("") }

    val totalAudioBytes = remember(libraryState.allTracks) { libraryState.allTracks.sumOf { it.fileSizeBytes } }
    val totalVideoBytes = remember(libraryState.allVideos) { libraryState.allVideos.sumOf { it.fileSizeBytes } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.primaryBg)
            .statusBarsPadding()
            .testTag("settings_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = colors.primaryText
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = bottomContentPadding + 20.dp)
        ) {
            // Appearance
            item {
                MinimalSectionLabel("Appearance")
                MinimalSettingRow(
                    title = "Theme",
                    value = settings.themeMode.label,
                    onClick = { showThemeDialog = true },
                    testTag = "settings_theme_row"
                )
                MinimalSettingRow(
                    title = "Accent Color",
                    value = settings.accentPreset.label,
                    trailingDotColor = settings.accentPreset.primary,
                    onClick = { showAccentDialog = true },
                    testTag = "settings_accent_row"
                )
            }

            // Library
            item {
                Spacer(modifier = Modifier.height(14.dp))
                MinimalSectionLabel("Library")
                MinimalSwitchRow(
                    title = "Auto-Scan Media",
                    subtitle = "Update automatically when local files change",
                    checked = settings.autoScanMediaStore,
                    onCheckedChange = onAutoScanChange
                )
                MinimalSettingRow(
                    title = "Excluded Folders",
                    value = if (libraryState.excludedFolders.isEmpty()) "None" else "${libraryState.excludedFolders.size} hidden",
                    onClick = { showExcludedDialog = true }
                )
            }

            // General
            item {
                Spacer(modifier = Modifier.height(14.dp))
                MinimalSectionLabel("General")
                MinimalSettingRow(
                    title = "Language",
                    value = settings.appLanguage,
                    onClick = { showLanguageDialog = true }
                )
                MinimalSettingRow(
                    title = "Storage",
                    value = "Cache ${formatFileSize(libraryState.cacheSizeBytes).ifEmpty { "0KB" }}",
                    onClick = { showStorageDialog = true }
                )
                MinimalSettingRow(
                    title = "Privacy",
                    value = "Offline only",
                    onClick = {
                        infoDialogTitle = "Privacy"
                        infoDialogBody = "SONIVRA works 100% offline on your device. No accounts, advertisements, analytics, or external data collection are used."
                    }
                )
                MinimalSettingRow(
                    title = "About SONIVRA",
                    value = "v1.0.0",
                    showDivider = false,
                    onClick = {
                        infoDialogTitle = "About SONIVRA"
                        infoDialogBody = "SONIVRA v1.0.0\n\nFree offline music and video player. No ads, no subscriptions, and no locked features."
                    }
                )
            }
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = colors.elevatedSurface,
            title = { Text("Theme", color = colors.primaryText, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        val selected = settings.themeMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onThemeModeChange(mode)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (selected) colors.accentPrimary else colors.primaryText
                            )
                            if (selected) {
                                Icon(Icons.Rounded.Check, null, tint = colors.accentPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Close", color = colors.secondaryText)
                }
            }
        )
    }

    if (showAccentDialog) {
        AlertDialog(
            onDismissRequest = { showAccentDialog = false },
            containerColor = colors.elevatedSurface,
            title = { Text("Accent Color", color = colors.primaryText, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column {
                    AccentPreset.entries.forEach { preset ->
                        val selected = settings.accentPreset == preset
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAccentPresetChange(preset)
                                    showAccentDialog = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(preset.primary)
                                    .border(1.dp, colors.hairlineBorder, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (selected) colors.accentPrimary else colors.primaryText,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(Icons.Rounded.Check, null, tint = colors.accentPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAccentDialog = false }) {
                    Text("Close", color = colors.secondaryText)
                }
            }
        )
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            containerColor = colors.elevatedSurface,
            title = { Text("Language", color = colors.primaryText, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column {
                    supportedLanguages.forEach { lang ->
                        val selected = settings.appLanguage == lang
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onLanguageChange(lang)
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = lang,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (selected) colors.accentPrimary else colors.primaryText
                            )
                            if (selected) {
                                Icon(Icons.Rounded.Check, null, tint = colors.accentPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text("Close", color = colors.secondaryText)
                }
            }
        )
    }

    if (showStorageDialog) {
        AlertDialog(
            onDismissRequest = { showStorageDialog = false },
            containerColor = colors.elevatedSurface,
            title = { Text("Storage", color = colors.primaryText, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Songs: ${libraryState.allTracks.size} (${formatFileSize(totalAudioBytes).ifEmpty { "0KB" }})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.primaryText
                    )
                    Text(
                        text = "Videos: ${libraryState.allVideos.size} (${formatFileSize(totalVideoBytes).ifEmpty { "0KB" }})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.primaryText
                    )
                    Text(
                        text = "Artwork Cache: ${formatFileSize(libraryState.cacheSizeBytes).ifEmpty { "0KB" }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryText
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onClearCache()
                    showStorageDialog = false
                }) {
                    Text("Clear Cache", color = colors.accentPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStorageDialog = false }) {
                    Text("Close", color = colors.secondaryText)
                }
            }
        )
    }

    if (showExcludedDialog) {
        AlertDialog(
            onDismissRequest = { showExcludedDialog = false },
            containerColor = colors.elevatedSurface,
            title = { Text("Excluded Folders", color = colors.primaryText, style = MaterialTheme.typography.titleMedium) },
            text = {
                if (libraryState.excludedFolders.isEmpty()) {
                    Text(
                        text = "No folders are excluded.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryText
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        libraryState.excludedFolders.forEach { folder ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(folder, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onIncludeFolder(folder) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Restore folder", tint = colors.accentPrimary, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExcludedDialog = false }) {
                    Text("Done", color = colors.accentPrimary)
                }
            }
        )
    }

    if (infoDialogTitle != null) {
        AlertDialog(
            onDismissRequest = { infoDialogTitle = null },
            containerColor = colors.elevatedSurface,
            title = { Text(infoDialogTitle.orEmpty(), color = colors.primaryText, style = MaterialTheme.typography.titleMedium) },
            text = { Text(infoDialogBody, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText) },
            confirmButton = {
                TextButton(onClick = { infoDialogTitle = null }) {
                    Text("Close", color = colors.accentPrimary)
                }
            }
        )
    }
}

@Composable
private fun MinimalSectionLabel(title: String) {
    val colors = SonivraThemeTokens.colors
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.4.sp
        ),
        color = colors.accentPrimary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)
    )
}

@Composable
private fun MinimalSettingRow(
    title: String,
    value: String,
    onClick: () -> Unit,
    trailingDotColor: Color? = null,
    showDivider: Boolean = true,
    testTag: String? = null
) {
    val colors = SonivraThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Normal),
                color = colors.primaryText,
                modifier = Modifier.weight(1f)
            )
            if (trailingDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(trailingDotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = colors.mutedText
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.mutedText,
                modifier = Modifier.size(18.dp)
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = colors.divider.copy(alpha = 0.4f),
                thickness = 0.5.dp
            )
        }
    }
}

@Composable
private fun MinimalSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = SonivraThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Normal),
                    color = colors.primaryText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = colors.mutedText
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF06160C),
                    checkedTrackColor = colors.accentPrimary
                )
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = colors.divider.copy(alpha = 0.4f),
            thickness = 0.5.dp
        )
    }
}
