package com.example.feature.devmode.editor

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.feature.devmode.model.CodeLanguage
import com.example.feature.devmode.theme.DevModeColors

/**
 * Lightweight, zero-dependency syntax tokenizer supporting Java, Python, C++, Kotlin, and JavaScript.
 */
object CodeSyntaxHighlighter {

    private val javaKeywords = setOf(
        "public", "private", "protected", "class", "interface", "enum", "extends", "implements",
        "static", "final", "void", "return", "if", "else", "for", "while", "do", "switch",
        "case", "break", "continue", "new", "try", "catch", "finally", "throw", "throws",
        "import", "package", "this", "super", "true", "false", "null", "boolean", "int",
        "long", "double", "float", "char", "byte", "short"
    )
    private val pythonKeywords = setOf(
        "def", "class", "return", "if", "elif", "else", "for", "while", "break", "continue",
        "import", "from", "as", "try", "except", "finally", "raise", "with", "yield", "lambda",
        "pass", "in", "not", "and", "or", "is", "True", "False", "None", "global", "nonlocal",
        "async", "await"
    )
    private val cppKeywords = setOf(
        "int", "long", "double", "float", "char", "bool", "void", "auto", "const", "constexpr",
        "class", "struct", "namespace", "using", "return", "if", "else", "for", "while", "do",
        "switch", "case", "break", "continue", "new", "delete", "try", "catch", "throw",
        "public", "private", "protected", "virtual", "override", "template", "typename",
        "nullptr", "true", "false", "include", "std", "sizeof"
    )
    private val kotlinKeywords = setOf(
        "fun", "val", "var", "class", "object", "interface", "data", "sealed", "enum", "return",
        "if", "else", "when", "for", "while", "do", "break", "continue", "in", "is", "as",
        "try", "catch", "finally", "throw", "import", "package", "private", "public", "internal",
        "protected", "override", "open", "abstract", "suspend", "companion", "null", "true",
        "false", "this", "super", "it", "let", "apply", "also", "run"
    )
    private val jsKeywords = setOf(
        "function", "const", "let", "var", "return", "if", "else", "for", "while", "do",
        "switch", "case", "break", "continue", "class", "extends", "new", "try", "catch",
        "finally", "throw", "import", "export", "default", "from", "async", "await", "yield",
        "true", "false", "null", "undefined", "this", "super", "typeof", "instanceof", "of", "in"
    )

    private val numberRegex = Regex("\\b\\d+(?:\\.\\d+)?[fFdDlL]?\\b")

    private fun keywordsFor(lang: CodeLanguage): Set<String> = when (lang) {
        CodeLanguage.JAVA -> javaKeywords
        CodeLanguage.PYTHON -> pythonKeywords
        CodeLanguage.CPP -> cppKeywords
        CodeLanguage.KOTLIN -> kotlinKeywords
        CodeLanguage.JAVASCRIPT -> jsKeywords
    }

    fun highlight(code: String, language: CodeLanguage, colors: DevModeColors): AnnotatedString {
        val builder = AnnotatedString.Builder(code)
        val keywords = keywordsFor(language)
        val len = code.length
        var i = 0

        while (i < len) {
            val ch = code[i]
            when {
                // Python # comment
                language == CodeLanguage.PYTHON && ch == '#' -> {
                    val end = code.indexOf('\n', i).let { if (it == -1) len else it }
                    builder.addStyle(
                        SpanStyle(color = colors.comment, fontStyle = FontStyle.Italic),
                        i, end
                    )
                    i = end
                }
                // C-style // line comment
                language != CodeLanguage.PYTHON && ch == '/' && i + 1 < len && code[i + 1] == '/' -> {
                    val end = code.indexOf('\n', i).let { if (it == -1) len else it }
                    builder.addStyle(
                        SpanStyle(color = colors.comment, fontStyle = FontStyle.Italic),
                        i, end
                    )
                    i = end
                }
                // C-style /* block comment */
                language != CodeLanguage.PYTHON && ch == '/' && i + 1 < len && code[i + 1] == '*' -> {
                    val close = code.indexOf("*/", i + 2)
                    val end = if (close == -1) len else (close + 2)
                    builder.addStyle(
                        SpanStyle(color = colors.comment, fontStyle = FontStyle.Italic),
                        i, end
                    )
                    i = end
                }
                // Preprocessor directive (#include in C++) or decorator/annotation (@)
                (language == CodeLanguage.CPP && ch == '#') || ch == '@' -> {
                    var j = i + 1
                    while (j < len && (code[j].isLetterOrDigit() || code[j] == '_')) j++
                    builder.addStyle(SpanStyle(color = colors.annotation), i, j)
                    i = j
                }
                // Strings (", ', `)
                ch == '"' || ch == '\'' || (language == CodeLanguage.JAVASCRIPT && ch == '`') -> {
                    val quote = ch
                    var j = i + 1
                    while (j < len) {
                        if (code[j] == '\\' && j + 1 < len) {
                            j += 2
                            continue
                        }
                        if (code[j] == quote) {
                            j++
                            break
                        }
                        if (quote != '`' && code[j] == '\n') break
                        j++
                    }
                    builder.addStyle(SpanStyle(color = colors.string), i, j.coerceAtMost(len))
                    i = j
                }
                // Numbers
                ch.isDigit() -> {
                    val match = numberRegex.matchAt(code, i)
                    if (match != null) {
                        builder.addStyle(SpanStyle(color = colors.number), match.range.first, match.range.last + 1)
                        i = match.range.last + 1
                    } else {
                        i++
                    }
                }
                // Identifiers, keywords, types, function calls
                ch.isLetter() || ch == '_' -> {
                    var j = i + 1
                    while (j < len && (code[j].isLetterOrDigit() || code[j] == '_')) j++
                    val word = code.substring(i, j)
                    val nextNonSpace = run {
                        var k = j
                        while (k < len && code[k] == ' ') k++
                        if (k < len) code[k] else ' '
                    }
                    when {
                        word in keywords -> builder.addStyle(
                            SpanStyle(color = colors.keyword, fontWeight = FontWeight.Medium),
                            i, j
                        )
                        word[0].isUpperCase() -> builder.addStyle(
                            SpanStyle(color = colors.type),
                            i, j
                        )
                        nextNonSpace == '(' -> builder.addStyle(
                            SpanStyle(color = colors.function),
                            i, j
                        )
                    }
                    i = j
                }
                else -> i++
            }
        }
        return builder.toAnnotatedString()
    }

    fun visualTransformation(language: CodeLanguage, colors: DevModeColors): VisualTransformation =
        VisualTransformation { text ->
            val highlighted = runCatching {
                highlight(text.text, language, colors)
            }.getOrElse {
                AnnotatedString(text.text)
            }
            TransformedText(highlighted, OffsetMapping.Identity)
        }

    /**
     * Lightweight, safe indentation formatter for brace-based languages and whitespace cleanup for Python.
     */
    fun formatCode(code: String, language: CodeLanguage): String {
        val lines = code.replace("\r\n", "\n").lines()
        if (language == CodeLanguage.PYTHON) {
            return lines.joinToString("\n") { it.trimEnd() }.trim('\n') + "\n"
        }
        val indentUnit = if (language == CodeLanguage.JAVASCRIPT) "  " else "    "
        var depth = 0
        val out = StringBuilder()
        for (raw in lines) {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) {
                out.append('\n')
                continue
            }
            if (trimmed.startsWith("}") || trimmed.startsWith("]") || trimmed.startsWith(")")) {
                depth = (depth - 1).coerceAtLeast(0)
            }
            repeat(depth) { out.append(indentUnit) }
            out.append(trimmed).append('\n')
            val opens = trimmed.count { it == '{' }
            val closes = trimmed.count { it == '}' }
            val leadingClose = if (trimmed.startsWith("}")) 1 else 0
            depth = (depth + opens - (closes - leadingClose)).coerceAtLeast(0)
        }
        return out.toString().trimEnd() + "\n"
    }
}
