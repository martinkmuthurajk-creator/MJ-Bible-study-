package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BibleDao {
    // Installed Modules
    @Query("SELECT * FROM installed_modules ORDER BY typeName ASC, isDefault DESC, title ASC")
    fun observeModules(): Flow<List<InstalledModuleEntity>>

    @Query("SELECT * FROM installed_modules")
    suspend fun getAllModules(): List<InstalledModuleEntity>

    @Query("SELECT * FROM installed_modules WHERE id = :id LIMIT 1")
    suspend fun getModuleById(id: String): InstalledModuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModule(module: InstalledModuleEntity)

    @Query("UPDATE installed_modules SET isDefault = (id = :moduleId) WHERE typeName = :typeName")
    suspend fun setDefaultModule(typeName: String, moduleId: String)

    @Query("DELETE FROM installed_modules WHERE id = :id")
    suspend fun deleteModule(id: String)

    // Study Notes
    @Query("SELECT * FROM study_notes ORDER BY updatedAt DESC")
    fun observeNotes(): Flow<List<StudyNoteEntity>>

    @Query("SELECT * FROM study_notes ORDER BY updatedAt DESC")
    suspend fun getAllNotes(): List<StudyNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: StudyNoteEntity): Long

    @Query("DELETE FROM study_notes WHERE id = :id")
    suspend fun deleteNote(id: Long)

    // Verse Highlights & Bookmarks
    @Query("SELECT * FROM verse_highlights ORDER BY updatedAt DESC")
    fun observeAllHighlights(): Flow<List<VerseHighlightEntity>>

    @Query("SELECT * FROM verse_highlights")
    suspend fun getAllHighlights(): List<VerseHighlightEntity>

    @Query("SELECT * FROM verse_highlights WHERE bookId = :bookId AND chapter = :chapter")
    fun observeHighlightsForChapter(bookId: Int, chapter: Int): Flow<List<VerseHighlightEntity>>

    @Query("SELECT * FROM verse_highlights WHERE bookId = :bookId AND chapter = :chapter AND verse = :verse LIMIT 1")
    suspend fun getHighlight(bookId: Int, chapter: Int, verse: Int): VerseHighlightEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHighlight(entity: VerseHighlightEntity)

    @Query("DELETE FROM verse_highlights WHERE bookId = :bookId AND chapter = :chapter AND verse = :verse")
    suspend fun deleteHighlight(bookId: Int, chapter: Int, verse: Int)

    // Per-word Annotations (highlight, underline, italic, text color, text box, note)
    @Query("SELECT * FROM word_annotations WHERE bookId = :bookId AND chapter = :chapter ORDER BY verse ASC, wordIndex ASC")
    fun observeWordAnnotationsForChapter(bookId: Int, chapter: Int): Flow<List<WordAnnotationEntity>>

    @Query("SELECT * FROM word_annotations ORDER BY updatedAt DESC")
    fun observeAllWordAnnotations(): Flow<List<WordAnnotationEntity>>

    @Query("SELECT * FROM word_annotations WHERE bookId = :bookId AND chapter = :chapter AND verse = :verse AND wordIndex = :wordIndex LIMIT 1")
    suspend fun getWordAnnotation(bookId: Int, chapter: Int, verse: Int, wordIndex: Int): WordAnnotationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWordAnnotation(entity: WordAnnotationEntity)

    @Query("DELETE FROM word_annotations WHERE bookId = :bookId AND chapter = :chapter AND verse = :verse AND wordIndex = :wordIndex")
    suspend fun deleteWordAnnotation(bookId: Int, chapter: Int, verse: Int, wordIndex: Int)

    // Reading History
    @Query("SELECT * FROM reading_history ORDER BY visitedAt DESC LIMIT 40")
    fun observeHistory(): Flow<List<ReadingHistoryEntity>>

    @Insert
    suspend fun insertHistory(entry: ReadingHistoryEntity)

    @Query("DELETE FROM reading_history")
    suspend fun clearHistory()

    // Favorites (Dictionary & Devotionals)
    @Query("SELECT * FROM favorite_entries WHERE category = :category ORDER BY createdAt DESC")
    fun observeFavorites(category: String): Flow<List<FavoriteEntryEntity>>

    @Query("SELECT * FROM favorite_entries")
    suspend fun getAllFavorites(): List<FavoriteEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavorite(entry: FavoriteEntryEntity)

    @Query("DELETE FROM favorite_entries WHERE keyId = :keyId")
    suspend fun deleteFavorite(keyId: String)
}
