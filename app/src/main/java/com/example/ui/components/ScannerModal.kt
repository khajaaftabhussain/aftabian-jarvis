package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.ToolAmber
import com.example.ui.theme.ToolTeal
import com.example.ui.theme.luxuryGlassInteractive
import com.example.ui.theme.luxuryGlassPanel

@Composable
fun ScannerModal(
    modeTitle: String,
    onDismiss: () -> Unit,
    onCaptureCamera: () -> Unit,
    onPickGallery: () -> Unit
) {
    val colors = PrismThemeTokens.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .luxuryGlassPanel(
                    shape = RoundedCornerShape(26.dp),
                    borderColor = colors.goldBorder,
                    backgroundColor = colors.surface.copy(alpha = 0.94f)
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ToolTeal.copy(alpha = 0.18f))
                        .border(1.dp, ToolTeal.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DocumentScanner,
                        contentDescription = null,
                        tint = ToolTeal,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = modeTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = "OCR, QR/document reading & visual clarification",
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.textMuted)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close scanner",
                        tint = colors.textMuted
                    )
                }
            }

            // Clear privacy / platform limitation note
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.goldSoft)
                    .border(1.dp, colors.goldBorder, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = colors.gold,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "For privacy, browsers and standard apps cannot silently read other apps' live screens. Snap a photo or pick a screenshot below to extract text, inspect QR/codes, or analyze step-by-step with Gemini Vision.",
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                )
            }

            // Camera Capture button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .luxuryGlassInteractive(
                        shape = RoundedCornerShape(18.dp),
                        baseColor = colors.royalIndigo,
                        baseBorderColor = colors.goldBorder,
                        hoverBorderColor = colors.gold,
                        glowTint = ToolAmber,
                        onClick = onCaptureCamera
                    )
                    .padding(horizontal = 18.dp)
                    .testTag("scanner_capture_camera_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CameraAlt,
                    contentDescription = null,
                    tint = colors.gold,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "Take Photo with Camera",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = "Best for documents, screens, whiteboards & objects",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFD5CCE8))
                    )
                }
            }

            // Gallery Pick button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .luxuryGlassInteractive(
                        shape = RoundedCornerShape(18.dp),
                        baseColor = colors.surfaceElevated,
                        baseBorderColor = colors.borderStrong,
                        hoverBorderColor = ToolTeal,
                        glowTint = ToolTeal,
                        onClick = onPickGallery
                    )
                    .padding(horizontal = 18.dp)
                    .testTag("scanner_pick_gallery_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoLibrary,
                    contentDescription = null,
                    tint = ToolTeal,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "Choose Screenshot / Photo",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = "Uses Android Photo Picker (no broad storage access)",
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.textMuted)
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
