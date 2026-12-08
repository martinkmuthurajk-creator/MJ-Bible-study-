package com.example.parser

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.example.model.BibleCatalog
import java.io.File
import java.util.Locale

/**
 * Schema-first SQLite reader for MyBible (.SQLite3) and MySword (.mybible) modules.
 * Never relies solely on file extensions: inspects sqlite_master and info/Details metadata.
 * Enforces indexed/WHERE queries for instant opening on 100MB+ module files.
 */
object SqliteModuleReader {

    fun inspectModule(file: File): DetectedModuleInfo {
        if (!file.exists() || !file.isFile) {
            throw InvalidModuleException("Module file not found: ${file.name}")
        }
        return openReadOnly(file) { db ->
            val tables = readTableNames(db)
            val lowerTables = tables.map { it.lowercase(Locale.ROOT) }.toSet()

            val hasInfo = "info" in lowerTables
            val hasDetails = "details" in lowerTables

            val format = when {
                hasInfo && !hasDetails -> ModuleFormat.MYBIBLE
                hasDetails && !hasInfo -> ModuleFormat.MYSWORD
                "verses" in lowerTables || "commentaries" in lowerTables || "devotions" in lowerTables || "cross_references" in lowerTables -> ModuleFormat.MYBIBLE
                "bible" in lowerTables || "commentary" in lowerTables -> ModuleFormat.MYSWORD
                hasInfo -> ModuleFormat.MYBIBLE
                hasDetails -> ModuleFormat.MYSWORD
                else -> throw InvalidModuleException(
                    "Unrecognized SQLite Bible schema (missing info/Details and content tables)"
                )
            }

            val type = detectModuleType(format, lowerTables)

            val meta = if (format == ModuleFormat.MYBIBLE) {
                readMyBibleInfo(db, tables)
            } else {
                readMySwordDetails(db, tables)
            }

            val fallbackName = file.nameWithoutExtension
                .removeSuffix(".bbl")
                .removeSuffix(".cmt")
                .removeSuffix(".dct")
                .removeSuffix(".devotions")
                .removeSuffix(".commentaries")
                .removeSuffix(".dictionary")

            val title = meta["title"]?.takeIf { it.isNotBlank() }
                ?: meta["description"]?.takeIf { it.isNotBlank() }
                ?: fallbackName

            val abbr = meta["abbreviation"]?.takeIf { it.isNotBlank() }
                ?: title.take(8).uppercase(Locale.ROOT)

            val lang = meta["language"]?.takeIf { it.isNotBlank() } ?: "en"
            val desc = meta["description"].orEmpty()
            val hasStrongs = meta["strong_numbers"]?.equals("true", ignoreCase = true) == true ||
                meta["strong"] == "1" ||
                detectStrongsSample(db, format, type, tables)

            DetectedModuleInfo(
                format = format,
                type = type,
                title = title,
                abbreviation = abbr,
                description = desc,
                language = lang,
                hasStrongs = hasStrongs
            )
        }
    }

    fun readBibleChapter(
        file: File,
        format: ModuleFormat,
        canonicalBookId: Int,
        chapter: Int
    ): List<ModuleVerse> = openReadOnly(file) { db ->
        val tables = readTableNames(db)
        val tableName = findTable(tables, if (format == ModuleFormat.MYBIBLE) "verses" else "Bible")
            ?: return@openReadOnly emptyList()

        val cols = readColumns(db, tableName)
        val bookCol = findCol(cols, "book_number", "Book", "book") ?: return@openReadOnly emptyList()
        val chapCol = findCol(cols, "chapter", "Chapter") ?: return@openReadOnly emptyList()
        val verseCol = findCol(cols, "verse", "Verse") ?: return@openReadOnly emptyList()
        val textCol = findCol(cols, "text", "Scripture", "scripture") ?: return@openReadOnly emptyList()

        val primaryBookNum = if (format == ModuleFormat.MYBIBLE) {
            BibleCatalog.toMyBibleNumber(canonicalBookId)
        } else {
            canonicalBookId
        }

        val rows = queryVersesForBookNumber(
            db, tableName, bookCol, chapCol, verseCol, textCol,
            canonicalBookId, primaryBookNum, chapter
        )
        if (rows.isNotEmpty() || primaryBookNum == canonicalBookId) {
            return@openReadOnly rows
        }
        // Fallback: some non-standard MyBible files use 1..66
        queryVersesForBookNumber(
            db, tableName, bookCol, chapCol, verseCol, textCol,
            canonicalBookId, canonicalBookId, chapter
        )
    }

    fun searchBibleVerses(
        file: File,
        format: ModuleFormat,
        query: String,
        limit: Int = 60
    ): List<ModuleVerse> = openReadOnly(file) { db ->
        val cleanQuery = query.trim()
        if (cleanQuery.length < 2) return@openReadOnly emptyList()

        val tables = readTableNames(db)
        val tableName = findTable(tables, if (format == ModuleFormat.MYBIBLE) "verses" else "Bible")
            ?: return@openReadOnly emptyList()

        val cols = readColumns(db, tableName)
        val bookCol = findCol(cols, "book_number", "Book", "book") ?: return@openReadOnly emptyList()
        val chapCol = findCol(cols, "chapter", "Chapter") ?: return@openReadOnly emptyList()
        val verseCol = findCol(cols, "verse", "Verse") ?: return@openReadOnly emptyList()
        val textCol = findCol(cols, "text", "Scripture", "scripture") ?: return@openReadOnly emptyList()

        val results = mutableListOf<ModuleVerse>()
        db.rawQuery(
            "SELECT $bookCol, $chapCol, $verseCol, $textCol FROM $tableName WHERE $textCol LIKE ? LIMIT ?",
            arrayOf("%$cleanQuery%", limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val rawBook = c.getInt(0)
                val canonicalId = if (format == ModuleFormat.MYBIBLE) {
                    BibleCatalog.fromMyBibleNumber(rawBook)?.id ?: continue
                } else {
                    rawBook.takeIf { it in 1..66 } ?: continue
                }
                val ch = c.getInt(1)
                val vs = c.getInt(2)
                val rawText = c.getString(3).orEmpty()
                results.add(
                    ModuleVerse(
                        bookId = canonicalId,
                        chapter = ch,
                        verse = vs,
                        rawText = rawText,
                        parsed = ModuleTagParser.parseVerse(rawText)
                    )
                )
            }
        }
        results
    }

    fun readCommentaryForChapter(
        file: File,
        format: ModuleFormat,
        canonicalBookId: Int,
        chapter: Int,
        verseFilter: Int? = null
    ): List<ModuleCommentaryEntry> = openReadOnly(file) { db ->
        val tables = readTableNames(db)
        val tableName = findTable(
            tables,
            if (format == ModuleFormat.MYBIBLE) "commentaries" else "Commentary"
        ) ?: return@openReadOnly emptyList()

        val cols = readColumns(db, tableName)
        val bookCol = findCol(cols, "book_number", "Book", "book") ?: return@openReadOnly emptyList()
        val chFromCol = findCol(cols, "chapter_number_from", "Chapter", "chapter") ?: return@openReadOnly emptyList()
        val vFromCol = findCol(cols, "verse_number_from", "FromVerse", "fromverse", "verse")
        val chToCol = findCol(cols, "chapter_number_to", "ChapterTo")
        val vToCol = findCol(cols, "verse_number_to", "ToVerse", "toverse")
        val markerCol = findCol(cols, "marker")
        val textCol = findCol(cols, "text", "Comments", "comments", "data") ?: return@openReadOnly emptyList()

        val targetBook = if (format == ModuleFormat.MYBIBLE) {
            BibleCatalog.toMyBibleNumber(canonicalBookId)
        } else {
            canonicalBookId
        }

        val selectCols = buildList {
            add(chFromCol)
            add(vFromCol ?: "0")
            add(chToCol ?: chFromCol)
            add(vToCol ?: (vFromCol ?: "0"))
            add(markerCol ?: "''")
            add(textCol)
        }.joinToString(", ")

        val sql = buildString {
            append("SELECT $selectCols FROM $tableName WHERE $bookCol = ? AND $chFromCol <= ?")
            if (chToCol != null) {
                append(" AND ($chToCol >= ? OR $chToCol IS NULL OR $chToCol = 0)")
            } else {
                append(" AND $chFromCol = ?")
            }
            if (vFromCol != null) {
                append(" ORDER BY $chFromCol ASC, $vFromCol ASC LIMIT 120")
            } else {
                append(" LIMIT 120")
            }
        }

        val args = arrayOf(targetBook.toString(), chapter.toString(), chapter.toString())
        val entries = mutableListOf<ModuleCommentaryEntry>()
        db.rawQuery(sql, args).use { c ->
            var idx = 0
            while (c.moveToNext()) {
                val chFrom = c.getInt(0)
                val vFrom = c.getInt(1)
                val chTo = c.getInt(2).let { if (it <= 0) chFrom else it }
                val vTo = c.getInt(3).let { if (it <= 0) vFrom else it }
                val marker = c.getString(4).orEmpty()
                val html = c.getString(5).orEmpty()

                val matchesVerse = verseFilter == null ||
                    (vFrom == 0 && vTo == 0) ||
                    (verseFilter in vFrom..vTo)
                if (matchesVerse && html.isNotBlank()) {
                    entries.add(
                        ModuleCommentaryEntry(
                            id = "${canonicalBookId}_${chFrom}_${vFrom}_$idx",
                            bookId = canonicalBookId,
                            chapterFrom = chFrom,
                            verseFrom = vFrom,
                            chapterTo = chTo,
                            verseTo = vTo,
                            marker = marker,
                            htmlText = html,
                            plainPreview = ModuleTagParser.htmlToPlainPreview(html)
                        )
                    )
                    idx++
                }
            }
        }
        entries
    }

    fun searchCommentary(
        file: File,
        format: ModuleFormat,
        query: String,
        limit: Int = 50
    ): List<ModuleCommentaryEntry> = openReadOnly(file) { db ->
        val clean = query.trim()
        if (clean.length < 2) return@openReadOnly emptyList()

        val tables = readTableNames(db)
        val tableName = findTable(
            tables,
            if (format == ModuleFormat.MYBIBLE) "commentaries" else "Commentary"
        ) ?: return@openReadOnly emptyList()

        val cols = readColumns(db, tableName)
        val bookCol = findCol(cols, "book_number", "Book", "book") ?: return@openReadOnly emptyList()
        val chFromCol = findCol(cols, "chapter_number_from", "Chapter", "chapter") ?: return@openReadOnly emptyList()
        val vFromCol = findCol(cols, "verse_number_from", "FromVerse", "fromverse", "verse")
        val vToCol = findCol(cols, "verse_number_to", "ToVerse", "toverse")
        val textCol = findCol(cols, "text", "Comments", "comments", "data") ?: return@openReadOnly emptyList()

        val sql = "SELECT $bookCol, $chFromCol, ${vFromCol ?: "0"}, ${vToCol ?: (vFromCol ?: "0")}, $textCol " +
            "FROM $tableName WHERE $textCol LIKE ? LIMIT ?"

        val entries = mutableListOf<ModuleCommentaryEntry>()
        db.rawQuery(sql, arrayOf("%$clean%", limit.toString())).use { c ->
            var idx = 0
            while (c.moveToNext()) {
                val rawBook = c.getInt(0)
                val canonicalId = if (format == ModuleFormat.MYBIBLE) {
                    BibleCatalog.fromMyBibleNumber(rawBook)?.id ?: continue
                } else {
                    rawBook.takeIf { it in 1..66 } ?: continue
                }
                val ch = c.getInt(1)
                val vFrom = c.getInt(2)
                val vTo = c.getInt(3).let { if (it <= 0) vFrom else it }
                val html = c.getString(4).orEmpty()
                entries.add(
                    ModuleCommentaryEntry(
                        id = "s_${canonicalId}_${ch}_${vFrom}_$idx",
                        bookId = canonicalId,
                        chapterFrom = ch,
                        verseFrom = vFrom,
                        chapterTo = ch,
                        verseTo = vTo,
                        marker = "",
                        htmlText = html,
                        plainPreview = ModuleTagParser.htmlToPlainPreview(html)
                    )
                )
                idx++
            }
        }
        entries
    }

    fun searchDictionaryTopics(
        file: File,
        query: String,
        startsWithLetter: String? = null,
        limit: Int = 80
    ): List<ModuleDictionaryEntry> = openReadOnly(file) { db ->
        val tables = readTableNames(db)
        val tableName = findTable(tables, "dictionary") ?: return@openReadOnly emptyList()
        val cols = readColumns(db, tableName)
        val wordCol = findCol(cols, "topic", "Word", "word", "key", "title") ?: return@openReadOnly emptyList()
        val defCol = findCol(cols, "definition", "data", "Data", "meaning", "text") ?: return@openReadOnly emptyList()

        val clean = query.trim()
        val sql: String
        val args: Array<String>
        when {
            clean.isNotEmpty() -> {
                sql = "SELECT $wordCol, $defCol FROM $tableName WHERE $wordCol LIKE ? OR $defCol LIKE ? ORDER BY $wordCol ASC LIMIT ?"
                args = arrayOf("%$clean%", "%$clean%", limit.toString())
            }
            !startsWithLetter.isNullOrBlank() -> {
                sql = "SELECT $wordCol, $defCol FROM $tableName WHERE $wordCol LIKE ? ORDER BY $wordCol ASC LIMIT ?"
                args = arrayOf("${startsWithLetter.trim()}%", limit.toString())
            }
            else -> {
                sql = "SELECT $wordCol, $defCol FROM $tableName ORDER BY $wordCol ASC LIMIT ?"
                args = arrayOf(limit.toString())
            }
        }

        val list = mutableListOf<ModuleDictionaryEntry>()
        db.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                val word = c.getString(0).orEmpty().trim()
                val html = c.getString(1).orEmpty()
                if (word.isNotEmpty()) {
                    list.add(
                        ModuleDictionaryEntry(
                            word = word,
                            htmlDefinition = html,
                            plainPreview = ModuleTagParser.htmlToPlainPreview(html, 120)
                        )
                    )
                }
            }
        }
        list
    }

    fun lookupDictionaryExact(file: File, key: String): ModuleDictionaryEntry? = openReadOnly(file) { db ->
        val tables = readTableNames(db)
        val tableName = findTable(tables, "dictionary") ?: return@openReadOnly null
        val cols = readColumns(db, tableName)
        val wordCol = findCol(cols, "topic", "Word", "word", "key", "title") ?: return@openReadOnly null
        val defCol = findCol(cols, "definition", "data", "Data", "meaning", "text") ?: return@openReadOnly null

        val clean = key.trim()
        db.rawQuery(
            "SELECT $wordCol, $defCol FROM $tableName WHERE UPPER($wordCol) = UPPER(?) LIMIT 1",
            arrayOf(clean)
        ).use { c ->
            if (c.moveToFirst()) {
                val word = c.getString(0).orEmpty()
                val html = c.getString(1).orEmpty()
                return@openReadOnly ModuleDictionaryEntry(
                    word = word,
                    htmlDefinition = html,
                    plainPreview = ModuleTagParser.htmlToPlainPreview(html)
                )
            }
        }
        null
    }

    /**
     * Reads embedded image BLOB bytes from MySword/MyBible graphical dictionary/atlas tables
     * (e.g., `images`, `graphics`, `media`, `pictures`, `resources`, `blobs`).
     */
    fun readEmbeddedImageBlob(file: File, imageRef: String): ByteArray? {
        val cleanName = imageRef.substringAfterLast('/').substringBefore('?').trim()
        if (cleanName.isEmpty() || !file.exists()) return null
        return runCatching {
            openReadOnly(file) { db ->
                val tables = readTableNames(db)
                val imgTable = listOf("images", "graphics", "media", "pictures", "resources", "blobs")
                    .firstNotNullOfOrNull { target -> findTable(tables, target) }
                    ?: return@openReadOnly null

                val cols = readColumns(db, imgTable)
                val keyCol = findCol(cols, "name", "file", "filename", "key", "id", "path", "title", "image_name")
                    ?: return@openReadOnly null
                val blobCol = findCol(cols, "data", "image", "picture", "blob", "content", "graphics", "img", "bytes")
                    ?: return@openReadOnly null

                val candidates = listOf(imageRef.trim(), cleanName, cleanName.substringBeforeLast('.'))
                for (cand in candidates.distinct()) {
                    if (cand.isBlank()) continue
                    db.rawQuery(
                        "SELECT $blobCol FROM $imgTable WHERE LOWER($keyCol) = LOWER(?) OR LOWER($keyCol) LIKE LOWER(?) LIMIT 1",
                        arrayOf(cand, "%$cleanName")
                    ).use { c ->
                        if (c.moveToFirst()) {
                            val bytes = c.getBlob(0)
                            if (bytes != null && bytes.isNotEmpty()) return@openReadOnly bytes
                        }
                    }
                }
                null
            }
        }.getOrNull()
    }

    fun readDevotionalForDate(
        file: File,
        month: Int,
        day: Int,
        dayOfYear: Int
    ): ModuleDevotionalEntry? = openReadOnly(file) { db ->
        val tables = readTableNames(db)
        val tableName = findTable(tables, "devotions") ?: return@openReadOnly null
        val cols = readColumns(db, tableName)

        val monthCol = findCol(cols, "month")
        val dayCol = findCol(cols, "day")
        val doyCol = findCol(cols, "day_of_year", "day_number", "id")
        val titleCol = findCol(cols, "title", "subject", "heading")
        val textCol = findCol(cols, "devotion", "text", "content", "body") ?: return@openReadOnly null

        val querySql: String
        val args: Array<String>
        if (monthCol != null && dayCol != null) {
            querySql = "SELECT ${titleCol ?: "''"}, $textCol FROM $tableName WHERE $monthCol = ? AND $dayCol = ? LIMIT 1"
            args = arrayOf(month.toString(), day.toString())
        } else if (doyCol != null) {
            querySql = "SELECT ${titleCol ?: "''"}, $textCol FROM $tableName WHERE $doyCol = ? LIMIT 1"
            args = arrayOf(dayOfYear.toString())
        } else {
            querySql = "SELECT ${titleCol ?: "''"}, $textCol FROM $tableName LIMIT 1"
            args = emptyArray()
        }

        db.rawQuery(querySql, args).use { c ->
            if (c.moveToFirst()) {
                val title = c.getString(0).orEmpty()
                val html = c.getString(1).orEmpty()
                return@openReadOnly ModuleDevotionalEntry(
                    month = month,
                    day = day,
                    title = title,
                    htmlContent = html,
                    plainPreview = ModuleTagParser.htmlToPlainPreview(html)
                )
            }
        }

        // Graceful fallback if specific day isn't present in a partial devotional file: pick closest entry
        db.rawQuery(
            "SELECT ${titleCol ?: "''"}, $textCol FROM $tableName LIMIT 1",
            emptyArray()
        ).use { c ->
            if (c.moveToFirst()) {
                val title = c.getString(0).orEmpty()
                val html = c.getString(1).orEmpty()
                return@openReadOnly ModuleDevotionalEntry(
                    month = month,
                    day = day,
                    title = title,
                    htmlContent = html,
                    plainPreview = ModuleTagParser.htmlToPlainPreview(html)
                )
            }
        }
        null
    }

    data class ModuleCrossRefRecord(
        val targetBookId: Int,
        val targetChapter: Int,
        val targetVerse: Int,
        val votes: Int
    )

    fun readCrossReferencesForVerse(
        file: File,
        canonicalBookId: Int,
        chapter: Int,
        verse: Int
    ): List<ModuleCrossRefRecord> = openReadOnly(file) { db ->
        val tables = readTableNames(db)
        val tableName = findTable(tables, "cross_references") ?: return@openReadOnly emptyList()
        val cols = readColumns(db, tableName)
        val bCol = findCol(cols, "book_number", "book") ?: return@openReadOnly emptyList()
        val cCol = findCol(cols, "chapter") ?: return@openReadOnly emptyList()
        val vCol = findCol(cols, "verse") ?: return@openReadOnly emptyList()
        val bToCol = findCol(cols, "book_number_to", "book_to") ?: return@openReadOnly emptyList()
        val cToCol = findCol(cols, "chapter_to") ?: return@openReadOnly emptyList()
        val vToCol = findCol(cols, "verse_to_start", "verse_to") ?: return@openReadOnly emptyList()
        val votesCol = findCol(cols, "votes")

        val myBibleBook = BibleCatalog.toMyBibleNumber(canonicalBookId)
        val list = mutableListOf<ModuleCrossRefRecord>()
        val sql = "SELECT $bToCol, $cToCol, $vToCol, ${votesCol ?: "0"} FROM $tableName " +
            "WHERE $bCol IN (?, ?) AND $cCol = ? AND $vCol = ? ORDER BY ${votesCol ?: vToCol} DESC LIMIT 50"
        db.rawQuery(
            sql,
            arrayOf(myBibleBook.toString(), canonicalBookId.toString(), chapter.toString(), verse.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val rawTo = c.getInt(0)
                val canonTo = BibleCatalog.fromMyBibleNumber(rawTo)?.id
                    ?: rawTo.takeIf { it in 1..66 }
                    ?: continue
                val chTo = c.getInt(1).coerceAtLeast(1)
                val vTo = c.getInt(2).coerceAtLeast(1)
                val votes = c.getInt(3)
                list.add(ModuleCrossRefRecord(canonTo, chTo, vTo, votes))
            }
        }
        list
    }

    private fun queryVersesForBookNumber(
        db: SQLiteDatabase,
        tableName: String,
        bookCol: String,
        chapCol: String,
        verseCol: String,
        textCol: String,
        canonicalBookId: Int,
        queryBookNumber: Int,
        chapter: Int
    ): List<ModuleVerse> {
        val list = mutableListOf<ModuleVerse>()
        db.rawQuery(
            "SELECT $verseCol, $textCol FROM $tableName WHERE $bookCol = ? AND $chapCol = ? ORDER BY $verseCol ASC",
            arrayOf(queryBookNumber.toString(), chapter.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val vNum = c.getInt(0)
                val raw = c.getString(1).orEmpty()
                list.add(
                    ModuleVerse(
                        bookId = canonicalBookId,
                        chapter = chapter,
                        verse = vNum,
                        rawText = raw,
                        parsed = ModuleTagParser.parseVerse(raw)
                    )
                )
            }
        }
        return list
    }

    private fun detectModuleType(format: ModuleFormat, lowerTables: Set<String>): ModuleType {
        return when (format) {
            ModuleFormat.MYBIBLE -> when {
                "devotions" in lowerTables -> ModuleType.DEVOTIONAL
                "commentaries" in lowerTables -> ModuleType.COMMENTARY
                "dictionary" in lowerTables -> ModuleType.DICTIONARY
                "cross_references" in lowerTables -> ModuleType.CROSS_REFERENCE
                "verses" in lowerTables -> ModuleType.BIBLE
                else -> throw InvalidModuleException("No supported MyBible tables found")
            }

            ModuleFormat.MYSWORD -> when {
                "bible" in lowerTables -> ModuleType.BIBLE
                "commentary" in lowerTables -> ModuleType.COMMENTARY
                "dictionary" in lowerTables -> ModuleType.DICTIONARY
                // Devotionals are explicitly MyBible-only per spec
                "devotions" in lowerTables -> throw InvalidModuleException(
                    "Devotionals are supported in MyBible (.SQLite3) format only"
                )
                else -> throw InvalidModuleException("No supported MySword tables found")
            }
        }
    }

    private fun detectStrongsSample(
        db: SQLiteDatabase,
        format: ModuleFormat,
        type: ModuleType,
        tables: List<String>
    ): Boolean {
        if (type != ModuleType.BIBLE) return false
        val tableName = findTable(tables, if (format == ModuleFormat.MYBIBLE) "verses" else "Bible")
            ?: return false
        val cols = readColumns(db, tableName)
        val textCol = findCol(cols, "text", "Scripture", "scripture") ?: return false
        return runCatching {
            db.rawQuery("SELECT $textCol FROM $tableName LIMIT 5", null).use { c ->
                while (c.moveToNext()) {
                    val sample = c.getString(0).orEmpty()
                    if (sample.contains("<S>", ignoreCase = true) ||
                        sample.contains("<WH", ignoreCase = true) ||
                        sample.contains("<WG", ignoreCase = true)
                    ) {
                        return@runCatching true
                    }
                }
                false
            }
        }.getOrDefault(false)
    }

    private fun readMyBibleInfo(db: SQLiteDatabase, tables: List<String>): Map<String, String> {
        val infoTable = findTable(tables, "info") ?: return emptyMap()
        val map = mutableMapOf<String, String>()
        runCatching {
            db.rawQuery("SELECT name, value FROM $infoTable", null).use { c ->
                while (c.moveToNext()) {
                    val k = c.getString(0)?.lowercase(Locale.ROOT)?.trim().orEmpty()
                    val v = c.getString(1)?.trim().orEmpty()
                    if (k.isNotEmpty()) map[k] = v
                }
            }
        }
        return map
    }

    private fun readMySwordDetails(db: SQLiteDatabase, tables: List<String>): Map<String, String> {
        val detailsTable = findTable(tables, "Details") ?: return emptyMap()
        val map = mutableMapOf<String, String>()
        runCatching {
            db.rawQuery("SELECT * FROM $detailsTable LIMIT 1", null).use { c ->
                if (c.moveToFirst()) {
                    for (i in 0 until c.columnCount) {
                        val colName = c.getColumnName(i)?.lowercase(Locale.ROOT)?.trim().orEmpty()
                        val value = safeGetString(c, i)
                        if (colName.isNotEmpty() && value.isNotEmpty()) {
                            map[colName] = value
                        }
                    }
                }
            }
        }
        return map
    }

    private fun safeGetString(c: Cursor, idx: Int): String = when (c.getType(idx)) {
        Cursor.FIELD_TYPE_STRING -> c.getString(idx).orEmpty()
        Cursor.FIELD_TYPE_INTEGER -> c.getLong(idx).toString()
        Cursor.FIELD_TYPE_FLOAT -> c.getDouble(idx).toString()
        else -> ""
    }

    private fun readTableNames(db: SQLiteDatabase): List<String> {
        val list = mutableListOf<String>()
        db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'android_%'",
            null
        ).use { c ->
            while (c.moveToNext()) {
                c.getString(0)?.let { list.add(it) }
            }
        }
        return list
    }

    private fun readColumns(db: SQLiteDatabase, tableName: String): List<String> {
        val list = mutableListOf<String>()
        runCatching {
            db.rawQuery("PRAGMA table_info($tableName)", null).use { c ->
                val nameIdx = c.getColumnIndex("name")
                while (c.moveToNext()) {
                    if (nameIdx >= 0) c.getString(nameIdx)?.let { list.add(it) }
                }
            }
        }
        return list
    }

    private fun findTable(tables: List<String>, target: String): String? =
        tables.firstOrNull { it.equals(target, ignoreCase = true) }

    private fun findCol(cols: List<String>, vararg candidates: String): String? {
        for (candidate in candidates) {
            val match = cols.firstOrNull { it.equals(candidate, ignoreCase = true) }
            if (match != null) return match
        }
        return null
    }

    private inline fun <T> openReadOnly(file: File, block: (SQLiteDatabase) -> T): T {
        val db = try {
            SQLiteDatabase.openDatabase(
                file.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS
            )
        } catch (e: Exception) {
            throw InvalidModuleException("Corrupt or unreadable SQLite file: ${file.name}", e)
        }
        return db.use(block)
    }
}
