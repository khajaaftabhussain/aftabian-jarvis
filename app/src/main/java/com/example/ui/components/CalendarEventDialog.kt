package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CalendarDateUtils
import com.example.data.model.CalendarEvent
import com.example.data.model.CalendarEventCategory
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.StatusError
import com.example.ui.theme.ToolAmber
import com.example.ui.theme.ToolRose
import com.example.ui.theme.ToolTeal
import com.example.ui.theme.luxuryGlassPanel
import java.util.UUID

@Composable
fun calendarCategoryColor(category: CalendarEventCategory): Color {
    val colors = PrismThemeTokens.colors
    return when (category) {
        CalendarEventCategory.MEETING -> colors.accentStart
        CalendarEventCategory.CLIENT -> colors.gold
        CalendarEventCategory.DOCS -> Color(0xFF38BDF8)
        CalendarEventCategory.TRAVEL -> ToolAmber
        CalendarEventCategory.PERSONAL -> ToolTeal
        CalendarEventCategory.URGENT -> ToolRose
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarEventDialog(
    initialEvent: CalendarEvent?,
    defaultDateKey: String,
    onDismiss: () -> Unit,
    onSave: (CalendarEvent) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val colors = PrismThemeTokens.colors
    var title by remember(initialEvent) { mutableStateOf(initialEvent?.title.orEmpty()) }
    var dateKey by remember(initialEvent, defaultDateKey) {
        mutableStateOf(initialEvent?.dateKey ?: defaultDateKey)
    }
    var startTime by remember(initialEvent) { mutableStateOf(initialEvent?.startTime ?: "10:00 AM") }
    var endTime by remember(initialEvent) { mutableStateOf(initialEvent?.endTime ?: "11:00 AM") }
    var location by remember(initialEvent) { mutableStateOf(initialEvent?.location.orEmpty()) }
    var linkLabel by remember(initialEvent) { mutableStateOf(initialEvent?.linkLabel.orEmpty()) }
    var notes by remember(initialEvent) { mutableStateOf(initialEvent?.notes.orEmpty()) }
    var category by remember(initialEvent) {
        mutableStateOf(initialEvent?.category ?: CalendarEventCategory.MEETING)
    }
    var isTravel by remember(initialEvent) { mutableStateOf(initialEvent?.isTravel ?: false) }

    val quickStartTimes = remember {
        listOf("9:00 AM", "10:00 AM", "1:00 PM", "3:30 PM", "6:00 PM")
    }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.gold,
        unfocusedBorderColor = colors.borderStrong,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedLabelColor = colors.goldText,
        unfocusedLabelColor = colors.textMuted,
        cursorColor = colors.gold
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .luxuryGlassPanel(
                    shape = RoundedCornerShape(24.dp),
                    borderColor = colors.goldBorder,
                    backgroundColor = colors.surface.copy(alpha = 0.96f)
                )
                .padding(18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = if (initialEvent == null) "NEW EVENT" else "EDIT EVENT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.goldText,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = CalendarDateUtils.fullDayLabel(dateKey),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("calendar_dialog_close")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close event dialog",
                        tint = colors.textMuted
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Event title") },
                placeholder = { Text("Team sync, flight, client call…") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calendar_event_title_input")
            )

            // Quick date shift row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Date: $dateKey",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.textSecondary,
                        fontWeight = FontWeight.Medium
                    )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { dateKey = CalendarDateUtils.offsetDateKey(dateKey, -1) }) {
                        Text("Prev Day", color = colors.accentEnd)
                    }
                    TextButton(onClick = { dateKey = CalendarDateUtils.todayKey() }) {
                        Text("Today", color = colors.goldText)
                    }
                    TextButton(onClick = { dateKey = CalendarDateUtils.offsetDateKey(dateKey, 1) }) {
                        Text("Next Day", color = colors.accentEnd)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = startTime,
                    onValueChange = { startTime = it },
                    label = { Text("Start") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = endTime,
                    onValueChange = { endTime = it },
                    label = { Text("End") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickStartTimes.forEach { preset ->
                    val selected = startTime.equals(preset, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) colors.goldSoft else colors.surfaceElevated)
                            .border(1.dp, if (selected) colors.gold else colors.border, RoundedCornerShape(50))
                            .clickable { startTime = preset }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = preset,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (selected) colors.goldText else colors.textSecondary
                            )
                        )
                    }
                }
            }

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Location (optional)") },
                placeholder = { Text("Meeting Room 4, Hitec City…") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = linkLabel,
                onValueChange = { linkLabel = it },
                label = { Text("Doc / Notes link label (optional)") },
                placeholder = { Text("Notes link, PDF Expert…") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Category color",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = colors.textSecondary,
                    fontWeight = FontWeight.Medium
                )
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalendarEventCategory.entries.forEach { cat ->
                    val catColor = calendarCategoryColor(cat)
                    val selected = category == cat
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) catColor.copy(alpha = 0.22f) else colors.surfaceElevated)
                            .border(1.dp, if (selected) catColor else colors.border, RoundedCornerShape(50))
                            .clickable {
                                category = cat
                                if (cat == CalendarEventCategory.TRAVEL) isTravel = true
                            }
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(catColor)
                        )
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (selected) colors.textPrimary else colors.textSecondary,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FlightTakeoff,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Highlight as travel / flight badge",
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                    )
                }
                Switch(
                    checked = isTravel,
                    onCheckedChange = { isTravel = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.background,
                        checkedTrackColor = colors.gold
                    )
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                maxLines = 3,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = colors.border)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (initialEvent != null && onDelete != null) {
                    TextButton(
                        onClick = { onDelete(initialEvent.id) },
                        modifier = Modifier.testTag("calendar_event_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete event",
                            tint = StatusError,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete", color = StatusError)
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = colors.textMuted)
                    }
                    Button(
                        onClick = {
                            val cleanTitle = title.trim()
                            if (cleanTitle.isNotEmpty()) {
                                val now = System.currentTimeMillis()
                                val updated = CalendarEvent(
                                    id = initialEvent?.id ?: UUID.randomUUID().toString(),
                                    title = cleanTitle,
                                    dateKey = dateKey,
                                    startTime = startTime.trim().ifBlank { "10:00 AM" },
                                    endTime = endTime.trim().ifBlank { "11:00 AM" },
                                    location = location.trim(),
                                    linkLabel = linkLabel.trim(),
                                    isTravel = isTravel,
                                    category = category,
                                    notes = notes.trim(),
                                    isCompleted = initialEvent?.isCompleted ?: false,
                                    attendeeInitials = initialEvent?.attendeeInitials ?: emptyList(),
                                    createdAt = initialEvent?.createdAt ?: now,
                                    updatedAt = now
                                )
                                onSave(updated)
                            }
                        },
                        enabled = title.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.gold,
                            contentColor = Color(0xFF120926)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("calendar_event_save_button")
                    ) {
                        Text(
                            text = if (initialEvent == null) "Save Event" else "Update",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
