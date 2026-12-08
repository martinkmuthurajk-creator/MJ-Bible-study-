package com.example.data

import com.example.data.local.BibleDao
import com.example.data.local.FavoriteEntryEntity
import com.example.data.local.InstalledModuleEntity
import com.example.data.local.ReadingHistoryEntity
import com.example.data.local.StudyNoteEntity
import com.example.data.local.VerseHighlightEntity
import com.example.data.local.WordAnnotationEntity
import com.example.model.BibleCatalog
import com.example.model.DailyVerse
import com.example.model.HighlightColor
import com.example.parser.ModuleCommentaryEntry
import com.example.parser.ModuleDevotionalEntry
import com.example.parser.ModuleDictionaryEntry
import com.example.parser.ModuleFormat
import com.example.parser.ModuleVerse
import com.example.parser.SqliteModuleReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

data class ParallelVerseRow(
    val verseNumber: Int,
    val columns: Map<String, ModuleVerse?>, // moduleId -> ModuleVerse
    val highlightColor: HighlightColor,
    val isBookmarked: Boolean,
    val verseStyle: VerseHighlightEntity? = null,
    val wordAnnotations: List<WordAnnotationEntity> = emptyList()
)

data class VerseComparisonItem(
    val module: InstalledModuleEntity,
    val text: String
)

class BibleStudyRepository(
    private val dao: BibleDao,
    private val moduleManager: ModuleManager
) {
    val modulesFlow: Flow<List<InstalledModuleEntity>> = dao.observeModules()
    val notesFlow: Flow<List<StudyNoteEntity>> = dao.observeNotes()
    val allHighlightsFlow: Flow<List<VerseHighlightEntity>> = dao.observeAllHighlights()
    val allWordAnnotationsFlow: Flow<List<WordAnnotationEntity>> = dao.observeAllWordAnnotations()
    val historyFlow: Flow<List<ReadingHistoryEntity>> = dao.observeHistory()
    val dictFavoritesFlow: Flow<List<FavoriteEntryEntity>> = dao.observeFavorites("DICTIONARY")
    val devotionalFavoritesFlow: Flow<List<FavoriteEntryEntity>> = dao.observeFavorites("DEVOTIONAL")

    fun observeChapterHighlights(bookId: Int, chapter: Int): Flow<Map<Int, VerseHighlightEntity>> =
        dao.observeHighlightsForChapter(bookId, chapter).map { list ->
            list.associateBy { it.verse }
        }

    fun observeChapterWordAnnotations(bookId: Int, chapter: Int): Flow<Map<Int, List<WordAnnotationEntity>>> =
        dao.observeWordAnnotationsForChapter(bookId, chapter).map { list ->
            list.groupBy { it.verse }
        }

    suspend fun initializeBundledModules() {
        moduleManager.ensureBundledModulesInstalled()
    }

    suspend fun loadChapterForModules(
        modules: List<InstalledModuleEntity>,
        bookId: Int,
        chapter: Int
    ): Map<String, List<ModuleVerse>> = withContext(Dispatchers.IO) {
        val result = linkedMapOf<String, List<ModuleVerse>>()
        for (mod in modules) {
            val fmt = runCatching { ModuleFormat.valueOf(mod.formatName) }.getOrDefault(ModuleFormat.MYBIBLE)
            val verses = runCatching {
                SqliteModuleReader.readBibleChapter(File(mod.localPath), fmt, bookId, chapter)
            }.getOrDefault(emptyList())
            result[mod.id] = verses
        }
        result
    }

    suspend fun compareVerseAcrossModules(
        bibleModules: List<InstalledModuleEntity>,
        bookId: Int,
        chapter: Int,
        verse: Int
    ): List<VerseComparisonItem> = withContext(Dispatchers.IO) {
        bibleModules.mapNotNull { mod ->
            val fmt = runCatching { ModuleFormat.valueOf(mod.formatName) }.getOrDefault(ModuleFormat.MYBIBLE)
            val chVerses = runCatching {
                SqliteModuleReader.readBibleChapter(File(mod.localPath), fmt, bookId, chapter)
            }.getOrDefault(emptyList())
            val found = chVerses.firstOrNull { it.verse == verse }
            if (found != null) {
                VerseComparisonItem(module = mod, text = found.parsed.plainText)
            } else null
        }
    }

    suspend fun loadCrossReferencesForVerse(
        crossRefModules: List<InstalledModuleEntity>,
        bibleModules: List<InstalledModuleEntity>,
        bookId: Int,
        chapter: Int,
        verse: Int
    ): List<CrossRefItem> = withContext(Dispatchers.IO) {
        val builtin = BibleEnrichmentCatalog.getCrossReferencesForVerse(bookId, chapter, verse)
        if (crossRefModules.isEmpty()) return@withContext builtin

        val fromDb = mutableListOf<CrossRefItem>()
        val taMod = bibleModules.firstOrNull { it.language.startsWith("ta", ignoreCase = true) }
        val enMod = bibleModules.firstOrNull { it.language.startsWith("en", ignoreCase = true) }

        for (mod in crossRefModules) {
            val records = runCatching {
                SqliteModuleReader.readCrossReferencesForVerse(File(mod.localPath), bookId, chapter, verse)
            }.getOrDefault(emptyList())
            for (rec in records.take(15)) {
                val taText = taMod?.let { m ->
                    val fmt = runCatching { ModuleFormat.valueOf(m.formatName) }.getOrDefault(ModuleFormat.MYBIBLE)
                    SqliteModuleReader.readBibleChapter(File(m.localPath), fmt, rec.targetBookId, rec.targetChapter)
                        .firstOrNull { it.verse == rec.targetVerse }?.parsed?.plainText
                }.orEmpty()
                val enText = enMod?.let { m ->
                    val fmt = runCatching { ModuleFormat.valueOf(m.formatName) }.getOrDefault(ModuleFormat.MYBIBLE)
                    SqliteModuleReader.readBibleChapter(File(m.localPath), fmt, rec.targetBookId, rec.targetChapter)
                        .firstOrNull { it.verse == rec.targetVerse }?.parsed?.plainText
                }.orEmpty()
                fromDb.add(
                    CrossRefItem(
                        targetBookId = rec.targetBookId,
                        targetChapter = rec.targetChapter,
                        targetVerse = rec.targetVerse,
                        previewTa = taText.ifBlank { "${BibleCatalog.getBook(rec.targetBookId).tamilName} ${rec.targetChapter}:${rec.targetVerse}" },
                        previewEn = enText.ifBlank { "${BibleCatalog.getBook(rec.targetBookId).englishName} ${rec.targetChapter}:${rec.targetVerse}" },
                        note = mod.abbreviation
                    )
                )
            }
        }
        (fromDb + builtin).distinctBy { Triple(it.targetBookId, it.targetChapter, it.targetVerse) }
    }

    suspend fun searchBibleInModule(
        module: InstalledModuleEntity,
        query: String
    ): List<ModuleVerse> = withContext(Dispatchers.IO) {
        val fmt = runCatching { ModuleFormat.valueOf(module.formatName) }.getOrDefault(ModuleFormat.MYBIBLE)
        runCatching {
            SqliteModuleReader.searchBibleVerses(File(module.localPath), fmt, query, limit = 80)
        }.getOrDefault(emptyList())
    }

    suspend fun loadCommentary(
        module: InstalledModuleEntity,
        bookId: Int,
        chapter: Int,
        verseFilter: Int? = null
    ): List<ModuleCommentaryEntry> = withContext(Dispatchers.IO) {
        val fmt = runCatching { ModuleFormat.valueOf(module.formatName) }.getOrDefault(ModuleFormat.MYBIBLE)
        runCatching {
            SqliteModuleReader.readCommentaryForChapter(File(module.localPath), fmt, bookId, chapter, verseFilter)
        }.getOrDefault(emptyList())
    }

    suspend fun searchCommentary(
        module: InstalledModuleEntity,
        query: String
    ): List<ModuleCommentaryEntry> = withContext(Dispatchers.IO) {
        val fmt = runCatching { ModuleFormat.valueOf(module.formatName) }.getOrDefault(ModuleFormat.MYBIBLE)
        runCatching {
            SqliteModuleReader.searchCommentary(File(module.localPath), fmt, query)
        }.getOrDefault(emptyList())
    }

    suspend fun searchDictionary(
        module: InstalledModuleEntity,
        query: String,
        letter: String?
    ): List<ModuleDictionaryEntry> = withContext(Dispatchers.IO) {
        runCatching {
            SqliteModuleReader.searchDictionaryTopics(File(module.localPath), query, letter)
        }.getOrDefault(emptyList())
    }

    suspend fun lookupDictionaryEntry(
        dictionaryModules: List<InstalledModuleEntity>,
        key: String
    ): ModuleDictionaryEntry? = withContext(Dispatchers.IO) {
        for (mod in dictionaryModules) {
            val found = runCatching {
                SqliteModuleReader.lookupDictionaryExact(File(mod.localPath), key)
            }.getOrNull()
            if (found != null) return@withContext found
        }
        null
    }

    data class NatureDictDbMatch(
        val moduleTitle: String,
        val moduleFilePath: String,
        val entry: ModuleDictionaryEntry
    )

    suspend fun searchNatureInDictionaries(
        dictionaryModules: List<InstalledModuleEntity>,
        category: NatureCategory,
        verseText: String,
        query: String
    ): List<NatureDictDbMatch> = withContext(Dispatchers.IO) {
        if (dictionaryModules.isEmpty()) return@withContext emptyList()
        val catKeywords = when (category) {
            NatureCategory.PLANT -> listOf("plant", "flora", "tree", "botan", "தாவர", "மரம்")
            NatureCategory.OBJECT -> listOf("object", "artifact", "thing", "instrument", "பொருள்", "கருவி")
            NatureCategory.ANIMAL -> listOf("animal", "fauna", "bird", "creature", "விலங்கு", "பறவை")
        }
        val preferred = dictionaryModules.filter { mod ->
            val blob = "${mod.title} ${mod.fileName} ${mod.abbreviation} ${mod.description}".lowercase()
            catKeywords.any { blob.contains(it) }
        }
        val targetMods = preferred.ifEmpty { dictionaryModules }
        val results = mutableListOf<NatureDictDbMatch>()

        val cleanQuery = query.trim()
        if (cleanQuery.length >= 2) {
            for (mod in targetMods) {
                val hits = runCatching {
                    SqliteModuleReader.searchDictionaryTopics(File(mod.localPath), cleanQuery, limit = 20)
                }.getOrDefault(emptyList())
                hits.forEach { results.add(NatureDictDbMatch(mod.title, mod.localPath, it)) }
            }
            return@withContext results.distinctBy { "${it.moduleTitle}:${it.entry.word}" }
        }

        // If user imported a dedicated Plants/Objects/Animals dictionary, search verse words or first topics
        val verseKeywords = verseText
            .replace(Regex("[^\\p{L}\\p{Nd}\\s]"), " ")
            .split(Regex("\\s+"))
            .map { it.trim() }
            .filter { it.length >= 3 }
            .distinct()
            .take(8)

        for (mod in targetMods) {
            val isDedicatedNatureDict = mod in preferred
            if (isDedicatedNatureDict && verseKeywords.isEmpty()) {
                val allTopics = runCatching {
                    SqliteModuleReader.searchDictionaryTopics(File(mod.localPath), "", limit = 25)
                }.getOrDefault(emptyList())
                allTopics.forEach { results.add(NatureDictDbMatch(mod.title, mod.localPath, it)) }
            } else {
                for (kw in verseKeywords) {
                    val hits = runCatching {
                        SqliteModuleReader.searchDictionaryTopics(File(mod.localPath), kw, limit = 6)
                    }.getOrDefault(emptyList())
                    hits.forEach { results.add(NatureDictDbMatch(mod.title, mod.localPath, it)) }
                }
                if (isDedicatedNatureDict && results.none { it.moduleTitle == mod.title }) {
                    val fallbackTopics = runCatching {
                        SqliteModuleReader.searchDictionaryTopics(File(mod.localPath), "", limit = 15)
                    }.getOrDefault(emptyList())
                    fallbackTopics.forEach { results.add(NatureDictDbMatch(mod.title, mod.localPath, it)) }
                }
            }
        }
        results.distinctBy { "${it.moduleTitle}:${it.entry.word}" }.take(30)
    }

    suspend fun loadDevotional(
        module: InstalledModuleEntity,
        month: Int,
        day: Int,
        dayOfYear: Int
    ): ModuleDevotionalEntry? = withContext(Dispatchers.IO) {
        runCatching {
            SqliteModuleReader.readDevotionalForDate(File(module.localPath), month, day, dayOfYear)
        }.getOrNull()
    }

    suspend fun recordHistory(bookId: Int, chapter: Int, verse: Int, moduleAbbr: String) {
        dao.insertHistory(
            ReadingHistoryEntity(
                bookId = bookId,
                chapter = chapter,
                verse = verse,
                moduleAbbr = moduleAbbr
            )
        )
    }

    suspend fun clearHistory() = dao.clearHistory()

    private suspend fun upsertOrDeleteVerseStyle(entity: VerseHighlightEntity) {
        val isEmpty = entity.colorName == HighlightColor.NONE.name &&
            !entity.isBookmarked &&
            !entity.isUnderlined &&
            !entity.isItalic &&
            entity.textColorHex == 0L &&
            !entity.hasTextBox
        if (isEmpty) {
            dao.deleteHighlight(entity.bookId, entity.chapter, entity.verse)
        } else {
            dao.upsertHighlight(entity.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    private suspend fun getOrCreateVerseStyle(
        bookId: Int,
        chapter: Int,
        verse: Int,
        snippet: String
    ): VerseHighlightEntity {
        return dao.getHighlight(bookId, chapter, verse) ?: VerseHighlightEntity(
            bookId = bookId,
            chapter = chapter,
            verse = verse,
            colorName = HighlightColor.NONE.name,
            isBookmarked = false,
            snippet = snippet
        )
    }

    suspend fun toggleBookmark(bookId: Int, chapter: Int, verse: Int, snippet: String) {
        val cur = getOrCreateVerseStyle(bookId, chapter, verse, snippet)
        upsertOrDeleteVerseStyle(cur.copy(isBookmarked = !cur.isBookmarked, snippet = snippet.ifBlank { cur.snippet }))
    }

    suspend fun setHighlightColor(
        bookId: Int,
        chapter: Int,
        verse: Int,
        color: HighlightColor,
        snippet: String
    ) {
        val cur = getOrCreateVerseStyle(bookId, chapter, verse, snippet)
        upsertOrDeleteVerseStyle(cur.copy(colorName = color.name, snippet = snippet.ifBlank { cur.snippet }))
    }

    suspend fun toggleVerseUnderline(bookId: Int, chapter: Int, verse: Int, snippet: String) {
        val cur = getOrCreateVerseStyle(bookId, chapter, verse, snippet)
        upsertOrDeleteVerseStyle(cur.copy(isUnderlined = !cur.isUnderlined, snippet = snippet.ifBlank { cur.snippet }))
    }

    suspend fun toggleVerseItalic(bookId: Int, chapter: Int, verse: Int, snippet: String) {
        val cur = getOrCreateVerseStyle(bookId, chapter, verse, snippet)
        upsertOrDeleteVerseStyle(cur.copy(isItalic = !cur.isItalic, snippet = snippet.ifBlank { cur.snippet }))
    }

    suspend fun setVerseTextColor(bookId: Int, chapter: Int, verse: Int, colorHex: Long, snippet: String) {
        val cur = getOrCreateVerseStyle(bookId, chapter, verse, snippet)
        upsertOrDeleteVerseStyle(cur.copy(textColorHex = colorHex, snippet = snippet.ifBlank { cur.snippet }))
    }

    suspend fun toggleVerseTextBox(bookId: Int, chapter: Int, verse: Int, snippet: String) {
        val cur = getOrCreateVerseStyle(bookId, chapter, verse, snippet)
        upsertOrDeleteVerseStyle(cur.copy(hasTextBox = !cur.hasTextBox, snippet = snippet.ifBlank { cur.snippet }))
    }

    suspend fun removeHighlightOrBookmark(bookId: Int, chapter: Int, verse: Int) {
        dao.deleteHighlight(bookId, chapter, verse)
    }

    private suspend fun upsertOrDeleteWordAnnotation(entity: WordAnnotationEntity) {
        val isEmpty = entity.highlightColorName == HighlightColor.NONE.name &&
            !entity.isUnderlined &&
            !entity.isItalic &&
            entity.textColorHex == 0L &&
            !entity.hasTextBox &&
            entity.noteText.isBlank()
        if (isEmpty) {
            dao.deleteWordAnnotation(entity.bookId, entity.chapter, entity.verse, entity.wordIndex)
        } else {
            dao.upsertWordAnnotation(entity.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    private suspend fun getOrCreateWordAnnotation(
        bookId: Int,
        chapter: Int,
        verse: Int,
        wordIndex: Int,
        wordText: String
    ): WordAnnotationEntity {
        return dao.getWordAnnotation(bookId, chapter, verse, wordIndex) ?: WordAnnotationEntity(
            bookId = bookId,
            chapter = chapter,
            verse = verse,
            wordIndex = wordIndex,
            wordText = wordText
        )
    }

    suspend fun setWordHighlight(
        bookId: Int,
        chapter: Int,
        verse: Int,
        wordIndex: Int,
        wordText: String,
        color: HighlightColor
    ) {
        val cur = getOrCreateWordAnnotation(bookId, chapter, verse, wordIndex, wordText)
        upsertOrDeleteWordAnnotation(cur.copy(highlightColorName = color.name))
    }

    suspend fun toggleWordUnderline(bookId: Int, chapter: Int, verse: Int, wordIndex: Int, wordText: String) {
        val cur = getOrCreateWordAnnotation(bookId, chapter, verse, wordIndex, wordText)
        upsertOrDeleteWordAnnotation(cur.copy(isUnderlined = !cur.isUnderlined))
    }

    suspend fun toggleWordItalic(bookId: Int, chapter: Int, verse: Int, wordIndex: Int, wordText: String) {
        val cur = getOrCreateWordAnnotation(bookId, chapter, verse, wordIndex, wordText)
        upsertOrDeleteWordAnnotation(cur.copy(isItalic = !cur.isItalic))
    }

    suspend fun setWordTextColor(
        bookId: Int,
        chapter: Int,
        verse: Int,
        wordIndex: Int,
        wordText: String,
        colorHex: Long
    ) {
        val cur = getOrCreateWordAnnotation(bookId, chapter, verse, wordIndex, wordText)
        upsertOrDeleteWordAnnotation(cur.copy(textColorHex = colorHex))
    }

    suspend fun toggleWordTextBox(bookId: Int, chapter: Int, verse: Int, wordIndex: Int, wordText: String) {
        val cur = getOrCreateWordAnnotation(bookId, chapter, verse, wordIndex, wordText)
        upsertOrDeleteWordAnnotation(cur.copy(hasTextBox = !cur.hasTextBox))
    }

    suspend fun setWordNote(
        bookId: Int,
        chapter: Int,
        verse: Int,
        wordIndex: Int,
        wordText: String,
        noteText: String
    ) {
        val cur = getOrCreateWordAnnotation(bookId, chapter, verse, wordIndex, wordText)
        upsertOrDeleteWordAnnotation(cur.copy(noteText = noteText.trim()))
    }

    suspend fun saveNote(note: StudyNoteEntity): Long = dao.upsertNote(note)

    suspend fun deleteNote(id: Long) = dao.deleteNote(id)

    suspend fun toggleFavorite(
        keyId: String,
        category: String,
        title: String,
        subtitle: String,
        htmlBody: String,
        currentlyFavorite: Boolean
    ) {
        if (currentlyFavorite) {
            dao.deleteFavorite(keyId)
        } else {
            dao.upsertFavorite(
                FavoriteEntryEntity(
                    keyId = keyId,
                    category = category,
                    title = title,
                    subtitle = subtitle,
                    htmlBody = htmlBody
                )
            )
        }
    }

    fun getDailyVerse(): DailyVerse {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return dailyVerses[dayOfYear % dailyVerses.size]
    }

    companion object {
        private val dailyVerses = listOf(
            DailyVerse(
                1, 1, 1,
                "ஆதியிலே தேவன் வானத்தையும் பூமியையும் சிருஷ்டித்தார்.",
                "In the beginning God created the heaven and the earth."
            ),
            DailyVerse(
                19, 23, 1,
                "கர்த்தர் என் மேய்ப்பராயிருக்கிறார்; நான் தாழ்ச்சியடையேன்.",
                "The LORD is my shepherd; I shall not want."
            ),
            DailyVerse(
                43, 3, 16,
                "தேவன், தம்முடைய ஒரேபேறான குமாரனை விசுவாசிக்கிறவன் எவனோ அவன் கெட்டுப்போகாமல் நித்தியஜீவனை அடையும்படிக்கு, அவரைத் தந்தருளி, இவ்வளவாய் உலகத்தில் அன்புகூர்ந்தார்.",
                "For God so loved the world, that he gave his only begotten Son, that whosoever believeth in him should not perish, but have everlasting life."
            ),
            DailyVerse(
                46, 13, 13,
                "இப்பொழுது விசுவாசம், நம்பிக்கை, அன்பு இம்மூன்றும் நிலைத்திருக்கிறது; இவைகளில் அன்பே பெரியது.",
                "And now abideth faith, hope, charity, these three; but the greatest of these is charity."
            ),
            DailyVerse(
                19, 121, 2,
                "வானத்தையும் பூமியையும் உண்டாக்கின கர்த்தரிடத்திலிருந்து எனக்கு ஒத்தாசை வரும்.",
                "My help cometh from the LORD, which made heaven and earth."
            ),
            DailyVerse(
                40, 5, 9,
                "சமாதானம்பண்ணுகிறவர்கள் பாக்கியவான்கள்; அவர்கள் தேவனுடைய புத்திரர் என்னப்படுவார்கள்.",
                "Blessed are the peacemakers: for they shall be called the children of God."
            )
        )
    }
}
