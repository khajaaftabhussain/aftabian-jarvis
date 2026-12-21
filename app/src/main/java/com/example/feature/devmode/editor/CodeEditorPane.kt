package com.example.feature.devmode.editor

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.feature.devmode.model.CodeLanguage
import com.example.feature.devmode.model.EditorPanelTab
import com.example.feature.devmode.theme.DevModeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun CodeEditorPane(
    code: String,
    language: CodeLanguage,
    stdin: String,
    errorLog: String,
    activePanelTab: EditorPanelTab,
    isBusy: Boolean,
    onCodeChange: (String) -> Unit,
    onStdinChange: (String) -> Unit,
    onErrorLogChange: (String) -> Unit,
    onSelectPanelTab: (EditorPanelTab) -> Unit,
    onFormat: () -> Unit,
    onClear: () -> Unit,
    onExplain: () -> Unit,
    onDebug: () -> Unit,
    onDryRun: () -> Unit,
    onCopied: () -> Unit,
    outputContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = DevModeTokens.colors
    val context = LocalContext.current
    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()

    val transformation = remember(language, c.isDark) {
        runCatching { CodeSyntaxHighlighter.visualTransformation(language, c) }.getOrNull()
    }
    val lineCount = remember(code) { code.count { it == '\n' } + 1 }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.panelBg)
            .border(1.dp, c.border, RoundedCornerShape(16.dp))
    ) {
        // Editor header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.panelElevated)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(c.accent)
                )
                Text(
                    text = "main${language.extension}",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = c.text,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium
                    )
                )
                Text(
                    text = "$lineCount lines",
                    style = MaterialTheme.typography.labelSmall.copy(color = c.comment)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                EditorMiniButton(
                    icon = Icons.Outlined.AutoFixHigh,
                    label = "Format",
                    onClick = onFormat,
                    testTag = "dev_format_btn"
                )
                EditorMiniButton(
                    icon = Icons.Outlined.ContentCopy,
                    label = "Copy",
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("code", code))
                        onCopied()
                    },
                    testTag = "dev_copy_btn"
                )
                EditorMiniButton(
                    icon = Icons.Outlined.DeleteSweep,
                    label = "Clear",
                    onClick = onClear,
                    testTag = "dev_clear_btn"
                )
            }
        }

        HorizontalDivider(color = c.border, thickness = 1.dp)

        // Code area with line-number gutter + horizontal/vertical scrolling
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 190.dp, max = 280.dp)
                .background(c.editorBg)
                .verticalScroll(vScroll)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                // Line number gutter
                Column(
                    modifier = Modifier
                        .width(42.dp)
                        .background(c.gutterBg)
                        .padding(vertical = 10.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    for (line in 1..lineCount) {
                        Text(
                            text = line.toString(),
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 20.sp,
                                color = c.gutterText
                            )
                        )
                    }
                }

                // Editable syntax-highlighted code
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(hScroll)
                        .padding(10.dp)
                ) {
                    if (code.isEmpty()) {
                        Text(
                            text = "// Paste or write ${language.displayName} code here...",
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 20.sp,
                                color = c.comment
                            )
                        )
                    }
                    BasicTextField(
                        value = code,
                        onValueChange = onCodeChange,
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.5.sp,
                            lineHeight = 20.sp,
                            color = c.text
                        ),
                        cursorBrush = SolidColor(c.accent),
                        visualTransformation = transformation ?: androidx.compose.ui.text.input.VisualTransformation.None,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp)
                            .testTag("dev_code_editor_input")
                    )
                }
            }
        }

        HorizontalDivider(color = c.border, thickness = 1.dp)

        // Action toolbar (Trace / Explain / Debug)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.panelElevated)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToolbarActionChip(
                label = "Dry-Run",
                icon = Icons.Outlined.PlayArrow,
                tint = c.success,
                enabled = !isBusy && code.isNotBlank(),
                onClick = onDryRun,
                testTag = "dev_run_trace_btn"
            )
            ToolbarActionChip(
                label = "Explain",
                icon = Icons.Outlined.MenuBook,
                tint = c.accent,
                enabled = !isBusy && code.isNotBlank(),
                onClick = onExplain,
                testTag = "dev_explain_btn"
            )
            ToolbarActionChip(
                label = "Debug",
                icon = Icons.Outlined.BugReport,
                tint = c.warning,
                enabled = !isBusy && code.isNotBlank(),
                onClick = onDebug,
                testTag = "dev_debug_btn"
            )
        }

        Text(
            text = "Dry-Run simulates logic via Gemini API (no native code execution on device).",
            style = MaterialTheme.typography.labelSmall.copy(
                color = c.comment,
                fontSize = 10.5.sp
            ),
            modifier = Modifier
                .fillMaxWidth()
                .background(c.panelBg)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        )

        HorizontalDivider(color = c.border, thickness = 1.dp)

        // Separate Output / Input / Errors tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.panelBg)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EditorPanelTab.entries.forEach { tab ->
                val selected = activePanelTab == tab
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) c.accent.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent)
                        .border(
                            1.dp,
                            if (selected) c.accent.copy(alpha = 0.65f) else androidx.compose.ui.graphics.Color.Transparent,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelectPanelTab(tab) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("dev_panel_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (selected) c.accent else c.textMuted,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            when (activePanelTab) {
                EditorPanelTab.OUTPUT -> outputContent()
                EditorPanelTab.INPUT -> {
                    ConsoleInputBox(
                        value = stdin,
                        placeholder = "Optional stdin / test input passed to Dry-Run or Debugger...",
                        onValueChange = onStdinChange,
                        testTag = "dev_stdin_input"
                    )
                }
                EditorPanelTab.ERROR -> {
                    ConsoleInputBox(
                        value = errorLog,
                        placeholder = "Paste compiler error, stack trace, or bug symptoms here...",
                        onValueChange = onErrorLogChange,
                        testTag = "dev_error_log_input"
                    )
                }
            }
        }
    }
}

@Composable
private fun ConsoleInputBox(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    testTag: String
) {
    val c = DevModeTokens.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(c.editorBg)
            .border(1.dp, c.border, RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    color = c.comment
                )
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = c.text
            ),
            cursorBrush = SolidColor(c.accent),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp)
                .testTag(testTag)
        )
    }
}

@Composable
private fun EditorMiniButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    val c = DevModeTokens.colors
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(8.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = c.textMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ToolbarActionChip(
    label: String,
    icon: ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val c = DevModeTokens.colors
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(if (enabled) tint.copy(alpha = 0.14f) else c.chipBg)
            .border(
                1.dp,
                if (enabled) tint.copy(alpha = 0.5f) else c.border,
                RoundedCornerShape(10.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) tint else c.comment,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = if (enabled) tint else c.comment,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}
