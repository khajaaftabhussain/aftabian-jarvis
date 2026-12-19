package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.SlideDeck
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.ToolIndigo
import com.example.ui.theme.ToolIndigoSoft
import com.example.ui.theme.luxuryGlassInteractive
import com.example.ui.theme.luxuryGlassPanel

@Composable
fun PresentationMakerModal(
    deck: SlideDeck?,
    isGenerating: Boolean,
    onDismiss: () -> Unit,
    onGenerateDeck: (String, Int) -> Unit,
    onExportPdf: (SlideDeck) -> Unit
) {
    val colors = PrismThemeTokens.colors
    var topic by remember { mutableStateOf(deck?.topic.orEmpty()) }
    var slideCount by remember { mutableStateOf(5) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .widthIn(max = 660.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .luxuryGlassPanel(
                    shape = RoundedCornerShape(26.dp),
                    borderColor = ToolIndigo.copy(alpha = 0.55f),
                    backgroundColor = colors.surface.copy(alpha = 0.96f)
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ToolIndigoSoft)
                        .border(1.dp, ToolIndigo.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Slideshow,
                        contentDescription = null,
                        tint = ToolIndigo,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = "Presentation Maker",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = "Structured slide decks, speaker notes & PDF export",
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.textMuted)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close Presentation Maker",
                        tint = colors.textMuted
                    )
                }
            }

            // Topic prompt input
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .luxuryGlassPanel(shape = RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (topic.isEmpty()) {
                        Text(
                            text = "Enter presentation topic (e.g., Future of Clean Aviation)…",
                            style = MaterialTheme.typography.bodyMedium.copy(color = colors.textMuted)
                        )
                    }
                    BasicTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(ToolIndigo),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("slides_topic_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(4, 5, 7).forEach { count ->
                        val active = slideCount == count
                        Box(
                            modifier = Modifier
                                .height(34.dp)
                                .luxuryGlassInteractive(
                                    shape = RoundedCornerShape(10.dp),
                                    baseColor = if (active) ToolIndigoSoft else colors.surfaceElevated,
                                    baseBorderColor = if (active) ToolIndigo else colors.border,
                                    hoverBorderColor = ToolIndigo,
                                    glowTint = ToolIndigo,
                                    onClick = { slideCount = count }
                                )
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$count slides",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (active) ToolIndigo else colors.textSecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .luxuryGlassInteractive(
                                shape = RoundedCornerShape(12.dp),
                                baseColor = colors.royalIndigo,
                                baseBorderColor = colors.goldBorder,
                                hoverBorderColor = colors.gold,
                                glowTint = ToolIndigo,
                                enabled = topic.isNotBlank() && !isGenerating,
                                onClick = { onGenerateDeck(topic.trim(), slideCount) }
                            )
                            .padding(horizontal = 14.dp)
                            .testTag("slides_generate_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(Icons.Outlined.AutoAwesome, null, tint = colors.gold, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = if (isGenerating) "Building…" else "Generate",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }

            // Slide Preview list
            if (deck != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = deck.topic,
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = "${deck.slides.size} slides + cover ready to export",
                            style = MaterialTheme.typography.labelSmall.copy(color = colors.textMuted)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .height(38.dp)
                            .luxuryGlassInteractive(
                                shape = RoundedCornerShape(12.dp),
                                baseColor = colors.goldSoft,
                                baseBorderColor = colors.goldBorder,
                                hoverBorderColor = colors.gold,
                                glowTint = colors.gold,
                                onClick = { onExportPdf(deck) }
                            )
                            .padding(horizontal = 12.dp)
                            .testTag("slides_export_pdf_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, null, tint = colors.gold, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Export PDF",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = colors.goldText,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(deck.slides) { idx, slide ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .luxuryGlassPanel(
                                    shape = RoundedCornerShape(18.dp),
                                    borderColor = ToolIndigo.copy(alpha = 0.4f)
                                )
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "SLIDE ${idx + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.gold,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Text(
                                text = slide.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            slide.bullets.forEach { bullet ->
                                Text(
                                    text = "• $bullet",
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                                )
                            }
                            if (slide.speakerNotes.isNotBlank()) {
                                Text(
                                    text = "Speaker notes: ${slide.speakerNotes}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = colors.textMuted),
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isGenerating) "Composing your slide deck…" else "Enter a topic above and tap Generate to build a widescreen PDF deck.",
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textMuted)
                    )
                }
            }
        }
    }
}
