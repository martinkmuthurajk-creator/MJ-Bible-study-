package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "installed_modules")
data class InstalledModuleEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val localPath: String,
    val title: String,
    val abbreviation: String,
    val description: String,
    val language: String,
    val formatName: String,
    val typeName: String,
    val fileSizeBytes: Long,
    val isDefault: Boolean,
    val hasStrongs: Boolean,
    val importedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_notes")
data class StudyNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val body: String,
    val folderName: String = "General",
    val tagsCsv: String = "",
    val colorHex: Long = 0xFF6D4AFF,
    val bookId: Int? = null,
    val chapter: Int? = null,
    val verse: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "verse_highlights",
    primaryKeys = ["bookId", "chapter", "verse"]
)
data class VerseHighlightEntity(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val colorName: String,
    val isBookmarked: Boolean,
    val snippet: String,
    val isUnderlined: Boolean = false,
    val isItalic: Boolean = false,
    val textColorHex: Long = 0L,
    val hasTextBox: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "word_annotations",
    primaryKeys = ["bookId", "chapter", "verse", "wordIndex"]
)
data class WordAnnotationEntity(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val wordIndex: Int,
    val wordText: String,
    val highlightColorName: String = "NONE",
    val isUnderlined: Boolean = false,
    val isItalic: Boolean = false,
    val textColorHex: Long = 0L,
    val hasTextBox: Boolean = false,
    val noteText: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reading_history")
data class ReadingHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val moduleAbbr: String,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_entries")
data class FavoriteEntryEntity(
    @PrimaryKey val keyId: String,
    val category: String, // "DICTIONARY" or "DEVOTIONAL"
    val title: String,
    val subtitle: String,
    val htmlBody: String,
    val createdAt: Long = System.currentTimeMillis()
)
