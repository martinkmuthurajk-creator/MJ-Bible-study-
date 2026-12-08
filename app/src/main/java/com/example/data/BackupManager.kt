package com.example.data

import com.example.data.local.BibleDao
import com.example.data.local.FavoriteEntryEntity
import com.example.data.local.StudyNoteEntity
import com.example.data.local.VerseHighlightEntity
import com.example.model.BibleCatalog
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@JsonClass(generateAdapter = true)
data class BackupNoteDto(
    val title: String,
    val body: String,
    val folderName: String,
    val tagsCsv: String,
    val colorHex: Long,
    val bookId: Int?,
    val chapter: Int?,
    val verse: Int?,
    val createdAt: Long,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupHighlightDto(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val colorName: String,
    val isBookmarked: Boolean,
    val snippet: String,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupFavoriteDto(
    val keyId: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val htmlBody: String,
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class StudyBackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val notes: List<BackupNoteDto> = emptyList(),
    val highlights: List<BackupHighlightDto> = emptyList(),
    val favorites: List<BackupFavoriteDto> = emptyList()
)

class BackupManager(private val dao: BibleDao) {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(StudyBackupPayload::class.java).indent("  ")

    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        val notes = dao.getAllNotes().map {
            BackupNoteDto(
                title = it.title,
                body = it.body,
                folderName = it.folderName,
                tagsCsv = it.tagsCsv,
                colorHex = it.colorHex,
                bookId = it.bookId,
                chapter = it.chapter,
                verse = it.verse,
                createdAt = it.createdAt,
                updatedAt = it.updatedAt
            )
        }
        val highlights = dao.getAllHighlights().map {
            BackupHighlightDto(
                bookId = it.bookId,
                chapter = it.chapter,
                verse = it.verse,
                colorName = it.colorName,
                isBookmarked = it.isBookmarked,
                snippet = it.snippet,
                updatedAt = it.updatedAt
            )
        }
        val favorites = dao.getAllFavorites().map {
            BackupFavoriteDto(
                keyId = it.keyId,
                category = it.category,
                title = it.title,
                subtitle = it.subtitle,
                htmlBody = it.htmlBody,
                createdAt = it.createdAt
            )
        }
        adapter.toJson(StudyBackupPayload(notes = notes, highlights = highlights, favorites = favorites))
    }

    suspend fun exportNotesPlainText(): String = withContext(Dispatchers.IO) {
        val notes = dao.getAllNotes()
        if (notes.isEmpty()) return@withContext "MJ Bible Study — Notes Export\n\n(No notes)"
        buildString {
            append("MJ Bible Study — Notes Export\n")
            append("========================================\n\n")
            for (n in notes) {
                val ref = if (n.bookId != null && n.chapter != null && n.verse != null) {
                    val b = BibleCatalog.getBook(n.bookId)
                    " [${b.tamilName} / ${b.englishName} ${n.chapter}:${n.verse}]"
                } else ""
                append("• ${n.title}$ref\n")
                append("  Folder: ${n.folderName}")
                if (n.tagsCsv.isNotBlank()) append(" | Tags: ${n.tagsCsv}")
                append("\n")
                append("${n.body}\n\n----------------------------------------\n\n")
            }
        }
    }

    suspend fun importJson(json: String): Int = withContext(Dispatchers.IO) {
        val payload = adapter.fromJson(json) ?: return@withContext 0
        var count = 0
        for (n in payload.notes) {
            dao.upsertNote(
                StudyNoteEntity(
                    title = n.title,
                    body = n.body,
                    folderName = n.folderName,
                    tagsCsv = n.tagsCsv,
                    colorHex = n.colorHex,
                    bookId = n.bookId,
                    chapter = n.chapter,
                    verse = n.verse,
                    createdAt = n.createdAt,
                    updatedAt = n.updatedAt
                )
            )
            count++
        }
        for (h in payload.highlights) {
            dao.upsertHighlight(
                VerseHighlightEntity(
                    bookId = h.bookId,
                    chapter = h.chapter,
                    verse = h.verse,
                    colorName = h.colorName,
                    isBookmarked = h.isBookmarked,
                    snippet = h.snippet,
                    updatedAt = h.updatedAt
                )
            )
            count++
        }
        for (f in payload.favorites) {
            dao.upsertFavorite(
                FavoriteEntryEntity(
                    keyId = f.keyId,
                    category = f.category,
                    title = f.title,
                    subtitle = f.subtitle,
                    htmlBody = f.htmlBody,
                    createdAt = f.createdAt
                )
            )
            count++
        }
        count
    }
}
