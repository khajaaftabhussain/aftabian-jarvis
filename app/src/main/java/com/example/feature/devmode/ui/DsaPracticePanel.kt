package com.example.feature.devmode.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.feature.devmode.editor.CodeSyntaxHighlighter
import com.example.feature.devmode.model.CodeLanguage
import com.example.feature.devmode.model.DsaDifficulty
import com.example.feature.devmode.model.DsaProblem
import com.example.feature.devmode.model.DsaTopic
import com.example.feature.devmode.theme.DevModeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun DsaPracticePanel(
    problems: List<DsaProblem>,
    selectedProblem: DsaProblem,
    selectedTopic: DsaTopic?,
    selectedDifficulty: DsaDifficulty?,
    showHintsCount: Int,
    solutionLanguage: CodeLanguage,
    onSelectTopic: (DsaTopic?) -> Unit,
    onSelectDifficulty: (DsaDifficulty?) -> Unit,
    onSelectProblem: (String) -> Unit,
    onRevealNextHint: () -> Unit,
    onSelectSolutionLang: (CodeLanguage) -> Unit,
    onLoadIntoEditor: (DsaProblem, CodeLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = DevModeTokens.colors
    var showSolution by remember(selectedProblem.id) { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Difficulty filters
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterPill("All Levels", selectedDifficulty == null) { onSelectDifficulty(null) }
            DsaDifficulty.entries.forEach { diff ->
                FilterPill(diff.label, selectedDifficulty == diff) { onSelectDifficulty(diff) }
            }
        }

        // Topic filters (all 8 topics)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterPill("All Topics", selectedTopic == null) { onSelectTopic(null) }
            DsaTopic.entries.forEach { topic ->
                FilterPill(topic.label, selectedTopic == topic) { onSelectTopic(topic) }
            }
        }

        if (problems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.panelBg)
                    .border(1.dp, c.border, RoundedCornerShape(14.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "No problems match this exact filter combo. Clear a filter to view all curated DSA problems.",
                    style = MaterialTheme.typography.bodySmall.copy(color = c.textMuted)
                )
            }
            return@Column
        }

        // Problem selector strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            problems.forEach { p ->
                val active = p.id == selectedProblem.id
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) c.secondary.copy(alpha = 0.2f) else c.panelBg)
                        .border(1.dp, if (active) c.secondary else c.border, RoundedCornerShape(12.dp))
                        .clickable { onSelectProblem(p.id) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = p.title,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (active) c.secondary else c.text,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                        )
                    )
                }
            }
        }

        // Problem card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(c.panelBg)
                .border(1.dp, c.border, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = selectedProblem.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = c.text,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = "${selectedProblem.topic.label} • ${selectedProblem.difficulty.label}",
                        style = MaterialTheme.typography.labelSmall.copy(color = c.accent)
                    )
                }
            }

            Text(
                text = selectedProblem.statement,
                style = MaterialTheme.typography.bodyMedium.copy(color = c.text)
            )

            // Constraints
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "CONSTRAINTS",
                    style = MaterialTheme.typography.labelSmall.copy(color = c.comment, fontWeight = FontWeight.SemiBold)
                )
                selectedProblem.constraints.forEach { con ->
                    Text(
                        text = "• $con",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = c.textMuted,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    )
                }
            }

            HorizontalDivider(color = c.border)

            // Test cases
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "TEST CASES",
                    style = MaterialTheme.typography.labelSmall.copy(color = c.comment, fontWeight = FontWeight.SemiBold)
                )
                selectedProblem.testCases.forEachIndexed { idx, tc ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.editorBg)
                            .border(1.dp, c.border, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Case ${idx + 1}: ${tc.input}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = c.text,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        )
                        Text(
                            text = "Expected: ${tc.expectedOutput}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = c.success,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        )
                        if (tc.explanation.isNotBlank()) {
                            Text(
                                text = tc.explanation,
                                style = MaterialTheme.typography.labelSmall.copy(color = c.comment)
                            )
                        }
                    }
                }
            }

            // Hints
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.warning.copy(alpha = 0.14f))
                        .border(1.dp, c.warning.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .clickable(enabled = showHintsCount < selectedProblem.hints.size) { onRevealNextHint() }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("dsa_hint_btn")
                ) {
                    val remaining = selectedProblem.hints.size - showHintsCount
                    Text(
                        text = if (remaining > 0) "Reveal Hint ($remaining left)" else "All Hints Shown",
                        style = MaterialTheme.typography.labelMedium.copy(color = c.warning, fontWeight = FontWeight.SemiBold)
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.accent.copy(alpha = 0.15f))
                        .border(1.dp, c.accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .clickable { showSolution = !showSolution }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("dsa_toggle_solution_btn")
                ) {
                    Text(
                        text = if (showSolution) "Hide Solution" else "View Solution",
                        style = MaterialTheme.typography.labelMedium.copy(color = c.accent, fontWeight = FontWeight.SemiBold)
                    )
                }
            }

            if (showHintsCount > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    selectedProblem.hints.take(showHintsCount).forEachIndexed { idx, hint ->
                        Text(
                            text = "Hint ${idx + 1}: $hint",
                            style = MaterialTheme.typography.bodySmall.copy(color = c.text)
                        )
                    }
                }
            }

            if (showSolution) {
                HorizontalDivider(color = c.border)
                Text(
                    text = "Approach: ${selectedProblem.approachSummary}",
                    style = MaterialTheme.typography.bodySmall.copy(color = c.textMuted)
                )
                Text(
                    text = "Time: ${selectedProblem.timeComplexity}  •  Space: ${selectedProblem.spaceComplexity}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = c.secondary,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterPill("Java", solutionLanguage == CodeLanguage.JAVA) {
                        onSelectSolutionLang(CodeLanguage.JAVA)
                    }
                    FilterPill("Python", solutionLanguage == CodeLanguage.PYTHON) {
                        onSelectSolutionLang(CodeLanguage.PYTHON)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.chipBg)
                            .border(1.dp, c.border, RoundedCornerShape(10.dp))
                            .clickable { onLoadIntoEditor(selectedProblem, solutionLanguage) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Open in Editor",
                            style = MaterialTheme.typography.labelSmall.copy(color = c.accent, fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                val solCode = if (solutionLanguage == CodeLanguage.PYTHON) {
                    selectedProblem.pythonSolution
                } else {
                    selectedProblem.javaSolution
                }
                val highlighted = remember(solCode, solutionLanguage, c.isDark) {
                    runCatching {
                        CodeSyntaxHighlighter.highlight(solCode, solutionLanguage, c)
                    }.getOrNull()
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.editorBg)
                        .border(1.dp, c.border, RoundedCornerShape(12.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    if (highlighted != null) {
                        Text(
                            text = highlighted,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                        )
                    } else {
                        Text(
                            text = solCode,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = c.text,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = DevModeTokens.colors
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .background(if (selected) c.accent.copy(alpha = 0.18f) else c.chipBg)
            .border(1.dp, if (selected) c.accent else c.border, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (selected) c.accent else c.textMuted,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        )
    }
}
