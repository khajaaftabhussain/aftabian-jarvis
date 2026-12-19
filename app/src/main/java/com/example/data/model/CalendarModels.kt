package com.example.data.model

import androidx.compose.runtime.Immutable
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class CalendarViewMode(val label: String) {
    MONTH("Month"),
    WEEK("Week"),
    DAY("Day"),
    AGENDA("Agenda")
}

enum class CalendarEventCategory(
    val id: String,
    val label: String
) {
    MEETING("meeting", "Meeting"),
    CLIENT("client", "Client"),
    DOCS("docs", "Docs"),
    TRAVEL("travel", "Travel"),
    PERSONAL("personal", "Personal"),
    URGENT("urgent", "Urgent");

    companion object {
        fun fromId(raw: String?): CalendarEventCategory =
            entries.firstOrNull { it.id == raw } ?: MEETING
    }
}

@Immutable
data class CalendarEvent(
    val id: String,
    val title: String,
    val dateKey: String, // "yyyy-MM-dd"
    val startTime: String = "10:00 AM",
    val endTime: String = "11:00 AM",
    val location: String = "",
    val linkLabel: String = "",
    val isTravel: Boolean = false,
    val category: CalendarEventCategory = CalendarEventCategory.MEETING,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val attendeeInitials: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

object CalendarDateUtils {
    private fun keyFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private fun monthYearFormat() = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    private fun fullDayHeaderFormat() = SimpleDateFormat("EEEE, MMM d", Locale.getDefault())
    private fun shortDayFormat() = SimpleDateFormat("EEE", Locale.getDefault())
    private fun agendaDayFormat() = SimpleDateFormat("EEE, MMM d", Locale.getDefault())

    fun todayKey(): String = keyFormat().format(Calendar.getInstance().time)

    fun formatDateKey(year: Int, monthZeroBased: Int, dayOfMonth: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return keyFormat().format(cal.time)
    }

    fun parseDateKey(dateKey: String): Calendar {
        val cal = Calendar.getInstance()
        runCatching {
            val parsed = keyFormat().parse(dateKey)
            if (parsed != null) cal.time = parsed
        }
        cal.set(Calendar.HOUR_OF_DAY, 12)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    fun offsetDateKey(dateKey: String, dayOffset: Int): String {
        val cal = parseDateKey(dateKey)
        cal.add(Calendar.DAY_OF_YEAR, dayOffset)
        return keyFormat().format(cal.time)
    }

    fun monthYearLabel(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthYearFormat().format(cal.time)
    }

    fun fullDayLabel(dateKey: String): String = fullDayHeaderFormat().format(parseDateKey(dateKey).time)

    fun shortDayName(dateKey: String): String = shortDayFormat().format(parseDateKey(dateKey).time)

    fun agendaDayLabel(dateKey: String): String {
        val today = todayKey()
        val tomorrow = offsetDateKey(today, 1)
        return when (dateKey) {
            today -> "Today • ${agendaDayFormat().format(parseDateKey(dateKey).time)}"
            tomorrow -> "Tomorrow • ${agendaDayFormat().format(parseDateKey(dateKey).time)}"
            else -> agendaDayFormat().format(parseDateKey(dateKey).time)
        }
    }

    fun dayNumber(dateKey: String): Int = parseDateKey(dateKey).get(Calendar.DAY_OF_MONTH)

    /**
     * Converts "10:00 AM" / "1:30 PM" to minutes since midnight for chronological sorting.
     */
    fun timeSortMinutes(raw: String): Int {
        val cleaned = raw.trim().uppercase(Locale.US)
        val match = Regex("^(\\d{1,2}):(\\d{2})\\s*(AM|PM)?$").find(cleaned) ?: return 24 * 60
        var hour = match.groupValues[1].toIntOrNull() ?: 0
        val min = match.groupValues[2].toIntOrNull() ?: 0
        val amPm = match.groupValues[3]
        if (amPm == "PM" && hour < 12) hour += 12
        if (amPm == "AM" && hour == 12) hour = 0
        return hour * 60 + min
    }

    /**
     * Returns 35 or 42 cells (Sunday..Saturday) covering the full displayed month grid.
     */
    fun buildMonthCells(year: Int, monthZeroBased: Int): List<Pair<String, Boolean>> {
        val firstOfMonth = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val leadingDays = firstOfMonth.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        val daysInMonth = firstOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        val totalCells = if (leadingDays + daysInMonth > 35) 42 else 35

        val cursor = (firstOfMonth.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -leadingDays)
        }
        return (0 until totalCells).map {
            val cellKey = keyFormat().format(cursor.time)
            val inMonth = cursor.get(Calendar.MONTH) == monthZeroBased && cursor.get(Calendar.YEAR) == year
            cursor.add(Calendar.DAY_OF_YEAR, 1)
            cellKey to inMonth
        }
    }

    /**
     * Returns the 7 date keys (Sunday..Saturday) containing the given selected date.
     */
    fun buildWeekCells(selectedDateKey: String): List<String> {
        val cal = parseDateKey(selectedDateKey)
        val dayOfWeekOffset = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        cal.add(Calendar.DAY_OF_YEAR, -dayOfWeekOffset)
        return (0..6).map {
            val key = keyFormat().format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            key
        }
    }
}
