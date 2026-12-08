package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AccentPalette
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.AppThemeMode
import com.example.model.ScriptureFont
import com.example.model.SidebarSection
import com.example.ui.t
import com.example.ui.theme.resolveScriptureFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsPane(
    settings: AppSettings,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (AppThemeMode) -> Unit,
    onAccentChange: (AccentPalette) -> Unit,
    onFontChange: (ScriptureFont) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onLineSpacingChange: (Float) -> Unit,
    onShowVerseNumbersChange: (Boolean) -> Unit,
    onRedLetterChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onExportBackupJson: suspend () -> String,
    onExportNotesText: suspend () -> String,
    onImportBackupJson: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = settings.uiLanguage
    val accent = Color(SidebarSection.SETTINGS.accentHex)

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = onExportBackupJson()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use {
                            it.write(payload.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                onShowMessage(
                    if (ok) lang.t("முழு காப்புப் பிரதி சேமிக்கப்பட்டது", "Full backup saved")
                    else lang.t("சேமிப்பதில் பிழை", "Backup export failed")
                )
            }
        }
    }

    val exportTxtLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = onExportNotesText()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use {
                            it.write(payload.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                onShowMessage(
                    if (ok) lang.t("குறிப்புகள் ஏற்றுமதி செய்யப்பட்டது", "Notes text exported")
                    else lang.t("சேமிப்பதில் பிழை", "Text export failed")
                )
            }
        }
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val content = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (content != null) {
                    onImportBackupJson(content)
                } else {
                    onShowMessage(lang.t("கோப்பைப் படிக்க முடியவில்லை", "Could not read backup file"))
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = lang.t("அமைப்புகள் (Settings)", "Settings"),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Language & Theme
        item {
            SettingsSectionCard(
                title = lang.t("மொழி & தோற்றம்", "Language & Appearance"),
                icon = Icons.Rounded.Palette
            ) {
                Text(
                    text = lang.t("செயலி மொழி • App Language", "App Language"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AppLanguage.entries.forEachIndexed { idx, appLang ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(idx, AppLanguage.entries.size),
                            selected = settings.uiLanguage == appLang,
                            onClick = { onLanguageChange(appLang) },
                            modifier = Modifier.testTag("settings_lang_${appLang.name.lowercase()}")
                        ) {
                            Text(appLang.label)
                        }
                    }
                }

                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = lang.t("வாசிப்பு நிறம் (Theme)", "Theme Mode"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AppThemeMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(idx, AppThemeMode.entries.size),
                            selected = settings.themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}")
                        ) {
                            Text(lang.t(mode.labelTa, mode.labelEn), maxLines = 1)
                        }
                    }
                }

                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = lang.t("வண்ணத் தீம்", "Accent Color Theme"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccentPalette.entries.forEach { palette ->
                        val selected = settings.accentPalette == palette
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onAccentChange(palette) }
                                .padding(6.dp)
                                .testTag("settings_accent_${palette.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(palette.primaryHex)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                text = lang.t(palette.labelTa, palette.labelEn),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        // Typography & Preview
        item {
            SettingsSectionCard(
                title = lang.t("எழுத்துரு & அளவு", "Typography & Spacing"),
                icon = Icons.Rounded.FormatSize
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScriptureFont.entries.forEach { f ->
                        FilterChip(
                            selected = settings.scriptureFont == f,
                            onClick = { onFontChange(f) },
                            label = { Text(lang.t(f.labelTa, f.labelEn)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(lang.t("எழுத்து அளவு", "Font Size"))
                    Text("${settings.fontSizeSp.roundToInt()} sp", fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = settings.fontSizeSp,
                    onValueChange = onFontSizeChange,
                    valueRange = 14f..28f,
                    steps = 6,
                    modifier = Modifier.testTag("settings_font_size_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(lang.t("வரி இடைவெளி", "Line Spacing"))
                    Text(String.format("%.2fx", settings.lineSpacing), fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = settings.lineSpacing,
                    onValueChange = onLineSpacingChange,
                    valueRange = 1.25f..2.1f,
                    steps = 5,
                    modifier = Modifier.testTag("settings_line_spacing_slider")
                )

                // Live Preview
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (settings.showVerseNumbers) {
                                "16  தேவன், தம்முடைய ஒரேபேறான குமாரனை விசுவாசிக்கிறவன் எவனோ..."
                            } else {
                                "தேவன், தம்முடைய ஒரேபேறான குமாரனை விசுவாசிக்கிறவன் எவனோ..."
                            },
                            fontFamily = resolveScriptureFontFamily(settings),
                            fontSize = settings.fontSizeSp.sp,
                            lineHeight = (settings.fontSizeSp * settings.lineSpacing).sp
                        )
                        Text(
                            text = "For God so loved the world, that he gave his only begotten Son...",
                            fontFamily = resolveScriptureFontFamily(settings),
                            fontSize = (settings.fontSizeSp - 1f).coerceAtLeast(12f).sp,
                            lineHeight = ((settings.fontSizeSp - 1f).coerceAtLeast(12f) * settings.lineSpacing).sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Reading Behavior Toggles
        item {
            SettingsSectionCard(
                title = lang.t("வாசிப்பு விருப்பங்கள்", "Reading Preferences"),
                icon = Icons.Rounded.Language
            ) {
                SettingsToggleRow(
                    title = lang.t("வசன எண்களைக் காட்டு", "Show Verse Numbers"),
                    checked = settings.showVerseNumbers,
                    onCheckedChange = onShowVerseNumbersChange,
                    testTag = "settings_verse_numbers_switch"
                )
                SettingsToggleRow(
                    title = lang.t("இயேசுவின் வார்த்தைகள் சிவப்பில்", "Red-Letter Words (<J> / <FR>)"),
                    checked = settings.redLetterWords,
                    onCheckedChange = onRedLetterChange,
                    testTag = "settings_red_letter_switch"
                )
                SettingsToggleRow(
                    title = lang.t("திரையை எப்போதும் ஒளிர வை", "Keep Screen On while studying"),
                    checked = settings.keepScreenOn,
                    onCheckedChange = onKeepScreenOnChange,
                    testTag = "settings_keep_screen_switch"
                )
            }
        }

        // Backup & Restore
        item {
            SettingsSectionCard(
                title = lang.t("காப்பு & மீட்டமைப்பு", "Backup & Restore"),
                icon = Icons.Rounded.SettingsBackupRestore
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = { exportJsonLauncher.launch("mj_bible_full_backup.json") }) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lang.t("JSON காப்பு ஏற்று", "Export Backup (JSON)"))
                    }
                    OutlinedButton(onClick = { exportTxtLauncher.launch("mj_bible_notes.txt") }) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lang.t("குறிப்புகள் (.txt)", "Export Notes (.txt)"))
                    }
                    OutlinedButton(onClick = { restoreJsonLauncher.launch(arrayOf("application/json", "*/*")) }) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lang.t("காப்பு மீட்டமை", "Restore Backup (JSON)"))
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
