package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.GTranslate
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiTranslateUiState
import com.example.ai.GoogleTranslateUiState
import com.example.ai.TranslateTargetLang
import com.example.audio.TtsPlaybackState
import com.example.data.BibleEnrichmentCatalog
import com.example.data.NatureCategory
import com.example.data.ParallelVerseRow
import com.example.data.local.InstalledModuleEntity
import com.example.data.local.ReadingHistoryEntity
import com.example.data.local.StudyNoteEntity
import com.example.data.local.VerseHighlightEntity
import com.example.data.local.WordAnnotationEntity
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.AppThemeMode
import com.example.model.BibleCatalog
import com.example.model.HighlightColor
import com.example.model.ScriptureFont
import com.example.model.SidebarSection
import com.example.model.VerseItem
import com.example.parser.ModuleVerse
import com.example.parser.VerseSpan
import com.example.ui.BibleReaderState
import com.example.ui.FullTamilOvUiState
import com.example.ui.components.AiTranslateDialog
import com.example.ui.components.BibleAtlasMapDialog
import com.example.ui.components.BibleQuickPickerDialog
import com.example.ui.components.BibleSearchDialog
import com.example.ui.components.BookPickerBottomSheet
import com.example.ui.components.ChapterPickerBottomSheet
import com.example.ui.components.FontCustomizerDialog
import com.example.ui.components.GoogleTranslateDialog
import com.example.ui.components.NatureItemArtworkThumbnail
import com.example.ui.components.NoteEditorDialog
import com.example.ui.components.ParallelBiblesDialog
import com.example.ui.components.ReadingHistoryDialog
import com.example.ui.components.RichHtmlContent
import com.example.ui.components.VerseActionBottomSheet
import com.example.ui.components.VersePickerBottomSheet
import com.example.ui.components.copyVerseToClipboard
import com.example.ui.components.shareVerseIntent
import com.example.ui.components.tokenizeVerseWords
import com.example.ui.t
import com.example.ui.theme.SkyBottom
import com.example.ui.theme.SunsetMid
import com.example.ui.theme.SunsetTop
import com.example.ui.theme.resolveScriptureFontFamily
import kotlinx.coroutines.launch

@Composable
fun BibleReaderPane(
    state: BibleReaderState,
    settings: AppSettings,
    allBibleModules: List<InstalledModuleEntity>,
    allCommentaryModules: List<InstalledModuleEntity>,
    searchResults: List<ModuleVerse>,
    readingHistory: List<ReadingHistoryEntity>,
    ttsState: TtsPlaybackState,
    googleTranslateState: GoogleTranslateUiState,
    aiTranslateState: AiTranslateUiState,
    fullTamilOvState: FullTamilOvUiState,
    scrollToVerse: Int?,
    onScrollHandled: () -> Unit,
    onOpenPassage: (bookId: Int, chapter: Int, verse: Int?) -> Unit,
    onPrevChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onSetParallelModules: (List<String>) -> Unit,
    onToggleCommentarySplit: (verseNumber: Int?) -> Unit,
    onSelectCommentaryModule: (String) -> Unit,
    onSearchBible: (String) -> Unit,
    onClearHistory: () -> Unit,
    onToggleBookmark: (Int, Int, Int, String) -> Unit,
    onSetHighlightColor: (Int, Int, Int, HighlightColor, String) -> Unit,
    onToggleVerseUnderline: (Int, Int, Int, String) -> Unit,
    onToggleVerseItalic: (Int, Int, Int, String) -> Unit,
    onSetVerseTextColor: (Int, Int, Int, Long, String) -> Unit,
    onToggleVerseTextBox: (Int, Int, Int, String) -> Unit,
    onSetWordHighlight: (Int, Int, Int, Int, String, HighlightColor) -> Unit,
    onToggleWordUnderline: (Int, Int, Int, Int, String) -> Unit,
    onToggleWordItalic: (Int, Int, Int, Int, String) -> Unit,
    onSetWordTextColor: (Int, Int, Int, Int, String, Long) -> Unit,
    onToggleWordTextBox: (Int, Int, Int, Int, String) -> Unit,
    onSaveWordNote: (Int, Int, Int, Int, String, String) -> Unit,
    onSaveNote: (StudyNoteEntity) -> Unit,
    onLookupStrongs: (String) -> Unit,
    onOpenNature: (NatureCategory, Int, Int, Int, String, String) -> Unit,
    onOpenCrossReferences: (Int, Int, Int) -> Unit,
    onCompareVerses: (Int, Int, Int, String?) -> Unit,
    onOpenModulesManager: () -> Unit,
    onInstallFullTamilOv: () -> Unit,
    onSyncDriveTamilOv: () -> Unit,
    onSelectBuiltInFont: (ScriptureFont) -> Unit,
    onSelectCustomFont: (String) -> Unit,
    onDeleteCustomFont: (String) -> Unit,
    onImportCustomFont: (android.net.Uri) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onLineSpacingChange: (Float) -> Unit,
    onShowVerseNumbersChange: (Boolean) -> Unit,
    onRedLetterChange: (Boolean) -> Unit,
    onRunGoogleTranslate: (String, TranslateTargetLang) -> Unit,
    onRunAiTranslate: (String, String, TranslateTargetLang, Boolean) -> Unit,
    onToggleAudio: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = settings.uiLanguage
    val currentBook = BibleCatalog.getBook(state.bookId)

    var showBiblePicker by remember { mutableStateOf(false) }
    var showBookPicker by remember { mutableStateOf(false) }
    var showChapterPicker by remember { mutableStateOf(false) }
    var showVersePicker by remember { mutableStateOf(false) }
    var showParallelDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showFontDialog by remember { mutableStateOf(false) }
    var showGoogleTranslateDialog by remember { mutableStateOf(false) }
    var showAiTranslateDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }

    var selectedVerse by remember { mutableStateOf<Int?>(null) }
    var menuVerseRow by remember { mutableStateOf<ParallelVerseRow?>(null) }
    var noteTargetVerse by remember { mutableStateOf<Int?>(null) }

    // Verse-end dialog state: Bible Map
    var mapPopupRow by remember { mutableStateOf<ParallelVerseRow?>(null) }

    val listState = rememberLazyListState()

    LaunchedEffect(state.bookId, state.chapter, scrollToVerse, state.rows.size) {
        if (scrollToVerse != null && state.rows.isNotEmpty()) {
            val idx = state.rows.indexOfFirst { it.verseNumber == scrollToVerse }
            if (idx >= 0) {
                selectedVerse = scrollToVerse
                listState.animateScrollToItem(idx + 1)
            }
            onScrollHandled()
        }
    }

    val activeVerseRow = remember(selectedVerse, state.rows) {
        state.rows.firstOrNull { it.verseNumber == (selectedVerse ?: 1) } ?: state.rows.firstOrNull()
    }
    val activeVerseTextForTranslate = remember(activeVerseRow, state.activeModules) {
        val row = activeVerseRow
        if (row == null) ""
        else state.activeModules.firstNotNullOfOrNull { mod ->
            row.columns[mod.id]?.parsed?.plainText
        }.orEmpty()
    }
    val activeVerseRefLabel = "${lang.t(currentBook.tamilName, currentBook.englishName)} ${state.chapter}:${activeVerseRow?.verseNumber ?: 1}"

    Column(modifier = modifier.fillMaxSize()) {
        // Bible Top Bar (1. Bibles, 2. Bible Book Select Bar, 3. Word Search, 4. Split 1-4, 5. Font, 6. Google Translate, 7. AI Translate)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Row 1: 1. Bibles | 3. Search | 4. Split (1-4) | 5. Font | 6. Google Translate | 7. AI Translate + Cmt/History/Listen
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 1. Bibles
                    TopActionChip(
                        icon = Icons.Rounded.MenuBook,
                        label = state.activeModules.firstOrNull()?.abbreviation ?: lang.t("வேதாகமம்", "Bibles"),
                        tint = Color(SidebarSection.BIBLE.accentHex),
                        filled = true,
                        onClick = { showBiblePicker = true },
                        modifier = Modifier.testTag("topbar_bibles_btn")
                    )

                    // 3. Word Search
                    TopActionChip(
                        icon = Icons.Rounded.Search,
                        label = lang.t("தேடல்", "Search"),
                        tint = Color(0xFF0F8B6D),
                        filled = false,
                        onClick = { showSearchDialog = true },
                        modifier = Modifier.testTag("bible_search_btn")
                    )

                    // 4. Split [1 to 4 customize]
                    TopActionChip(
                        icon = Icons.Rounded.ViewColumn,
                        label = if (state.activeModules.size > 1) {
                            "${lang.t("பிரிப்பு", "Split")} ${state.activeModules.size}x"
                        } else {
                            lang.t("பிரிப்பு 1–4", "Split 1–4")
                        },
                        tint = Color(SidebarSection.BIBLE.accentHex),
                        filled = state.activeModules.size > 1,
                        onClick = { showParallelDialog = true },
                        modifier = Modifier.testTag("parallel_bibles_btn")
                    )

                    // 5. Font [Add & Adjust]
                    TopActionChip(
                        icon = Icons.Rounded.FormatSize,
                        label = lang.t("எழுத்துரு", "Font"),
                        tint = Color(0xFFD48806),
                        filled = false,
                        onClick = { showFontDialog = true },
                        modifier = Modifier.testTag("topbar_font_btn")
                    )

                    // 6. Google Translate (EN / TA / KN)
                    TopActionChip(
                        icon = Icons.Rounded.GTranslate,
                        label = lang.t("G மொழிபெயர்", "G Translate"),
                        tint = Color(0xFF1A73E8),
                        filled = false,
                        onClick = { showGoogleTranslateDialog = true },
                        modifier = Modifier.testTag("topbar_google_translate_btn")
                    )

                    // 7. AI Translate (Firebase AI Logic)
                    TopActionChip(
                        icon = Icons.Rounded.AutoAwesome,
                        label = lang.t("AI மொழிபெயர்", "AI Translate"),
                        tint = Color(0xFF7C3AED),
                        filled = true,
                        onClick = { showAiTranslateDialog = true },
                        modifier = Modifier.testTag("topbar_ai_translate_btn")
                    )

                    // Commentary Split
                    TopActionChip(
                        icon = Icons.Rounded.MenuBook,
                        label = lang.t("உரை", "Cmt"),
                        tint = Color(SidebarSection.COMMENTARY.accentHex),
                        filled = state.showCommentarySplit,
                        onClick = { onToggleCommentarySplit(null) },
                        modifier = Modifier.testTag("split_commentary_btn")
                    )

                    // Plants / Objects / Animals Graphical Dictionary (MySword Style)
                    TopActionChip(
                        icon = Icons.Rounded.Park,
                        label = lang.t("இயற்கை", "Nature"),
                        tint = Color(NatureCategory.PLANT.badgeHex),
                        filled = false,
                        onClick = {
                            val ta = activeVerseRow?.let { r ->
                                state.activeModules.firstNotNullOfOrNull { m -> r.columns[m.id]?.parsed?.plainText }
                            }.orEmpty()
                            val en = activeVerseRow?.let { r ->
                                state.activeModules.drop(1).firstNotNullOfOrNull { m -> r.columns[m.id]?.parsed?.plainText }
                            } ?: ta
                            onOpenNature(
                                NatureCategory.PLANT,
                                state.bookId,
                                state.chapter,
                                activeVerseRow?.verseNumber ?: 1,
                                ta,
                                en
                            )
                        },
                        modifier = Modifier.testTag("topbar_nature_btn")
                    )

                    IconButton(
                        onClick = { showHistoryDialog = true },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("bible_history_btn")
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = "History")
                    }

                    IconButton(
                        onClick = { onToggleAudio(selectedVerse ?: 1) },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("bible_tts_btn")
                    ) {
                        Icon(
                            imageVector = if (ttsState.isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Listen",
                            tint = if (ttsState.isSpeaking) Color(0xFFD6456B) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Row 2: 2. Bible Book Select Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onPrevChapter,
                        enabled = !(state.bookId == 1 && state.chapter == 1),
                        shape = CircleShape,
                        color = Color(SidebarSection.BIBLE.accentHex),
                        modifier = Modifier.size(36.dp).testTag("bible_prev_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous", tint = Color.White)
                        }
                    }

                    ToolbarPill(
                        text = lang.t(currentBook.tamilName, currentBook.englishName),
                        onClick = { showBookPicker = true },
                        modifier = Modifier.weight(1.5f).testTag("bible_book_picker")
                    )

                    ToolbarPill(
                        text = "${lang.t("அதி.", "Ch.")} ${state.chapter}",
                        onClick = { showChapterPicker = true },
                        modifier = Modifier.weight(0.85f).testTag("bible_chapter_picker")
                    )

                    ToolbarPill(
                        text = "${lang.t("வச.", "Vs.")} ${selectedVerse ?: 1}",
                        onClick = { showVersePicker = true },
                        modifier = Modifier.weight(0.85f).testTag("bible_verse_picker")
                    )

                    Surface(
                        onClick = onNextChapter,
                        enabled = !(state.bookId == 66 && state.chapter == currentBook.chaptersCount),
                        shape = CircleShape,
                        color = Color(SidebarSection.BIBLE.accentHex),
                        modifier = Modifier.size(36.dp).testTag("bible_next_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next", tint = Color.White)
                        }
                    }
                }
            }
        }

        // Main Split-Capable Content Area
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val useHorizontalSplit = state.showCommentarySplit && maxWidth >= 680.dp

            if (state.showCommentarySplit && !useHorizontalSplit) {
                Column(modifier = Modifier.fillMaxSize()) {
                    BibleVersesListPane(
                        state = state,
                        settings = settings,
                        fullTamilOvState = fullTamilOvState,
                        selectedVerse = selectedVerse,
                        ttsState = ttsState,
                        listState = listState,
                        onTapVerse = { v ->
                            selectedVerse = v
                            onToggleCommentarySplit(v)
                        },
                        onOpenVerseMenu = { row -> menuVerseRow = row },
                        onLookupStrongs = onLookupStrongs,
                        onOpenNature = { cat, row ->
                            val rowTexts = state.activeModules.mapNotNull { m -> row.columns[m.id]?.parsed?.plainText }
                            val tTa = rowTexts.firstOrNull().orEmpty()
                            val tEn = rowTexts.drop(1).firstOrNull() ?: tTa
                            onOpenNature(cat, state.bookId, state.chapter, row.verseNumber, tTa, tEn)
                        },
                        onOpenCrossRef = { row -> onOpenCrossReferences(state.bookId, state.chapter, row.verseNumber) },
                        onOpenBibleMap = { row -> mapPopupRow = row },
                        onInstallFullTamilOv = onInstallFullTamilOv,
                        onSyncDriveTamilOv = onSyncDriveTamilOv,
                        onOpenModulesManager = onOpenModulesManager,
                        onOpenGenesis1 = { onOpenPassage(1, 1, 1) },
                        modifier = Modifier.weight(1f)
                    )
                    HorizontalDivider(thickness = 2.dp, color = Color(SidebarSection.COMMENTARY.accentHex))
                    SyncedCommentarySplitPane(
                        state = state,
                        settings = settings,
                        commentaryModules = allCommentaryModules,
                        onSelectModule = onSelectCommentaryModule,
                        onLookupRef = { ref ->
                            if (ref.startsWith("H") || ref.startsWith("G")) {
                                onLookupStrongs(ref)
                            }
                        },
                        onClose = { onToggleCommentarySplit(null) },
                        modifier = Modifier.weight(0.85f)
                    )
                }
            } else {
                Row(modifier = Modifier.fillMaxSize()) {
                    BibleVersesListPane(
                        state = state,
                        settings = settings,
                        fullTamilOvState = fullTamilOvState,
                        selectedVerse = selectedVerse,
                        ttsState = ttsState,
                        listState = listState,
                        onTapVerse = { v ->
                            selectedVerse = v
                            if (state.showCommentarySplit) onToggleCommentarySplit(v)
                        },
                        onOpenVerseMenu = { row -> menuVerseRow = row },
                        onLookupStrongs = onLookupStrongs,
                        onOpenNature = { cat, row ->
                            val rowTexts = state.activeModules.mapNotNull { m -> row.columns[m.id]?.parsed?.plainText }
                            val tTa = rowTexts.firstOrNull().orEmpty()
                            val tEn = rowTexts.drop(1).firstOrNull() ?: tTa
                            onOpenNature(cat, state.bookId, state.chapter, row.verseNumber, tTa, tEn)
                        },
                        onOpenCrossRef = { row -> onOpenCrossReferences(state.bookId, state.chapter, row.verseNumber) },
                        onOpenBibleMap = { row -> mapPopupRow = row },
                        onInstallFullTamilOv = onInstallFullTamilOv,
                        onSyncDriveTamilOv = onSyncDriveTamilOv,
                        onOpenModulesManager = onOpenModulesManager,
                        onOpenGenesis1 = { onOpenPassage(1, 1, 1) },
                        modifier = Modifier.weight(1.3f).fillMaxHeight()
                    )

                    if (useHorizontalSplit) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(Color(SidebarSection.COMMENTARY.accentHex).copy(alpha = 0.5f))
                        )
                        SyncedCommentarySplitPane(
                            state = state,
                            settings = settings,
                            commentaryModules = allCommentaryModules,
                            onSelectModule = onSelectCommentaryModule,
                            onLookupRef = { ref ->
                                if (ref.startsWith("H") || ref.startsWith("G")) {
                                    onLookupStrongs(ref)
                                }
                            },
                            onClose = { onToggleCommentarySplit(null) },
                            modifier = Modifier.weight(0.95f).fillMaxHeight()
                        )
                    }
                }
            }
        }
    }

    if (showBiblePicker) {
        BibleQuickPickerDialog(
            bibleModules = allBibleModules,
            activeIds = state.activeModules.map { it.id },
            uiLanguage = lang,
            fullTamilOvState = fullTamilOvState,
            onInstallFullTamilOv = onInstallFullTamilOv,
            onSelectSingleBible = { id -> onSetParallelModules(listOf(id)) },
            onOpenParallelDialog = { showParallelDialog = true },
            onOpenModulesManager = onOpenModulesManager,
            onDismiss = { showBiblePicker = false }
        )
    }

    if (showBookPicker) {
        BookPickerBottomSheet(
            currentBookId = state.bookId,
            onSelectBook = { b -> onOpenPassage(b.id, 1, 1) },
            onDismiss = { showBookPicker = false }
        )
    }

    if (showChapterPicker) {
        ChapterPickerBottomSheet(
            currentBook = currentBook,
            currentChapter = state.chapter,
            onSelectChapter = { ch -> onOpenPassage(state.bookId, ch, 1) },
            onOpenAllBooks = {
                showChapterPicker = false
                showBookPicker = true
            },
            onDismiss = { showChapterPicker = false }
        )
    }

    if (showVersePicker) {
        VersePickerBottomSheet(
            book = currentBook,
            chapter = state.chapter,
            verseCount = state.rows.size.coerceAtLeast(1),
            selectedVerse = selectedVerse ?: 1,
            onSelectVerse = { v ->
                selectedVerse = v
                val idx = state.rows.indexOfFirst { it.verseNumber == v }
                if (idx >= 0) scope.launch { listState.animateScrollToItem(idx + 1) }
            },
            onDismiss = { showVersePicker = false }
        )
    }

    if (showParallelDialog) {
        ParallelBiblesDialog(
            bibleModules = allBibleModules,
            activeIds = state.activeModules.map { it.id },
            uiLanguage = lang,
            onApply = onSetParallelModules,
            onDismiss = { showParallelDialog = false }
        )
    }

    if (showSearchDialog) {
        BibleSearchDialog(
            results = searchResults,
            uiLanguage = lang,
            onSearch = onSearchBible,
            onSelectResult = { bId, ch, vs -> onOpenPassage(bId, ch, vs) },
            onDismiss = { showSearchDialog = false }
        )
    }

    if (showFontDialog) {
        FontCustomizerDialog(
            settings = settings,
            onSelectBuiltInFont = onSelectBuiltInFont,
            onSelectCustomFont = onSelectCustomFont,
            onDeleteCustomFont = onDeleteCustomFont,
            onImportFontUri = onImportCustomFont,
            onFontSizeChange = onFontSizeChange,
            onLineSpacingChange = onLineSpacingChange,
            onShowVerseNumbersChange = onShowVerseNumbersChange,
            onRedLetterChange = onRedLetterChange,
            onDismiss = { showFontDialog = false }
        )
    }

    if (showGoogleTranslateDialog) {
        GoogleTranslateDialog(
            referenceLabel = activeVerseRefLabel,
            initialSourceText = activeVerseTextForTranslate,
            state = googleTranslateState,
            uiLanguage = lang,
            onTranslate = onRunGoogleTranslate,
            onDismiss = { showGoogleTranslateDialog = false }
        )
    }

    if (showAiTranslateDialog) {
        AiTranslateDialog(
            referenceLabel = activeVerseRefLabel,
            initialSourceText = activeVerseTextForTranslate,
            state = aiTranslateState,
            uiLanguage = lang,
            onRunAiTranslate = onRunAiTranslate,
            onDismiss = { showAiTranslateDialog = false }
        )
    }

    if (showHistoryDialog) {
        ReadingHistoryDialog(
            history = readingHistory,
            uiLanguage = lang,
            onSelect = { bId, ch, vs -> onOpenPassage(bId, ch, vs) },
            onClear = onClearHistory,
            onDismiss = { showHistoryDialog = false }
        )
    }

    // Verse Number Tap / Long-Press Action Menu (1. Word | 2. Whole Verse -> a..i)
    val actionRow = menuVerseRow
    if (actionRow != null) {
        val firstText = state.activeModules.firstNotNullOfOrNull { mod ->
            actionRow.columns[mod.id]?.parsed?.plainText
        }.orEmpty()
        val secondText = state.activeModules.drop(1).firstNotNullOfOrNull { mod ->
            actionRow.columns[mod.id]?.parsed?.plainText
        }.orEmpty()

        val verseItem = VerseItem(
            bookId = state.bookId,
            chapter = state.chapter,
            verse = actionRow.verseNumber,
            tamilText = firstText,
            englishText = secondText,
            isBookmarked = actionRow.isBookmarked,
            highlightColor = actionRow.highlightColor
        )

        VerseActionBottomSheet(
            book = currentBook,
            chapter = state.chapter,
            verseItem = verseItem,
            verseStyle = actionRow.verseStyle,
            wordAnnotations = actionRow.wordAnnotations,
            onToggleBookmark = {
                onToggleBookmark(state.bookId, state.chapter, actionRow.verseNumber, firstText)
            },
            onSelectHighlight = { color ->
                onSetHighlightColor(state.bookId, state.chapter, actionRow.verseNumber, color, firstText)
            },
            onToggleVerseUnderline = {
                onToggleVerseUnderline(state.bookId, state.chapter, actionRow.verseNumber, firstText)
            },
            onToggleVerseItalic = {
                onToggleVerseItalic(state.bookId, state.chapter, actionRow.verseNumber, firstText)
            },
            onSetVerseTextColor = { hex ->
                onSetVerseTextColor(state.bookId, state.chapter, actionRow.verseNumber, hex, firstText)
            },
            onToggleVerseTextBox = {
                onToggleVerseTextBox(state.bookId, state.chapter, actionRow.verseNumber, firstText)
            },
            onSetWordHighlight = { wIdx, wText, col ->
                onSetWordHighlight(state.bookId, state.chapter, actionRow.verseNumber, wIdx, wText, col)
            },
            onToggleWordUnderline = { wIdx, wText ->
                onToggleWordUnderline(state.bookId, state.chapter, actionRow.verseNumber, wIdx, wText)
            },
            onToggleWordItalic = { wIdx, wText ->
                onToggleWordItalic(state.bookId, state.chapter, actionRow.verseNumber, wIdx, wText)
            },
            onSetWordTextColor = { wIdx, wText, hex ->
                onSetWordTextColor(state.bookId, state.chapter, actionRow.verseNumber, wIdx, wText, hex)
            },
            onToggleWordTextBox = { wIdx, wText ->
                onToggleWordTextBox(state.bookId, state.chapter, actionRow.verseNumber, wIdx, wText)
            },
            onSaveWordNote = { wIdx, wText, note ->
                onSaveWordNote(state.bookId, state.chapter, actionRow.verseNumber, wIdx, wText, note)
            },
            onCopyWord = { wText ->
                val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val ref = "${currentBook.tamilName} (${currentBook.englishName}) ${state.chapter}:${actionRow.verseNumber}"
                clip?.setPrimaryClip(ClipData.newPlainText("Bible Word", "$wText — $ref"))
                onShowMessage(lang.t("வார்த்தை நகலெடுக்கப்பட்டது: $wText", "Copied word: $wText"))
            },
            onShareWord = { wText ->
                shareVerseIntent(
                    context,
                    "${currentBook.tamilName} ${state.chapter}:${actionRow.verseNumber}",
                    "${currentBook.englishName} ${state.chapter}:${actionRow.verseNumber}",
                    wText,
                    ""
                )
            },
            onCompare = { focusWord ->
                onCompareVerses(state.bookId, state.chapter, actionRow.verseNumber, focusWord)
            },
            onAddNote = {
                noteTargetVerse = actionRow.verseNumber
                menuVerseRow = null
            },
            onOpenCommentary = {
                menuVerseRow = null
                onToggleCommentarySplit(actionRow.verseNumber)
            },
            onSpeakFromHere = {
                menuVerseRow = null
                onToggleAudio(actionRow.verseNumber)
            },
            onCopy = {
                copyVerseToClipboard(context, currentBook, state.chapter, verseItem)
                menuVerseRow = null
                onShowMessage(lang.t("வசனம் நகலெடுக்கப்பட்டது", "Verse copied"))
            },
            onShare = {
                shareVerseIntent(
                    context,
                    "${currentBook.tamilName} ${state.chapter}:${actionRow.verseNumber}",
                    "${currentBook.englishName} ${state.chapter}:${actionRow.verseNumber}",
                    firstText,
                    secondText
                )
            },
            onDismiss = { menuVerseRow = null }
        )
    }

    val nVerse = noteTargetVerse
    if (nVerse != null) {
        NoteEditorDialog(
            initialNote = null,
            linkedBookId = state.bookId,
            linkedChapter = state.chapter,
            linkedVerse = nVerse,
            uiLanguage = lang,
            onSave = onSaveNote,
            onDismiss = { noteTargetVerse = null }
        )
    }

    // Verse-End Interactive Bible Atlas Map Popup
    val mapRow = mapPopupRow
    if (mapRow != null) {
        val rowTexts = state.activeModules.mapNotNull { mod -> mapRow.columns[mod.id]?.parsed?.plainText }
        val textTa = rowTexts.firstOrNull().orEmpty()
        val textEn = rowTexts.drop(1).firstOrNull() ?: textTa
        BibleAtlasMapDialog(
            bookId = state.bookId,
            chapter = state.chapter,
            verse = mapRow.verseNumber,
            textTa = textTa,
            textEn = textEn,
            uiLanguage = lang,
            onJumpToVerse = { bId, ch, vs -> onOpenPassage(bId, ch, vs) },
            onDismiss = { mapPopupRow = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun BibleVersesListPane(
    state: BibleReaderState,
    settings: AppSettings,
    fullTamilOvState: FullTamilOvUiState,
    selectedVerse: Int?,
    ttsState: TtsPlaybackState,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onTapVerse: (Int) -> Unit,
    onOpenVerseMenu: (ParallelVerseRow) -> Unit,
    onLookupStrongs: (String) -> Unit,
    onOpenNature: (NatureCategory, ParallelVerseRow) -> Unit,
    onOpenCrossRef: (ParallelVerseRow) -> Unit,
    onOpenBibleMap: (ParallelVerseRow) -> Unit,
    onInstallFullTamilOv: () -> Unit,
    onSyncDriveTamilOv: () -> Unit,
    onOpenModulesManager: () -> Unit,
    onOpenGenesis1: () -> Unit,
    modifier: Modifier = Modifier
) {
    val book = BibleCatalog.getBook(state.bookId)
    val lang = settings.uiLanguage
    val activeFontFamily = resolveScriptureFontFamily(settings)

    if (state.isLoading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Warm Sunset-to-Sky Chapter Banner
        item(key = "banner_${state.bookId}_${state.chapter}") {
            val isDark = settings.themeMode == AppThemeMode.DARK
            val brush = if (isDark) {
                Brush.verticalGradient(listOf(Color(0xFF162447), Color(0xFF1F4068), Color(0xFF10192D)))
            } else {
                Brush.verticalGradient(listOf(SunsetTop, SunsetMid, SkyBottom))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(brush)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) Color(0xFF0E1729).copy(alpha = 0.92f) else Color(0xFFF6F1EA).copy(alpha = 0.94f),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${lang.t(book.tamilName, book.englishName)} ${state.chapter}",
                            fontFamily = activeFontFamily,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFFF3C64F) else Color(0xFF10203A)
                        )
                        if (state.activeModules.size > 1) {
                            Text(
                                text = state.activeModules.joinToString("  |  ") { it.abbreviation },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDark) Color(0xFFAAB8D6) else Color(0xFF475569)
                            )
                        }
                    }
                }
            }

            if (fullTamilOvState is FullTamilOvUiState.Downloading) {
                Surface(
                    color = Color(0xFF0F8B6D).copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = lang.t(
                                "முழு தமிழ் OV (66 புத்தகங்கள்) ஆஃப்லைன் தொகுதி உருவாக்கப்படுகிறது: ${fullTamilOvState.bookName} (${fullTamilOvState.completedBooks}/${fullTamilOvState.totalBooks})",
                                "Building 66-book Tamil OV Offline SQLite3: ${fullTamilOvState.bookName} (${fullTamilOvState.completedBooks}/${fullTamilOvState.totalBooks})"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF0F8B6D)
                        )
                        LinearProgressIndicator(
                            progress = {
                                (fullTamilOvState.completedBooks.toFloat() / fullTamilOvState.totalBooks.coerceAtLeast(1)).coerceIn(0f, 1f)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            color = Color(0xFF0F8B6D)
                        )
                    }
                }
            }

            if (state.rows.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, Color(0xFF0F8B6D).copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = Color(0xFF0F8B6D),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = lang.t(
                                "இந்த அதிகாரம் தற்போதுள்ள மாதிரி (Sample) தொகுதியில் இல்லை.",
                                "This chapter is not inside the initial 6-chapter sample."
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = lang.t(
                                "முழு 66 புத்தகங்கள் (1,189 அதிகாரங்கள்) தமிழ் OV வேதாகமத்தை ஆஃப்லைனில் நிறுவ கீழே தட்டவும், அல்லது உங்கள் Google Drive கோப்புறையிலிருந்து .SQLite3 கோப்பை இறக்கவும்.",
                                "Tap below to install the complete 66-book (1,189 chapters) Tamil OV Bible offline, or import your custom .SQLite3 from Google Drive."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onInstallFullTamilOv,
                                enabled = fullTamilOvState !is FullTamilOvUiState.Downloading,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F8B6D)),
                                modifier = Modifier.testTag("empty_chapter_install_full_btn")
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (fullTamilOvState is FullTamilOvUiState.Downloading) {
                                        lang.t(
                                            "${fullTamilOvState.completedBooks}/${fullTamilOvState.totalBooks}...",
                                            "Downloading ${fullTamilOvState.completedBooks}/${fullTamilOvState.totalBooks}..."
                                        )
                                    } else {
                                        lang.t("முழு தமிழ் OV (66 புத்தகங்கள்)", "Download Full Tamil OV (66 Books)")
                                    }
                                )
                            }
                            OutlinedButton(
                                onClick = onSyncDriveTamilOv,
                                modifier = Modifier.testTag("empty_chapter_sync_drive_btn")
                            ) {
                                Text(lang.t("Drive / கோப்பு இறக்கு", "Drive Sync / Import File"))
                            }
                            OutlinedButton(
                                onClick = onOpenModulesManager,
                                modifier = Modifier.testTag("empty_chapter_modules_btn")
                            ) {
                                Text(lang.t("தொகுதிகள்", "Modules"))
                            }
                            OutlinedButton(
                                onClick = onOpenGenesis1,
                                modifier = Modifier.testTag("empty_chapter_genesis1_btn")
                            ) {
                                Text(lang.t("ஆதியாகமம் 1", "Genesis 1"))
                            }
                        }
                    }
                }
            }
        }

        items(state.rows, key = { it.verseNumber }) { row ->
            val isSelected = selectedVerse == row.verseNumber
            val isSpoken = ttsState.isSpeaking && ttsState.activeVerseNumber == row.verseNumber
            val bg = when {
                isSpoken -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                row.highlightColor != HighlightColor.NONE -> Color(row.highlightColor.hex)
                else -> Color.Transparent
            }
            val verseStyle = row.verseStyle
            val rowTextTa = state.activeModules.firstNotNullOfOrNull { row.columns[it.id]?.parsed?.plainText }.orEmpty()
            val rowTextEn = state.activeModules.drop(1).firstNotNullOfOrNull { row.columns[it.id]?.parsed?.plainText } ?: rowTextTa
            val natureMatches = remember(rowTextTa, rowTextEn, state.bookId, state.chapter, row.verseNumber) {
                BibleEnrichmentCatalog.findNatureForVerse(rowTextTa, rowTextEn, state.bookId, state.chapter, row.verseNumber)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bg)
                    .combinedClickable(
                        onClick = { onTapVerse(row.verseNumber) },
                        onLongClick = { onOpenVerseMenu(row) }
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("reader_verse_${row.verseNumber}"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (settings.showVerseNumbers) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Tapping verse number directly opens 1. Word / 2. Whole Verse (a..i) Menu!
                            Surface(
                                onClick = { onOpenVerseMenu(row) },
                                shape = RoundedCornerShape(9.dp),
                                color = Color(SidebarSection.BIBLE.accentHex),
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("verse_num_tap_${row.verseNumber}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = row.verseNumber.toString(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                            if (row.isBookmarked) {
                                Icon(
                                    Icons.Rounded.Bookmark,
                                    contentDescription = "Bookmarked",
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // 1 to 4 Parallel Bible Columns
                    val textColumnsBoxModifier = if (verseStyle?.hasTextBox == true) {
                        Modifier
                            .weight(1f)
                            .border(
                                width = 1.5.dp,
                                color = Color(SidebarSection.BIBLE.accentHex),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.7f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(10.dp)
                    } else {
                        Modifier.weight(1f)
                    }

                    Row(
                        modifier = textColumnsBoxModifier,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        state.activeModules.forEachIndexed { idx, mod ->
                            val mv = row.columns[mod.id]
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (state.activeModules.size > 1) {
                                    Text(
                                        text = mod.abbreviation,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (mv != null) {
                                    mv.parsed.headings.forEach { heading ->
                                        Text(
                                            text = heading,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    val wordMap = if (idx == 0 && row.wordAnnotations.isNotEmpty()) {
                                        row.wordAnnotations.associateBy { it.wordIndex }
                                    } else {
                                        emptyMap()
                                    }

                                    Text(
                                        text = buildRichVerseAnnotatedString(
                                            mv = mv,
                                            verseStyle = verseStyle,
                                            wordAnnotations = wordMap,
                                            redLetterEnabled = settings.redLetterWords,
                                            redLetterColor = MaterialTheme.colorScheme.tertiary
                                        ),
                                        fontFamily = activeFontFamily,
                                        fontSize = settings.fontSizeSp.sp,
                                        lineHeight = (settings.fontSizeSp * settings.lineSpacing).sp,
                                        color = if ((verseStyle?.textColorHex ?: 0L) != 0L) {
                                            Color(verseStyle!!.textColorHex)
                                        } else {
                                            MaterialTheme.colorScheme.onBackground
                                        }
                                    )

                                    // Render Text-Boxed Words & Word Notes cleanly below when annotated
                                    if (idx == 0) {
                                        val boxedOrNoted = row.wordAnnotations.filter { it.hasTextBox || it.noteText.isNotBlank() }
                                        if (boxedOrNoted.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                boxedOrNoted.forEach { ann ->
                                                    Surface(
                                                        onClick = { onOpenVerseMenu(row) },
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                        border = if (ann.hasTextBox) {
                                                            BorderStroke(1.5.dp, Color(SidebarSection.BIBLE.accentHex))
                                                        } else {
                                                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                                        }
                                                    ) {
                                                        Text(
                                                            text = buildString {
                                                                append(ann.wordText)
                                                                if (ann.noteText.isNotBlank()) append(": ${ann.noteText}")
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (mv.parsed.strongsCodes.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            mv.parsed.strongsCodes.forEach { code ->
                                                AssistChip(
                                                    onClick = { onLookupStrongs(code) },
                                                    label = {
                                                        Text(
                                                            text = code,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color(SidebarSection.DICTIONARY.accentHex)
                                                        )
                                                    },
                                                    modifier = Modifier.height(28.dp)
                                                )
                                            }
                                        }
                                    }

                                    mv.parsed.footnotes.forEach { note ->
                                        Text(
                                            text = "※ $note",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "—",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (idx < state.activeModules.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(48.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                )
                            }
                        }
                    }
                }

                // MySword-Style Contextual Verse-End Symbols:
                // Plants 🌿, Objects 🏺, Animals 🐑 appear contextually when matched in the verse,
                // complete with crisp mini artwork thumbnails, alongside Cross-Refs 🔗 & Bible Map 🗺️.
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = if (settings.showVerseNumbers) 44.dp else 0.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (natureMatches.plants.isNotEmpty()) {
                        val firstPlant = natureMatches.plants.first()
                        val extra = natureMatches.plants.size - 1
                        val baseName = lang.t(
                            firstPlant.nameTa.substringBefore(" ").substringBefore(","),
                            firstPlant.nameEn.substringBefore(" ").substringBefore(",")
                        )
                        MySwordVerseNaturePill(
                            entryId = firstPlant.id,
                            category = NatureCategory.PLANT,
                            symbol = "🌿",
                            label = if (extra > 0) "$baseName +$extra" else baseName,
                            onClick = { onOpenNature(NatureCategory.PLANT, row) },
                            testTag = "verse_end_plant_${row.verseNumber}"
                        )
                    }
                    if (natureMatches.objects.isNotEmpty()) {
                        val firstObj = natureMatches.objects.first()
                        val extra = natureMatches.objects.size - 1
                        val baseName = lang.t(
                            firstObj.nameTa.substringBefore(" ").substringBefore(","),
                            firstObj.nameEn.substringBefore(" ").substringBefore(",")
                        )
                        MySwordVerseNaturePill(
                            entryId = firstObj.id,
                            category = NatureCategory.OBJECT,
                            symbol = "🏺",
                            label = if (extra > 0) "$baseName +$extra" else baseName,
                            onClick = { onOpenNature(NatureCategory.OBJECT, row) },
                            testTag = "verse_end_object_${row.verseNumber}"
                        )
                    }
                    if (natureMatches.animals.isNotEmpty()) {
                        val firstAnimal = natureMatches.animals.first()
                        val extra = natureMatches.animals.size - 1
                        val baseName = lang.t(
                            firstAnimal.nameTa.substringBefore(" ").substringBefore("/"),
                            firstAnimal.nameEn.substringBefore(" ").substringBefore("/")
                        )
                        MySwordVerseNaturePill(
                            entryId = firstAnimal.id,
                            category = NatureCategory.ANIMAL,
                            symbol = "🐑",
                            label = if (extra > 0) "$baseName +$extra" else baseName,
                            onClick = { onOpenNature(NatureCategory.ANIMAL, row) },
                            testTag = "verse_end_animal_${row.verseNumber}"
                        )
                    }
                    VerseEndIconPill(
                        icon = Icons.Rounded.Link,
                        label = lang.t("குறுக்கு", "Ref"),
                        accentColor = Color(0xFF0284C7),
                        onClick = { onOpenCrossRef(row) },
                        testTag = "verse_end_xref_${row.verseNumber}"
                    )
                    VerseEndIconPill(
                        icon = Icons.Rounded.Map,
                        label = lang.t("படம்", "Map"),
                        accentColor = Color(0xFF0F8B6D),
                        onClick = { onOpenBibleMap(row) },
                        testTag = "verse_end_map_${row.verseNumber}"
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 14.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
        }
    }
}

@Composable
private fun TopActionChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (filled) tint else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (!filled) BorderStroke(1.dp, tint.copy(alpha = 0.35f)) else null,
        modifier = modifier.height(36.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (filled) Color.White else tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = if (filled) Color.White else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MySwordVerseNaturePill(
    entryId: String,
    category: NatureCategory,
    symbol: String,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    val accentColor = Color(category.badgeHex)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            NatureItemArtworkThumbnail(
                entryId = entryId,
                category = category,
                contentDescription = label,
                size = 20.dp
            )
            Text(text = symbol, fontSize = 12.sp)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VerseEndIconPill(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = accentColor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

private fun buildRichVerseAnnotatedString(
    mv: ModuleVerse,
    verseStyle: VerseHighlightEntity?,
    wordAnnotations: Map<Int, WordAnnotationEntity>,
    redLetterEnabled: Boolean,
    redLetterColor: Color
): AnnotatedString {
    val verseDeco = if (verseStyle?.isUnderlined == true) TextDecoration.Underline else TextDecoration.None
    val verseItalic = verseStyle?.isItalic == true

    // If per-word styling exists on this column, render tokenized words with combined verse + word styles
    if (wordAnnotations.isNotEmpty()) {
        val tokens = tokenizeVerseWords(mv.parsed.plainText)
        return buildAnnotatedString {
            tokens.forEachIndexed { idx, word ->
                val ann = wordAnnotations[idx]
                val hl = ann?.highlightColorName?.let {
                    runCatching { HighlightColor.valueOf(it) }.getOrDefault(HighlightColor.NONE)
                } ?: HighlightColor.NONE

                val spanItalic = if (ann?.isItalic == true || verseItalic) FontStyle.Italic else FontStyle.Normal
                val spanDeco = if (ann?.isUnderlined == true || verseStyle?.isUnderlined == true) {
                    TextDecoration.Underline
                } else {
                    TextDecoration.None
                }
                val spanColor = when {
                    (ann?.textColorHex ?: 0L) != 0L -> Color(ann!!.textColorHex)
                    else -> Color.Unspecified
                }
                val spanBg = when {
                    hl != HighlightColor.NONE -> Color(hl.hex).copy(alpha = 0.8f)
                    ann?.hasTextBox == true -> Color(0x281D5BD6)
                    else -> Color.Unspecified
                }

                withStyle(
                    SpanStyle(
                        fontStyle = spanItalic,
                        fontWeight = if (ann?.hasTextBox == true) FontWeight.SemiBold else FontWeight.Normal,
                        textDecoration = spanDeco,
                        color = spanColor,
                        background = spanBg
                    )
                ) {
                    append(word)
                }
                if (idx < tokens.lastIndex) append(" ")
            }
        }
    }

    return buildAnnotatedString {
        for (span in mv.parsed.spans) {
            when (span) {
                is VerseSpan.Text -> {
                    if (span.isHeading) continue
                    withStyle(
                        SpanStyle(
                            fontStyle = if (span.isItalic || verseItalic) FontStyle.Italic else FontStyle.Normal,
                            fontWeight = if (span.isEmphasis) FontWeight.SemiBold else FontWeight.Normal,
                            textDecoration = verseDeco,
                            color = if (span.isRedLetter && redLetterEnabled) redLetterColor else Color.Unspecified
                        )
                    ) {
                        append(span.content)
                    }
                }
                is VerseSpan.ParagraphBreak -> append("\n")
                is VerseSpan.Footnote -> {
                    withStyle(SpanStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold)) {
                        append("[${span.marker}]")
                    }
                }
                is VerseSpan.Note, is VerseSpan.StrongsTag -> Unit
            }
        }
    }
}

@Composable
private fun SyncedCommentarySplitPane(
    state: BibleReaderState,
    settings: AppSettings,
    commentaryModules: List<InstalledModuleEntity>,
    onSelectModule: (String) -> Unit,
    onLookupRef: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = settings.uiLanguage
    val book = BibleCatalog.getBook(state.bookId)

    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Surface(
            color = Color(SidebarSection.COMMENTARY.accentHex).copy(alpha = 0.14f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lang.t("விளக்கவுரை", "Synced Commentary"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(SidebarSection.COMMENTARY.accentHex)
                    )
                    Text(
                        text = "${lang.t(book.tamilName, book.englishName)} ${state.chapter}" +
                            (state.selectedVerseForSplit?.let { ":$it" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close split commentary")
                }
            }
        }

        if (commentaryModules.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                commentaryModules.forEach { mod ->
                    val selected = mod.id == state.splitCommentaryModule?.id
                    Surface(
                        onClick = { onSelectModule(mod.id) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) Color(SidebarSection.COMMENTARY.accentHex) else MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = mod.abbreviation,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.splitCommentaryEntries.isEmpty()) {
                item {
                    Text(
                        text = lang.t(
                            "இந்த அதிகாரத்திற்கு விளக்கவுரை குறிப்புகள் இல்லை.",
                            "No commentary entries for this passage."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(state.splitCommentaryEntries, key = { it.id }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${lang.t(book.tamilName, book.englishName)} ${entry.chapterFrom}:${entry.verseFrom}" +
                                    if (entry.verseTo > entry.verseFrom) "-${entry.verseTo}" else "",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(SidebarSection.COMMENTARY.accentHex)
                            )
                            RichHtmlContent(
                                html = entry.htmlText,
                                fontSizeSp = (settings.fontSizeSp - 2f).coerceAtLeast(13f),
                                onCrossRefClick = onLookupRef
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolbarPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.height(38.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
