package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AccentPalette
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.AppThemeMode
import com.example.model.CustomFontItem
import com.example.model.ScriptureFont
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.studyPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mj_bible_study_prefs"
)

class ReadingPreferencesRepository(private val context: Context) {

    private object Keys {
        val UI_LANGUAGE = stringPreferencesKey("ui_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val SCRIPTURE_FONT = stringPreferencesKey("scripture_font")
        val CUSTOM_FONT_PATH = stringPreferencesKey("custom_font_path")
        val CUSTOM_FONTS_JSON = stringPreferencesKey("custom_fonts_json")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val LINE_SPACING = floatPreferencesKey("line_spacing")
        val SHOW_VERSE_NUMBERS = booleanPreferencesKey("show_verse_numbers")
        val RED_LETTER_WORDS = booleanPreferencesKey("red_letter_words")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val LAST_BOOK_ID = intPreferencesKey("last_book_id")
        val LAST_CHAPTER = intPreferencesKey("last_chapter")
        val LAST_VERSE = intPreferencesKey("last_verse")
        val PARALLEL_IDS = stringPreferencesKey("parallel_module_ids")
    }

    val settingsFlow: Flow<AppSettings> = context.studyPrefsDataStore.data.map { prefs ->
        val lang = prefs[Keys.UI_LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
            ?: AppLanguage.TAMIL
        val theme = prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
            ?: AppThemeMode.LIGHT
        val accent = prefs[Keys.ACCENT_PALETTE]?.let { runCatching { AccentPalette.valueOf(it) }.getOrNull() }
            ?: AccentPalette.ROYAL
        val font = prefs[Keys.SCRIPTURE_FONT]?.let { runCatching { ScriptureFont.valueOf(it) }.getOrNull() }
            ?: ScriptureFont.NOTO_SERIF_TAMIL
        val customFontPath = prefs[Keys.CUSTOM_FONT_PATH]?.takeIf { it.isNotBlank() }
        val customFonts = decodeCustomFonts(prefs[Keys.CUSTOM_FONTS_JSON].orEmpty())
        val fontSize = (prefs[Keys.FONT_SIZE_SP] ?: 18f).coerceIn(14f, 28f)
        val lineSpacing = (prefs[Keys.LINE_SPACING] ?: 1.6f).coerceIn(1.25f, 2.1f)
        val showNums = prefs[Keys.SHOW_VERSE_NUMBERS] ?: true
        val redLetter = prefs[Keys.RED_LETTER_WORDS] ?: true
        val keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false
        val lastBook = (prefs[Keys.LAST_BOOK_ID] ?: 1).coerceIn(1, 66)
        val lastChap = (prefs[Keys.LAST_CHAPTER] ?: 1).coerceAtLeast(1)
        val lastVerse = (prefs[Keys.LAST_VERSE] ?: 1).coerceAtLeast(1)
        val parallelIds = prefs[Keys.PARALLEL_IDS]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.take(4)
            ?: emptyList()

        AppSettings(
            uiLanguage = lang,
            themeMode = theme,
            accentPalette = accent,
            scriptureFont = font,
            customFontPath = customFontPath,
            customFonts = customFonts,
            fontSizeSp = fontSize,
            lineSpacing = lineSpacing,
            showVerseNumbers = showNums,
            redLetterWords = redLetter,
            keepScreenOn = keepScreenOn,
            lastBookId = lastBook,
            lastChapter = lastChap,
            lastVerse = lastVerse,
            parallelModuleIds = parallelIds
        )
    }

    suspend fun setUiLanguage(lang: AppLanguage) =
        context.studyPrefsDataStore.edit { it[Keys.UI_LANGUAGE] = lang.name }

    suspend fun setThemeMode(mode: AppThemeMode) =
        context.studyPrefsDataStore.edit { it[Keys.THEME_MODE] = mode.name }

    suspend fun setAccentPalette(palette: AccentPalette) =
        context.studyPrefsDataStore.edit { it[Keys.ACCENT_PALETTE] = palette.name }

    suspend fun setScriptureFont(font: ScriptureFont) =
        context.studyPrefsDataStore.edit {
            it[Keys.SCRIPTURE_FONT] = font.name
            it.remove(Keys.CUSTOM_FONT_PATH)
        }

    suspend fun setCustomFontPath(path: String?) =
        context.studyPrefsDataStore.edit {
            if (path.isNullOrBlank()) it.remove(Keys.CUSTOM_FONT_PATH)
            else it[Keys.CUSTOM_FONT_PATH] = path
        }

    suspend fun addCustomFont(item: CustomFontItem) {
        context.studyPrefsDataStore.edit { prefs ->
            val current = decodeCustomFonts(prefs[Keys.CUSTOM_FONTS_JSON].orEmpty())
                .filterNot { it.filePath == item.filePath }
            val updated = listOf(item) + current
            prefs[Keys.CUSTOM_FONTS_JSON] = encodeCustomFonts(updated)
            prefs[Keys.CUSTOM_FONT_PATH] = item.filePath
        }
    }

    suspend fun removeCustomFont(id: String) {
        context.studyPrefsDataStore.edit { prefs ->
            val current = decodeCustomFonts(prefs[Keys.CUSTOM_FONTS_JSON].orEmpty())
            val removed = current.firstOrNull { it.id == id }
            val updated = current.filterNot { it.id == id }
            prefs[Keys.CUSTOM_FONTS_JSON] = encodeCustomFonts(updated)
            if (removed != null && prefs[Keys.CUSTOM_FONT_PATH] == removed.filePath) {
                prefs.remove(Keys.CUSTOM_FONT_PATH)
            }
        }
    }

    suspend fun setFontSize(sizeSp: Float) =
        context.studyPrefsDataStore.edit { it[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(14f, 28f) }

    suspend fun setLineSpacing(multiplier: Float) =
        context.studyPrefsDataStore.edit { it[Keys.LINE_SPACING] = multiplier.coerceIn(1.25f, 2.1f) }

    suspend fun setShowVerseNumbers(show: Boolean) =
        context.studyPrefsDataStore.edit { it[Keys.SHOW_VERSE_NUMBERS] = show }

    suspend fun setRedLetterWords(enabled: Boolean) =
        context.studyPrefsDataStore.edit { it[Keys.RED_LETTER_WORDS] = enabled }

    suspend fun setKeepScreenOn(enabled: Boolean) =
        context.studyPrefsDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }

    suspend fun setLastRead(bookId: Int, chapter: Int, verse: Int = 1) {
        context.studyPrefsDataStore.edit {
            it[Keys.LAST_BOOK_ID] = bookId
            it[Keys.LAST_CHAPTER] = chapter
            it[Keys.LAST_VERSE] = verse
        }
    }

    suspend fun setParallelModuleIds(ids: List<String>) {
        context.studyPrefsDataStore.edit {
            it[Keys.PARALLEL_IDS] = ids.distinct().take(4).joinToString(",")
        }
    }

    private fun decodeCustomFonts(raw: String): List<CustomFontItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optString("id")
                    val name = obj.optString("name")
                    val path = obj.optString("filePath")
                    if (id.isNotBlank() && name.isNotBlank() && path.isNotBlank()) {
                        add(CustomFontItem(id = id, name = name, filePath = path))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeCustomFonts(list: List<CustomFontItem>): String {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("filePath", it.filePath)
            )
        }
        return arr.toString()
    }
}
