package com.example.parser

enum class ModuleFormat(val label: String) {
    MYBIBLE("MyBible (.SQLite3)"),
    MYSWORD("MySword (.mybible)")
}

enum class ModuleType(val labelEn: String, val labelTa: String) {
    BIBLE("Bible", "வேதாகமம்"),
    COMMENTARY("Commentary", "விளக்கவுரை"),
    DICTIONARY("Dictionary", "அகராதி"),
    DEVOTIONAL("Devotional", "தினசரி தியானம்"),
    CROSS_REFERENCE("Cross References", "குறுக்கு வசனங்கள்")
}

data class DetectedModuleInfo(
    val format: ModuleFormat,
    val type: ModuleType,
    val title: String,
    val abbreviation: String,
    val description: String,
    val language: String,
    val hasStrongs: Boolean = false
)

sealed interface VerseSpan {
    data class Text(
        val content: String,
        val isItalic: Boolean = false,
        val isRedLetter: Boolean = false,
        val isHeading: Boolean = false,
        val isEmphasis: Boolean = false
    ) : VerseSpan

    data class StrongsTag(val code: String) : VerseSpan
    data class Footnote(val marker: String, val text: String) : VerseSpan
    data class Note(val text: String) : VerseSpan
    data object ParagraphBreak : VerseSpan
}

data class ParsedVerseContent(
    val plainText: String,
    val spans: List<VerseSpan>,
    val strongsCodes: List<String>,
    val footnotes: List<String>,
    val headings: List<String>
)

data class ModuleVerse(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val rawText: String,
    val parsed: ParsedVerseContent
)

data class ModuleCommentaryEntry(
    val id: String,
    val bookId: Int,
    val chapterFrom: Int,
    val verseFrom: Int,
    val chapterTo: Int,
    val verseTo: Int,
    val marker: String,
    val htmlText: String,
    val plainPreview: String
)

data class ModuleDictionaryEntry(
    val word: String,
    val htmlDefinition: String,
    val plainPreview: String
)

data class ModuleDevotionalEntry(
    val month: Int,
    val day: Int,
    val title: String,
    val htmlContent: String,
    val plainPreview: String
)

class InvalidModuleException(message: String, cause: Throwable? = null) : Exception(message, cause)
