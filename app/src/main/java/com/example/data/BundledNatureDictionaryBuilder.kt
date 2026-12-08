package com.example.data

import android.database.sqlite.SQLiteDatabase
import java.io.File

/**
 * Generates and maintains 3 full inbuilt MyBible-compatible (.SQLite3) dictionary databases
 * inside the app's module storage:
 *  1. Bible_Plants.SQLite3   (வேதாகமத் தாவரங்கள்)
 *  2. Bible_Objects.SQLite3  (வேதாகமப் பொருட்கள்)
 *  3. Bible_Animals.SQLite3  (வேதாகம விலங்குகள்)
 *
 * Each database uses the genuine MyBible dictionary schema (`info` + `dictionary`) so they
 * work natively in the Dictionary tab, strongs/cross-ref links, and verse-end popups.
 */
object BundledNatureDictionaryBuilder {

    data class Spec(
        val id: String,
        val fileName: String,
        val category: NatureCategory,
        val title: String,
        val abbreviation: String,
        val description: String,
        val language: String = "ta-en"
    )

    val inbuiltSpecs = listOf(
        Spec(
            id = "inbuilt_Bible_Plants.SQLite3",
            fileName = "Bible_Plants.SQLite3",
            category = NatureCategory.PLANT,
            title = "வேதாகமத் தாவரங்கள் (Bible Plants)",
            abbreviation = "PLANTS",
            description = "Inbuilt Tamil + English Bible Flora & Plants Dictionary (தாவரங்கள் அகராதி)"
        ),
        Spec(
            id = "inbuilt_Bible_Objects.SQLite3",
            fileName = "Bible_Objects.SQLite3",
            category = NatureCategory.OBJECT,
            title = "வேதாகமப் பொருட்கள் (Bible Objects)",
            abbreviation = "OBJECTS",
            description = "Inbuilt Tamil + English Bible Artifacts, Vessels & Objects Dictionary (பொருட்கள் அகராதி)"
        ),
        Spec(
            id = "inbuilt_Bible_Animals.SQLite3",
            fileName = "Bible_Animals.SQLite3",
            category = NatureCategory.ANIMAL,
            title = "வேதாகம விலங்குகள் (Bible Animals)",
            abbreviation = "ANIMALS",
            description = "Inbuilt Tamil + English Bible Fauna & Animals Dictionary (விலங்குகள் அகராதி)"
        )
    )

    fun ensureDatabaseCreated(targetFile: File, spec: Spec) {
        val entries = BibleEnrichmentCatalog.natureEntries.filter { it.category == spec.category }
        if (targetFile.exists() && targetFile.length() > 1024L) {
            val existingCount = runCatching {
                SQLiteDatabase.openDatabase(
                    targetFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS
                ).use { db ->
                    db.rawQuery("SELECT COUNT(*) FROM dictionary", null).use { c ->
                        if (c.moveToFirst()) c.getInt(0) else 0
                    }
                }
            }.getOrDefault(0)
            if (existingCount >= entries.size) return
        }
        targetFile.parentFile?.mkdirs()
        if (targetFile.exists()) targetFile.delete()
        val db = SQLiteDatabase.openOrCreateDatabase(targetFile, null)
        db.use { sqlite ->
            sqlite.beginTransaction()
            try {
                sqlite.execSQL("CREATE TABLE IF NOT EXISTS info (name TEXT PRIMARY KEY, value TEXT)")
                sqlite.execSQL("CREATE TABLE IF NOT EXISTS dictionary (topic TEXT PRIMARY KEY, definition TEXT)")
                sqlite.execSQL("CREATE INDEX IF NOT EXISTS idx_dictionary_topic ON dictionary(topic)")

                val infoRows = listOf(
                    "title" to spec.title,
                    "abbreviation" to spec.abbreviation,
                    "description" to spec.description,
                    "language" to spec.language
                )
                for ((k, v) in infoRows) {
                    sqlite.execSQL("INSERT OR REPLACE INTO info (name, value) VALUES (?, ?)", arrayOf(k, v))
                }

                for (entry in entries) {
                    val topic = "${entry.nameEn} • ${entry.nameTa}"
                    val htmlDef = buildHtmlDefinition(entry)
                    sqlite.execSQL(
                        "INSERT OR REPLACE INTO dictionary (topic, definition) VALUES (?, ?)",
                        arrayOf(topic, htmlDef)
                    )
                }
                sqlite.setTransactionSuccessful()
            } finally {
                sqlite.endTransaction()
            }
        }
    }

    private fun buildHtmlDefinition(entry: NatureEntry): String {
        val refsHtml = entry.references.joinToString(" • ") { ref ->
            val enRef = ref.format(isTamil = false)
            val taRef = ref.format(isTamil = true)
            "<a href=\"$enRef\">$taRef ($enRef)</a>"
        }
        val strongsTags = extractStrongsCodes(entry.originalTerm)
        val strongsHtml = if (strongsTags.isNotEmpty()) {
            "<p><b>Strong's:</b> " + strongsTags.joinToString(", ") { "<a href=\"$it\">$it</a>" } + "</p>"
        } else {
            ""
        }
        val kwLine = entry.keywords.take(8).joinToString(", ")
        return buildString {
            append("<h3>${entry.nameTa} / ${entry.nameEn}</h3>")
            append("<p><i>${entry.originalTerm}</i></p>")
            append("<p><b>தமிழ் விளக்கம்:</b> ${entry.descriptionTa}</p>")
            append("<p><b>English Meaning:</b> ${entry.descriptionEn}</p>")
            if (strongsHtml.isNotEmpty()) append(strongsHtml)
            append("<p><b>Scripture References:</b> $refsHtml</p>")
            if (kwLine.isNotBlank()) append("<p><small>Keywords: $kwLine</small></p>")
        }
    }

    private fun extractStrongsCodes(text: String): List<String> =
        Regex("\\b[HG]\\d{1,5}\\b").findAll(text).map { it.value }.distinct().toList()
}
