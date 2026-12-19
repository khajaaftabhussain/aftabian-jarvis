package com.example.ui.components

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChatSession
import com.example.data.model.ContactItem
import com.example.data.model.NoteItem
import com.example.data.model.NoteKind
import com.example.data.model.SidebarTab
import com.example.ui.theme.PrismThemeTokens

@Composable
fun SidebarContent(
    activeTab: SidebarTab,
    onTabChange: (SidebarTab) -> Unit,
    sessions: List<ChatSession>,
    activeSessionId: String?,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onNewChat: () -> Unit,
    onSelectSession: (String) -> Unit,
    onRenameSession: (String, String) -> Unit,
    onTogglePin: (ChatSession) -> Unit,
    onDeleteSession: (String) -> Unit,
    notes: List<NoteItem>,
    onCreateNote: (NoteKind, String, String) -> Unit,
    onUpdateNote: (String, NoteKind, String, String) -> Unit,
    onToggleNoteCompleted: (NoteItem) -> Unit,
    onToggleNotePinned: (NoteItem) -> Unit,
    onDeleteNote: (String) -> Unit,
    onClearCompletedTodos: () -> Unit,
    contacts: List<ContactItem>,
    prefillContactName: String?,
    onClearPrefillContact: () -> Unit,
    onAddContact: (String, String, String) -> Unit,
    onUpdateContact: (String, String, String, String) -> Unit,
    onDeleteContact: (String) -> Unit,
    onImportContactsClick: () -> Unit,
    onCallPhone: (String) -> Unit,
    onToast: (String) -> Unit,
    userDisplayName: String? = null,
    userEmail: String? = null,
    onSignOut: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors
    val pinned = remember(sessions) { sessions.filter { it.isPinned } }
    val recent = remember(sessions) { sessions.filterNot { it.isPinned } }

    Column(
        modifier = modifier
            .width(268.dp)
            .fillMaxHeight()
            .background(colors.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Brand Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BrandEmblemMark(size = 30.dp)
            Text(
                text = "Aftabian Jarvis",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }

        // Three-tab workspace switcher: Chats / Notes / Contacts
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceElevated)
                .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            SidebarTab.entries.forEach { tab ->
                val selected = activeTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            if (selected) {
                                Modifier
                                    .background(colors.royalIndigo)
                                    .border(1.dp, colors.goldBorder, RoundedCornerShape(8.dp))
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onTabChange(tab) }
                        .testTag("sidebar_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (selected) colors.gold else colors.textSecondary,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (activeTab) {
            SidebarTab.CHATS -> {
                // + New Chat button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.sendBrush)
                        .border(1.dp, colors.goldBorder, RoundedCornerShape(14.dp))
                        .clickable(onClick = onNewChat)
                        .testTag("new_chat_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "New Chat",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Live Search Input
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search chats",
                        tint = colors.textMuted,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search chats…",
                                style = MaterialTheme.typography.bodyMedium.copy(color = colors.textMuted)
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.accentEnd),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sidebar_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChange("") },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Clear search",
                                tint = colors.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(thickness = 1.dp, color = colors.border)

                // Session list
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (pinned.isNotEmpty()) {
                        item(key = "header_pinned") {
                            SectionLabel("PINNED")
                        }
                        items(pinned, key = { "pin_${it.id}" }) { session ->
                            SessionRow(
                                session = session,
                                isActive = session.id == activeSessionId,
                                onSelect = { onSelectSession(session.id) },
                                onRename = { onRenameSession(session.id, it) },
                                onTogglePin = { onTogglePin(session) },
                                onDelete = { onDeleteSession(session.id) }
                            )
                        }
                        item(key = "spacer_pinned") {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    if (recent.isNotEmpty()) {
                        item(key = "header_recent") {
                            SectionLabel(if (pinned.isNotEmpty()) "RECENT" else "CONVERSATIONS")
                        }
                        items(recent, key = { "rec_${it.id}" }) { session ->
                            SessionRow(
                                session = session,
                                isActive = session.id == activeSessionId,
                                onSelect = { onSelectSession(session.id) },
                                onRename = { onRenameSession(session.id, it) },
                                onTogglePin = { onTogglePin(session) },
                                onDelete = { onDeleteSession(session.id) }
                            )
                        }
                    }

                    if (pinned.isEmpty() && recent.isEmpty()) {
                        item(key = "empty_sessions") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp, horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (searchQuery.isBlank()) {
                                        "No conversations yet.\nStart a new chat above."
                                    } else {
                                        "No chats match \"$searchQuery\""
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textMuted)
                                )
                            }
                        }
                    }
                }
            }

            SidebarTab.NOTES -> {
                NotesTabPanel(
                    notes = notes,
                    onCreateNote = onCreateNote,
                    onUpdateNote = onUpdateNote,
                    onToggleCompleted = onToggleNoteCompleted,
                    onTogglePinned = onToggleNotePinned,
                    onDeleteNote = onDeleteNote,
                    onClearCompleted = onClearCompletedTodos,
                    modifier = Modifier.weight(1f)
                )
            }

            SidebarTab.CONTACTS -> {
                ContactsTabPanel(
                    contacts = contacts,
                    prefillContactName = prefillContactName,
                    onClearPrefill = onClearPrefillContact,
                    onAddContact = onAddContact,
                    onUpdateContact = onUpdateContact,
                    onDeleteContact = onDeleteContact,
                    onImportContactsClick = onImportContactsClick,
                    onCallPhone = onCallPhone,
                    onToast = onToast,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = colors.border)

        // Signed-in account + cloud sync footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (!userDisplayName.isNullOrBlank() || !userEmail.isNullOrBlank()) {
                    Text(
                        text = userDisplayName?.takeIf { it.isNotBlank() } ?: userEmail.orEmpty(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.success)
                    )
                    Text(
                        text = "Synced to cloud",
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.textMuted)
                    )
                }
            }
            if (onSignOut != null) {
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = "Sign out",
                        tint = colors.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(title: String) {
    val colors = PrismThemeTokens.colors
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            color = colors.textMuted,
            fontWeight = FontWeight.SemiBold
        ),
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

@Composable
private fun SessionRow(
    session: ChatSession,
    isActive: Boolean,
    onSelect: () -> Unit,
    onRename: (String) -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = PrismThemeTokens.colors
    var menuExpanded by remember { mutableStateOf(false) }
    var isRenaming by remember { mutableStateOf(false) }
    var renameDraft by remember(session.title) { mutableStateOf(session.title) }

    val rowBg = if (isActive) colors.surfaceElevated else Color.Transparent
    val borderColor = if (isActive) colors.borderStrong else Color.Transparent

    if (isRenaming) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceElevated)
                .border(1.dp, colors.accentStart, RoundedCornerShape(10.dp))
                .padding(start = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = renameDraft,
                onValueChange = { renameDraft = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.accentEnd),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    if (renameDraft.isNotBlank()) onRename(renameDraft)
                    isRenaming = false
                }
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Save name",
                    tint = colors.success,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = {
                    renameDraft = session.title
                    isRenaming = false
                }
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Cancel rename",
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(rowBg)
                .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                .clickable(onClick = onSelect)
                .padding(start = 12.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isActive) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(18.dp)
                        .clip(CircleShape)
                        .background(colors.visualizerBrush)
                )
                Spacer(modifier = Modifier.width(8.dp))
            } else if (session.isPinned) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = "Pinned",
                    tint = colors.gold,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
            }

            Text(
                text = session.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = if (isActive) colors.textPrimary else colors.textSecondary,
                    fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal
                ),
                modifier = Modifier.weight(1f)
            )

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "Chat options",
                        tint = colors.textMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = colors.surfaceElevated
                ) {
                    DropdownMenuItem(
                        text = { Text(if (session.isPinned) "Unpin" else "Pin chat") },
                        leadingIcon = {
                            Icon(
                                imageVector = if (session.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onTogglePin()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            renameDraft = session.title
                            isRenaming = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = colors.error) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = colors.error,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}
