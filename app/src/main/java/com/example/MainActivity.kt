package com.example

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.data.GoogleDriveModuleFetcher
import com.example.model.AppLanguage
import com.example.model.BibleCatalog
import com.example.model.SidebarSection
import com.example.parser.ModuleType
import com.example.ui.BibleViewModel
import com.example.ui.components.CompareVersesDialog
import com.example.ui.components.CrossReferencesDialog
import com.example.ui.components.NatureDictionaryDialog
import com.example.ui.components.StrongsLookupDialog
import com.example.ui.screens.BibleReaderPane
import com.example.ui.screens.CommentaryPane
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DevotionalsPane
import com.example.ui.screens.ModulesPane
import com.example.ui.screens.NotesPane
import com.example.ui.screens.SettingsPane
import com.example.ui.screens.DictionaryPane
import com.example.ui.t
import com.example.ui.theme.PlayfairDisplayFont
import com.example.ui.theme.TamilBibleTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val viewModel: BibleViewModel = viewModel(
                factory = BibleViewModel.Factory(applicationContext)
            )
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            TamilBibleTheme(
                themeMode = settings.themeMode,
                accentPalette = settings.accentPalette
            ) {
                MjBibleStudyTabletShell(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MjBibleStudyTabletShell(viewModel: BibleViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedSection by viewModel.selectedSection.collectAsStateWithLifecycle()
    val installedModules by viewModel.installedModules.collectAsStateWithLifecycle()
    val readerState by viewModel.readerState.collectAsStateWithLifecycle()
    val scrollToVerse by viewModel.scrollToVerse.collectAsStateWithLifecycle()
    val bibleSearchResults by viewModel.bibleSearchResults.collectAsStateWithLifecycle()
    val readingHistory by viewModel.readingHistory.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()

    val selectedCommentaryId by viewModel.selectedCommentaryModuleId.collectAsStateWithLifecycle()
    val commentaryEntries by viewModel.commentaryEntries.collectAsStateWithLifecycle()
    val commentarySearchQuery by viewModel.commentarySearchQuery.collectAsStateWithLifecycle()

    val dictionaryState by viewModel.dictionaryState.collectAsStateWithLifecycle()
    val popupDictionaryEntry by viewModel.popupDictionaryEntry.collectAsStateWithLifecycle()
    val dictFavorites by viewModel.dictFavorites.collectAsStateWithLifecycle()

    val devotionalState by viewModel.devotionalState.collectAsStateWithLifecycle()
    val devotionalFavorites by viewModel.devotionalFavorites.collectAsStateWithLifecycle()

    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val allHighlights by viewModel.allHighlights.collectAsStateWithLifecycle()

    val googleTranslateState by viewModel.googleTranslateState.collectAsStateWithLifecycle()
    val aiTranslateState by viewModel.aiTranslateState.collectAsStateWithLifecycle()
    val crossRefPopup by viewModel.crossRefPopup.collectAsStateWithLifecycle()
    val comparePopup by viewModel.comparePopup.collectAsStateWithLifecycle()
    val driveSyncState by viewModel.driveSyncState.collectAsStateWithLifecycle()
    val fullTamilOvState by viewModel.fullTamilOvState.collectAsStateWithLifecycle()
    val naturePopupState by viewModel.naturePopupState.collectAsStateWithLifecycle()

    val lang = settings.uiLanguage

    // Keep Screen On support
    DisposableEffect(settings.keepScreenOn) {
        val window = (context as? Activity)?.window
        if (settings.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (selectedSection != null) {
        BackHandler {
            viewModel.selectSection(null)
        }
    }

    fun handleCrossReference(ref: String) {
        val trimmed = ref.trim()
        if (Regex("^[HG]\\d+$", RegexOption.IGNORE_CASE).matches(trimmed)) {
            viewModel.lookupStrongOrTopicPopup(trimmed.uppercase())
            return
        }
        val parsedRef = parseBibleReference(trimmed)
        if (parsedRef != null) {
            viewModel.openPassage(
                bookId = parsedRef.first,
                chapter = parsedRef.second,
                verse = parsedRef.third,
                navigateToBible = true
            )
        } else {
            viewModel.lookupStrongOrTopicPopup(trimmed)
        }
    }

    val bibleModules = remember(installedModules) {
        installedModules.filter { it.typeName == ModuleType.BIBLE.name }
    }
    val commentaryModules = remember(installedModules) {
        installedModules.filter { it.typeName == ModuleType.COMMENTARY.name }
    }
    val dictionaryModules = remember(installedModules) {
        installedModules.filter { it.typeName == ModuleType.DICTIONARY.name }
    }
    val devotionalModules = remember(installedModules) {
        installedModules.filter { it.typeName == ModuleType.DEVOTIONAL.name }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWideSidebar = maxWidth >= 720.dp

            Row(modifier = Modifier.fillMaxSize()) {
                // Permanent Left Sidebar (exact 7-section order)
                PermanentLeftSidebar(
                    selectedSection = selectedSection,
                    uiLanguage = lang,
                    isWide = isWideSidebar,
                    onSelectDashboard = { viewModel.selectSection(null) },
                    onSelectSection = { viewModel.selectSection(it) },
                    onToggleLanguage = {
                        val next = if (lang == AppLanguage.TAMIL) AppLanguage.ENGLISH else AppLanguage.TAMIL
                        viewModel.setUiLanguage(next)
                    }
                )

                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Right Content Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Crossfade(
                        targetState = selectedSection,
                        label = "section_transition"
                    ) { activeSection ->
                        when (activeSection) {
                            null -> DashboardScreen(
                                dailyVerse = viewModel.dailyVerse,
                                settings = settings,
                                todayDevotional = devotionalState.entry,
                                recentNotes = notes,
                                installedModulesCount = installedModules.size,
                                onQuickSearch = { q ->
                                    viewModel.searchBible(q)
                                    viewModel.selectSection(SidebarSection.BIBLE)
                                },
                                onContinueReading = {
                                    viewModel.openPassage(
                                        bookId = settings.lastBookId,
                                        chapter = settings.lastChapter,
                                        verse = settings.lastVerse,
                                        navigateToBible = true
                                    )
                                },
                                onOpenDailyVerseChapter = {
                                    viewModel.openPassage(
                                        bookId = viewModel.dailyVerse.bookId,
                                        chapter = viewModel.dailyVerse.chapter,
                                        verse = viewModel.dailyVerse.verse,
                                        navigateToBible = true
                                    )
                                },
                                onNavigateSection = { viewModel.selectSection(it) }
                            )

                            SidebarSection.BIBLE -> BibleReaderPane(
                                state = readerState,
                                settings = settings,
                                allBibleModules = bibleModules,
                                allCommentaryModules = commentaryModules,
                                searchResults = bibleSearchResults,
                                readingHistory = readingHistory,
                                ttsState = ttsState,
                                googleTranslateState = googleTranslateState,
                                aiTranslateState = aiTranslateState,
                                fullTamilOvState = fullTamilOvState,
                                scrollToVerse = scrollToVerse,
                                onScrollHandled = { viewModel.clearScrollTarget() },
                                onOpenPassage = { bId, ch, vs ->
                                    viewModel.openPassage(bId, ch, vs)
                                },
                                onPrevChapter = { viewModel.goToPreviousChapter() },
                                onNextChapter = { viewModel.goToNextChapter() },
                                onSetParallelModules = { ids -> viewModel.setParallelBibleModules(ids) },
                                onToggleCommentarySplit = { verseNum ->
                                    viewModel.toggleCommentarySplitPane(verseNum)
                                },
                                onSelectCommentaryModule = { id ->
                                    viewModel.selectCommentaryModule(id)
                                },
                                onSearchBible = { q -> viewModel.searchBible(q) },
                                onClearHistory = { viewModel.clearHistory() },
                                onToggleBookmark = { b, c, v, s ->
                                    viewModel.toggleBookmark(b, c, v, s)
                                },
                                onSetHighlightColor = { b, c, v, col, s ->
                                    viewModel.setHighlightColor(b, c, v, col, s)
                                },
                                onToggleVerseUnderline = { b, c, v, s ->
                                    viewModel.toggleVerseUnderline(b, c, v, s)
                                },
                                onToggleVerseItalic = { b, c, v, s ->
                                    viewModel.toggleVerseItalic(b, c, v, s)
                                },
                                onSetVerseTextColor = { b, c, v, hex, s ->
                                    viewModel.setVerseTextColor(b, c, v, hex, s)
                                },
                                onToggleVerseTextBox = { b, c, v, s ->
                                    viewModel.toggleVerseTextBox(b, c, v, s)
                                },
                                onSetWordHighlight = { b, c, v, wIdx, wTxt, col ->
                                    viewModel.setWordHighlight(b, c, v, wIdx, wTxt, col)
                                },
                                onToggleWordUnderline = { b, c, v, wIdx, wTxt ->
                                    viewModel.toggleWordUnderline(b, c, v, wIdx, wTxt)
                                },
                                onToggleWordItalic = { b, c, v, wIdx, wTxt ->
                                    viewModel.toggleWordItalic(b, c, v, wIdx, wTxt)
                                },
                                onSetWordTextColor = { b, c, v, wIdx, wTxt, hex ->
                                    viewModel.setWordTextColor(b, c, v, wIdx, wTxt, hex)
                                },
                                onToggleWordTextBox = { b, c, v, wIdx, wTxt ->
                                    viewModel.toggleWordTextBox(b, c, v, wIdx, wTxt)
                                },
                                onSaveWordNote = { b, c, v, wIdx, wTxt, note ->
                                    viewModel.setWordNote(b, c, v, wIdx, wTxt, note)
                                },
                                onSaveNote = { note -> viewModel.saveNote(note) },
                                onLookupStrongs = { code -> handleCrossReference(code) },
                                onOpenNature = { cat, b, c, v, ta, en ->
                                    viewModel.openNaturePopup(cat, b, c, v, ta, en)
                                },
                                onOpenCrossReferences = { b, c, v ->
                                    viewModel.openCrossReferences(b, c, v)
                                },
                                onCompareVerses = { b, c, v, focus ->
                                    viewModel.openCompareVerses(b, c, v, focus)
                                },
                                onOpenModulesManager = { viewModel.selectSection(SidebarSection.MODULES) },
                                onInstallFullTamilOv = { viewModel.downloadAndInstallFullTamilOv(silentOnFailure = false) },
                                onSyncDriveTamilOv = {
                                    viewModel.syncFromGoogleDriveUrl(GoogleDriveModuleFetcher.DEFAULT_DRIVE_FOLDER_URL)
                                    viewModel.selectSection(SidebarSection.MODULES)
                                },
                                onSelectBuiltInFont = { viewModel.setScriptureFont(it) },
                                onSelectCustomFont = { viewModel.selectCustomFont(it) },
                                onDeleteCustomFont = { viewModel.deleteCustomFont(it) },
                                onImportCustomFont = { viewModel.importCustomFont(it) },
                                onFontSizeChange = { viewModel.setFontSize(it) },
                                onLineSpacingChange = { viewModel.setLineSpacing(it) },
                                onShowVerseNumbersChange = { viewModel.setShowVerseNumbers(it) },
                                onRedLetterChange = { viewModel.setRedLetterWords(it) },
                                onRunGoogleTranslate = { text, target ->
                                    viewModel.translateWithGoogle(text, target)
                                },
                                onRunAiTranslate = { ref, text, target, insight ->
                                    viewModel.translateWithAi(ref, text, target, insight)
                                },
                                onToggleAudio = { startVerse -> viewModel.toggleAudio(startVerse) },
                                onShowMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )

                            SidebarSection.COMMENTARY -> CommentaryPane(
                                commentaryModules = commentaryModules,
                                selectedModuleId = selectedCommentaryId,
                                entries = commentaryEntries,
                                currentBookId = readerState.bookId,
                                currentChapter = readerState.chapter,
                                searchQuery = commentarySearchQuery,
                                settings = settings,
                                onSelectModule = { viewModel.selectCommentaryModule(it) },
                                onSearchChange = { viewModel.updateCommentarySearch(it) },
                                onPrevChapter = { viewModel.goToPreviousChapter() },
                                onNextChapter = { viewModel.goToNextChapter() },
                                onLookupRef = { ref -> handleCrossReference(ref) },
                                onOpenInBible = { b, c, v ->
                                    viewModel.openPassage(b, c, v, navigateToBible = true)
                                }
                            )

                            SidebarSection.DICTIONARY -> DictionaryPane(
                                state = dictionaryState,
                                dictionaryModules = dictionaryModules,
                                favorites = dictFavorites,
                                settings = settings,
                                onSelectModule = { viewModel.selectDictionaryModule(it) },
                                onQueryChange = { viewModel.updateDictionaryQuery(it) },
                                onSelectLetter = { viewModel.selectDictionaryLetter(it) },
                                onSelectEntry = { viewModel.selectDictionaryEntry(it) },
                                onToggleFavorite = { entry, fav ->
                                    viewModel.toggleDictionaryFavorite(entry, fav)
                                },
                                onCrossRefClick = { ref -> handleCrossReference(ref) }
                            )

                            SidebarSection.DEVOTIONALS -> DevotionalsPane(
                                state = devotionalState,
                                devotionalModules = devotionalModules,
                                favorites = devotionalFavorites,
                                settings = settings,
                                onSelectModule = { viewModel.selectDevotionalModule(it) },
                                onSetDate = { m, d -> viewModel.setDevotionalDate(m, d) },
                                onShiftDay = { delta -> viewModel.shiftDevotionalDay(delta) },
                                onToggleFavorite = { entry, fav ->
                                    viewModel.toggleDevotionalFavorite(entry, fav)
                                },
                                onCrossRefClick = { ref -> handleCrossReference(ref) }
                            )

                            SidebarSection.NOTES -> NotesPane(
                                notes = notes,
                                highlights = allHighlights,
                                settings = settings,
                                onSaveNote = { viewModel.saveNote(it) },
                                onDeleteNote = { viewModel.deleteNote(it) },
                                onRemoveHighlight = { b, c, v -> viewModel.removeHighlight(b, c, v) },
                                onOpenVerse = { b, c, v ->
                                    viewModel.openPassage(b, c, v, navigateToBible = true)
                                },
                                onCrossRefClick = { ref -> handleCrossReference(ref) },
                                onExportJson = { viewModel.exportBackupJson() },
                                onExportText = { viewModel.exportNotesText() },
                                onImportJson = { json -> viewModel.importBackupJson(json) },
                                onShowMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )

                            SidebarSection.MODULES -> ModulesPane(
                                modules = installedModules,
                                settings = settings,
                                driveSyncState = driveSyncState,
                                fullTamilOvState = fullTamilOvState,
                                onInstallFullTamilOv = { viewModel.downloadAndInstallFullTamilOv(silentOnFailure = false) },
                                onImportUri = { viewModel.importModuleUri(it) },
                                onScanFolderTree = { viewModel.scanModuleFolder(it) },
                                onSyncDriveUrl = { viewModel.syncFromGoogleDriveUrl(it) },
                                onResetDriveSync = { viewModel.resetDriveSyncState() },
                                onSetDefault = { viewModel.setDefaultModule(it) },
                                onDeleteModule = { viewModel.deleteModule(it) }
                            )

                            SidebarSection.SETTINGS -> SettingsPane(
                                settings = settings,
                                onLanguageChange = { viewModel.setUiLanguage(it) },
                                onThemeChange = { viewModel.setThemeMode(it) },
                                onAccentChange = { viewModel.setAccentPalette(it) },
                                onFontChange = { viewModel.setScriptureFont(it) },
                                onFontSizeChange = { viewModel.setFontSize(it) },
                                onLineSpacingChange = { viewModel.setLineSpacing(it) },
                                onShowVerseNumbersChange = { viewModel.setShowVerseNumbers(it) },
                                onRedLetterChange = { viewModel.setRedLetterWords(it) },
                                onKeepScreenOnChange = { viewModel.setKeepScreenOn(it) },
                                onExportBackupJson = { viewModel.exportBackupJson() },
                                onExportNotesText = { viewModel.exportNotesText() },
                                onImportBackupJson = { viewModel.importBackupJson(it) },
                                onShowMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    val popupEntry = popupDictionaryEntry
    if (popupEntry != null) {
        StrongsLookupDialog(
            entry = popupEntry,
            uiLanguage = lang,
            onCrossRefClick = { ref ->
                viewModel.dismissPopupDictionary()
                handleCrossReference(ref)
            },
            onDismiss = { viewModel.dismissPopupDictionary() }
        )
    }

    val xRefState = crossRefPopup
    if (xRefState != null) {
        CrossReferencesDialog(
            state = xRefState,
            uiLanguage = lang,
            onJumpToVerse = { bId, ch, vs ->
                viewModel.openPassage(bId, ch, vs, navigateToBible = true)
            },
            onDismiss = { viewModel.dismissCrossReferences() }
        )
    }

    val cmpState = comparePopup
    if (cmpState != null) {
        CompareVersesDialog(
            state = cmpState,
            uiLanguage = lang,
            onDismiss = { viewModel.dismissCompareVerses() }
        )
    }

    val natState = naturePopupState
    if (natState != null) {
        NatureDictionaryDialog(
            state = natState,
            uiLanguage = lang,
            onSelectCategory = { viewModel.updateNaturePopupCategory(it) },
            onQueryChange = { viewModel.updateNaturePopupQuery(it) },
            onJumpToRef = { bId, ch, vs ->
                viewModel.openPassage(bId, ch, vs, navigateToBible = true)
            },
            onOpenModulesManager = { viewModel.selectSection(SidebarSection.MODULES) },
            onDismiss = { viewModel.dismissNaturePopup() }
        )
    }
}

@Composable
private fun PermanentLeftSidebar(
    selectedSection: SidebarSection?,
    uiLanguage: AppLanguage,
    isWide: Boolean,
    onSelectDashboard: () -> Unit,
    onSelectSection: (SidebarSection) -> Unit,
    onToggleLanguage: () -> Unit
) {
    val sidebarWidth = if (isWide) 196.dp else 84.dp

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .width(sidebarWidth)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = if (isWide) 10.dp else 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // App Brand / Home Dashboard Button
            val isHomeSelected = selectedSection == null
            Surface(
                onClick = onSelectDashboard,
                shape = RoundedCornerShape(16.dp),
                border = if (isHomeSelected) BorderStroke(2.dp, Color(0xFFF3C64F)) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sidebar_home_dashboard")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0B2358), Color(0xFF1D5BD6))
                            )
                        )
                        .padding(horizontal = if (isWide) 12.dp else 6.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isWide) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Rounded.Home,
                                contentDescription = "Home Dashboard",
                                tint = Color(0xFFF3C64F),
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "MJ Bible",
                                    fontFamily = PlayfairDisplayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = uiLanguage.t("முகப்பு", "Dashboard"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFF3C64F),
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Rounded.Home,
                                contentDescription = "Dashboard",
                                tint = Color(0xFFF3C64F),
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = uiLanguage.t("முகப்பு", "Home"),
                                fontSize = 10.sp,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))

            // 7 Exact Sidebar Sections
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SidebarSection.entries.forEach { section ->
                    val selected = selectedSection == section
                    val accent = Color(section.accentHex)
                    val icon = sectionIcon(section)
                    val label = uiLanguage.t(section.titleTa, section.titleEn)

                    Surface(
                        onClick = { onSelectSection(section) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) accent.copy(alpha = 0.16f) else Color.Transparent,
                        border = if (selected) BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sidebar_${section.name.lowercase()}")
                    ) {
                        if (isWide) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) accent else accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (selected) Color.White else accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) accent else accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (selected) Color.White else accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            // Quick Tamil / English Language Switcher
            Surface(
                onClick = onToggleLanguage,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sidebar_language_toggle")
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isWide) {
                            if (uiLanguage == AppLanguage.TAMIL) "🌐 தமிழ் / EN" else "🌐 EN / தமிழ்"
                        } else {
                            if (uiLanguage == AppLanguage.TAMIL) "தமிழ்" else "EN"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun sectionIcon(section: SidebarSection): ImageVector = when (section) {
    SidebarSection.BIBLE -> Icons.AutoMirrored.Rounded.MenuBook
    SidebarSection.COMMENTARY -> Icons.Rounded.AutoStories
    SidebarSection.DICTIONARY -> Icons.AutoMirrored.Rounded.LibraryBooks
    SidebarSection.DEVOTIONALS -> Icons.Rounded.Favorite
    SidebarSection.NOTES -> Icons.Rounded.EditNote
    SidebarSection.MODULES -> Icons.Rounded.Extension
    SidebarSection.SETTINGS -> Icons.Rounded.Settings
}

private fun parseBibleReference(ref: String): Triple<Int, Int, Int>? {
    val m = Regex("^((?:[1-3]\\s)?[A-Za-z]+)\\s+(\\d+):(\\d+)").find(ref.trim()) ?: return null
    val rawBook = m.groupValues[1].trim()
    val chapter = m.groupValues[2].toIntOrNull() ?: return null
    val verse = m.groupValues[3].toIntOrNull() ?: return null
    val book = BibleCatalog.books.firstOrNull {
        it.englishName.equals(rawBook, ignoreCase = true) ||
            it.englishAbbr.equals(rawBook, ignoreCase = true) ||
            it.englishName.startsWith(rawBook, ignoreCase = true)
    } ?: return null
    return Triple(book.id, chapter, verse)
}
