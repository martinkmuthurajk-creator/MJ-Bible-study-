package com.example.data

import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.example.model.BibleCatalog
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class ParsedJsonVerseRow(
    val chapter: Int,
    val verse: Int,
    val text: String
)

/**
 * Builds a complete 66-book, 1,189-chapter offline MyBible (.SQLite3) database
 * for the public-domain Tamil Old Version Bible (all OT + NT books),
 * storing indexed verses (`book_number` 10..730, `chapter`, `verse`, `text`).
 */
object FullTamilOvInstaller {

    const val FULL_MODULE_ID = "inbuilt_TamilOV_Full.SQLite3"
    const val FULL_FILE_NAME = "TamilOV_Full.SQLite3"

    private val moshi = Moshi.Builder().build()

    private val repoBases = listOf(
        "https://raw.githubusercontent.com/aruljohn/Bible-tamil/master/",
        "https://raw.githubusercontent.com/aruljohn/Bible-tamil/main/"
    )

    fun parseBooksManifestJson(rawJson: String): List<String> {
        val rawList = moshi.adapter(List::class.java).fromJson(rawJson.trim()) ?: return emptyList()
        val names = mutableListOf<String>()
        for (item in rawList) {
            val name = when (item) {
                is String -> item.trim()
                is Map<*, *> -> {
                    val nestedBook = item["book"] as? Map<*, *>
                    (nestedBook?.get("english") as? String)?.trim()?.takeIf { it.isNotEmpty() }
                        ?: (item["english"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
                        ?: (item["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
                        ?: (item["book"] as? String)?.trim().orEmpty()
                }
                else -> ""
            }
            if (name.isNotBlank()) names.add(name)
        }
        return names
    }

    fun parseBookJsonToVerses(rawJson: String): List<ParsedJsonVerseRow> {
        val root = moshi.adapter(Map::class.java).fromJson(rawJson.trim()) ?: return emptyList()
        val chaptersArr = root["chapters"] as? List<*> ?: return emptyList()
        val list = mutableListOf<ParsedJsonVerseRow>()
        for (chItem in chaptersArr) {
            val chObj = chItem as? Map<*, *> ?: continue
            val chNum = parseFlexibleInt(chObj["chapter"])
            if (chNum <= 0) continue
            val versesArr = chObj["verses"] as? List<*> ?: continue
            for (vItem in versesArr) {
                val vObj = vItem as? Map<*, *> ?: continue
                val vNum = parseFlexibleInt(vObj["verse"])
                val text = (vObj["text"] as? String)?.trim().orEmpty()
                if (vNum > 0 && text.isNotEmpty()) {
                    list.add(ParsedJsonVerseRow(chNum, vNum, text))
                }
            }
        }
        return list
    }

    private fun parseFlexibleInt(value: Any?): Int = when (value) {
        is Number -> value.toInt()
        is String -> value.trim().toIntOrNull() ?: 0
        else -> 0
    }

    suspend fun downloadAndBuildFullSqlite(
        modulesDir: File,
        onProgress: (completedBooks: Int, totalBooks: Int, currentBookName: String) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        modulesDir.mkdirs()
        val tempFile = File(modulesDir, "tmp_${System.currentTimeMillis()}_$FULL_FILE_NAME")
        val finalFile = File(modulesDir, FULL_FILE_NAME)

        runCatching {
            val (activeBase, manifestJson) = fetchManifestWithFallback()
            val bookNames = parseBooksManifestJson(manifestJson)
            require(bookNames.size >= 66) {
                "Incomplete Bible manifest (${bookNames.size} books found)"
            }

            var totalVersesWritten = 0
            val db = SQLiteDatabase.openOrCreateDatabase(tempFile, null)
            db.use { sqlite ->
                sqlite.execSQL("CREATE TABLE IF NOT EXISTS info (name TEXT PRIMARY KEY, value TEXT)")
                sqlite.execSQL(
                    "CREATE TABLE IF NOT EXISTS verses (" +
                        "book_number INTEGER, chapter INTEGER, verse INTEGER, text TEXT)"
                )

                val meta = listOf(
                    "title" to "தமிழ் வேதாகமம் (Tamil OV - Full 66 Books)",
                    "abbreviation" to "தமிழ் OV",
                    "description" to "Complete 66 Books Tamil Old Version Offline Bible (1,189 Chapters)",
                    "language" to "ta"
                )
                sqlite.beginTransaction()
                try {
                    for ((k, v) in meta) {
                        sqlite.execSQL("INSERT OR REPLACE INTO info (name, value) VALUES (?, ?)", arrayOf(k, v))
                    }
                    sqlite.setTransactionSuccessful()
                } finally {
                    sqlite.endTransaction()
                }

                val insertStmt = sqlite.compileStatement(
                    "INSERT INTO verses (book_number, chapter, verse, text) VALUES (?, ?, ?, ?)"
                )

                for (i in 0 until 66) {
                    val bookId = i + 1
                    val remoteBookName = bookNames[i]
                    val myBibleBookNum = BibleCatalog.toMyBibleNumber(bookId)
                    onProgress(i + 1, 66, BibleCatalog.getBook(bookId).tamilName)

                    val encodedFile = "${Uri.encode(remoteBookName)}.json"
                    val bookJson = httpGetText(activeBase + encodedFile)
                    val rows = parseBookJsonToVerses(bookJson)

                    sqlite.beginTransaction()
                    try {
                        for (row in rows) {
                            insertStmt.clearBindings()
                            insertStmt.bindLong(1, myBibleBookNum.toLong())
                            insertStmt.bindLong(2, row.chapter.toLong())
                            insertStmt.bindLong(3, row.verse.toLong())
                            insertStmt.bindString(4, row.text)
                            insertStmt.executeInsert()
                            totalVersesWritten++
                        }
                        sqlite.setTransactionSuccessful()
                    } finally {
                        sqlite.endTransaction()
                    }
                }

                sqlite.execSQL(
                    "CREATE INDEX IF NOT EXISTS idx_verses_bcv ON verses (book_number, chapter, verse)"
                )
            }

            require(totalVersesWritten >= 25_000) {
                "Verification failed: only $totalVersesWritten verses downloaded"
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }
            finalFile
        }.onFailure {
            tempFile.delete()
        }
    }

    private fun fetchManifestWithFallback(): Pair<String, String> {
        var lastError: Throwable? = null
        for (base in repoBases) {
            try {
                val json = httpGetText("${base}Books.json")
                if (json.isNotBlank()) return base to json
            } catch (t: Throwable) {
                lastError = t
            }
        }
        throw IllegalStateException("Unable to reach Tamil OV repository", lastError)
    }

    private fun httpGetText(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 12_000
            readTimeout = 25_000
            setRequestProperty("User-Agent", "MJ-Bible-Study-Android/1.0")
        }
        val code = conn.responseCode
        val text = if (code in 200..299) {
            conn.inputStream.bufferedReader().use { it.readText() }
        } else {
            conn.disconnect()
            throw IllegalStateException("HTTP $code for $urlStr")
        }
        conn.disconnect()
        return text
    }
}
