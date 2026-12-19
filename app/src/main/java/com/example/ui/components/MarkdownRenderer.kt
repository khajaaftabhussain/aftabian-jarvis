package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CodeComment
import com.example.ui.theme.CodeDefault
import com.example.ui.theme.CodeFunction
import com.example.ui.theme.CodeKeyword
import com.example.ui.theme.CodeNumber
import com.example.ui.theme.CodeString
import com.example.ui.theme.CodeType
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PrismThemeTokens
import kotlinx.coroutines.delay

sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
    data class Quote(val lines: List<String>) : MarkdownBlock
    data class BulletList(val items: List<String>) : MarkdownBlock
    data class OrderedList(val items: List<Pair<String, String>>) : MarkdownBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock
    data object Divider : MarkdownBlock
}

@Composable
fun MarkdownRenderer(
    markdown: String,
    modifier: Modifier = Modifier,
    onCopied: (() -> Unit)? = null
) {
    val blocks = remember(markdown) { parseMarkdown(markdown) }
    val colors = PrismThemeTokens.colors
    val context = LocalContext.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        blocks.forEachIndexed { idx, block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp)
                        2 -> MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp)
                        3 -> MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp)
                        else -> MaterialTheme.typography.titleSmall
                    }
                    InlineMarkdownText(
                        text = block.text,
                        style = style.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.padding(top = if (idx == 0) 0.dp else 4.dp),
                        onOpenUrl = { openUrl(context, it) }
                    )
                }

                is MarkdownBlock.Paragraph -> {
                    InlineMarkdownText(
                        text = block.text,
                        style = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                        onOpenUrl = { openUrl(context, it) }
                    )
                }

                is MarkdownBlock.CodeBlock -> {
                    CodeStudioBlock(
                        language = block.language,
                        code = block.code,
                        onCopied = onCopied
                    )
                }

                is MarkdownBlock.Quote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                            .background(colors.surfaceElevated.copy(alpha = 0.6f))
                            .padding(end = 12.dp, top = 8.dp, bottom = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(colors.accentBrush)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            block.lines.forEach { line ->
                                InlineMarkdownText(
                                    text = line,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = colors.textSecondary,
                                        fontStyle = FontStyle.Italic
                                    ),
                                    onOpenUrl = { openUrl(context, it) }
                                )
                            }
                        }
                    }
                }

                is MarkdownBlock.BulletList -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        block.items.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        color = colors.accentEnd,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(start = 6.dp, end = 10.dp)
                                )
                                InlineMarkdownText(
                                    text = item,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        color = colors.textPrimary
                                    ),
                                    modifier = Modifier.weight(1f),
                                    onOpenUrl = { openUrl(context, it) }
                                )
                            }
                        }
                    }
                }

                is MarkdownBlock.OrderedList -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        block.items.forEach { (num, item) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "$num.",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = colors.accentStart,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    modifier = Modifier
                                        .padding(top = 2.dp, start = 2.dp, end = 10.dp)
                                )
                                InlineMarkdownText(
                                    text = item,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        color = colors.textPrimary
                                    ),
                                    modifier = Modifier.weight(1f),
                                    onOpenUrl = { openUrl(context, it) }
                                )
                            }
                        }
                    }
                }

                is MarkdownBlock.Table -> {
                    MarkdownTable(headers = block.headers, rows = block.rows)
                }

                is MarkdownBlock.Divider -> {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        thickness = 1.dp,
                        color = colors.border
                    )
                }
            }
        }
    }
}

@Composable
private fun CodeStudioBlock(
    language: String,
    code: String,
    onCopied: (() -> Unit)?
) {
    val colors = PrismThemeTokens.colors
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    val highlighted = remember(code, language) { highlightCode(code, language) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800L)
            copied = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.codeBg)
            .border(1.dp, colors.borderStrong, RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.codeHeader)
                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Code,
                    contentDescription = null,
                    tint = colors.accentEnd,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = language.ifBlank { "text" },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        color = Color(0xFFCBD5E1)
                    )
                )
            }
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        val clipboard =
                            context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("code", code))
                        copied = true
                        onCopied?.invoke()
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("copy_code_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                AnimatedContent(targetState = copied, label = "copy_state") { isCopied ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isCopied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                            contentDescription = if (isCopied) "Copied" else "Copy code",
                            tint = if (isCopied) colors.success else Color(0xFFCBD5E1),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isCopied) "Copied!" else "Copy",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (isCopied) colors.success else Color(0xFFCBD5E1)
                            )
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = Color(0x1AFFFFFF))

        SelectionContainer {
            Text(
                text = highlighted,
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = CodeDefault
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(14.dp)
            )
        }
    }
}

@Composable
private fun MarkdownTable(headers: List<String>, rows: List<List<String>>) {
    val colors = PrismThemeTokens.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.borderStrong, RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        color = colors.surface
    ) {
        Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Row(
                modifier = Modifier
                    .background(colors.surfaceElevated)
                    .padding(vertical = 10.dp, horizontal = 4.dp)
            ) {
                headers.forEach { header ->
                    Text(
                        text = header,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier
                            .widthIn(min = 108.dp, max = 220.dp)
                            .padding(horizontal = 10.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = colors.borderStrong)
            rows.forEachIndexed { rowIdx, row ->
                Row(modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp)) {
                    headers.indices.forEach { colIdx ->
                        val cellText = row.getOrNull(colIdx).orEmpty()
                        InlineMarkdownText(
                            text = cellText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.textSecondary
                            ),
                            modifier = Modifier
                                .widthIn(min = 108.dp, max = 220.dp)
                                .padding(horizontal = 10.dp),
                            onOpenUrl = {}
                        )
                    }
                }
                if (rowIdx < rows.lastIndex) {
                    HorizontalDivider(thickness = 1.dp, color = colors.border)
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun InlineMarkdownText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    onOpenUrl: (String) -> Unit
) {
    val colors = PrismThemeTokens.colors
    val annotated = remember(text, colors.isDark) {
        parseInlineMarkdown(
            input = text,
            codeBackground = if (colors.isDark) Color(0xFF1F2028) else Color(0xFFE2E8F0),
            codeColor = if (colors.isDark) Color(0xFF67E8F9) else Color(0xFF4338CA),
            linkColor = colors.accentEnd
        )
    }

    val hasLinks = remember(annotated) {
        annotated.getStringAnnotations("URL", 0, annotated.length).isNotEmpty()
    }
    if (hasLinks) {
        ClickableText(
            text = annotated,
            style = style,
            modifier = modifier,
            onClick = { offset ->
                annotated.getStringAnnotations("URL", offset, offset)
                    .firstOrNull()?.let { onOpenUrl(it.item) }
            }
        )
    } else {
        Text(
            text = annotated,
            style = style,
            modifier = modifier
        )
    }
}

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

private fun parseInlineMarkdown(
    input: String,
    codeBackground: Color,
    codeColor: Color,
    linkColor: Color
): AnnotatedString {
    val regex = Regex(
        """`([^`]+)`|\*\*([^*]+)\*\*|__([^_]+)__|~~([^~]+)~~|\*([^*\n]+)\*|_([^_\n]+)_|\[([^]]+)]\((https?://[^)\s]+)\)"""
    )
    return buildAnnotatedString {
        var cursor = 0
        for (match in regex.findAll(input)) {
            if (match.range.first > cursor) {
                append(input.substring(cursor, match.range.first))
            }
            when {
                match.groupValues[1].isNotEmpty() -> {
                    withStyle(
                        SpanStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            color = codeColor,
                            background = codeBackground
                        )
                    ) {
                        append(" ${match.groupValues[1]} ")
                    }
                }
                match.groupValues[2].isNotEmpty() -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                        append(match.groupValues[2])
                    }
                }
                match.groupValues[3].isNotEmpty() -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                        append(match.groupValues[3])
                    }
                }
                match.groupValues[4].isNotEmpty() -> {
                    withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                        append(match.groupValues[4])
                    }
                }
                match.groupValues[5].isNotEmpty() -> {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(match.groupValues[5])
                    }
                }
                match.groupValues[6].isNotEmpty() -> {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(match.groupValues[6])
                    }
                }
                match.groupValues[7].isNotEmpty() -> {
                    val url = match.groupValues[8]
                    pushStringAnnotation(tag = "URL", annotation = url)
                    withStyle(
                        SpanStyle(
                            color = linkColor,
                            textDecoration = TextDecoration.Underline
                        )
                    ) {
                        append(match.groupValues[7])
                    }
                    pop()
                }
            }
            cursor = match.range.last + 1
        }
        if (cursor < input.length) {
            append(input.substring(cursor))
        }
    }
}

private val orderedItemRegex = Regex("^(\\d+)\\.\\s+(.*)$")
private val tableSeparatorRegex = Regex("^\\|?\\s*:?-{2,}:?\\s*(\\|\\s*:?-{2,}:?\\s*)*\\|?$")

private fun parseMarkdown(raw: String): List<MarkdownBlock> {
    val lines = raw.replace("\r\n", "\n").split("\n")
    val blocks = mutableListOf<MarkdownBlock>()
    var i = 0

    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        if (trimmed.isEmpty()) {
            i++
            continue
        }

        // Fenced code block (handles unclosed blocks gracefully during streaming)
        if (trimmed.startsWith("```")) {
            val lang = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            if (i < lines.size) i++
            blocks.add(MarkdownBlock.CodeBlock(lang, codeLines.joinToString("\n")))
            continue
        }

        // Divider
        if (trimmed.matches(Regex("^(-{3,}|\\*{3,}|_{3,})$"))) {
            blocks.add(MarkdownBlock.Divider)
            i++
            continue
        }

        // Heading
        if (trimmed.startsWith("#")) {
            val level = trimmed.takeWhile { it == '#' }.length.coerceIn(1, 6)
            val rest = trimmed.drop(level)
            if (rest.startsWith(" ")) {
                blocks.add(MarkdownBlock.Heading(level, rest.trim()))
                i++
                continue
            }
        }

        // GFM Table
        if (trimmed.contains("|") && i + 1 < lines.size && tableSeparatorRegex.matches(lines[i + 1].trim())) {
            val headers = splitTableRow(trimmed)
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && lines[i].trim().contains("|") && lines[i].trim().isNotEmpty()) {
                rows.add(splitTableRow(lines[i].trim()))
                i++
            }
            blocks.add(MarkdownBlock.Table(headers, rows))
            continue
        }

        // Blockquote
        if (trimmed.startsWith(">")) {
            val quoteLines = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                quoteLines.add(lines[i].trim().removePrefix(">").trim())
                i++
            }
            blocks.add(MarkdownBlock.Quote(quoteLines))
            continue
        }

        // Unordered list
        if (trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ")) {
            val items = mutableListOf<String>()
            while (i < lines.size) {
                val t = lines[i].trim()
                if (t.startsWith("- ") || t.startsWith("* ") || t.startsWith("• ")) {
                    items.add(t.drop(2).trim())
                    i++
                } else break
            }
            blocks.add(MarkdownBlock.BulletList(items))
            continue
        }

        // Ordered list
        val orderedMatch = orderedItemRegex.find(trimmed)
        if (orderedMatch != null) {
            val items = mutableListOf<Pair<String, String>>()
            while (i < lines.size) {
                val m = orderedItemRegex.find(lines[i].trim()) ?: break
                items.add(m.groupValues[1] to m.groupValues[2].trim())
                i++
            }
            blocks.add(MarkdownBlock.OrderedList(items))
            continue
        }

        // Paragraph
        val paragraphLines = mutableListOf<String>()
        while (i < lines.size) {
            val t = lines[i].trim()
            if (t.isEmpty() ||
                t.startsWith("```") ||
                t.startsWith("#") ||
                t.startsWith(">") ||
                t.startsWith("- ") ||
                t.startsWith("* ") ||
                orderedItemRegex.containsMatchIn(t)
            ) {
                break
            }
            paragraphLines.add(lines[i])
            i++
        }
        blocks.add(MarkdownBlock.Paragraph(paragraphLines.joinToString("\n")))
    }

    return blocks
}

private fun splitTableRow(row: String): List<String> =
    row.trim().removePrefix("|").removeSuffix("|").split("|").map { it.trim() }

private val keywordRegex = Regex(
    "\\b(val|var|fun|class|object|interface|data|sealed|enum|return|if|else|when|for|while|do|try|catch|finally|throw|import|package|suspend|private|public|protected|internal|override|abstract|companion|true|false|null|def|async|await|const|let|function|export|from|type|switch|case|break|continue|new|this|super|SELECT|FROM|WHERE|INSERT|UPDATE|DELETE|JOIN|GROUP|BY|ORDER|LIMIT|CREATE|TABLE)\\b"
)
private val commentRegex = Regex("//.*$|#.*$|/\\*[\\s\\S]*?\\*/", RegexOption.MULTILINE)
private val stringRegex = Regex("\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'|`(?:\\\\.|[^`\\\\])*`")
private val numberRegex = Regex("\\b\\d+(?:\\.\\d+)?[fFLl]?\\b")
private val typeRegex = Regex("\\b[A-Z][A-Za-z0-9_]*\\b")
private val funcCallRegex = Regex("\\b([a-z_][A-Za-z0-9_]*)(?=\\()")

private fun highlightCode(code: String, language: String): AnnotatedString {
    val isPythonOrShell = language.lowercase() in setOf("py", "python", "sh", "bash", "yaml", "yml", "toml")
    return buildAnnotatedString {
        append(code)

        // Apply base syntax priority: types/functions/numbers/keywords, then strings, then comments.
        funcCallRegex.findAll(code).forEach {
            val range = it.groups[1]?.range ?: return@forEach
            addStyle(SpanStyle(color = CodeFunction), range.first, range.last + 1)
        }
        typeRegex.findAll(code).forEach {
            addStyle(SpanStyle(color = CodeType), it.range.first, it.range.last + 1)
        }
        numberRegex.findAll(code).forEach {
            addStyle(SpanStyle(color = CodeNumber), it.range.first, it.range.last + 1)
        }
        keywordRegex.findAll(code).forEach {
            addStyle(SpanStyle(color = CodeKeyword, fontWeight = FontWeight.Medium), it.range.first, it.range.last + 1)
        }
        stringRegex.findAll(code).forEach {
            addStyle(SpanStyle(color = CodeString), it.range.first, it.range.last + 1)
        }
        val activeCommentRegex = if (isPythonOrShell) {
            commentRegex
        } else {
            Regex("//.*$|/\\*[\\s\\S]*?\\*/", RegexOption.MULTILINE)
        }
        activeCommentRegex.findAll(code).forEach {
            addStyle(SpanStyle(color = CodeComment, fontStyle = FontStyle.Italic), it.range.first, it.range.last + 1)
        }
    }
}
