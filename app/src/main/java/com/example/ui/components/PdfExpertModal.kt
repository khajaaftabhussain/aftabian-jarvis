package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.PdfTextExtractor
import com.example.data.model.PdfDocumentState
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.ToolRose
import com.example.ui.theme.ToolRoseSoft
import com.example.ui.theme.luxuryGlassInteractive
import com.example.ui.theme.luxuryGlassPanel

@Composable
fun PdfExpertModal(
    pdfState: PdfDocumentState?,
    onDismiss: () -> Unit,
    onPickPdf: () -> Unit,
    onSummarize: () -> Unit,
    onSimplify: () -> Unit,
    onAskQuestion: (String) -> Unit
) {
    val colors = PrismThemeTokens.colors
    var question by remember { mutableStateOf("") }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(pdfState?.localPath) {
        previewBitmap = pdfState?.localPath?.let { path ->
            PdfTextExtractor.renderPageBitmap(path, pageIndex = 0, maxWidth = 720)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .luxuryGlassPanel(
                    shape = RoundedCornerShape(26.dp),
                    borderColor = ToolRose.copy(alpha = 0.55f),
                    backgroundColor = colors.surface.copy(alpha = 0.96f)
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ToolRoseSoft)
                        .border(1.dp, ToolRose.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = ToolRose,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = "PDF Expert",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = "Client-side text extraction, page preview & grounded Q&A",
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.textMuted)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close PDF Expert",
                        tint = colors.textMuted
                    )
                }
            }

            if (pdfState == null) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .luxuryGlassInteractive(
                            shape = RoundedCornerShape(22.dp),
                            baseColor = colors.surfaceElevated,
                            baseBorderColor = ToolRose.copy(alpha = 0.35f),
                            hoverBorderColor = ToolRose,
                            glowTint = ToolRose,
                            onClick = onPickPdf
                        )
                        .padding(24.dp)
                        .testTag("pdf_upload_button"),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.UploadFile,
                        contentDescription = null,
                        tint = ToolRose,
                        modifier = Modifier.size(42.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Upload a PDF Document",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap to select any PDF up to 20 MB for instant summaries & Q&A.",
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textMuted)
                    )
                }
            } else {
                // Active PDF meta + quick actions
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item("pdf_meta") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .luxuryGlassPanel(shape = RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (previewBitmap != null) {
                                Image(
                                    bitmap = previewBitmap!!.asImageBitmap(),
                                    contentDescription = "First page preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 58.dp, height = 76.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.dp, colors.borderStrong, RoundedCornerShape(8.dp))
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = pdfState.fileName,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                Text(
                                    text = "${pdfState.pageCount} page(s) • ${pdfState.extractedText.length} chars indexed",
                                    style = MaterialTheme.typography.labelSmall.copy(color = colors.textMuted)
                                )
                                if (pdfState.extractedText.isBlank()) {
                                    Text(
                                        text = "Scanned PDF detected — Gemini Vision will read page 1 visually.",
                                        style = MaterialTheme.typography.labelSmall.copy(color = colors.gold)
                                    )
                                }
                            }
                            Text(
                                text = "Replace",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = ToolRose,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onPickPdf)
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }

                    item("pdf_actions") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .luxuryGlassInteractive(
                                        shape = RoundedCornerShape(14.dp),
                                        baseColor = ToolRoseSoft,
                                        baseBorderColor = ToolRose.copy(alpha = 0.5f),
                                        hoverBorderColor = ToolRose,
                                        glowTint = ToolRose,
                                        enabled = !pdfState.isProcessing,
                                        onClick = onSummarize
                                    )
                                    .testTag("pdf_summarize_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, null, tint = ToolRose, modifier = Modifier.size(16.dp))
                                Text("Summarize", style = MaterialTheme.typography.labelMedium.copy(color = colors.textPrimary, fontWeight = FontWeight.SemiBold))
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .luxuryGlassInteractive(
                                        shape = RoundedCornerShape(14.dp),
                                        baseColor = colors.goldSoft,
                                        baseBorderColor = colors.goldBorder,
                                        hoverBorderColor = colors.gold,
                                        glowTint = colors.gold,
                                        enabled = !pdfState.isProcessing,
                                        onClick = onSimplify
                                    )
                                    .testTag("pdf_simplify_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                            ) {
                                Icon(Icons.Outlined.Lightbulb, null, tint = colors.gold, modifier = Modifier.size(16.dp))
                                Text("Simplify", style = MaterialTheme.typography.labelMedium.copy(color = colors.textPrimary, fontWeight = FontWeight.SemiBold))
                            }
                        }
                    }

                    if (pdfState.isProcessing) {
                        item("pdf_loading") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                            ) {
                                CircularProgressIndicator(color = ToolRose, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Text("Analyzing PDF with Gemini…", style = MaterialTheme.typography.bodySmall.copy(color = colors.textMuted))
                            }
                        }
                    }

                    if (!pdfState.summary.isNullOrBlank()) {
                        item("pdf_summary") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .luxuryGlassPanel(
                                        shape = RoundedCornerShape(16.dp),
                                        borderColor = ToolRose.copy(alpha = 0.4f)
                                    )
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "SUMMARY & KEY TAKEAWAYS",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = ToolRose,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                Text(
                                    text = pdfState.summary,
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textPrimary)
                                )
                            }
                        }
                    }

                    items(pdfState.qaMessages) { (q, a) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .luxuryGlassPanel(shape = RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Q: $q",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.goldText,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Text(
                                text = a,
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                            )
                        }
                    }
                }

                // Grounded Q&A input bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.borderStrong, RoundedCornerShape(16.dp))
                        .padding(start = 14.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (question.isEmpty()) {
                            Text(
                                text = "Ask a question about this PDF…",
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.textMuted)
                            )
                        }
                        BasicTextField(
                            value = question,
                            onValueChange = { question = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(ToolRose),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_qa_input")
                        )
                    }
                    IconButton(
                        enabled = question.isNotBlank() && !pdfState.isProcessing,
                        onClick = {
                            val q = question.trim()
                            question = ""
                            onAskQuestion(q)
                        },
                        modifier = Modifier.testTag("pdf_qa_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Ask PDF question",
                            tint = if (question.isNotBlank()) ToolRose else colors.textMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}
