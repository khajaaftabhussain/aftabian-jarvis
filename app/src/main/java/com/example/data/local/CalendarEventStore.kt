package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CalendarDateUtils
import com.example.data.model.CalendarEvent
import com.example.data.model.CalendarEventCategory
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.calendarDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "aftabian_jarvis_calendar"
)

class CalendarEventStore(private val context: Context) {

    private fun eventsKey(userId: String) = stringPreferencesKey("events_json_$userId")
    private fun seededKey(userId: String) = booleanPreferencesKey("events_seeded_$userId")

    suspend fun loadOrSeedEvents(userId: String): List<CalendarEvent> {
        val prefs = context.calendarDataStore.data.first()
        val raw = prefs[eventsKey(userId)]
        val alreadySeeded = prefs[seededKey(userId)] ?: false

        if (raw.isNullOrBlank() && !alreadySeeded) {
            val seeded = defaultSeedEvents()
            saveEvents(userId, seeded)
            context.calendarDataStore.edit { it[seededKey(userId)] = true }
            return seeded
        }
        return parseEventsJson(raw.orEmpty())
    }

    suspend fun saveEvents(userId: String, events: List<CalendarEvent>) {
        val json = encodeEventsJson(events)
        context.calendarDataStore.edit { prefs ->
            prefs[eventsKey(userId)] = json
            prefs[seededKey(userId)] = true
        }
    }

    private fun encodeEventsJson(events: List<CalendarEvent>): String {
        val array = JSONArray()
        events.forEach { ev ->
            val obj = JSONObject().apply {
                put("id", ev.id)
                put("title", ev.title)
                put("dateKey", ev.dateKey)
                put("startTime", ev.startTime)
                put("endTime", ev.endTime)
                put("location", ev.location)
                put("linkLabel", ev.linkLabel)
                put("isTravel", ev.isTravel)
                put("category", ev.category.id)
                put("notes", ev.notes)
                put("isCompleted", ev.isCompleted)
                put("createdAt", ev.createdAt)
                put("updatedAt", ev.updatedAt)
                val attendeesArr = JSONArray()
                ev.attendeeInitials.forEach { attendeesArr.put(it) }
                put("attendeeInitials", attendeesArr)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun parseEventsJson(raw: String): List<CalendarEvent> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            val result = ArrayList<CalendarEvent>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
                val title = obj.optString("title").trim()
                if (title.isEmpty()) continue
                val attendeesArr = obj.optJSONArray("attendeeInitials")
                val initials = buildList {
                    if (attendeesArr != null) {
                        for (j in 0 until attendeesArr.length()) {
                            val token = attendeesArr.optString(j).trim()
                            if (token.isNotEmpty()) add(token.take(2).uppercase())
                        }
                    }
                }
                result.add(
                    CalendarEvent(
                        id = id,
                        title = title,
                        dateKey = obj.optString("dateKey", CalendarDateUtils.todayKey()),
                        startTime = obj.optString("startTime", "10:00 AM"),
                        endTime = obj.optString("endTime", "11:00 AM"),
                        location = obj.optString("location", ""),
                        linkLabel = obj.optString("linkLabel", ""),
                        isTravel = obj.optBoolean("isTravel", false),
                        category = CalendarEventCategory.fromId(obj.optString("category")),
                        notes = obj.optString("notes", ""),
                        isCompleted = obj.optBoolean("isCompleted", false),
                        attendeeInitials = initials,
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
            result
        }.getOrDefault(emptyList())
    }

    private fun defaultSeedEvents(): List<CalendarEvent> {
        val today = CalendarDateUtils.todayKey()
        val cal = CalendarDateUtils.parseDateKey(today)
        val year = cal.get(java.util.Calendar.YEAR)
        val month = cal.get(java.util.Calendar.MONTH)
        fun day(d: Int) = CalendarDateUtils.formatDateKey(year, month, d.coerceIn(1, cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)))

        val now = System.currentTimeMillis()
        return listOf(
            CalendarEvent(
                id = "seed_sync_today",
                title = "Team Sync & Presentation Prep",
                dateKey = today,
                startTime = "10:00 AM",
                endTime = "11:30 AM",
                location = "Meeting Room 4",
                category = CalendarEventCategory.MEETING,
                notes = "Align slides and talking points before the client briefing.",
                attendeeInitials = listOf("AK", "SR", "MN"),
                createdAt = now,
                updatedAt = now
            ),
            CalendarEvent(
                id = "seed_lunch_today",
                title = "Lunch with client at Inorbit Mall",
                dateKey = today,
                startTime = "1:00 PM",
                endTime = "2:00 PM",
                location = "Hitec City",
                category = CalendarEventCategory.CLIENT,
                notes = "Discuss project timeline and follow-up milestones.",
                createdAt = now,
                updatedAt = now
            ),
            CalendarEvent(
                id = "seed_pdf_today",
                title = "Review PDF Report (Docs Task)",
                dateKey = today,
                startTime = "3:30 PM",
                endTime = "4:00 PM",
                linkLabel = "Notes link",
                category = CalendarEventCategory.DOCS,
                notes = "Open PDF Expert to summarize the executive section.",
                createdAt = now,
                updatedAt = now
            ),
            CalendarEvent(
                id = "seed_travel_today",
                title = "Travel: Rajiv Gandhi Airport",
                dateKey = today,
                startTime = "6:00 PM",
                endTime = "7:30 PM",
                location = "RGIA Terminal • HYD",
                isTravel = true,
                category = CalendarEventCategory.TRAVEL,
                notes = "Use Maps tab for drive estimate and live Google Maps handoff.",
                createdAt = now,
                updatedAt = now
            ),
            CalendarEvent(
                id = "seed_d14_a",
                title = "Quarterly Planning Kickoff",
                dateKey = day(14),
                startTime = "9:30 AM",
                endTime = "10:30 AM",
                location = "Boardroom B",
                category = CalendarEventCategory.MEETING,
                attendeeInitials = listOf("AK", "JR"),
                createdAt = now,
                updatedAt = now
            ),
            CalendarEvent(
                id = "seed_d14_b",
                title = "Design System Audit",
                dateKey = day(14),
                startTime = "2:00 PM",
                endTime = "3:00 PM",
                linkLabel = "Docs link",
                category = CalendarEventCategory.DOCS,
                createdAt = now,
                updatedAt = now
            ),
            CalendarEvent(
                id = "seed_d14_c",
                title = "Client Demo Prep",
                dateKey = day(14),
                startTime = "4:30 PM",
                endTime = "5:30 PM",
                location = "Virtual",
                category = CalendarEventCategory.CLIENT,
                createdAt = now,
                updatedAt = now
            ),
            CalendarEvent(
                id = "seed_d16_a",
                title = "Roadmap Review",
                dateKey = day(16),
                startTime = "11:00 AM",
                endTime = "12:00 PM",
                location = "Room 2A",
                category = CalendarEventCategory.MEETING,
                createdAt = now,
                updatedAt = now
            ),
            CalendarEvent(
                id = "seed_d16_b",
                title = "Architecture Spec Review",
                dateKey = day(16),
                startTime = "3:00 PM",
                endTime = "4:00 PM",
                linkLabel = "Notes link",
                category = CalendarEventCategory.DOCS,
                createdAt = now,
                updatedAt = now
            ),
            CalendarEvent(
                id = "seed_d17_a",
                title = "Flight Check-In Reminder",
                dateKey = day(17),
                startTime = "8:00 PM",
                endTime = "8:30 PM",
                location = "Online",
                category = CalendarEventCategory.CLIENT,
                createdAt = now,
                updatedAt = now
            ),
            CalendarEvent(
                id = "seed_d18_a",
                title = "Slide Deck Dry Run",
                dateKey = day(18),
                startTime = "10:30 AM",
                endTime = "11:30 AM",
                location = "Meeting Room 4",
                category = CalendarEventCategory.MEETING,
                createdAt = now,
                updatedAt = now
            ),
            CalendarEvent(
                id = "seed_d18_b",
                title = "Approve Budget PDF",
                dateKey = day(18),
                startTime = "4:00 PM",
                endTime = "4:30 PM",
                linkLabel = "PDF Expert",
                category = CalendarEventCategory.DOCS,
                createdAt = now,
                updatedAt = now
            ),
            CalendarEvent(
                id = "seed_d21_a",
                title = "Monday Standup & Slides",
                dateKey = day(21),
                startTime = "9:00 AM",
                endTime = "9:45 AM",
                location = "Room 1",
                category = CalendarEventCategory.CLIENT,
                createdAt = now,
                updatedAt = now
            ),
            CalendarEvent(
                id = "seed_d25_a",
                title = "Year-End Summary Notes",
                dateKey = day(25),
                startTime = "11:00 AM",
                endTime = "12:00 PM",
                linkLabel = "Notes link",
                category = CalendarEventCategory.DOCS,
                createdAt = now,
                updatedAt = now
            ),
            CalendarEvent(
                id = "seed_d28_a",
                title = "2027 Kickoff Prep",
                dateKey = day(28),
                startTime = "2:30 PM",
                endTime = "3:30 PM",
                linkLabel = "Notes link",
                category = CalendarEventCategory.DOCS,
                createdAt = now,
                updatedAt = now
            )
        )
    }
}
