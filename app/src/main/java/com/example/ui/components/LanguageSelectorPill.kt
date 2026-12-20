package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.ui.theme.PrismThemeTokens

/**
 * Compact glassmorphic language selector pill with dropdown containing all 6 supported locales
 * and the "Reply in selected language" toggle.
 */
@Composable
fun LanguageSelectorPill(
    selectedLanguage: AppLanguage,
    replyInSelectedLanguage: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleReplyInSelectedLanguage: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = PrismThemeTokens.colors
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(50)

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .shadow(
                    elevation = 8.dp,
                    shape = shape,
                    ambientColor = colors.gold.copy(alpha = 0.28f),
                    spotColor = colors.accentEnd.copy(alpha = 0.24f)
                )
                .clip(shape)
                .background(colors.surfaceGlass)
                .border(1.2.dp, colors.goldBorder.copy(alpha = 0.72f), shape)
                .clickable { expanded = true }
                .semantics {
                    contentDescription = "Language selector, current language ${selectedLanguage.label}"
                }
                .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 7.dp else 9.dp)
                .testTag("language_selector_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Translate,
                contentDescription = null,
                tint = colors.gold,
                modifier = Modifier.size(if (compact) 15.dp else 16.dp)
            )
            Text(
                text = if (compact) selectedLanguage.shortBadge else selectedLanguage.label,
                maxLines = 1,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = colors.goldText,
                modifier = Modifier.size(16.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .widthIn(min = 248.dp)
                .background(colors.surfaceElevated)
                .border(1.dp, colors.goldBorder.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "VOICE & UI LANGUAGE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.goldText,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            AppLanguage.entries.forEach { lang ->
                val isSelected = lang == selectedLanguage
                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = lang.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = if (isSelected) colors.goldText else colors.textPrimary,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                    if (lang.isRtl) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(colors.goldSoft)
                                                .border(0.8.dp, colors.goldBorder.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = "RTL",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = colors.gold,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${lang.nativeLabel} • ${lang.locale}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = colors.textMuted)
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Selected",
                                    tint = colors.gold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelectLanguage(lang)
                    },
                    modifier = Modifier.testTag("language_option_${lang.code}")
                )
            }

            HorizontalDivider(
                color = colors.borderStrong,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleReplyInSelectedLanguage(!replyInSelectedLanguage) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("reply_in_selected_language_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Reply in selected language",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = "AI answers in ${selectedLanguage.label}",
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.textMuted)
                    )
                }
                Spacer(modifier = Modifier.height(1.dp))
                Switch(
                    checked = replyInSelectedLanguage,
                    onCheckedChange = onToggleReplyInSelectedLanguage,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF1A0F03),
                        checkedTrackColor = colors.gold,
                        uncheckedThumbColor = colors.textMuted,
                        uncheckedTrackColor = colors.surface,
                        uncheckedBorderColor = colors.borderStrong
                    ),
                    modifier = Modifier.testTag("reply_in_selected_language_switch")
                )
            }
        }
    }
}
