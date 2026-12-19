package com.example.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.MessageRole
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MarkdownExporter {
    fun buildMarkdown(session: ChatSession, messages: List<ChatMessage>): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        return buildString {
            appendLine("# ${session.title}")
            appendLine()
            appendLine("*Exported from Aftabian Jarvis · ${dateFormat.format(Date())}*")
            appendLine()
            appendLine("---")
            appendLine()
            messages.forEach { message ->
                val header = if (message.role == MessageRole.USER) "## You" else "## Aftabian Jarvis"
                appendLine(header)
                if (message.attachments.isNotEmpty()) {
                    appendLine()
                    appendLine(
                        "Attachments: " + message.attachments.joinToString(", ") { "`${it.name}`" }
                    )
                }
                appendLine()
                appendLine(message.content.ifBlank { message.errorMessage ?: "" })
                appendLine()
                appendLine("---")
                appendLine()
            }
        }
    }

    fun suggestedFileName(session: ChatSession): String {
        val slug = session.title
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(40)
            .ifBlank { "aftabian-jarvis" }
        return "$slug.md"
    }

    fun writeToUri(context: Context, uri: Uri, content: String): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
            writer.write(content)
        } ?: error("Could not open destination file.")
    }

    fun shareMarkdown(context: Context, title: String, markdown: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/markdown"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, markdown)
        }
        val chooser = Intent.createChooser(sendIntent, "Export chat as Markdown")
        context.startActivity(chooser)
    }
}
