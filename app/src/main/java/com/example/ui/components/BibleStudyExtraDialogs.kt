package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.GTranslate
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiTranslateUiState
import com.example.ai.GoogleTranslateUiState
import com.example.ai.TranslateTargetLang
import com.example.data.local.InstalledModuleEntity
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.ScriptureFont
import com.example.model.SidebarSection
import com.example.ui.FullTamilOvUiState
import com.example.ui.t
import com.example.ui.theme.resolveScriptureFontFamily
import kotlin.math.roundToInt

/**
 * Top Bar Item 1: Quick Bible Version Switcher
 */
@Composable
fun BibleQuickPickerDialog(
    bibleModules: List<InstalledModuleEntity>,
    activeIds: List<String>,
    fullTamilOvState: FullTamilOvUiState,
    uiLanguage: AppLanguage,
    onSelectSingleBible: (String) -> Unit,
    onInstallFullTamilOv: () -> Unit,
    onOpenParallelDialog: () -> Unit,
    onOpenModulesManager: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = Color(SidebarSection.BIBLE.accentHex))
                    Text(uiLanguage.t("வேதாகமப் பதிப்புகள்", "Bibles"))
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (fullTamilOvState !is FullTamilOvUiState.Installed) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF16A34A).copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color(0xFF16A34A).copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            when (fullTamilOvState) {
                                is FullTamilOvUiState.Downloading -> {
                                    Text(
                                        text = uiLanguage.t(
                                            "முழு தமிழ் OV பதிவிறக்கம்: ${fullTamilOvState.bookName} (${fullTamilOvState.completedBooks}/${fullTamilOvState.totalBooks})",
                                            "Downloading Full Tamil OV: ${fullTamilOvState.completedBooks}/${fullTamilOvState.totalBooks}"
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF15803D),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                else -> {
                                    Text(
                                        text = uiLanguage.t(
                                            "முழு தமிழ் OV (66 புத்தகங்கள்) ஆஃப்லைனில் இணைக்கவும்",
                                            "Install Complete 66-Book Tamil OV Bible Offline"
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF15803D)
                                    )
                                    Button(
                                        onClick = onInstallFullTamilOv,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                        modifier = Modifier.fillMaxWidth().testTag("quick_install_full_tamil_btn")
                                    ) {
                                        Text(uiLanguage.t("66 புத்தகங்களும் சேர்", "Get Full Tamil OV (66 Books)"))
                                    }
                                }
                            }
                        }
                    }
                }

                bibleModules.forEach { mod ->
                    val isSelected = mod.id == activeIds.firstOrNull()
                    Surface(
                        onClick = {
                            onSelectSingleBible(mod.id)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_bible_${mod.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mod.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${mod.abbreviation} • ${mod.language.uppercase()}" +
                                        if (mod.hasStrongs) " • Strong's" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenParallelDialog()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(uiLanguage.t("பிரிப்பு (1–4)", "Split (1–4)"))
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenModulesManager()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(uiLanguage.t("Drive / சேர் +", "Drive / Import"))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(uiLanguage.t("மூடு", "Close"))
            }
        }
    )
}

/**
 * Top Bar Item 5: Font [Add .ttf/.otf and Adjustments]
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FontCustomizerDialog(
    settings: AppSettings,
    onSelectBuiltInFont: (ScriptureFont) -> Unit,
    onSelectCustomFont: (String) -> Unit,
    onDeleteCustomFont: (String) -> Unit,
    onImportFontUri: (Uri) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onLineSpacingChange: (Float) -> Unit,
    onShowVerseNumbersChange: (Boolean) -> Unit,
    onRedLetterChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = settings.uiLanguage
    val fontPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportFontUri(uri)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.FormatSize, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(lang.t("எழுத்துரு & அமைப்புகள்", "Font & Adjustments"))
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = lang.t("எழுத்துரு தேர்வு", "Scripture Font"),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Button(
                        onClick = { fontPicker.launch(arrayOf("*/*")) },
                        modifier = Modifier.testTag("add_custom_font_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(lang.t("எழுத்துரு சேர் (.ttf)", "Add Font"))
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScriptureFont.entries.forEach { font ->
                        val active = settings.customFontPath == null && settings.scriptureFont == font
                        FilterChip(
                            selected = active,
                            onClick = { onSelectBuiltInFont(font) },
                            label = { Text(lang.t(font.labelTa, font.labelEn)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                if (settings.customFonts.isNotEmpty()) {
                    Text(
                        text = lang.t("நீங்கள் சேர்த்த எழுத்துருக்கள்", "Imported Fonts"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    settings.customFonts.forEach { cf ->
                        val selected = settings.customFontPath == cf.filePath
                        Surface(
                            onClick = { onSelectCustomFont(cf.filePath) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = cf.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onDeleteCustomFont(cf.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove Font")
                                }
                            }
                        }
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
                    modifier = Modifier.testTag("top_font_size_slider")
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
                    modifier = Modifier.testTag("top_line_spacing_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(lang.t("வசன எண்கள்", "Verse Numbers"))
                    Switch(checked = settings.showVerseNumbers, onCheckedChange = onShowVerseNumbersChange)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(lang.t("இயேசுவின் வார்த்தைகள் சிவப்பில்", "Red-Letter Words"))
                    Switch(checked = settings.redLetterWords, onCheckedChange = onRedLetterChange)
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "ஆதியிலே தேவன் வானத்தையும் பூமியையும் சிருஷ்டித்தார். • In the beginning God created the heaven and the earth.",
                        fontFamily = resolveScriptureFontFamily(settings),
                        fontSize = settings.fontSizeSp.sp,
                        lineHeight = (settings.fontSizeSp * settings.lineSpacing).sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(lang.t("சரி", "Done"))
            }
        }
    )
}

/**
 * Top Bar Item 6: Google Translate (English, Tamil, Kannada)
 */
@Composable
fun GoogleTranslateDialog(
    referenceLabel: String,
    initialSourceText: String,
    state: GoogleTranslateUiState,
    uiLanguage: AppLanguage,
    onTranslate: (String, TranslateTargetLang) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var editableText by remember(initialSourceText) { mutableStateOf(initialSourceText) }
    var targetLang by remember { mutableStateOf(TranslateTargetLang.TAMIL) }

    LaunchedEffect(Unit) {
        if (editableText.isNotBlank()) {
            onTranslate(editableText, targetLang)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.GTranslate, contentDescription = null, tint = Color(0xFF1A73E8))
                    Text(uiLanguage.t("கூகுள் மொழிபெயர்ப்பு", "Google Translate"))
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = referenceLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TranslateTargetLang.entries.forEachIndexed { idx, langOption ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(idx, TranslateTargetLang.entries.size),
                            selected = targetLang == langOption,
                            onClick = {
                                targetLang = langOption
                                onTranslate(editableText, langOption)
                            }
                        ) {
                            Text(langOption.labelEn, maxLines = 1)
                        }
                    }
                }

                OutlinedTextField(
                    value = editableText,
                    onValueChange = { editableText = it },
                    label = { Text(uiLanguage.t("மூல வசனம் / சொல்", "Source Scripture / Text")) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onTranslate(editableText, targetLang) },
                        enabled = editableText.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("google_translate_run_btn")
                    ) {
                        Text(uiLanguage.t("மொழிபெயர்", "Translate"))
                    }
                    OutlinedButton(
                        onClick = {
                            val url = "https://translate.google.com/?sl=auto&tl=${targetLang.code}&text=${Uri.encode(editableText)}"
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("App/Web")
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (state) {
                            GoogleTranslateUiState.Idle -> {
                                Text(
                                    text = uiLanguage.t("மொழிபெயர்க்க அழுத்தவும்.", "Tap Translate above."),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            GoogleTranslateUiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text(uiLanguage.t("மொழிபெயர்க்கிறது...", "Translating..."))
                                }
                            }
                            is GoogleTranslateUiState.Success -> {
                                Text(
                                    text = "${state.targetLang.labelTa} / ${state.targetLang.labelEn}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF1A73E8),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = state.translatedText,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                TextButton(
                                    onClick = { clipboard.setText(AnnotatedString(state.translatedText)) }
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(uiLanguage.t("நகலெடு", "Copy"))
                                }
                            }
                            is GoogleTranslateUiState.Error -> {
                                Text(
                                    text = "${uiLanguage.t("ஆஃப்லைன் / பிழை:", "Offline or error:")} ${state.message}",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(uiLanguage.t("மூடு", "Close"))
            }
        }
    )
}

/**
 * Top Bar Item 7: AI Translate (Firebase AI Logic - Gemini)
 */
@Composable
fun AiTranslateDialog(
    referenceLabel: String,
    initialSourceText: String,
    state: AiTranslateUiState,
    uiLanguage: AppLanguage,
    onRunAiTranslate: (reference: String, text: String, targetLang: TranslateTargetLang, includeInsight: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var editableText by remember(initialSourceText) { mutableStateOf(initialSourceText) }
    var targetLang by remember { mutableStateOf(TranslateTargetLang.TAMIL) }
    var includeInsight by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        if (editableText.isNotBlank()) {
            onRunAiTranslate(referenceLabel, editableText, targetLang, includeInsight)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF7C3AED))
                    Text(uiLanguage.t("AI வேதாகம மொழிபெயர்ப்பு", "AI Bible Translate"))
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = referenceLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF7C3AED)
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TranslateTargetLang.entries.forEachIndexed { idx, langOption ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(idx, TranslateTargetLang.entries.size),
                            selected = targetLang == langOption,
                            onClick = { targetLang = langOption }
                        ) {
                            Text(langOption.labelEn, maxLines = 1)
                        }
                    }
                }

                OutlinedTextField(
                    value = editableText,
                    onValueChange = { editableText = it },
                    label = { Text(uiLanguage.t("வசன உரை", "Verse Text")) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiLanguage.t("மூல மொழிச் சொல் விளக்கம் சேர்", "Include Greek/Hebrew Word Insights"),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = includeInsight, onCheckedChange = { includeInsight = it })
                }

                Button(
                    onClick = { onRunAiTranslate(referenceLabel, editableText, targetLang, includeInsight) },
                    enabled = editableText.isNotBlank() && state !is AiTranslateUiState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_translate_run_btn")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(uiLanguage.t("AI மொழிபெயர்ப்பு & விளக்கம்", "Translate with AI"))
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, Color(0xFF7C3AED).copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (state) {
                            AiTranslateUiState.Idle -> {
                                Text(
                                    text = uiLanguage.t(
                                        "தமிழ், ஆங்கிலம், கன்னடம் மொழிகளில் துல்லியமான AI மொழிபெயர்ப்பு பெற அழுத்தவும்.",
                                        "Tap Translate with AI for Tamil, English & Kannada rendering."
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AiTranslateUiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text(uiLanguage.t("AI சிந்திக்கிறது...", "Analyzing scripture..."))
                                }
                            }
                            is AiTranslateUiState.Streaming -> {
                                Text(text = state.text, style = MaterialTheme.typography.bodyMedium)
                            }
                            is AiTranslateUiState.Success -> {
                                Text(text = state.text, style = MaterialTheme.typography.bodyMedium)
                                TextButton(
                                    onClick = { clipboard.setText(AnnotatedString(state.text)) }
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(uiLanguage.t("நகலெடு", "Copy Result"))
                                }
                            }
                            is AiTranslateUiState.Error -> {
                                Text(
                                    text = state.message,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(uiLanguage.t("மூடு", "Close"))
            }
        }
    )
}
