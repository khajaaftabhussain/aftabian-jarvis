package com.example.feature.devmode.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.feature.devmode.model.DevAiState
import com.example.feature.devmode.theme.DevModeTokens
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun DevAiOutputCard(
    aiState: DevAiState,
    onStop: () -> Unit,
    onCopied: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = DevModeTokens.colors
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(c.editorBg)
            .border(1.dp, c.border, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (aiState) {
            is DevAiState.Idle -> {
                Text(
                    text = "Ready. Use Ask, Explain, Debug, Convert, Dry-Run, or Research to analyze code with Gemini API.",
                    style = MaterialTheme.typography.bodySmall.copy(color = c.comment)
                )
            }

            is DevAiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = c.accent
                    )
                    Text(
                        text = "Connecting to Gemini API...",
                        style = MaterialTheme.typography.bodySmall.copy(color = c.textMuted)
                    )
                }
            }

            is DevAiState.Streaming -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = c.accent
                        )
                        Text(
                            text = aiState.label,
                            style = MaterialTheme.typography.labelSmall.copy(color = c.accent)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(c.error.copy(alpha = 0.14f))
                            .clickable(onClick = onStop)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Outlined.Stop, contentDescription = "Stop", tint = c.error, modifier = Modifier.size(14.dp))
                        Text("Stop", style = MaterialTheme.typography.labelSmall.copy(color = c.error))
                    }
                }
                SelectionContainer {
                    Text(
                        text = aiState.text,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = c.text,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 19.sp
                        )
                    )
                }
            }

            is DevAiState.Success -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (aiState.isSimulatedTrace) {
                            "SIMULATED TRACE • ${aiState.modelUsed}"
                        } else {
                            "GEMINI ANALYSIS • ${aiState.modelUsed}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (aiState.isSimulatedTrace) c.warning else c.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("dev_output", aiState.text))
                                onCopied()
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy response",
                            tint = c.textMuted,
                            modifier = Modifier.size(15.dp)
                        )
                        Text("Copy", style = MaterialTheme.typography.labelSmall.copy(color = c.textMuted))
                    }
                }
                if (aiState.isSimulatedTrace) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(c.warning.copy(alpha = 0.14f))
                            .border(1.dp, c.warning.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = c.warning, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Dry-run simulation only. Code was NOT compiled or executed.",
                            style = MaterialTheme.typography.labelSmall.copy(color = c.warning)
                        )
                    }
                }
                SelectionContainer {
                    Text(
                        text = aiState.text,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = c.text,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 19.sp
                        )
                    )
                }
            }

            is DevAiState.Error -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(c.error.copy(alpha = 0.12f))
                        .border(1.dp, c.error.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = c.error, modifier = Modifier.size(18.dp))
                    Text(
                        text = aiState.message,
                        style = MaterialTheme.typography.bodySmall.copy(color = c.error)
                    )
                }
            }
        }
    }
}
