package com.example.data

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class DriveFileEntry(
    val fileId: String,
    val name: String,
    val downloadUrl: String
)

sealed interface DriveFolderListingResult {
    data class Success(val files: List<DriveFileEntry>) : DriveFolderListingResult
    data class AuthRequired(val folderUrl: String) : DriveFolderListingResult
    data class Error(val message: String) : DriveFolderListingResult
}

object GoogleDriveModuleFetcher {

    const val DEFAULT_DRIVE_FOLDER_URL =
        "https://drive.google.com/drive/folders/1mfpWbctVY-b2OUkx_QaZpBMDNwxrvV8F"

    fun extractDriveFolderId(url: String): String? {
        val m1 = Regex("drive\\.google\\.com/(?:drive/)?(?:u/\\d+/)?folders/([A-Za-z0-9_-]{10,})")
            .find(url)
        if (m1 != null) return m1.groupValues[1]
        val m2 = Regex("embeddedfolderview\\?id=([A-Za-z0-9_-]{10,})").find(url)
        return m2?.groupValues?.get(1)
    }

    fun extractDriveFileId(url: String): String? {
        val m1 = Regex("drive\\.google\\.com/(?:file/d/|open\\?id=|uc\\?(?:[^#]*&)?id=)([A-Za-z0-9_-]{10,})")
            .find(url)
        return m1?.groupValues?.get(1)
    }

    /**
     * Discovers files inside a public Google Drive folder page / embeddedfolderview HTML.
     */
    fun parseEmbeddedFolderHtml(html: String): List<DriveFileEntry> {
        val discovered = linkedMapOf<String, String>()

        // Pattern 1: embeddedfolderview flip-entry blocks -> id="entry-<FILE_ID>" ... <div class="flip-entry-title">FILENAME</div>
        val entryBlockRegex = Regex(
            """id=["']entry-([A-Za-z0-9_-]{15,})["'][\s\S]{0,900}?class=["']flip-entry-title["'][^>]*>([^<]+)<""",
            setOf(RegexOption.IGNORE_CASE)
        )
        for (match in entryBlockRegex.findAll(html)) {
            val id = match.groupValues[1].trim()
            val name = htmlUnescape(match.groupValues[2].trim())
            if (id.isNotBlank() && name.isNotBlank()) {
                discovered[id] = name
            }
        }

        // Pattern 2: file/d/<ID>/ links followed shortly by title text
        val linkRegex = Regex(
            """/file/d/([A-Za-z0-9_-]{15,})[^"']*["'][^>]*>([^<]{2,120})<""",
            setOf(RegexOption.IGNORE_CASE)
        )
        for (match in linkRegex.findAll(html)) {
            val id = match.groupValues[1].trim()
            val name = htmlUnescape(match.groupValues[2].trim())
            if (id.isNotBlank() && name.isNotBlank() && id !in discovered) {
                discovered[id] = name
            }
        }

        return discovered.entries.map { (id, name) ->
            DriveFileEntry(
                fileId = id,
                name = name,
                downloadUrl = "https://drive.google.com/uc?export=download&id=$id"
            )
        }
    }

    suspend fun listFolderFiles(urlOrId: String): DriveFolderListingResult = withContext(Dispatchers.IO) {
        val folderId = extractDriveFolderId(urlOrId)
            ?: urlOrId.trim().takeIf { Regex("^[A-Za-z0-9_-]{15,}$").matches(it) }
            ?: run {
                val fileId = extractDriveFileId(urlOrId)
                if (fileId != null) {
                    return@withContext DriveFolderListingResult.Success(
                        listOf(
                            DriveFileEntry(
                                fileId = fileId,
                                name = "drive_module_$fileId.sqlite3",
                                downloadUrl = "https://drive.google.com/uc?export=download&id=$fileId"
                            )
                        )
                    )
                }
                return@withContext DriveFolderListingResult.Error("Invalid Google Drive folder or file link")
            }

        val embeddedUrl = "https://drive.google.com/embeddedfolderview?id=$folderId#list"
        val folderUrl = "https://drive.google.com/drive/folders/$folderId"

        runCatching {
            val (code, finalUrl, body) = httpGetString(embeddedUrl)
            if (code == 401 || code == 403 || finalUrl.contains("accounts.google.com", ignoreCase = true)) {
                return@withContext DriveFolderListingResult.AuthRequired(folderUrl)
            }
            val parsed = parseEmbeddedFolderHtml(body)
            if (parsed.isNotEmpty()) {
                return@withContext DriveFolderListingResult.Success(parsed)
            }

            // Fallback: try full folder HTML
            val (code2, finalUrl2, body2) = httpGetString(folderUrl)
            if (code2 == 401 || code2 == 403 || finalUrl2.contains("accounts.google.com", ignoreCase = true)) {
                return@withContext DriveFolderListingResult.AuthRequired(folderUrl)
            }
            val parsed2 = parseEmbeddedFolderHtml(body2)
            if (parsed2.isNotEmpty()) {
                return@withContext DriveFolderListingResult.Success(parsed2)
            }
            // No public entries discovered (often private/JS-only folder); surface auth/browser guidance
            DriveFolderListingResult.AuthRequired(folderUrl)
        }.getOrElse { err ->
            DriveFolderListingResult.Error(err.localizedMessage ?: "Network error connecting to Google Drive")
        }
    }

    suspend fun downloadDriveFile(
        entry: DriveFileEntry,
        cacheDir: File
    ): Result<File> = withContext(Dispatchers.IO) {
        cacheDir.mkdirs()
        val safeName = entry.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val destFile = File(cacheDir, "${System.currentTimeMillis()}_$safeName")
        runCatching {
            var currentUrl = entry.downloadUrl
            var cookies = ""
            for (attempt in 0..2) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = true
                    connectTimeout = 15_000
                    readTimeout = 60_000
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Android Tablet)")
                    if (cookies.isNotBlank()) setRequestProperty("Cookie", cookies)
                }
                val setCookieHeaders = conn.headerFields["Set-Cookie"]
                if (!setCookieHeaders.isNullOrEmpty()) {
                    cookies = setCookieHeaders.joinToString("; ") { it.substringBefore(";") }
                }
                val contentType = conn.contentType.orEmpty().lowercase()
                if (contentType.contains("text/html")) {
                    val html = conn.inputStream.bufferedReader().readText()
                    conn.disconnect()
                    if (html.contains("accounts.google.com", ignoreCase = true)) {
                        throw IllegalStateException("Google account sign-in required for ${entry.name}")
                    }
                    // Extract Google Drive virus-scan warning confirm token / form action
                    val confirmMatch = Regex("confirm=([0-9A-Za-z_-]+)").find(html)
                    val uuidMatch = Regex("name=\"uuid\"\\s+value=\"([^\"]+)\"").find(html)
                    if (confirmMatch != null || uuidMatch != null) {
                        val confirm = confirmMatch?.groupValues?.get(1) ?: "t"
                        val uuid = uuidMatch?.groupValues?.get(1)
                        currentUrl = buildString {
                            append("https://drive.usercontent.google.com/download?id=")
                            append(Uri.encode(entry.fileId))
                            append("&export=download&confirm=")
                            append(Uri.encode(confirm))
                            if (!uuid.isNullOrBlank()) {
                                append("&uuid=")
                                append(Uri.encode(uuid))
                            }
                        }
                        continue
                    } else {
                        throw IllegalStateException("File ${entry.name} returned HTML instead of binary")
                    }
                }
                var resolvedFileName = entry.name
                val disp = conn.getHeaderField("Content-Disposition").orEmpty()
                val fnMatch = Regex("filename\\*?=(?:UTF-8''|\"?)([^\";]+)\"?", RegexOption.IGNORE_CASE).find(disp)
                if (fnMatch != null) {
                    val decoded = runCatching { Uri.decode(fnMatch.groupValues[1].trim()) }.getOrNull()
                    if (!decoded.isNullOrBlank()) resolvedFileName = decoded
                }
                val finalDest = if (resolvedFileName != entry.name) {
                    val clean = resolvedFileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                    File(cacheDir, "${System.currentTimeMillis()}_$clean")
                } else {
                    destFile
                }

                BufferedInputStream(conn.inputStream).use { input ->
                    FileOutputStream(finalDest).use { output ->
                        input.copyTo(output)
                    }
                }
                conn.disconnect()
                if (!finalDest.exists() || finalDest.length() < 100) {
                    finalDest.delete()
                    throw IllegalStateException("Downloaded file is empty or incomplete: $resolvedFileName")
                }
                return@runCatching finalDest
            }
            if (!destFile.exists() || destFile.length() < 100) {
                destFile.delete()
                throw IllegalStateException("Downloaded file is empty or incomplete: ${entry.name}")
            }
            destFile
        }.onFailure {
            destFile.delete()
        }
    }

    private fun httpGetString(urlStr: String): Triple<Int, String, String> {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 12_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Android Tablet)")
        }
        val code = conn.responseCode
        val finalUrl = conn.url?.toString() ?: urlStr
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()
        return Triple(code, finalUrl, body)
    }

    private fun htmlUnescape(input: String): String = input
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
}
