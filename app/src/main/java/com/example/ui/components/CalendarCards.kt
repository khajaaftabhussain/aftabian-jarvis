package com.example.ui.components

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CalendarEvent
import com.example.data.model.CalendarEventCategory
import com.example.data.model.NoteItem
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.luxuryGlassInteractive

/**
 * Color-coded time-blocked event card matching the Aftabian Jarvis Calendar screenshot.
 */
@Composable
fun CalendarEventCard(
    event: CalendarEvent,
    onEdit: () -> Unit,
    onToggleCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors
    val accent = calendarCategoryColor(event.category)
    val cardShape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .luxuryGlassInteractive(
                shape = cardShape,
                baseColor = accent.copy(alpha = if (event.isCompleted) 0.08f else 0.14f),
                baseBorderColor = accent.copy(alpha = if (event.isCompleted) 0.22f else 0.42f),
                hoverBorderColor = colors.gold,
                glowTint = accent,
                onClick = onEdit
            )
            .testTag("calendar_event_card_${event.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(androidx.compose.foundation.layout.IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left color accent strip
            Box(
                modifier = Modifier
                    .width(4.5.dp)
                    .fillMaxHeight()
                    .background(if (event.isCompleted) accent.copy(alpha = 0.4f) else accent)
            )

            // Time range column
            Column(
                modifier = Modifier
                    .width(80.dp)
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = event.startTime,
                    maxLines = 1,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (event.isCompleted) colors.textMuted else colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                )
                if (!event.isTravel && event.endTime.isNotBlank()) {
                    Text(
                        text = event.endTime,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.textMuted,
                            fontSize = 11.sp
                        )
                    )
                }
            }

            // Subtle vertical separator matching screenshot
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .padding(vertical = 10.dp)
                    .background(colors.borderStrong.copy(alpha = 0.6f))
            )

            // Title & metadata column
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (event.isTravel) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.goldSoft)
                            .border(1.dp, colors.goldBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = event.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = colors.goldText,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (event.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Outlined.FlightTakeoff,
                            contentDescription = "Travel",
                            tint = colors.gold,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                } else {
                    Text(
                        text = event.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = if (event.isCompleted) colors.textMuted else colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (event.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        )
                    )

                    if (event.location.isNotBlank() || event.linkLabel.isNotBlank()) {
                        val isDoc = event.linkLabel.isNotBlank() && event.location.isBlank()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isDoc) Icons.Outlined.Description else Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = when {
                                    event.category == CalendarEventCategory.CLIENT -> colors.gold
                                    isDoc -> Color(0xFF93C5FD)
                                    else -> colors.textMuted
                                },
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = event.location.ifBlank { event.linkLabel },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (event.category == CalendarEventCategory.CLIENT) colors.goldText else colors.textMuted
                                )
                            )
                        }
                    }
                }
            }

            // Optional attendee avatar stack for meeting cards, plus completion ring
            if (event.attendeeInitials.isNotEmpty() && !event.isTravel) {
                AttendeeAvatarStack(
                    initials = event.attendeeInitials.take(3),
                    modifier = Modifier.padding(end = 4.dp)
                )
            }

            if (!event.isTravel && event.attendeeInitials.isEmpty()) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clickable(onClick = onToggleCompleted)
                        .testTag("calendar_event_toggle_${event.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (event.isCompleted) accent else Color.Transparent)
                            .border(
                                width = 1.5.dp,
                                color = if (event.isCompleted) accent else colors.textMuted.copy(alpha = 0.6f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (event.isCompleted) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Completed",
                                tint = Color(0xFF120926),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.width(10.dp))
            }
        }
    }
}

@Composable
private fun AttendeeAvatarStack(
    initials: List<String>,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors
    val palette = listOf(
        Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFFA78BFA))),
        Brush.linearGradient(listOf(Color(0xFFE4B56F), Color(0xFFA8762E))),
        Brush.linearGradient(listOf(Color(0xFF2DD4BF), Color(0xFF38BDF8)))
    )
    Box(
        modifier = modifier.width((24 + (initials.size - 1) * 16).dp),
        contentAlignment = Alignment.CenterStart
    ) {
        initials.forEachIndexed { idx, label ->
            Box(
                modifier = Modifier
                    .offset(x = (idx * 16).dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(palette[idx % palette.size])
                    .border(1.5.dp, colors.surface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label.take(2),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    )
                )
            }
        }
    }
}

/**
 * To-Dos & Reminders checklist card synced directly with Notes & Photos (Firestore NoteKind.TODO).
 */
@Composable
fun CalendarTodosCard(
    todos: List<NoteItem>,
    onToggleCompleted: (NoteItem) -> Unit,
    onDeleteTodo: (String) -> Unit,
    onQuickAddClick: () -> Unit,
    onClearCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors
    val completedCount = todos.count { it.isCompleted }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceElevated.copy(alpha = 0.55f))
            .border(1.dp, colors.borderStrong, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "To-Dos & Reminders",
                style = MaterialTheme.typography.titleSmall.copy(
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (completedCount > 0) {
                    Text(
                        text = "Clear ($completedCount)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.textMuted,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onClearCompleted)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.goldSoft)
                        .border(1.dp, colors.goldBorder, RoundedCornerShape(8.dp))
                        .clickable(onClick = onQuickAddClick)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("calendar_todos_quick_add"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Add to-do",
                        tint = colors.goldText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "To-Do",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.goldText,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        if (todos.isEmpty()) {
            Text(
                text = "No to-dos yet. Say \"Remind me to…\" in chat or tap + To-Do — synced with Notes & Photos.",
                style = MaterialTheme.typography.bodySmall.copy(color = colors.textMuted),
                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
            )
        } else {
            todos.forEach { todo ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleCompleted(todo) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (todo.isCompleted) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(colors.gold),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Completed",
                                    tint = Color(0xFF120926),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(19.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .border(1.5.dp, colors.textMuted.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = todo.title,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = if (todo.isCompleted) colors.textMuted else colors.textPrimary,
                                textDecoration = if (todo.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            )
                        )
                        if (todo.body.isNotBlank()) {
                            Text(
                                text = todo.body,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall.copy(color = colors.goldText)
                            )
                        }
                    }

                    IconButton(onClick = { onDeleteTodo(todo.id) }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete to-do",
                            tint = colors.textMuted.copy(alpha = 0.7f),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}
