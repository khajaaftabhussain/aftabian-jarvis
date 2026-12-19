package com.example.core

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.AttachmentKind
import com.example.data.model.ChatAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

object AttachmentHelper {
    private const val MAX_BYTES = 20L * 1024L * 1024L
    private const val MAX_CHARS = 100_000

    val pickerMimeTypes = arrayOf("text/*", "application/json", "application/javascript", "*/*")

    private val imageExtensions = setOf("png", "jpg", "jpeg", "webp")
    private val textExtensions = setOf(
        "txt", "md", "markdown", "js", "ts", "tsx", "jsx", "py",
        "json", "csv", "kt", "kts", "java", "xml", "html", "css",
        "yml", "yaml", "sql", "sh", "toml", "c", "cpp", "go", "rs"
    )

    suspend fun importImage(context: Context, uri: Uri): Result<ChatAttachment> =
        withContext(Dispatchers.IO) {
            runCatching {
                val info = readFileInfo(context, uri)
                require(info.sizeBytes <= MAX_BYTES) { "Image must be under 20 MB." }

                val folder = File(context.filesDir, "attachments").apply { mkdirs() }
                val ext = info.name.substringAfterLast('.', "jpg").lowercase(Locale.ROOT)
                    .takeIf { it in imageExtensions } ?: "jpg"
                val targetFile = File(folder, "${UUID.randomUUID()}.$ext")

                context.contentResolver.openInputStream(uri)?.use { source ->
                    targetFile.outputStream().use { sink -> source.copyTo(sink) }
                } ?: error("Unable to read image stream.")

                if (targetFile.length() > MAX_BYTES) {
                    targetFile.delete()
                    error("Image must be under 20 MB.")
                }

                ChatAttachment(
                    id = UUID.randomUUID().toString(),
                    name = info.name,
                    mimeType = context.contentResolver.getType(uri) ?: "image/$ext",
                    kind = AttachmentKind.IMAGE,
                    sizeBytes = targetFile.length(),
                    localPath = targetFile.absolutePath
                )
            }
        }

    suspend fun importDocument(context: Context, uri: Uri): Result<ChatAttachment> =
        withContext(Dispatchers.IO) {
            runCatching {
                val info = readFileInfo(context, uri)
                require(info.sizeBytes <= MAX_BYTES) { "File must be under 20 MB." }

                val mime = context.contentResolver.getType(uri).orEmpty()
                if (mime.startsWith("image/")) {
                    return@runCatching importImage(context, uri).getOrThrow()
                }

                val ext = info.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                val looksText = mime.startsWith("text/") || mime in setOf(
                    "application/json", "application/javascript", "application/xml"
                )
                require(looksText || ext.isEmpty() || ext in textExtensions) {
                    "Unsupported file (.$ext). Choose an image, .txt, .md, .js, .py, .json, .csv, or source file."
                }

                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                    val chars = CharArray(MAX_CHARS + 1)
                    val count = it.read(chars)
                    if (count <= 0) "" else String(chars, 0, count)
                } ?: error("Unable to read file content.")

                val content = if (text.length > MAX_CHARS) {
                    text.take(MAX_CHARS) + "\n\n... [truncated]"
                } else {
                    text
                }

                ChatAttachment(
                    id = UUID.randomUUID().toString(),
                    name = info.name,
                    mimeType = mime.ifBlank { "text/plain" },
                    kind = AttachmentKind.TEXT_FILE,
                    sizeBytes = content.toByteArray().size.toLong(),
                    textContent = content
                )
            }
        }

    fun formatSize(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }

    private data class FileInfo(val name: String, val sizeBytes: Long)

    private fun readFileInfo(context: Context, uri: Uri): FileInfo {
        var name = "attachment_${System.currentTimeMillis()}"
        var size = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nIdx >= 0) cursor.getString(nIdx)?.let { name = it }
                if (sIdx >= 0 && !cursor.isNull(sIdx)) size = cursor.getLong(sIdx)
            }
        }
        return FileInfo(name = name, sizeBytes = size)
    }
}
