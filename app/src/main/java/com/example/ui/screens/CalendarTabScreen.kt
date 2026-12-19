package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CalendarDateUtils
import com.example.data.model.CalendarEvent
import com.example.data.model.CalendarViewMode
import com.example.data.model.NoteItem
import com.example.data.model.NoteKind
import com.example.ui.components.CalendarEventCard
import com.example.ui.components.CalendarEventDialog
import com.example.ui.components.CalendarTodosCard
import com.example.ui.components.calendarCategoryColor
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.luxuryGlassInteractive
import com.example.ui.theme.luxuryGlassPanel
import java.util.Calendar

@Composable
fun CalendarTabScreen(
    events: List<CalendarEvent>,
    notes: List<NoteItem>,
    jumpTodaySignal: Int,
    onSaveEvent: (CalendarEvent) -> Unit,
    onToggleEventCompleted: (String) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onCreateTodo: (title: String, timeSlot: String) -> Unit,
    onToggleCompleted: (NoteItem) -> Unit,
    onDeleteNote: (String) -> Unit,
    onClearCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors
    val todayKey = remember { CalendarDateUtils.todayKey() }
    val todayCal = remember { CalendarDateUtils.parseDateKey(todayKey) }

    var displayedYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedDateKey by remember { mutableStateOf(todayKey) }
    var viewMode by remember { mutableStateOf(CalendarViewMode.MONTH) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var dialogOpen by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<CalendarEvent?>(null) }
    var showTodoQuickAdd by remember { mutableStateOf(false) }
    var todoDraft by remember { mutableStateOf("") }

    fun jumpToToday() {
        displayedYear = todayCal.get(Calendar.YEAR)
        displayedMonth = todayCal.get(Calendar.MONTH)
        selectedDateKey = todayKey
    }

    LaunchedEffect(jumpTodaySignal) {
        if (jumpTodaySignal > 0) jumpToToday()
    }

    fun shiftMonth(delta: Int) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayedYear)
            set(Calendar.MONTH, displayedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, delta)
        }
        displayedYear = cal.get(Calendar.YEAR)
        displayedMonth = cal.get(Calendar.MONTH)
    }

    val filteredEvents = remember(events, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) events
        else events.filter { ev ->
            ev.title.contains(q, ignoreCase = true) ||
                ev.location.contains(q, ignoreCase = true) ||
                ev.linkLabel.contains(q, ignoreCase = true) ||
                ev.notes.contains(q, ignoreCase = true)
        }
    }

    val eventsByDate = remember(filteredEvents) {
        filteredEvents.groupBy { it.dateKey }.mapValues { (_, list) ->
            list.sortedBy { CalendarDateUtils.timeSortMinutes(it.startTime) }
        }
    }

    val selectedDayEvents = remember(eventsByDate, selectedDateKey) {
        eventsByDate[selectedDateKey].orEmpty()
    }

    val monthCells = remember(displayedYear, displayedMonth) {
        CalendarDateUtils.buildMonthCells(displayedYear, displayedMonth)
    }

    val weekCells = remember(selectedDateKey) {
        CalendarDateUtils.buildWeekCells(selectedDateKey)
    }

    val todos = remember(notes) {
        notes.filter { it.kind == NoteKind.TODO }
            .sortedWith(
                compareBy<NoteItem> { it.isCompleted }
                    .thenByDescending { it.isPinned }
                    .thenByDescending { it.updatedAt }
            )
    }

    val agendaGroups = remember(filteredEvents) {
        filteredEvents
            .sortedWith(compareBy<CalendarEvent> { it.dateKey }.thenBy { CalendarDateUtils.timeSortMinutes(it.startTime) })
            .groupBy { it.dateKey }
            .toList()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Month/Year header + Segmented view pills
        item("cal_top_controls") {
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = CalendarDateUtils.monthYearLabel(displayedYear, displayedMonth),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp
                        )
                    )
                    IconButton(
                        onClick = { shiftMonth(-1) },
                        modifier = Modifier.testTag("calendar_prev_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Previous month",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { shiftMonth(1) },
                        modifier = Modifier.testTag("calendar_next_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Next month",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Segmented view switcher (Month / Week / Day / Agenda)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surfaceGlass)
                        .border(1.dp, colors.borderStrong, RoundedCornerShape(10.dp))
                        .padding(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CalendarViewMode.entries.forEachIndexed { idx, mode ->
                        val active = viewMode == mode
                        if (idx > 0 && !active && viewMode != CalendarViewMode.entries[idx - 1]) {
                            Text(
                                text = "/",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.textMuted.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.padding(horizontal = 1.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) colors.gold else Color.Transparent)
                                .clickable { viewMode = mode }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("calendar_mode_${mode.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                maxLines = 1,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (active) Color(0xFF120926) else colors.textMuted,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }
                }
            }
        }

        // Toggleable Search bar
        item("cal_search_bar") {
            AnimatedVisibility(visible = searchOpen) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .luxuryGlassPanel(
                            shape = RoundedCornerShape(14.dp),
                            borderColor = colors.goldBorder
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search events, locations, or notes…",
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.textMuted)
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.gold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("calendar_search_input")
                        )
                    }
                    IconButton(onClick = {
                        searchQuery = ""
                        searchOpen = false
                    }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close search",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // View-specific Calendar Grid / Strip
        when (viewMode) {
            CalendarViewMode.MONTH -> {
                item("cal_month_grid") {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Weekday labels
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = d,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.textMuted,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }

                        // Rows of 7 rounded glass date tiles with bottom-right Today & Search overlay
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                monthCells.chunked(7).forEach { week ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        week.forEach { (dateKey, inMonth) ->
                                            val isSelected = dateKey == selectedDateKey
                                            val isToday = dateKey == todayKey
                                            val dayEvents = eventsByDate[dateKey].orEmpty()
                                            val dayNum = CalendarDateUtils.dayNumber(dateKey)

                                            CalendarDayCell(
                                                dayNumber = dayNum,
                                                inCurrentMonth = inMonth,
                                                isSelected = isSelected,
                                                isToday = isToday,
                                                dotColors = dayEvents.take(3).map { calendarCategoryColor(it.category) },
                                                onClick = {
                                                    selectedDateKey = dateKey
                                                    val cal = CalendarDateUtils.parseDateKey(dateKey)
                                                    displayedYear = cal.get(Calendar.YEAR)
                                                    displayedMonth = cal.get(Calendar.MONTH)
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }

                            // Floating Today + Search controls aligned bottom-right of the grid
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(bottom = 2.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.surface.copy(alpha = 0.92f))
                                        .border(1.dp, colors.borderStrong, RoundedCornerShape(8.dp))
                                        .clickable { jumpToToday() }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                        .testTag("calendar_today_button")
                                ) {
                                    Text(
                                        text = "Today",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.textSecondary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (searchOpen) colors.goldSoft else colors.surface.copy(alpha = 0.92f))
                                        .border(1.dp, if (searchOpen) colors.gold else colors.borderStrong, RoundedCornerShape(8.dp))
                                        .clickable { searchOpen = !searchOpen }
                                        .testTag("calendar_search_toggle"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = "Search events",
                                        tint = if (searchOpen) colors.gold else colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            CalendarViewMode.WEEK -> {
                item("cal_week_strip") {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            weekCells.forEach { dateKey ->
                                val isSelected = dateKey == selectedDateKey
                                val isToday = dateKey == todayKey
                                val dayEvents = eventsByDate[dateKey].orEmpty()
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(74.dp)
                                        .luxuryGlassInteractive(
                                            shape = RoundedCornerShape(12.dp),
                                            baseColor = if (isSelected) colors.royalIndigo else colors.surfaceGlass,
                                            baseBorderColor = when {
                                                isSelected -> colors.accentEnd
                                                isToday -> colors.goldBorder
                                                else -> colors.border
                                            },
                                            hoverBorderColor = colors.gold,
                                            glowTint = if (isSelected) colors.accentStart else colors.gold,
                                            onClick = { selectedDateKey = dateKey }
                                        ),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = CalendarDateUtils.shortDayName(dateKey).uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (isSelected) colors.gold else colors.textMuted,
                                            fontSize = 10.sp
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = CalendarDateUtils.dayNumber(dateKey).toString(),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            color = if (isSelected) Color.White else colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        dayEvents.take(3).forEach { ev ->
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(calendarCategoryColor(ev.category))
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.goldText,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { jumpToToday() }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                            IconButton(onClick = { searchOpen = !searchOpen }) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "Search events",
                                    tint = if (searchOpen) colors.gold else colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            CalendarViewMode.DAY -> {
                item("cal_day_banner") {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                            .luxuryGlassPanel(
                                shape = RoundedCornerShape(16.dp),
                                borderColor = colors.accentEnd.copy(alpha = 0.5f)
                            )
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { selectedDateKey = CalendarDateUtils.offsetDateKey(selectedDateKey, -1) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = "Previous day",
                                tint = colors.textPrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = CalendarDateUtils.fullDayLabel(selectedDateKey),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Text(
                                text = "${selectedDayEvents.size} scheduled • ${todos.count { !it.isCompleted }} open to-dos",
                                style = MaterialTheme.typography.labelSmall.copy(color = colors.goldText)
                            )
                        }
                        IconButton(onClick = { selectedDateKey = CalendarDateUtils.offsetDateKey(selectedDateKey, 1) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Next day",
                                tint = colors.textPrimary
                            )
                        }
                    }
                }
            }

            CalendarViewMode.AGENDA -> {
                // Agenda renders grouped sections right below
            }
        }

        // Schedule & Tasks Glass Card (for Month / Week / Day) OR Grouped Agenda
        if (viewMode == CalendarViewMode.AGENDA) {
            item("cal_agenda_header") {
                Row(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Upcoming Agenda",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    AddEventGoldButton(
                        onClick = {
                            editingEvent = null
                            dialogOpen = true
                        }
                    )
                }
            }

            if (agendaGroups.isEmpty()) {
                item("cal_agenda_empty") {
                    CalendarEmptyState(text = "No matching events found. Tap + Add Event to schedule one.")
                }
            } else {
                agendaGroups.forEach { (dateKey, dayList) ->
                    item(key = "agenda_head_$dateKey") {
                        Text(
                            text = CalendarDateUtils.agendaDayLabel(dateKey),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (dateKey == todayKey) colors.goldText else colors.accentEnd,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                        )
                    }
                    items(dayList, key = { "agenda_${it.id}" }) { ev ->
                        CalendarEventCard(
                            event = ev,
                            onEdit = {
                                editingEvent = ev
                                dialogOpen = true
                            },
                            onToggleCompleted = { onToggleEventCompleted(ev.id) },
                            modifier = Modifier.widthIn(max = 720.dp)
                        )
                    }
                }
            }

            item("cal_agenda_todos") {
                CalendarTodosCard(
                    todos = todos,
                    onToggleCompleted = onToggleCompleted,
                    onDeleteTodo = onDeleteNote,
                    onQuickAddClick = { showTodoQuickAdd = !showTodoQuickAdd },
                    onClearCompleted = onClearCompleted,
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }
        } else {
            item("cal_schedule_panel") {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .luxuryGlassPanel(
                            shape = RoundedCornerShape(22.dp),
                            borderColor = colors.borderStrong,
                            backgroundColor = colors.surface.copy(alpha = 0.72f)
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header row: Selected date • Schedule & Tasks + Gold + Add Event button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = CalendarDateUtils.fullDayLabel(selectedDateKey),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Text(
                                text = " • Schedule & Tasks",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = colors.textMuted,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        AddEventGoldButton(
                            onClick = {
                                editingEvent = null
                                dialogOpen = true
                            }
                        )
                    }

                    // Color-coded Event Cards
                    if (selectedDayEvents.isEmpty()) {
                        CalendarEmptyState(
                            text = "No events scheduled for this day. Tap + Add Event to plan it."
                        )
                    } else {
                        selectedDayEvents.forEach { ev ->
                            CalendarEventCard(
                                event = ev,
                                onEdit = {
                                    editingEvent = ev
                                    dialogOpen = true
                                },
                                onToggleCompleted = { onToggleEventCompleted(ev.id) }
                            )
                        }
                    }

                    // Inline quick-add To-Do bar when toggled
                    AnimatedVisibility(visible = showTodoQuickAdd) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceElevated)
                                .border(1.dp, colors.goldBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                if (todoDraft.isEmpty()) {
                                    Text(
                                        text = "Add to-do (syncs with Notes & Photos)…",
                                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textMuted)
                                    )
                                }
                                BasicTextField(
                                    value = todoDraft,
                                    onValueChange = { todoDraft = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                    cursorBrush = SolidColor(colors.gold),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("calendar_todo_quick_input")
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (todoDraft.isNotBlank()) colors.gold else colors.border)
                                    .clickable(enabled = todoDraft.isNotBlank()) {
                                        onCreateTodo(
                                            todoDraft.trim(),
                                            CalendarDateUtils.fullDayLabel(selectedDateKey)
                                        )
                                        todoDraft = ""
                                        showTodoQuickAdd = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = "Add",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (todoDraft.isNotBlank()) Color(0xFF120926) else colors.textMuted,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }

                    // Synced To-Dos & Reminders Checklist Card
                    CalendarTodosCard(
                        todos = todos,
                        onToggleCompleted = onToggleCompleted,
                        onDeleteTodo = onDeleteNote,
                        onQuickAddClick = { showTodoQuickAdd = !showTodoQuickAdd },
                        onClearCompleted = onClearCompleted
                    )
                }
            }
        }
    }

    if (dialogOpen) {
        CalendarEventDialog(
            initialEvent = editingEvent,
            defaultDateKey = selectedDateKey,
            onDismiss = {
                dialogOpen = false
                editingEvent = null
            },
            onSave = { saved ->
                onSaveEvent(saved)
                selectedDateKey = saved.dateKey
                val cal = CalendarDateUtils.parseDateKey(saved.dateKey)
                displayedYear = cal.get(Calendar.YEAR)
                displayedMonth = cal.get(Calendar.MONTH)
                dialogOpen = false
                editingEvent = null
            },
            onDelete = if (editingEvent != null) {
                { id ->
                    onDeleteEvent(id)
                    dialogOpen = false
                    editingEvent = null
                }
            } else null
        )
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    inCurrentMonth: Boolean,
    isSelected: Boolean,
    isToday: Boolean,
    dotColors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors
    val shape = RoundedCornerShape(10.dp)

    val glowModifier = if (isSelected) {
        Modifier.shadow(
            elevation = 14.dp,
            shape = shape,
            ambientColor = colors.accentStart.copy(alpha = 0.65f),
            spotColor = colors.gold.copy(alpha = 0.5f)
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(50.dp)
            .then(glowModifier)
            .clip(shape)
            .background(
                when {
                    isSelected -> colors.royalIndigo.copy(alpha = 0.85f)
                    inCurrentMonth -> colors.surfaceGlass.copy(alpha = 0.72f)
                    else -> colors.surface.copy(alpha = 0.25f)
                }
            )
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = when {
                    isSelected -> colors.accentEnd
                    isToday -> colors.goldBorder
                    inCurrentMonth -> colors.borderStrong.copy(alpha = 0.65f)
                    else -> colors.border.copy(alpha = 0.35f)
                },
                shape = shape
            )
            .clickable(onClick = onClick)
            .testTag("calendar_day_$dayNumber"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = dayNumber.toString(),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = when {
                        isSelected -> Color.White
                        inCurrentMonth -> colors.textPrimary
                        else -> colors.textMuted.copy(alpha = 0.38f)
                    },
                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 15.sp
                )
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(6.dp)
            ) {
                dotColors.forEach { dot ->
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(dot)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddEventGoldButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors
    Row(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.gold)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag("calendar_add_event_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = null,
            tint = Color(0xFF120926),
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "Add Event",
            maxLines = 1,
            style = MaterialTheme.typography.labelMedium.copy(
                color = Color(0xFF120926),
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
private fun CalendarEmptyState(text: String) {
    val colors = PrismThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceElevated.copy(alpha = 0.4f))
            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.CalendarMonth,
            contentDescription = null,
            tint = colors.accentEnd.copy(alpha = 0.7f),
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(color = colors.textMuted)
        )
    }
}
