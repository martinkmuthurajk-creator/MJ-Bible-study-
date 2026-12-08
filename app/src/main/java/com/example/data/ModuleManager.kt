package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.graphics.Typeface
import com.example.data.local.BibleDao
import com.example.data.local.InstalledModuleEntity
import com.example.model.CustomFontItem
import com.example.parser.InvalidModuleException
import com.example.parser.ModuleType
import com.example.parser.SqliteModuleReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

sealed interface ModuleImportResult {
    data class Success(val module: InstalledModuleEntity) : ModuleImportResult
    data class Error(val fileName: String, val reason: String) : ModuleImportResult
}

data class FolderScanSummary(
    val imported: List<InstalledModuleEntity>,
    val failures: List<Pair<String, String>>
)

class ModuleManager(
    private val context: Context,
    private val dao: BibleDao
) {
    private val modulesDir: File
        get() = File(context.filesDir, "modules").apply { mkdirs() }

    private val fontsDir: File
        get() = File(context.filesDir, "fonts").apply { mkdirs() }

    suspend fun ensureBundledModulesInstalled() = withContext(Dispatchers.IO) {
        val assetFiles = runCatching { context.assets.list("modules").orEmpty().toList() }
            .getOrDefault(emptyList())

        val existing = dao.getAllModules().associateBy { it.id }

        for (fileName in assetFiles) {
            val id = "bundled_$fileName"
            val targetFile = File(modulesDir, fileName)
            if (!targetFile.exists()) {
                runCatching {
                    context.assets.open("modules/$fileName").use { input ->
                        FileOutputStream(targetFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                }
            }

            if (targetFile.exists() && id !in existing) {
                runCatching {
                    val info = SqliteModuleReader.inspectModule(targetFile)
                    val sameTypeCount = dao.getAllModules().count { it.typeName == info.type.name }
                    val isPreferredDefault = when (info.type) {
                        ModuleType.BIBLE -> fileName.contains("TamilOV", ignoreCase = true) || sameTypeCount == 0
                        ModuleType.COMMENTARY -> fileName.contains("TamilStudyNotes", ignoreCase = true) || sameTypeCount == 0
                        ModuleType.DICTIONARY -> sameTypeCount == 0
                        ModuleType.DEVOTIONAL -> sameTypeCount == 0
                        ModuleType.CROSS_REFERENCE -> sameTypeCount == 0
                    }

                    val entity = InstalledModuleEntity(
                        id = id,
                        fileName = fileName,
                        localPath = targetFile.absolutePath,
                        title = info.title,
                        abbreviation = info.abbreviation,
                        description = info.description,
                        language = info.language,
                        formatName = info.format.name,
                        typeName = info.type.name,
                        fileSizeBytes = targetFile.length(),
                        isDefault = isPreferredDefault,
                        hasStrongs = info.hasStrongs
                    )
                    dao.upsertModule(entity)
                    if (isPreferredDefault) {
                        dao.setDefaultModule(info.type.name, id)
                    }
                }
            }
        }

        // Ensure the 3 inbuilt Nature Dictionaries (Plants, Objects, Animals) are always created & registered
        for (spec in BundledNatureDictionaryBuilder.inbuiltSpecs) {
            val targetFile = File(modulesDir, spec.fileName)
            runCatching {
                BundledNatureDictionaryBuilder.ensureDatabaseCreated(targetFile, spec)
                val info = SqliteModuleReader.inspectModule(targetFile)
                val current = dao.getAllModules().firstOrNull { it.id == spec.id }
                val hasDefaultDict = dao.getAllModules().any { it.typeName == ModuleType.DICTIONARY.name && it.isDefault }
                if (current == null || current.fileSizeBytes != targetFile.length()) {
                    val entity = InstalledModuleEntity(
                        id = spec.id,
                        fileName = spec.fileName,
                        localPath = targetFile.absolutePath,
                        title = info.title,
                        abbreviation = info.abbreviation,
                        description = info.description,
                        language = info.language,
                        formatName = info.format.name,
                        typeName = ModuleType.DICTIONARY.name,
                        fileSizeBytes = targetFile.length(),
                        isDefault = current?.isDefault ?: !hasDefaultDict,
                        hasStrongs = false
                    )
                    dao.upsertModule(entity)
                }
            }
        }

        // Register previously downloaded full 66-book Tamil OV module if present on disk
        val fullTamilFile = File(modulesDir, FullTamilOvInstaller.FULL_FILE_NAME)
        if (fullTamilFile.exists() && fullTamilFile.length() > 1_000_000L && FullTamilOvInstaller.FULL_MODULE_ID !in existing) {
            runCatching {
                registerFullTamilOvFile(fullTamilFile)
            }
        }
    }

    suspend fun hasFullTamilBibleInstalled(): Boolean = withContext(Dispatchers.IO) {
        dao.getAllModules().any { mod ->
            mod.typeName == ModuleType.BIBLE.name &&
                mod.language.startsWith("ta", ignoreCase = true) &&
                mod.fileSizeBytes >= 1_000_000L
        }
    }

    suspend fun buildAndRegisterFullTamilOv(
        onProgress: (completedBooks: Int, totalBooks: Int, currentBookName: String) -> Unit
    ): Result<InstalledModuleEntity> = withContext(Dispatchers.IO) {
        FullTamilOvInstaller.downloadAndBuildFullSqlite(modulesDir, onProgress).mapCatching { file ->
            registerFullTamilOvFile(file)
        }
    }

    private suspend fun registerFullTamilOvFile(file: File): InstalledModuleEntity {
        val info = SqliteModuleReader.inspectModule(file)
        val entity = InstalledModuleEntity(
            id = FullTamilOvInstaller.FULL_MODULE_ID,
            fileName = file.name,
            localPath = file.absolutePath,
            title = info.title,
            abbreviation = info.abbreviation,
            description = info.description,
            language = info.language,
            formatName = info.format.name,
            typeName = ModuleType.BIBLE.name,
            fileSizeBytes = file.length(),
            isDefault = true,
            hasStrongs = false
        )
        dao.upsertModule(entity)
        dao.setDefaultModule(ModuleType.BIBLE.name, entity.id)
        return entity
    }

    suspend fun importFromUri(uri: Uri): ModuleImportResult = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(uri) ?: "imported_module_${System.currentTimeMillis()}.sqlite3"
        val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val tempFile = File(modulesDir, "tmp_${System.currentTimeMillis()}_$safeName")

        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext ModuleImportResult.Error(displayName, "Cannot open selected file")
            input.use { stream ->
                FileOutputStream(tempFile).use { out ->
                    stream.copyTo(out)
                }
            }
            importLocalFile(tempFile, displayName)
        } catch (e: Exception) {
            tempFile.delete()
            ModuleImportResult.Error(displayName, e.localizedMessage ?: "Failed to read module")
        }
    }

    suspend fun importLocalFile(sourceFile: File, displayName: String): ModuleImportResult = withContext(Dispatchers.IO) {
        val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        if (!sourceFile.exists() || sourceFile.length() < 100) {
            sourceFile.delete()
            return@withContext ModuleImportResult.Error(displayName, "File is empty or invalid")
        }

        // If user downloaded a .zip pack from Drive (even without .zip extension), detect ZIP magic bytes PK
        val isZipHeader = runCatching {
            sourceFile.inputStream().use { s ->
                val b0 = s.read()
                val b1 = s.read()
                b0 == 0x50 && b1 == 0x4B
            }
        }.getOrDefault(false)
        if (displayName.lowercase().endsWith(".zip") || isZipHeader) {
            return@withContext importFromZipFile(sourceFile, displayName)
        }

        val destFile = File(modulesDir, "${System.currentTimeMillis()}_$safeName")
        try {
            if (sourceFile.absolutePath != destFile.absolutePath) {
                sourceFile.copyTo(destFile, overwrite = true)
                sourceFile.delete()
            }

            val info = SqliteModuleReader.inspectModule(destFile)
            val id = "user_${destFile.name}"
            val hasDefault = dao.getAllModules().any { it.typeName == info.type.name && it.isDefault }

            val entity = InstalledModuleEntity(
                id = id,
                fileName = displayName,
                localPath = destFile.absolutePath,
                title = info.title,
                abbreviation = info.abbreviation,
                description = info.description,
                language = info.language,
                formatName = info.format.name,
                typeName = info.type.name,
                fileSizeBytes = destFile.length(),
                isDefault = !hasDefault,
                hasStrongs = info.hasStrongs
            )
            dao.upsertModule(entity)
            ModuleImportResult.Success(entity)
        } catch (e: InvalidModuleException) {
            destFile.delete()
            ModuleImportResult.Error(displayName, e.message ?: "Unsupported or corrupt module")
        } catch (e: Exception) {
            destFile.delete()
            ModuleImportResult.Error(displayName, e.localizedMessage ?: "Failed to read module")
        }
    }

    private val mediaDir: File
        get() = File(modulesDir, "media").apply { mkdirs() }

    private suspend fun importFromZipFile(zipFile: File, displayName: String): ModuleImportResult {
        var firstSuccess: InstalledModuleEntity? = null
        var lastError: String? = null
        val imageExts = setOf("jpg", "jpeg", "png", "webp", "gif")
        try {
            java.util.zip.ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = File(entry.name).name
                    val lower = name.lowercase()
                    val ext = lower.substringAfterLast('.', "")
                    if (!entry.isDirectory) {
                        if (lower.endsWith(".sqlite3") || lower.endsWith(".mybible") || lower.endsWith(".sqlite") || lower.endsWith(".db")) {
                            val extracted = File(modulesDir, "unzip_${System.currentTimeMillis()}_${name.replace(Regex("[^A-Za-z0-9._-]"), "_")}")
                            FileOutputStream(extracted).use { out -> zis.copyTo(out) }
                            when (val res = importLocalFile(extracted, name)) {
                                is ModuleImportResult.Success -> if (firstSuccess == null) firstSuccess = res.module
                                is ModuleImportResult.Error -> lastError = res.reason
                            }
                        } else if (ext in imageExts) {
                            val cleanRel = entry.name.replace("..", "").trimStart('/')
                            val relTarget = File(mediaDir, cleanRel).apply { parentFile?.mkdirs() }
                            val flatTarget = File(mediaDir, name)
                            val bytes = zis.readBytes()
                            if (bytes.isNotEmpty()) {
                                relTarget.writeBytes(bytes)
                                if (flatTarget.absolutePath != relTarget.absolutePath) {
                                    flatTarget.writeBytes(bytes)
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } catch (e: Exception) {
            zipFile.delete()
            return ModuleImportResult.Error(displayName, e.localizedMessage ?: "Invalid ZIP archive")
        }
        zipFile.delete()
        return if (firstSuccess != null) {
            ModuleImportResult.Success(firstSuccess!!)
        } else {
            ModuleImportResult.Error(displayName, lastError ?: "No .SQLite3 or .mybible modules found inside ZIP")
        }
    }

    suspend fun scanFolderTree(treeUri: Uri): FolderScanSummary = withContext(Dispatchers.IO) {
        val imported = mutableListOf<InstalledModuleEntity>()
        val failures = mutableListOf<Pair<String, String>>()

        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootDocId)

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )

        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val docId = cursor.getString(0) ?: continue
                val name = cursor.getString(1) ?: continue
                val mime = cursor.getString(2).orEmpty()
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue

                val lower = name.lowercase()
                val looksLikeModule = lower.endsWith(".sqlite3") ||
                    lower.endsWith(".mybible") ||
                    lower.endsWith(".db") ||
                    lower.endsWith(".sqlite")
                if (!looksLikeModule) continue

                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                when (val res = importFromUri(docUri)) {
                    is ModuleImportResult.Success -> imported.add(res.module)
                    is ModuleImportResult.Error -> failures.add(res.fileName to res.reason)
                }
            }
        }

        FolderScanSummary(imported, failures)
    }

    suspend fun setDefaultModule(module: InstalledModuleEntity) = withContext(Dispatchers.IO) {
        dao.setDefaultModule(module.typeName, module.id)
    }

    suspend fun deleteModule(module: InstalledModuleEntity) = withContext(Dispatchers.IO) {
        runCatching { File(module.localPath).delete() }
        dao.deleteModule(module.id)
        if (module.isDefault) {
            val replacement = dao.getAllModules().firstOrNull { it.typeName == module.typeName }
            if (replacement != null) {
                dao.setDefaultModule(replacement.typeName, replacement.id)
            }
        }
    }

    val driveCacheDir: File
        get() = File(context.cacheDir, "drive_downloads").apply { mkdirs() }

    suspend fun importCustomFontUri(uri: Uri): Result<CustomFontItem> = withContext(Dispatchers.IO) {
        val rawName = resolveDisplayName(uri) ?: "custom_font_${System.currentTimeMillis()}.ttf"
        val tempFile = File(fontsDir, "tmp_${System.currentTimeMillis()}_${rawName.replace(Regex("[^A-Za-z0-9._-]"), "_")}")
        return@withContext try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("Cannot open selected font file"))
            input.use { stream ->
                FileOutputStream(tempFile).use { out ->
                    stream.copyTo(out)
                }
            }
            importLocalFontFile(tempFile, rawName)
        } catch (e: Exception) {
            tempFile.delete()
            Result.failure(IllegalArgumentException("Invalid or unreadable font file: $rawName", e))
        }
    }

    suspend fun importLocalFontFile(sourceFile: File, rawName: String): Result<CustomFontItem> = withContext(Dispatchers.IO) {
        val lower = rawName.lowercase()
        if (!lower.endsWith(".ttf") && !lower.endsWith(".otf")) {
            sourceFile.delete()
            return@withContext Result.failure(IllegalArgumentException("Please select a .ttf or .otf font file"))
        }
        val safeName = rawName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val destFile = File(fontsDir, "${System.currentTimeMillis()}_$safeName")
        return@withContext try {
            if (sourceFile.absolutePath != destFile.absolutePath) {
                sourceFile.copyTo(destFile, overwrite = true)
                sourceFile.delete()
            }
            Typeface.createFromFile(destFile)
            val displayTitle = rawName.substringBeforeLast('.')
                .replace('_', ' ')
                .replace('-', ' ')
                .trim()
                .ifBlank { "Custom Font" }
            Result.success(
                CustomFontItem(
                    id = "font_${destFile.name}",
                    name = displayTitle,
                    filePath = destFile.absolutePath
                )
            )
        } catch (e: Exception) {
            destFile.delete()
            Result.failure(IllegalArgumentException("Invalid or unreadable font file: $rawName", e))
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) return c.getString(0)
                }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }
}
