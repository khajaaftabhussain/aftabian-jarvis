package com.example.feature.devmode.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.feature.devmode.editor.CodeEditorPane
import com.example.feature.devmode.model.CodeLanguage
import com.example.feature.devmode.model.DevToolTab
import com.example.feature.devmode.theme.DevModeTheme
import com.example.feature.devmode.theme.DevModeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun DevModeScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vm: DevModeViewModel = viewModel(
        factory = viewModelFactory {
            initializer { DevModeViewModel(context.applicationContext) }
        }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()

    BackHandler(onBack = onClose)

    DevModeTheme(darkTheme = state.isDarkTheme) {
        val c = DevModeTokens.colors

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(c.background)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.panelBg)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("dev_mode_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back to Tools",
                            tint = c.text
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = null,
                        tint = c.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Developer Mode",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = c.text,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = "Gemini API • Scoped IDE Workspace",
                            style = MaterialTheme.typography.labelSmall.copy(color = c.comment)
                        )
                    }
                }

                IconButton(
                    onClick = vm::toggleTheme,
                    modifier = Modifier.testTag("dev_mode_theme_toggle")
                ) {
                    Icon(
                        imageVector = if (state.isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = if (state.isDarkTheme) "Switch to Light Theme" else "Switch to Dark Theme",
                        tint = c.accent
                    )
                }
            }

            HorizontalDivider(color = c.border)

            // Tool selector strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.panelBg)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DevToolTab.entries.forEach { tool ->
                    val active = state.activeTool == tool
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) c.accent.copy(alpha = 0.16f) else c.chipBg)
                            .border(1.dp, if (active) c.accent else c.border, RoundedCornerShape(10.dp))
                            .clickable { vm.selectTool(tool) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("dev_tool_${tool.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tool.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (active) c.accent else c.textMuted,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                            )
                        )
                    }
                }
            }

            HorizontalDivider(color = c.border)

            state.statusNotice?.let { notice ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.secondary.copy(alpha = 0.14f))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notice,
                        style = MaterialTheme.typography.labelSmall.copy(color = c.text)
                    )
                    Text(
                        text = "Dismiss",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = c.accent,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier
                            .clickable(onClick = vm::clearNotice)
                            .padding(4.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Language selector (hidden on DSA & Research)
                if (state.activeTool != DevToolTab.DSA && state.activeTool != DevToolTab.RESEARCH) {
                    item(key = "lang_bar") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (state.activeTool == DevToolTab.CONVERTER) "SOURCE LANGUAGE" else "LANGUAGE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = c.comment,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CodeLanguage.entries.forEach { lang ->
                                    val active = state.language == lang
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (active) c.secondary.copy(alpha = 0.2f) else c.panelBg)
                                            .border(1.dp, if (active) c.secondary else c.border, RoundedCornerShape(10.dp))
                                            .clickable { vm.selectLanguage(lang) }
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                            .testTag("dev_lang_${lang.id}")
                                    ) {
                                        Text(
                                            text = lang.displayName,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = if (active) c.secondary else c.textMuted,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Tool-specific prompt header
                when (state.activeTool) {
                    DevToolTab.ASSISTANT -> {
                        item(key = "assistant_prompt") {
                            PromptActionCard(
                                label = "Ask Code Assistant (${state.language.displayName})",
                                placeholder = "e.g., Implement LRU cache with O(1) get/put and edge-case notes",
                                value = state.assistantPrompt,
                                onValueChange = vm::updateAssistantPrompt,
                                buttonLabel = "Generate",
                                busy = state.isBusy,
                                onSubmit = vm::runAssistant,
                                testTag = "dev_assistant_prompt_input"
                            )
                        }
                    }

                    DevToolTab.CONVERTER -> {
                        item(key = "converter_controls") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(c.panelBg)
                                    .border(1.dp, c.border, RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "TARGET LANGUAGE",
                                        style = MaterialTheme.typography.labelSmall.copy(color = c.comment, fontWeight = FontWeight.SemiBold)
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CodeLanguage.entries.forEach { lang ->
                                        val active = state.targetLanguage == lang
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (active) c.accent.copy(alpha = 0.2f) else c.chipBg)
                                                .border(1.dp, if (active) c.accent else c.border, RoundedCornerShape(10.dp))
                                                .clickable { vm.selectTargetLanguage(lang) }
                                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                        ) {
                                            Text(
                                                text = lang.displayName,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    color = if (active) c.accent else c.textMuted,
                                                    fontFamily = JetBrainsMonoFontFamily
                                                )
                                            )
                                        }
                                    }
                                }
                                Button(
                                    onClick = vm::runConverter,
                                    enabled = !state.isBusy && state.code.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.editorBg),
                                    modifier = Modifier.fillMaxWidth().testTag("dev_convert_btn")
                                ) {
                                    Text(
                                        text = "Convert ${state.language.shortLabel} → ${state.targetLanguage.shortLabel}",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    DevToolTab.DSA -> {
                        item(key = "dsa_panel") {
                            DsaPracticePanel(
                                problems = state.filteredProblems,
                                selectedProblem = state.selectedProblem,
                                selectedTopic = state.dsaTopicFilter,
                                selectedDifficulty = state.dsaDifficultyFilter,
                                showHintsCount = state.showHintsCount,
                                solutionLanguage = state.dsaSolutionLang,
                                onSelectTopic = vm::setDsaTopic,
                                onSelectDifficulty = vm::setDsaDifficulty,
                                onSelectProblem = vm::selectProblem,
                                onRevealNextHint = vm::revealNextHint,
                                onSelectSolutionLang = vm::setDsaSolutionLanguage,
                                onLoadIntoEditor = vm::loadProblemIntoEditor
                            )
                        }
                    }

                    DevToolTab.RESEARCH -> {
                        item(key = "research_prompt") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                PromptActionCard(
                                    label = "Technical Research Brief",
                                    placeholder = "e.g., Kotlin Coroutines structured concurrency vs RxJava",
                                    value = state.researchQuery,
                                    onValueChange = vm::updateResearchQuery,
                                    buttonLabel = "Research",
                                    busy = state.isBusy,
                                    onSubmit = vm::runResearch,
                                    testTag = "dev_research_prompt_input"
                                )
                                DevAiOutputCard(
                                    aiState = state.aiState,
                                    onStop = vm::stopGeneration,
                                    onCopied = { vm.showNotice("Copied to clipboard") }
                                )
                            }
                        }
                    }

                    DevToolTab.EXPLAINER, DevToolTab.DEBUGGER -> Unit
                }

                // Shared IDE Code Editor + Output/Input/Errors panel
                if (state.activeTool != DevToolTab.DSA && state.activeTool != DevToolTab.RESEARCH) {
                    item(key = "editor_pane") {
                        CodeEditorPane(
                            code = state.code,
                            language = state.language,
                            stdin = state.stdin,
                            errorLog = state.errorLog,
                            activePanelTab = state.activePanelTab,
                            isBusy = state.isBusy,
                            onCodeChange = vm::updateCode,
                            onStdinChange = vm::updateStdin,
                            onErrorLogChange = vm::updateErrorLog,
                            onSelectPanelTab = vm::selectPanelTab,
                            onFormat = vm::formatCode,
                            onClear = vm::clearCode,
                            onExplain = vm::runExplainer,
                            onDebug = vm::runDebugger,
                            onDryRun = vm::runDryRunTrace,
                            onCopied = { vm.showNotice("Code copied to clipboard") },
                            outputContent = {
                                DevAiOutputCard(
                                    aiState = state.aiState,
                                    onStop = vm::stopGeneration,
                                    onCopied = { vm.showNotice("Response copied to clipboard") }
                                )
                            }
                        )
                    }
                }

                item(key = "bottom_pad") {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun PromptActionCard(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    buttonLabel: String,
    busy: Boolean,
    onSubmit: () -> Unit,
    testTag: String
) {
    val c = DevModeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.panelBg)
            .border(1.dp, c.border, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(color = c.text)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = c.comment, style = MaterialTheme.typography.bodySmall) },
            minLines = 2,
            maxLines = 4,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = c.accent,
                unfocusedBorderColor = c.border,
                focusedContainerColor = c.editorBg,
                unfocusedContainerColor = c.editorBg,
                focusedTextColor = c.text,
                unfocusedTextColor = c.text,
                cursorColor = c.accent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
        Button(
            onClick = onSubmit,
            enabled = !busy && value.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.editorBg),
            modifier = Modifier.align(Alignment.End)
        ) {
            Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text(buttonLabel, fontWeight = FontWeight.SemiBold)
        }
    }
}
