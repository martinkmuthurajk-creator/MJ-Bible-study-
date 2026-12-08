package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.AiTranslateUiState
import com.example.ai.BibleAiTranslator
import com.example.ai.GoogleTranslateUiState
import com.example.ai.TranslateTargetLang
import com.example.audio.ScriptureTtsManager
import com.example.audio.TtsPlaybackState
import com.example.data.BackupManager
import com.example.data.BibleStudyRepository
import com.example.data.CrossRefItem
import com.example.data.DriveFolderListingResult
import com.example.data.FolderScanSummary
import com.example.data.FullTamilOvInstaller
import com.example.data.GoogleDriveModuleFetcher
import com.example.data.ModuleImportResult
import com.example.data.ModuleManager
import com.example.data.NatureCategory
import com.example.data.ParallelVerseRow
import com.example.data.VerseComparisonItem
import com.example.data.local.BibleDatabase
import com.example.data.local.FavoriteEntryEntity
import com.example.data.local.InstalledModuleEntity
import com.example.data.local.ReadingHistoryEntity
import com.example.data.local.ReadingPreferencesRepository
import com.example.data.local.StudyNoteEntity
import com.example.data.local.VerseHighlightEntity
import com.example.model.AccentPalette
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.AppThemeMode
import com.example.model.BibleCatalog
import com.example.model.DailyVerse
import com.example.model.HighlightColor
import com.example.model.ScriptureFont
import com.example.model.SidebarSection
import com.example.model.VerseItem
import com.example.parser.ModuleCommentaryEntry
import com.example.parser.ModuleDevotionalEntry
import com.example.parser.ModuleDictionaryEntry
import com.example.parser.ModuleType
import com.example.parser.ModuleVerse
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class BibleReaderState(
    val bookId: Int = 1,
    val chapter: Int = 1,
    val activeModules: List<InstalledModuleEntity> = emptyList(),
    val rows: List<ParallelVerseRow> = emptyList(),
    val isLoading: Boolean = true,
    val showCommentarySplit: Boolean = false,
    val splitCommentaryModule: InstalledModuleEntity? = null,
    val splitCommentaryEntries: List<ModuleCommentaryEntry> = emptyList(),
    val selectedVerseForSplit: Int? = null
)

data class DictionaryUiState(
    val activeModule: InstalledModuleEntity? = null,
    val query: String = "",
    val selectedLetter: String? = null,
    val entries: List<ModuleDictionaryEntry> = emptyList(),
    val selectedEntry: ModuleDictionaryEntry? = null,
    val historyWords: List<String> = emptyList(),
    val isLoading: Boolean = false
)

data class DevotionalUiState(
    val activeModule: InstalledModuleEntity? = null,
    val month: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
    val day: Int = Calendar.getInstance().get(Calendar.DAY_OF_MONTH),
    val dayOfYear: Int = Calendar.getInstance().get(Calendar.DAY_OF_YEAR),
    val entry: ModuleDevotionalEntry? = null,
    val isLoading: Boolean = false
)

data class CrossRefDialogState(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val items: List<CrossRefItem> = emptyList(),
    val isLoading: Boolean = true
)

data class CompareVersesDialogState(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val focusWord: String? = null,
    val items: List<VerseComparisonItem> = emptyList(),
    val isLoading: Boolean = true
)

sealed interface DriveSyncUiState {
    data object Idle : DriveSyncUiState
    data class Fetching(val statusText: String) : DriveSyncUiState
    data class Success(val importedNames: List<String>, val skippedCount: Int) : DriveSyncUiState
    data class AuthOrBrowserRequired(val folderUrl: String) : DriveSyncUiState
    data class Error(val message: String) : DriveSyncUiState
}

sealed interface FullTamilOvUiState {
    data object Checking : FullTamilOvUiState
    data object NotInstalled : FullTamilOvUiState
    data class Downloading(val completedBooks: Int, val totalBooks: Int, val bookName: String) : FullTamilOvUiState
    data object Installed : FullTamilOvUiState
    data class Error(val message: String) : FullTamilOvUiState
}

data class NaturePopupUiState(
    val category: NatureCategory,
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val textTa: String,
    val textEn: String,
    val query: String = "",
    val dbMatches: List<BibleStudyRepository.NatureDictDbMatch> = emptyList(),
    val isLoadingDb: Boolean = false
)

class BibleViewModel(
    private val repository: BibleStudyRepository,
    private val moduleManager: ModuleManager,
    private val prefsRepo: ReadingPreferencesRepository,
    private val backupManager: BackupManager,
    private val ttsManager: ScriptureTtsManager,
    private val aiTranslator: BibleAiTranslator = BibleAiTranslator()
) : ViewModel() {

    val settings: StateFlow<AppSettings> = prefsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val installedModules: StateFlow<List<InstalledModuleEntity>> = repository.modulesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val notes: StateFlow<List<StudyNoteEntity>> = repository.notesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHighlights: StateFlow<List<VerseHighlightEntity>> = repository.allHighlightsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val readingHistory: StateFlow<List<ReadingHistoryEntity>> = repository.historyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dictFavorites: StateFlow<List<FavoriteEntryEntity>> = repository.dictFavoritesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val devotionalFavorites: StateFlow<List<FavoriteEntryEntity>> = repository.devotionalFavoritesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ttsState: StateFlow<TtsPlaybackState> = ttsManager.state

    val dailyVerse: DailyVerse = repository.getDailyVerse()

    // Navigation state: null section means Home Dashboard is displayed
    private val _selectedSection = MutableStateFlow<SidebarSection?>(null)
    val selectedSection: StateFlow<SidebarSection?> = _selectedSection.asStateFlow()

    private val _readerState = MutableStateFlow(BibleReaderState())
    val readerState: StateFlow<BibleReaderState> = _readerState.asStateFlow()

    private val _scrollToVerse = MutableStateFlow<Int?>(null)
    val scrollToVerse: StateFlow<Int?> = _scrollToVerse.asStateFlow()

    // Bible word/verse search
    private val _bibleSearchResults = MutableStateFlow<List<ModuleVerse>>(emptyList())
    val bibleSearchResults: StateFlow<List<ModuleVerse>> = _bibleSearchResults.asStateFlow()

    // Commentary screen state
    private val _selectedCommentaryModuleId = MutableStateFlow<String?>(null)
    val selectedCommentaryModuleId: StateFlow<String?> = _selectedCommentaryModuleId.asStateFlow()

    private val _commentaryEntries = MutableStateFlow<List<ModuleCommentaryEntry>>(emptyList())
    val commentaryEntries: StateFlow<List<ModuleCommentaryEntry>> = _commentaryEntries.asStateFlow()

    private val _commentarySearchQuery = MutableStateFlow("")
    val commentarySearchQuery: StateFlow<String> = _commentarySearchQuery.asStateFlow()

    // Dictionary state
    private val _dictionaryState = MutableStateFlow(DictionaryUiState())
    val dictionaryState: StateFlow<DictionaryUiState> = _dictionaryState.asStateFlow()

    // Strong's / Cross-reference popup dialog state
    private val _popupDictionaryEntry = MutableStateFlow<ModuleDictionaryEntry?>(null)
    val popupDictionaryEntry: StateFlow<ModuleDictionaryEntry?> = _popupDictionaryEntry.asStateFlow()

    // Devotionals state
    private val _devotionalState = MutableStateFlow(DevotionalUiState())
    val devotionalState: StateFlow<DevotionalUiState> = _devotionalState.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    private val _googleTranslateState = MutableStateFlow<GoogleTranslateUiState>(GoogleTranslateUiState.Idle)
    val googleTranslateState: StateFlow<GoogleTranslateUiState> = _googleTranslateState.asStateFlow()

    private val _aiTranslateState = MutableStateFlow<AiTranslateUiState>(AiTranslateUiState.Idle)
    val aiTranslateState: StateFlow<AiTranslateUiState> = _aiTranslateState.asStateFlow()

    private val _crossRefPopup = MutableStateFlow<CrossRefDialogState?>(null)
    val crossRefPopup: StateFlow<CrossRefDialogState?> = _crossRefPopup.asStateFlow()

    private val _comparePopup = MutableStateFlow<CompareVersesDialogState?>(null)
    val comparePopup: StateFlow<CompareVersesDialogState?> = _comparePopup.asStateFlow()

    private val _driveSyncState = MutableStateFlow<DriveSyncUiState>(DriveSyncUiState.Idle)
    val driveSyncState: StateFlow<DriveSyncUiState> = _driveSyncState.asStateFlow()

    private val _naturePopupState = MutableStateFlow<NaturePopupUiState?>(null)
    val naturePopupState: StateFlow<NaturePopupUiState?> = _naturePopupState.asStateFlow()

    private val _fullTamilOvState = MutableStateFlow<FullTamilOvUiState>(FullTamilOvUiState.Checking)
    val fullTamilOvState: StateFlow<FullTamilOvUiState> = _fullTamilOvState.asStateFlow()

    private var chapterJob: Job? = null
    private var aiTranslateJob: Job? = null
    private var googleTranslateJob: Job? = null
    private var natureDbJob: Job? = null
    private var driveSyncJob: Job? = null
    private var fullTamilJob: Job? = null

    init {
        viewModelScope.launch {
            repository.initializeBundledModules()
            val initialSettings = prefsRepo.settingsFlow.first()
            val modules = repository.modulesFlow.first { it.isNotEmpty() }
            initDefaultSelections(modules, initialSettings)
            openPassage(initialSettings.lastBookId, initialSettings.lastChapter, initialSettings.lastVerse, recordHistory = false)
            loadCurrentDevotional()
            loadDictionaryList()

            if (moduleManager.hasFullTamilBibleInstalled()) {
                _fullTamilOvState.value = FullTamilOvUiState.Installed
                upgradeParallelSampleToFullTamilOv(initialSettings.parallelModuleIds)
            } else {
                _fullTamilOvState.value = FullTamilOvUiState.NotInstalled
                downloadAndInstallFullTamilOv(silentOnFailure = true)
            }
        }
    }

    private fun initDefaultSelections(modules: List<InstalledModuleEntity>, s: AppSettings) {
        val cmtDefault = modules.firstOrNull { it.typeName == ModuleType.COMMENTARY.name && it.isDefault }
            ?: modules.firstOrNull { it.typeName == ModuleType.COMMENTARY.name }
        if (_selectedCommentaryModuleId.value == null && cmtDefault != null) {
            _selectedCommentaryModuleId.value = cmtDefault.id
        }

        val dictDefault = modules.firstOrNull { it.typeName == ModuleType.DICTIONARY.name && it.isDefault }
            ?: modules.firstOrNull { it.typeName == ModuleType.DICTIONARY.name }
        if (_dictionaryState.value.activeModule == null && dictDefault != null) {
            _dictionaryState.value = _dictionaryState.value.copy(activeModule = dictDefault)
        }

        val devDefault = modules.firstOrNull { it.typeName == ModuleType.DEVOTIONAL.name && it.isDefault }
            ?: modules.firstOrNull { it.typeName == ModuleType.DEVOTIONAL.name }
        if (_devotionalState.value.activeModule == null && devDefault != null) {
            _devotionalState.value = _devotionalState.value.copy(activeModule = devDefault)
        }
    }

    fun selectSection(section: SidebarSection?) {
        _selectedSection.value = section
        if (section == SidebarSection.COMMENTARY) {
            refreshCommentaryTab()
        } else if (section == SidebarSection.DICTIONARY && _dictionaryState.value.entries.isEmpty()) {
            loadDictionaryList()
        } else if (section == SidebarSection.DEVOTIONALS && _devotionalState.value.entry == null) {
            loadCurrentDevotional()
        }
    }

    fun openPassage(
        bookId: Int,
        chapter: Int,
        verse: Int? = null,
        navigateToBible: Boolean = false,
        recordHistory: Boolean = true
    ) {
        val book = BibleCatalog.getBook(bookId)
        val safeChap = chapter.coerceIn(1, book.chaptersCount)
        if (navigateToBible) _selectedSection.value = SidebarSection.BIBLE
        _scrollToVerse.value = verse
        ttsManager.stop()

        viewModelScope.launch {
            prefsRepo.setLastRead(book.id, safeChap, verse ?: 1)
        }

        chapterJob?.cancel()
        chapterJob = viewModelScope.launch {
            combine(
                repository.modulesFlow,
                prefsRepo.settingsFlow,
                repository.observeChapterHighlights(book.id, safeChap),
                repository.observeChapterWordAnnotations(book.id, safeChap)
            ) { allMods, currentSettings, highlightsMap, wordMap ->
                listOf(allMods, currentSettings, highlightsMap, wordMap)
            }.collectLatest { tuple ->
                @Suppress("UNCHECKED_CAST")
                val allMods = tuple[0] as List<InstalledModuleEntity>
                val currentSettings = tuple[1] as AppSettings
                @Suppress("UNCHECKED_CAST")
                val highlightsMap = tuple[2] as Map<Int, VerseHighlightEntity>
                @Suppress("UNCHECKED_CAST")
                val wordMap = tuple[3] as Map<Int, List<com.example.data.local.WordAnnotationEntity>>

                val bibleMods = allMods.filter { it.typeName == ModuleType.BIBLE.name }
                val activeBibles = resolveActiveBibleModules(bibleMods, currentSettings.parallelModuleIds)

                if (recordHistory && activeBibles.isNotEmpty()) {
                    repository.recordHistory(book.id, safeChap, verse ?: 1, activeBibles.first().abbreviation)
                }

                val cmtMods = allMods.filter { it.typeName == ModuleType.COMMENTARY.name }
                val splitCmtMod = cmtMods.firstOrNull { it.id == _selectedCommentaryModuleId.value }
                    ?: cmtMods.firstOrNull { it.isDefault }
                    ?: cmtMods.firstOrNull()

                val rawChapters = repository.loadChapterForModules(activeBibles, book.id, safeChap)
                val allVerseNums = rawChapters.values.flatten().map { it.verse }.distinct().sorted()

                val rows = allVerseNums.map { vNum ->
                    val cols = linkedMapOf<String, ModuleVerse?>()
                    for (m in activeBibles) {
                        cols[m.id] = rawChapters[m.id]?.firstOrNull { it.verse == vNum }
                    }
                    val hl = highlightsMap[vNum]
                    ParallelVerseRow(
                        verseNumber = vNum,
                        columns = cols,
                        highlightColor = hl?.colorName?.let {
                            runCatching { HighlightColor.valueOf(it) }.getOrDefault(HighlightColor.NONE)
                        } ?: HighlightColor.NONE,
                        isBookmarked = hl?.isBookmarked ?: false,
                        verseStyle = hl,
                        wordAnnotations = wordMap[vNum].orEmpty()
                    )
                }

                val splitEntries = if (_readerState.value.showCommentarySplit && splitCmtMod != null) {
                    repository.loadCommentary(
                        splitCmtMod,
                        book.id,
                        safeChap,
                        _readerState.value.selectedVerseForSplit
                    )
                } else {
                    emptyList()
                }

                _readerState.value = _readerState.value.copy(
                    bookId = book.id,
                    chapter = safeChap,
                    activeModules = activeBibles,
                    rows = rows,
                    isLoading = false,
                    splitCommentaryModule = splitCmtMod,
                    splitCommentaryEntries = splitEntries
                )

                if (_selectedSection.value == SidebarSection.COMMENTARY) {
                    refreshCommentaryTab()
                }
            }
        }
    }

    private fun resolveActiveBibleModules(
        bibleMods: List<InstalledModuleEntity>,
        selectedIds: List<String>
    ): List<InstalledModuleEntity> {
        if (bibleMods.isEmpty()) return emptyList()
        val byId = bibleMods.associateBy { it.id }
        val chosen = selectedIds.mapNotNull { byId[it] }
        if (chosen.isNotEmpty()) return chosen.take(4)
        val defaultMod = bibleMods.firstOrNull { it.isDefault } ?: bibleMods.first()
        return listOf(defaultMod)
    }

    fun setParallelBibleModules(moduleIds: List<String>) {
        viewModelScope.launch {
            prefsRepo.setParallelModuleIds(moduleIds)
        }
    }

    fun toggleCommentarySplitPane(verseNumber: Int? = null) {
        val current = _readerState.value
        val nextShow = if (verseNumber != null) true else !current.showCommentarySplit
        _readerState.value = current.copy(
            showCommentarySplit = nextShow,
            selectedVerseForSplit = verseNumber
        )
        if (nextShow) {
            viewModelScope.launch {
                val cmtMod = current.splitCommentaryModule
                    ?: installedModules.value.firstOrNull { it.typeName == ModuleType.COMMENTARY.name }
                if (cmtMod != null) {
                    val entries = repository.loadCommentary(cmtMod, current.bookId, current.chapter, verseNumber)
                    _readerState.value = _readerState.value.copy(
                        splitCommentaryModule = cmtMod,
                        splitCommentaryEntries = entries
                    )
                }
            }
        }
    }

    fun clearScrollTarget() {
        _scrollToVerse.value = null
    }

    fun goToNextChapter() {
        val st = _readerState.value
        val book = BibleCatalog.getBook(st.bookId)
        if (st.chapter < book.chaptersCount) {
            openPassage(book.id, st.chapter + 1)
        } else if (book.id < 66) {
            openPassage(book.id + 1, 1)
        }
    }

    fun goToPreviousChapter() {
        val st = _readerState.value
        val book = BibleCatalog.getBook(st.bookId)
        if (st.chapter > 1) {
            openPassage(book.id, st.chapter - 1)
        } else if (book.id > 1) {
            val prev = BibleCatalog.getBook(book.id - 1)
            openPassage(prev.id, prev.chaptersCount)
        }
    }

    fun searchBible(query: String) {
        viewModelScope.launch {
            val primaryMod = _readerState.value.activeModules.firstOrNull()
                ?: installedModules.value.firstOrNull { it.typeName == ModuleType.BIBLE.name }
                ?: return@launch
            _bibleSearchResults.value = repository.searchBibleInModule(primaryMod, query)
        }
    }

    fun clearBibleSearch() {
        _bibleSearchResults.value = emptyList()
    }

    fun toggleBookmark(bookId: Int, chapter: Int, verse: Int, snippet: String) {
        viewModelScope.launch {
            repository.toggleBookmark(bookId, chapter, verse, snippet)
        }
    }

    fun setHighlightColor(bookId: Int, chapter: Int, verse: Int, color: HighlightColor, snippet: String) {
        viewModelScope.launch {
            repository.setHighlightColor(bookId, chapter, verse, color, snippet)
        }
    }

    fun removeHighlight(bookId: Int, chapter: Int, verse: Int) {
        viewModelScope.launch {
            repository.removeHighlightOrBookmark(bookId, chapter, verse)
        }
    }

    fun toggleVerseUnderline(bookId: Int, chapter: Int, verse: Int, snippet: String) {
        viewModelScope.launch { repository.toggleVerseUnderline(bookId, chapter, verse, snippet) }
    }

    fun toggleVerseItalic(bookId: Int, chapter: Int, verse: Int, snippet: String) {
        viewModelScope.launch { repository.toggleVerseItalic(bookId, chapter, verse, snippet) }
    }

    fun setVerseTextColor(bookId: Int, chapter: Int, verse: Int, colorHex: Long, snippet: String) {
        viewModelScope.launch { repository.setVerseTextColor(bookId, chapter, verse, colorHex, snippet) }
    }

    fun toggleVerseTextBox(bookId: Int, chapter: Int, verse: Int, snippet: String) {
        viewModelScope.launch { repository.toggleVerseTextBox(bookId, chapter, verse, snippet) }
    }

    fun setWordHighlight(
        bookId: Int,
        chapter: Int,
        verse: Int,
        wordIndex: Int,
        wordText: String,
        color: HighlightColor
    ) {
        viewModelScope.launch {
            repository.setWordHighlight(bookId, chapter, verse, wordIndex, wordText, color)
        }
    }

    fun toggleWordUnderline(bookId: Int, chapter: Int, verse: Int, wordIndex: Int, wordText: String) {
        viewModelScope.launch {
            repository.toggleWordUnderline(bookId, chapter, verse, wordIndex, wordText)
        }
    }

    fun toggleWordItalic(bookId: Int, chapter: Int, verse: Int, wordIndex: Int, wordText: String) {
        viewModelScope.launch {
            repository.toggleWordItalic(bookId, chapter, verse, wordIndex, wordText)
        }
    }

    fun setWordTextColor(
        bookId: Int,
        chapter: Int,
        verse: Int,
        wordIndex: Int,
        wordText: String,
        colorHex: Long
    ) {
        viewModelScope.launch {
            repository.setWordTextColor(bookId, chapter, verse, wordIndex, wordText, colorHex)
        }
    }

    fun toggleWordTextBox(bookId: Int, chapter: Int, verse: Int, wordIndex: Int, wordText: String) {
        viewModelScope.launch {
            repository.toggleWordTextBox(bookId, chapter, verse, wordIndex, wordText)
        }
    }

    fun setWordNote(
        bookId: Int,
        chapter: Int,
        verse: Int,
        wordIndex: Int,
        wordText: String,
        noteText: String
    ) {
        viewModelScope.launch {
            repository.setWordNote(bookId, chapter, verse, wordIndex, wordText, noteText)
            if (noteText.isNotBlank()) _toastMessages.tryEmit("Word note saved")
        }
    }

    // Google Translate & Firebase AI Logic Translate
    fun translateWithGoogle(text: String, targetLang: TranslateTargetLang) {
        googleTranslateJob?.cancel()
        googleTranslateJob = viewModelScope.launch {
            _googleTranslateState.value = GoogleTranslateUiState.Loading
            val result = aiTranslator.googleTranslate(text, targetLang)
            _googleTranslateState.value = result.fold(
                onSuccess = { GoogleTranslateUiState.Success(it, targetLang) },
                onFailure = { GoogleTranslateUiState.Error(it.localizedMessage ?: "Translation failed") }
            )
        }
    }

    fun clearGoogleTranslate() {
        googleTranslateJob?.cancel()
        _googleTranslateState.value = GoogleTranslateUiState.Idle
    }

    fun translateWithAi(
        reference: String,
        sourceText: String,
        targetLang: TranslateTargetLang,
        includeStudyInsight: Boolean
    ) {
        aiTranslateJob?.cancel()
        aiTranslateJob = viewModelScope.launch {
            aiTranslator.streamAiBibleTranslation(
                reference = reference,
                sourceText = sourceText,
                targetLanguage = targetLang,
                includeStudyInsight = includeStudyInsight
            ).collect { st ->
                _aiTranslateState.value = st
            }
        }
    }

    fun clearAiTranslate() {
        aiTranslateJob?.cancel()
        _aiTranslateState.value = AiTranslateUiState.Idle
    }

    // Cross References & Compare Verses
    fun openCrossReferences(bookId: Int, chapter: Int, verse: Int) {
        _crossRefPopup.value = CrossRefDialogState(bookId, chapter, verse, isLoading = true)
        viewModelScope.launch {
            val allMods = installedModules.value
            val xrefMods = allMods.filter { it.typeName == ModuleType.CROSS_REFERENCE.name }
            val bibleMods = allMods.filter { it.typeName == ModuleType.BIBLE.name }
            val list = repository.loadCrossReferencesForVerse(xrefMods, bibleMods, bookId, chapter, verse)
            _crossRefPopup.value = CrossRefDialogState(bookId, chapter, verse, items = list, isLoading = false)
        }
    }

    fun dismissCrossReferences() {
        _crossRefPopup.value = null
    }

    fun openCompareVerses(bookId: Int, chapter: Int, verse: Int, focusWord: String? = null) {
        _comparePopup.value = CompareVersesDialogState(bookId, chapter, verse, focusWord = focusWord, isLoading = true)
        viewModelScope.launch {
            val bibleMods = installedModules.value.filter { it.typeName == ModuleType.BIBLE.name }
            val items = repository.compareVerseAcrossModules(bibleMods, bookId, chapter, verse)
            _comparePopup.value = CompareVersesDialogState(
                bookId = bookId,
                chapter = chapter,
                verse = verse,
                focusWord = focusWord,
                items = items,
                isLoading = false
            )
        }
    }

    fun dismissCompareVerses() {
        _comparePopup.value = null
    }

    // Inbuilt & Imported Nature Dictionary (Plants / Objects / Animals)
    fun openNaturePopup(
        category: NatureCategory,
        bookId: Int,
        chapter: Int,
        verse: Int,
        textTa: String,
        textEn: String
    ) {
        _naturePopupState.value = NaturePopupUiState(
            category = category,
            bookId = bookId,
            chapter = chapter,
            verse = verse,
            textTa = textTa,
            textEn = textEn,
            query = "",
            isLoadingDb = true
        )
        refreshNatureDbLookup()
    }

    fun updateNaturePopupCategory(category: NatureCategory) {
        val cur = _naturePopupState.value ?: return
        _naturePopupState.value = cur.copy(category = category, isLoadingDb = true)
        refreshNatureDbLookup()
    }

    fun updateNaturePopupQuery(query: String) {
        val cur = _naturePopupState.value ?: return
        _naturePopupState.value = cur.copy(query = query, isLoadingDb = true)
        refreshNatureDbLookup()
    }

    fun dismissNaturePopup() {
        natureDbJob?.cancel()
        _naturePopupState.value = null
    }

    private fun refreshNatureDbLookup() {
        val st = _naturePopupState.value ?: return
        natureDbJob?.cancel()
        natureDbJob = viewModelScope.launch {
            val dictMods = installedModules.value.filter { it.typeName == ModuleType.DICTIONARY.name }
            val matches = repository.searchNatureInDictionaries(
                dictionaryModules = dictMods,
                category = st.category,
                verseText = "${st.textTa} ${st.textEn}",
                query = st.query
            )
            val latest = _naturePopupState.value
            if (latest != null && latest.category == st.category && latest.query == st.query) {
                _naturePopupState.value = latest.copy(dbMatches = matches, isLoadingDb = false)
            }
        }
    }

    fun toggleAudio(startVerse: Int = 1) {
        if (ttsManager.state.value.isSpeaking) {
            ttsManager.stop()
            return
        }
        val st = _readerState.value
        val primaryMod = st.activeModules.firstOrNull() ?: return
        val verses = st.rows.mapNotNull { row ->
            val mv = row.columns[primaryMod.id] ?: return@mapNotNull null
            val isTa = primaryMod.language.startsWith("ta", ignoreCase = true)
            VerseItem(
                bookId = st.bookId,
                chapter = st.chapter,
                verse = row.verseNumber,
                tamilText = if (isTa) mv.parsed.plainText else "",
                englishText = if (!isTa) mv.parsed.plainText else ""
            )
        }
        val preferTamil = primaryMod.language.startsWith("ta", ignoreCase = true)
        ttsManager.speakVerses(verses, startVerse, preferTamil)
    }

    fun stopAudio() = ttsManager.stop()

    // Commentary Section
    fun selectCommentaryModule(moduleId: String) {
        _selectedCommentaryModuleId.value = moduleId
        refreshCommentaryTab()
        if (_readerState.value.showCommentarySplit) {
            toggleCommentarySplitPane(_readerState.value.selectedVerseForSplit)
        }
    }

    fun refreshCommentaryTab() {
        viewModelScope.launch {
            val cmtMods = installedModules.value.filter { it.typeName == ModuleType.COMMENTARY.name }
            val mod = cmtMods.firstOrNull { it.id == _selectedCommentaryModuleId.value }
                ?: cmtMods.firstOrNull { it.isDefault }
                ?: cmtMods.firstOrNull()
                ?: return@launch
            _selectedCommentaryModuleId.value = mod.id
            val q = _commentarySearchQuery.value.trim()
            val st = _readerState.value
            _commentaryEntries.value = if (q.length >= 2) {
                repository.searchCommentary(mod, q)
            } else {
                repository.loadCommentary(mod, st.bookId, st.chapter)
            }
        }
    }

    fun updateCommentarySearch(query: String) {
        _commentarySearchQuery.value = query
        refreshCommentaryTab()
    }

    // Dictionary & Strong's Lookup
    fun selectDictionaryModule(mod: InstalledModuleEntity) {
        _dictionaryState.value = _dictionaryState.value.copy(activeModule = mod)
        loadDictionaryList()
    }

    fun updateDictionaryQuery(query: String) {
        _dictionaryState.value = _dictionaryState.value.copy(query = query, selectedLetter = null)
        loadDictionaryList()
    }

    fun selectDictionaryLetter(letter: String?) {
        _dictionaryState.value = _dictionaryState.value.copy(selectedLetter = letter, query = "")
        loadDictionaryList()
    }

    fun selectDictionaryEntry(entry: ModuleDictionaryEntry) {
        val updatedHistory = (listOf(entry.word) + _dictionaryState.value.historyWords)
            .distinct()
            .take(20)
        _dictionaryState.value = _dictionaryState.value.copy(
            selectedEntry = entry,
            historyWords = updatedHistory
        )
    }

    private fun loadDictionaryList() {
        viewModelScope.launch {
            val dictMods = installedModules.value.filter { it.typeName == ModuleType.DICTIONARY.name }
            val mod = _dictionaryState.value.activeModule
                ?: dictMods.firstOrNull { it.isDefault }
                ?: dictMods.firstOrNull()
                ?: return@launch
            val st = _dictionaryState.value
            _dictionaryState.value = st.copy(isLoading = true, activeModule = mod)
            val list = repository.searchDictionary(mod, st.query, st.selectedLetter)
            _dictionaryState.value = _dictionaryState.value.copy(
                entries = list,
                selectedEntry = st.selectedEntry ?: list.firstOrNull(),
                isLoading = false
            )
        }
    }

    fun lookupStrongOrTopicPopup(key: String) {
        viewModelScope.launch {
            val dictMods = installedModules.value.filter { it.typeName == ModuleType.DICTIONARY.name }
            val found = repository.lookupDictionaryEntry(dictMods, key)
            if (found != null) {
                _popupDictionaryEntry.value = found
            } else {
                _toastMessages.tryEmit("No dictionary entry found for $key")
            }
        }
    }

    fun dismissPopupDictionary() {
        _popupDictionaryEntry.value = null
    }

    fun toggleDictionaryFavorite(entry: ModuleDictionaryEntry, currentlyFav: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(
                keyId = "DICT:${entry.word}",
                category = "DICTIONARY",
                title = entry.word,
                subtitle = entry.plainPreview,
                htmlBody = entry.htmlDefinition,
                currentlyFavorite = currentlyFav
            )
        }
    }

    // Devotionals
    fun selectDevotionalModule(mod: InstalledModuleEntity) {
        _devotionalState.value = _devotionalState.value.copy(activeModule = mod)
        loadCurrentDevotional()
    }

    fun setDevotionalDate(month: Int, day: Int) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
        }
        _devotionalState.value = _devotionalState.value.copy(
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        )
        loadCurrentDevotional()
    }

    fun shiftDevotionalDay(deltaDays: Int) {
        val st = _devotionalState.value
        val cal = Calendar.getInstance().apply {
            set(Calendar.MONTH, st.month - 1)
            set(Calendar.DAY_OF_MONTH, st.day)
            add(Calendar.DAY_OF_YEAR, deltaDays)
        }
        _devotionalState.value = st.copy(
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        )
        loadCurrentDevotional()
    }

    private fun loadCurrentDevotional() {
        viewModelScope.launch {
            val devMods = installedModules.value.filter { it.typeName == ModuleType.DEVOTIONAL.name }
            val mod = _devotionalState.value.activeModule
                ?: devMods.firstOrNull { it.isDefault }
                ?: devMods.firstOrNull()
                ?: return@launch
            val st = _devotionalState.value
            _devotionalState.value = st.copy(activeModule = mod, isLoading = true)
            val entry = repository.loadDevotional(mod, st.month, st.day, st.dayOfYear)
            _devotionalState.value = _devotionalState.value.copy(entry = entry, isLoading = false)
        }
    }

    fun toggleDevotionalFavorite(entry: ModuleDevotionalEntry, currentlyFav: Boolean) {
        viewModelScope.launch {
            val key = "DEV:${entry.month}-${entry.day}:${entry.title}"
            repository.toggleFavorite(
                keyId = key,
                category = "DEVOTIONAL",
                title = entry.title.ifBlank { "${entry.month}/${entry.day}" },
                subtitle = "${entry.month}/${entry.day}",
                htmlBody = entry.htmlContent,
                currentlyFavorite = currentlyFav
            )
        }
    }

    // Notes
    fun saveNote(note: StudyNoteEntity) {
        viewModelScope.launch {
            repository.saveNote(note.copy(updatedAt = System.currentTimeMillis()))
            _toastMessages.tryEmit("Note saved")
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch {
            repository.deleteNote(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    // Modules Import & Management
    fun importModuleUri(uri: Uri) {
        viewModelScope.launch {
            when (val res = moduleManager.importFromUri(uri)) {
                is ModuleImportResult.Success ->
                    _toastMessages.tryEmit("Imported: ${res.module.title} (${res.module.typeName})")
                is ModuleImportResult.Error ->
                    _toastMessages.tryEmit("Error (${res.fileName}): ${res.reason}")
            }
        }
    }

    fun scanModuleFolder(treeUri: Uri) {
        viewModelScope.launch {
            val summary: FolderScanSummary = moduleManager.scanFolderTree(treeUri)
            val msg = buildString {
                append("Imported ${summary.imported.size} module(s)")
                if (summary.failures.isNotEmpty()) {
                    append(" • ${summary.failures.size} skipped/invalid")
                }
            }
            _toastMessages.tryEmit(msg)
        }
    }

    fun setDefaultModule(module: InstalledModuleEntity) {
        viewModelScope.launch {
            moduleManager.setDefaultModule(module)
            _toastMessages.tryEmit("Default set: ${module.title}")
        }
    }

    fun deleteModule(module: InstalledModuleEntity) {
        viewModelScope.launch {
            moduleManager.deleteModule(module)
            _toastMessages.tryEmit("Removed: ${module.title}")
        }
    }

    fun syncFromGoogleDriveUrl(url: String) {
        driveSyncJob?.cancel()
        driveSyncJob = viewModelScope.launch {
            _driveSyncState.value = DriveSyncUiState.Fetching("Connecting to Google Drive...")
            when (val listing = GoogleDriveModuleFetcher.listFolderFiles(url)) {
                is DriveFolderListingResult.AuthRequired -> {
                    _driveSyncState.value = DriveSyncUiState.AuthOrBrowserRequired(listing.folderUrl)
                }
                is DriveFolderListingResult.Error -> {
                    _driveSyncState.value = DriveSyncUiState.Error(listing.message)
                }
                is DriveFolderListingResult.Success -> {
                    val supported = listing.files.filter { f ->
                        val lower = f.name.lowercase()
                        lower.endsWith(".sqlite3") || lower.endsWith(".mybible") ||
                            lower.endsWith(".sqlite") || lower.endsWith(".db") ||
                            lower.endsWith(".ttf") || lower.endsWith(".otf") ||
                            lower.endsWith(".zip") || lower.startsWith("drive_module_")
                    }.take(12)

                    if (supported.isEmpty()) {
                        _driveSyncState.value = DriveSyncUiState.Error(
                            "No .SQLite3 / .mybible / .ttf / .zip files detected in folder (${listing.files.size} items found)."
                        )
                        return@launch
                    }

                    val importedNames = mutableListOf<String>()
                    var skipped = 0
                    for ((idx, entry) in supported.withIndex()) {
                        _driveSyncState.value = DriveSyncUiState.Fetching(
                            "Downloading (${idx + 1}/${supported.size}): ${entry.name}"
                        )
                        val dlResult = GoogleDriveModuleFetcher.downloadDriveFile(entry, moduleManager.driveCacheDir)
                        val downloadedFile = dlResult.getOrNull()
                        if (downloadedFile == null) {
                            skipped++
                            continue
                        }
                        val lower = entry.name.lowercase()
                        if (lower.endsWith(".ttf") || lower.endsWith(".otf")) {
                            moduleManager.importLocalFontFile(downloadedFile, entry.name).fold(
                                onSuccess = {
                                    prefsRepo.addCustomFont(it)
                                    importedNames.add(it.name)
                                },
                                onFailure = { skipped++ }
                            )
                        } else {
                            when (val res = moduleManager.importLocalFile(downloadedFile, entry.name)) {
                                is ModuleImportResult.Success -> {
                                    importedNames.add(res.module.title)
                                    val mod = res.module
                                    if (mod.typeName == ModuleType.BIBLE.name &&
                                        (mod.language.startsWith("ta", ignoreCase = true) ||
                                            mod.title.contains("tamil", ignoreCase = true) ||
                                            mod.fileName.contains("tamil", ignoreCase = true))
                                    ) {
                                        moduleManager.setDefaultModule(mod)
                                        val curIds = prefsRepo.settingsFlow.first().parallelModuleIds
                                        val updated = (listOf(mod.id) + curIds.filterNot {
                                            it == "bundled_TamilOV.SQLite3" || it == mod.id
                                        }).take(4)
                                        prefsRepo.setParallelModuleIds(updated)
                                        _fullTamilOvState.value = FullTamilOvUiState.Installed
                                    }
                                }
                                is ModuleImportResult.Error -> skipped++
                            }
                        }
                    }

                    if (importedNames.isNotEmpty()) {
                        _driveSyncState.value = DriveSyncUiState.Success(importedNames, skipped)
                        _toastMessages.tryEmit("Imported ${importedNames.size} file(s) from Drive")
                    } else {
                        _driveSyncState.value = DriveSyncUiState.AuthOrBrowserRequired(
                            GoogleDriveModuleFetcher.extractDriveFolderId(url)?.let {
                                "https://drive.google.com/drive/folders/$it"
                            } ?: url
                        )
                    }
                }
            }
        }
    }

    fun resetDriveSyncState() {
        driveSyncJob?.cancel()
        _driveSyncState.value = DriveSyncUiState.Idle
    }

    fun downloadAndInstallFullTamilOv(silentOnFailure: Boolean = false) {
        if (_fullTamilOvState.value is FullTamilOvUiState.Downloading) return
        fullTamilJob?.cancel()
        fullTamilJob = viewModelScope.launch {
            _fullTamilOvState.value = FullTamilOvUiState.Downloading(0, 66, "தமிழ் OV")
            moduleManager.buildAndRegisterFullTamilOv { done, total, bookName ->
                _fullTamilOvState.value = FullTamilOvUiState.Downloading(done, total, bookName)
            }.fold(
                onSuccess = {
                    val curIds = prefsRepo.settingsFlow.first().parallelModuleIds
                    upgradeParallelSampleToFullTamilOv(curIds)
                    _fullTamilOvState.value = FullTamilOvUiState.Installed
                    _toastMessages.tryEmit("முழு தமிழ் OV வேதாகமம் (66 புத்தகங்கள்) இணைக்கப்பட்டது!")
                },
                onFailure = { err ->
                    _fullTamilOvState.value = if (silentOnFailure) {
                        FullTamilOvUiState.NotInstalled
                    } else {
                        FullTamilOvUiState.Error(err.localizedMessage ?: "Download failed. Check internet or import from Drive.")
                    }
                }
            )
        }
    }

    private suspend fun upgradeParallelSampleToFullTamilOv(currentIds: List<String>) {
        if (FullTamilOvInstaller.FULL_MODULE_ID in currentIds) return
        val hasSample = "bundled_TamilOV.SQLite3" in currentIds
        val updated = if (hasSample) {
            currentIds.map { if (it == "bundled_TamilOV.SQLite3") FullTamilOvInstaller.FULL_MODULE_ID else it }
        } else {
            (listOf(FullTamilOvInstaller.FULL_MODULE_ID) + currentIds).distinct().take(4)
        }
        prefsRepo.setParallelModuleIds(updated)
    }

    // Backup & Restore
    suspend fun exportBackupJson(): String = backupManager.exportJson()
    suspend fun exportNotesText(): String = backupManager.exportNotesPlainText()

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            val count = runCatching { backupManager.importJson(json) }.getOrDefault(-1)
            if (count >= 0) {
                _toastMessages.tryEmit("Restored $count items from backup")
            } else {
                _toastMessages.tryEmit("Invalid backup file")
            }
        }
    }

    // Settings
    fun setUiLanguage(lang: AppLanguage) = viewModelScope.launch { prefsRepo.setUiLanguage(lang) }
    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setAccentPalette(p: AccentPalette) = viewModelScope.launch { prefsRepo.setAccentPalette(p) }
    fun setScriptureFont(f: ScriptureFont) = viewModelScope.launch { prefsRepo.setScriptureFont(f) }
    fun selectCustomFont(path: String?) = viewModelScope.launch { prefsRepo.setCustomFontPath(path) }
    fun deleteCustomFont(id: String) = viewModelScope.launch { prefsRepo.removeCustomFont(id) }
    fun importCustomFont(uri: Uri) {
        viewModelScope.launch {
            moduleManager.importCustomFontUri(uri).fold(
                onSuccess = { item ->
                    prefsRepo.addCustomFont(item)
                    _toastMessages.tryEmit("Font added: ${item.name}")
                },
                onFailure = { err ->
                    _toastMessages.tryEmit(err.localizedMessage ?: "Failed to import font")
                }
            )
        }
    }

    fun setFontSize(size: Float) = viewModelScope.launch { prefsRepo.setFontSize(size) }
    fun setLineSpacing(sp: Float) = viewModelScope.launch { prefsRepo.setLineSpacing(sp) }
    fun setShowVerseNumbers(v: Boolean) = viewModelScope.launch { prefsRepo.setShowVerseNumbers(v) }
    fun setRedLetterWords(v: Boolean) = viewModelScope.launch { prefsRepo.setRedLetterWords(v) }
    fun setKeepScreenOn(v: Boolean) = viewModelScope.launch { prefsRepo.setKeepScreenOn(v) }

    override fun onCleared() {
        super.onCleared()
        ttsManager.shutdown()
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appCtx = context.applicationContext
            val db = BibleDatabase.getInstance(appCtx)
            val dao = db.bibleDao()
            val modManager = ModuleManager(appCtx, dao)
            val repo = BibleStudyRepository(dao, modManager)
            val prefs = ReadingPreferencesRepository(appCtx)
            val backup = BackupManager(dao)
            val tts = ScriptureTtsManager(appCtx)
            return BibleViewModel(repo, modManager, prefs, backup, tts) as T
        }
    }
}
