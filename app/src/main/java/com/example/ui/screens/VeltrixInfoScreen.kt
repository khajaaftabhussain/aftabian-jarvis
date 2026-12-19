package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.PhoneForwarded
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CommandRouter
import com.example.data.model.ContactItem
import com.example.ui.components.BrandEmblemMark
import com.example.ui.components.ContactsTabPanel
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.ToolTeal
import com.example.ui.theme.luxuryGlassInteractive
import com.example.ui.theme.luxuryGlassPanel

@Composable
fun VeltrixInfoScreen(
    contacts: List<ContactItem>,
    prefillContactName: String?,
    onClearPrefill: () -> Unit,
    onAddContact: (String, String, String) -> Unit,
    onUpdateContact: (String, String, String, String) -> Unit,
    onDeleteContact: (String) -> Unit,
    onImportContactsClick: () -> Unit,
    onCallPhone: (String) -> Unit,
    onRequestCallPermission: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors
    val context = LocalContext.current
    val directCallReady = CommandRouter.hasDirectCallPermission(context)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Brand Info Hero Card
        item("veltrix_brand") {
            Column(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxWidth()
                    .luxuryGlassPanel(
                        shape = RoundedCornerShape(24.dp),
                        borderColor = colors.goldBorder
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    BrandEmblemMark(size = 48.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Aftabian Jarvis",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = "First-class multimodal assistant • Android Native Edition",
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.textMuted)
                        )
                    }
                }

                // Direct-Call Bridge status badge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (directCallReady) ToolTeal.copy(alpha = 0.14f) else colors.goldSoft)
                        .border(
                            1.dp,
                            if (directCallReady) ToolTeal.copy(alpha = 0.5f) else colors.goldBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (directCallReady) Icons.Outlined.PhoneForwarded else Icons.Outlined.Call,
                        contentDescription = null,
                        tint = if (directCallReady) ToolTeal else colors.gold,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (directCallReady) {
                                "Android Direct-Call Bridge: Active"
                            } else {
                                "Android Direct-Call Bridge: Dialer Fallback"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = if (directCallReady) {
                                "Voice commands dial immediately via ACTION_CALL."
                            } else {
                                "Grant Phone permission for zero-tap direct calling."
                            },
                            style = MaterialTheme.typography.labelSmall.copy(color = colors.textSecondary)
                        )
                    }
                    if (!directCallReady) {
                        Box(
                            modifier = Modifier
                                .luxuryGlassInteractive(
                                    shape = RoundedCornerShape(10.dp),
                                    baseColor = colors.royalIndigo,
                                    baseBorderColor = colors.goldBorder,
                                    hoverBorderColor = colors.gold,
                                    glowTint = colors.gold,
                                    onClick = onRequestCallPermission
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("veltrix_enable_direct_call_button")
                        ) {
                            Text(
                                text = "Enable",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = "Active",
                            tint = ToolTeal,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Privacy & Storage summary rows
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InfoMiniTile(
                        icon = Icons.Outlined.CloudDone,
                        title = "Cloud Sync",
                        subtitle = "Private per-account Firestore",
                        modifier = Modifier.weight(1f)
                    )
                    InfoMiniTile(
                        icon = Icons.Outlined.Shield,
                        title = "Privacy",
                        subtitle = "Zero-perm Photo Picker & App Check",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Embedded Important Contacts Manager
        item("veltrix_contacts_header") {
            Column(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxWidth()
                    .luxuryGlassPanel(shape = RoundedCornerShape(24.dp))
                    .padding(top = 14.dp, bottom = 8.dp)
            ) {
                Text(
                    text = "IMPORTANT CONTACTS & QUICK DIAL",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.goldText,
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(440.dp)
                ) {
                    ContactsTabPanel(
                        contacts = contacts,
                        prefillContactName = prefillContactName,
                        onClearPrefill = onClearPrefill,
                        onAddContact = onAddContact,
                        onUpdateContact = onUpdateContact,
                        onDeleteContact = onDeleteContact,
                        onImportContactsClick = onImportContactsClick,
                        onCallPhone = onCallPhone,
                        onToast = onToast
                    )
                }
            }
        }

        item("veltrix_spacer") {
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun InfoMiniTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceElevated.copy(alpha = 0.72f))
            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.accentEnd,
            modifier = Modifier.size(18.dp)
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(color = colors.textMuted)
            )
        }
    }
}
