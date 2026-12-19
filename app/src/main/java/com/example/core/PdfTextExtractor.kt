package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.zip.Inflater

data class ImportedPdfResult(
    val fileName: String,
    val localPath: String,
    val pageCount: Int,
    val extractedText: String
)

/**
 * Client-side PDF importer, embedded text extractor (handles uncompressed & FlateDecode
 * content streams with Tj/TJ operators), and PdfRenderer page bitmap previewer.
 */
object PdfTextExtractor {
    private const val MAX_BYTES = 20L * 1024L * 1024L
    private const val MAX_EXTRACTED_CHARS = 80_000

    suspend fun importAndExtract(context: Context, uri: Uri): Result<ImportedPdfResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileName = queryDisplayName(context, uri) ?: "document.pdf"
                val folder = File(context.filesDir, "pdfs").apply { mkdirs() }
                val targetFile = File(folder, "${UUID.randomUUID()}.pdf")

                context.contentResolver.openInputStream(uri)?.use { src ->
                    targetFile.outputStream().use { dst -> src.copyTo(dst) }
                } ?: error("Unable to open PDF file.")

                if (targetFile.length() == 0L) {
                    targetFile.delete()
                    error("Selected PDF file is empty.")
                }
                if (targetFile.length() > MAX_BYTES) {
                    targetFile.delete()
                    error("PDF must be under 20 MB.")
                }

                val pageCount = countPages(targetFile)
                val rawBytes = targetFile.readBytes()
                val text = extractTextFromPdfBytes(rawBytes)
                    .take(MAX_EXTRACTED_CHARS)
                    .trim()

                ImportedPdfResult(
                    fileName = fileName,
                    localPath = targetFile.absolutePath,
                    pageCount = pageCount,
                    extractedText = text
                )
            }
        }

    suspend fun renderPageBitmap(localPath: String, pageIndex: Int = 0, maxWidth: Int = 1080): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = File(localPath)
                if (!file.exists()) return@runCatching null
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (pageIndex !in 0 until renderer.pageCount) return@use null
                        renderer.openPage(pageIndex).use { page ->
                            val scale = (maxWidth.toFloat() / page.width.coerceAtLeast(1)).coerceIn(0.5f, 2f)
                            val width = (page.width * scale).toInt().coerceAtLeast(1)
                            val height = (page.height * scale).toInt().coerceAtLeast(1)
                            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bmp
                        }
                    }
                }
            }.getOrNull()
        }

    private fun countPages(file: File): Int = runCatching {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { it.pageCount }
        }
    }.getOrDefault(0)

    private fun queryDisplayName(context: Context, uri: Uri): String? =
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()

    private fun extractTextFromPdfBytes(bytes: ByteArray): String {
        val rawLatin = String(bytes, Charsets.ISO_8859_1)
        val out = StringBuilder()

        val streamRegex = Regex("stream\\r?\\n([\\s\\S]*?)\\r?\\nendstream")
        for (match in streamRegex.findAll(rawLatin)) {
            val streamStr = match.groupValues[1]
            val streamBytes = streamStr.toByteArray(Charsets.ISO_8859_1)
            val decoded = inflateIfPossible(streamBytes) ?: streamStr
            extractPdfTextOperators(decoded, out)
            if (out.length >= MAX_EXTRACTED_CHARS) break
        }

        if (out.isBlank()) {
            // Fallback: try raw BT/ET blocks directly in case of unusual line endings
            extractPdfTextOperators(rawLatin, out)
        }

        return out.toString()
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    private fun inflateIfPossible(data: ByteArray): String? = runCatching {
        val inflater = Inflater()
        inflater.setInput(data)
        val buffer = ByteArray(4096)
        val output = ByteArrayOutputStream()
        while (!inflater.finished()) {
            val count = inflater.inflate(buffer)
            if (count == 0) {
                if (inflater.needsInput() || inflater.needsDictionary()) break
            } else {
                output.write(buffer, 0, count)
            }
            if (output.size() > 2 * 1024 * 1024) break
        }
        inflater.end()
        if (output.size() == 0) null else String(output.toByteArray(), Charsets.ISO_8859_1)
    }.getOrNull()

    private fun extractPdfTextOperators(content: String, out: StringBuilder) {
        val btEtRegex = Regex("BT([\\s\\S]*?)ET")
        val parenRegex = Regex("\\(([^()\\\\]*(?:\\\\.[^()\\\\]*)*)\\)")
        val tjLineRegex = Regex("\\(([^()\\\\]*(?:\\\\.[^()\\\\]*)*)\\)\\s*Tj")
        val tjArrayRegex = Regex("\\[([\\s\\S]*?)]\\s*TJ")

        for (blockMatch in btEtRegex.findAll(content)) {
            val block = blockMatch.groupValues[1]
            val blockText = StringBuilder()

            for (tj in tjLineRegex.findAll(block)) {
                blockText.append(unescapePdfString(tj.groupValues[1])).append(' ')
            }
            for (arr in tjArrayRegex.findAll(block)) {
                for (part in parenRegex.findAll(arr.groupValues[1])) {
                    blockText.append(unescapePdfString(part.groupValues[1]))
                }
                blockText.append(' ')
            }

            val cleaned = blockText.toString().trim()
            if (cleaned.length >= 2 && cleaned.any { it.isLetterOrDigit() }) {
                out.append(cleaned).append('\n')
                if (out.length >= MAX_EXTRACTED_CHARS) return
            }
        }
    }

    private fun unescapePdfString(s: String): String =
        s.replace("\\n", "\n")
            .replace("\\r", "\r")
            .replace("\\t", "\t")
            .replace("\\(", "(")
            .replace("\\)", ")")
            .replace("\\\\", "\\")
}
