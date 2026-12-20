package com.example.core

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.model.ContactItem
import com.example.data.model.MessageActionCard
import com.example.data.model.WeatherEffect
import com.example.data.model.WeatherReport
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class CallMode(val wireValue: String) {
    DIRECT("direct"),
    DIALER("dialer");

    companion object {
        fun fromWire(raw: String?): CallMode =
            entries.firstOrNull { it.wireValue == raw } ?: DIALER
    }
}

data class CallLaunchResult(
    val mode: CallMode,
    val launched: Boolean,
    val cleanedNumber: String
)

sealed interface VoiceChatCommand {
    data class AddTodo(val task: String) : VoiceChatCommand
    data class TakeNote(val text: String) : VoiceChatCommand
    data class CallContact(val targetName: String) : VoiceChatCommand
    data class WhatsAppDraft(val targetName: String, val messageText: String) : VoiceChatCommand
    data class Directions(val origin: String, val destination: String) : VoiceChatCommand
    data class WeatherQuery(val city: String, val useCurrentLocation: Boolean = false) : VoiceChatCommand
}

object CommandRouter {
    private val todoPatterns = listOf(
        Regex("^\\s*(?:add\\s+(?:a\\s+)?to-?do|create\\s+(?:a\\s+)?to-?do)\\s*[:\\-]\\s*(.+)$", RegexOption.IGNORE_CASE),
        Regex("^\\s*remind\\s+me\\s+to\\s+(.+)$", RegexOption.IGNORE_CASE)
    )
    private val notePatterns = listOf(
        Regex("^\\s*(?:take\\s+a\\s+note|save\\s+note|new\\s+note|note)\\s*[:\\-]\\s*(.+)$", RegexOption.IGNORE_CASE)
    )
    private val callPatterns = listOf(
        Regex("^\\s*(?:call|dial|ring|phone)\\s+(.+?)\\s*[.!?]*$", RegexOption.IGNORE_CASE)
    )

    private val whatsAppDraftPattern = Regex(
        "^(?:message|whatsapp|text)\\s+(.+?)\\s+(?:that\\s+)?(.+)$",
        RegexOption.IGNORE_CASE
    )
    private val directionsFromToPattern = Regex(
        "^\\s*(?:get\\s+)?(?:directions|route|navigate|how\\s+to\\s+get)\\s+from\\s+(.+?)\\s+to\\s+(.+?)\\s*[.!?]*$",
        RegexOption.IGNORE_CASE
    )
    private val directionsToOnlyPattern = Regex(
        "^\\s*(?:get\\s+)?(?:directions|route|navigate)\\s+to\\s+(.+?)\\s*[.!?]*$",
        RegexOption.IGNORE_CASE
    )
    private val weatherCurrentPattern = Regex(
        "^\\s*(?:what(?:'s|\\s+is)\\s+the\\s+)?(?:current\\s+)?(?:weather|forecast)(?:\\s+(?:here|now|today|near\\s+me|at\\s+my\\s+location))?\\s*[.!?]*$",
        RegexOption.IGNORE_CASE
    )
    private val weatherInPattern = Regex(
        "^\\s*(?:what(?:'s|\\s+is)\\s+the\\s+|show\\s+(?:me\\s+)?(?:the\\s+)?|check\\s+(?:the\\s+)?|get\\s+(?:the\\s+)?)?(?:weather|forecast|temperature)(?:\\s+report)?\\s+(?:in|for|at|of)\\s+(.+?)\\s*[.!?]*$",
        RegexOption.IGNORE_CASE
    )
    private val weatherCitySuffixPattern = Regex(
        "^\\s*(.+?)\\s+(?:weather|forecast)(?:\\s+report|\\s+today|\\s+now)?\\s*[.!?]*$",
        RegexOption.IGNORE_CASE
    )

    fun parseCommand(raw: String): VoiceChatCommand? {
        val text = raw.trim()
        if (text.isEmpty()) return null

        weatherInPattern.matchEntire(text)?.let { match ->
            val city = match.groupValues[1]
                .replace(Regex("\\s+(?:today|now|right\\s+now|please)$", RegexOption.IGNORE_CASE), "")
                .trim()
            if (city.isNotEmpty() && city.length <= 60) {
                if (city.equals("here", true) || city.equals("my location", true) || city.equals("current location", true)) {
                    return VoiceChatCommand.WeatherQuery(city = "", useCurrentLocation = true)
                }
                return VoiceChatCommand.WeatherQuery(city = city)
            }
        }
        weatherCurrentPattern.matchEntire(text)?.let {
            return VoiceChatCommand.WeatherQuery(city = "", useCurrentLocation = true)
        }
        weatherCitySuffixPattern.matchEntire(text)?.let { match ->
            val city = match.groupValues[1]
                .replace(Regex("^(?:the|today'?s|current|live|show|check|get)\\s+", RegexOption.IGNORE_CASE), "")
                .trim()
            if (city.isNotEmpty() && city.length <= 60 && city.split(Regex("\\s+")).size <= 5) {
                return VoiceChatCommand.WeatherQuery(city = city)
            }
        }

        directionsFromToPattern.matchEntire(text)?.let { match ->
            val from = match.groupValues[1].trim()
            val to = match.groupValues[2].trim()
            if (from.isNotEmpty() && to.isNotEmpty()) {
                return VoiceChatCommand.Directions(origin = from, destination = to)
            }
        }
        directionsToOnlyPattern.matchEntire(text)?.let { match ->
            val to = match.groupValues[1].trim()
            if (to.isNotEmpty() && to.length <= 80) {
                return VoiceChatCommand.Directions(origin = "", destination = to)
            }
        }
        for (pattern in todoPatterns) {
            val match = pattern.matchEntire(text)
            if (match != null) {
                val task = match.groupValues[1].trim()
                if (task.isNotEmpty()) return VoiceChatCommand.AddTodo(task)
            }
        }
        for (pattern in notePatterns) {
            val match = pattern.matchEntire(text)
            if (match != null) {
                val body = match.groupValues[1].trim()
                if (body.isNotEmpty()) return VoiceChatCommand.TakeNote(body)
            }
        }
        for (pattern in callPatterns) {
            val match = pattern.matchEntire(text)
            if (match != null) {
                val name = match.groupValues[1]
                    .replace(Regex("^(?:my|the)\\s+", RegexOption.IGNORE_CASE), "")
                    .trim()
                if (name.isNotEmpty() && name.length <= 50 && name.split(Regex("\\s+")).size <= 4) {
                    return VoiceChatCommand.CallContact(name)
                }
            }
        }
        whatsAppDraftPattern.matchEntire(text)?.let { match ->
            val targetName = match.groupValues[1].trim()
            val messageText = match.groupValues[2].trim()
            if (targetName.isNotEmpty() && messageText.isNotEmpty()) {
                return VoiceChatCommand.WhatsAppDraft(targetName = targetName, messageText = messageText)
            }
        }
        return null
    }

    /**
     * Resolves a WhatsApp draft target name & body against saved contacts, preferring an exact
     * multi-word name/nickname prefix if the user said e.g. "message John Doe I am late".
     */
    fun resolveWhatsAppMatches(
        rawTargetName: String,
        rawMessageText: String,
        contacts: List<ContactItem>
    ): Triple<String, String, List<ContactItem>> {
        val directMatches = matchContacts(rawTargetName, contacts)
        if (directMatches.isNotEmpty()) {
            return Triple(rawTargetName, rawMessageText, directMatches)
        }
        val combined = "$rawTargetName $rawMessageText".trim()
        val bestMultiWord = contacts
            .flatMap { c ->
                listOfNotNull(
                    c.name.trim().takeIf { it.contains(' ') }?.let { it to c },
                    c.nickname.trim().takeIf { it.contains(' ') }?.let { it to c }
                )
            }
            .sortedByDescending { it.first.length }
            .firstOrNull { (label, _) ->
                combined.startsWith("$label ", ignoreCase = true)
            }
        if (bestMultiWord != null) {
            val matchedName = bestMultiWord.first
            val remainder = combined.substring(matchedName.length).trim()
                .replace(Regex("^that\\s+", RegexOption.IGNORE_CASE), "")
                .trim()
            if (remainder.isNotEmpty()) {
                return Triple(matchedName, remainder, matchContacts(matchedName, contacts))
            }
        }
        return Triple(rawTargetName, rawMessageText, emptyList())
    }

    fun matchContacts(query: String, contacts: List<ContactItem>): List<ContactItem> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()

        // Prefer exact match on name or nickname first
        val exact = contacts.filter {
            it.name.trim().lowercase() == q || it.nickname.trim().lowercase() == q
        }
        if (exact.isNotEmpty()) return exact

        return contacts.filter {
            it.name.lowercase().contains(q) ||
                (it.nickname.isNotBlank() && it.nickname.lowercase().contains(q))
        }
    }

    fun cleanDigits(rawPhone: String): String = rawPhone.filter { it.isDigit() }

    /**
     * Strips spaces, dashes, and non-digit characters while preserving a leading '+' if present.
     */
    fun cleanDialNumber(rawPhone: String): String {
        val trimmed = rawPhone.trim()
        val hasLeadingPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        return if (hasLeadingPlus && digits.isNotEmpty()) "+$digits" else digits
    }

    fun hasDirectCallPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

    /**
     * Places a zero-tap direct call via Intent.ACTION_CALL when CALL_PHONE permission is granted,
     * falling back gracefully to Intent.ACTION_DIAL (tel: link) otherwise.
     */
    fun initiateCall(context: Context, rawPhone: String): CallLaunchResult {
        val cleaned = cleanDialNumber(rawPhone)
        val digitsOnly = cleanDigits(cleaned)
        if (digitsOnly.length < 3) {
            return CallLaunchResult(mode = CallMode.DIALER, launched = false, cleanedNumber = cleaned)
        }

        if (hasDirectCallPermission(context)) {
            val directOk = runCatching {
                val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$cleaned")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }.isSuccess
            if (directOk) {
                return CallLaunchResult(mode = CallMode.DIRECT, launched = true, cleanedNumber = cleaned)
            }
        }

        val dialerOk = runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
        return CallLaunchResult(mode = CallMode.DIALER, launched = dialerOk, cleanedNumber = cleaned)
    }

    fun whatsAppUrl(rawPhone: String, text: String? = null): String {
        val digits = cleanDigits(rawPhone)
        val waNumber = if (digits.length == 10) "91$digits" else digits
        val cleanText = text?.trim().orEmpty()
        val query = if (cleanText.isNotEmpty()) "?text=${Uri.encode(cleanText)}" else ""
        return "https://wa.me/$waNumber$query"
    }

    fun launchDialer(context: Context, rawPhone: String): Boolean =
        initiateCall(context, rawPhone).launched

    fun launchWhatsApp(context: Context, rawPhone: String, text: String? = null): Boolean {
        val digits = cleanDigits(rawPhone)
        if (digits.length < 3) return false
        val uri = Uri.parse(whatsAppUrl(digits, text))
        val targetedOk = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage("com.whatsapp")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
        if (targetedOk) return true
        return runCatching {
            val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
        }.isSuccess
    }

    /**
     * Shares a recorded voice note (.m4a / audio/mp4) directly to WhatsApp using FileProvider,
     * falling back cleanly to the Android system share sheet if WhatsApp is unavailable.
     */
    fun shareAudioToWhatsApp(
        context: Context,
        audioFile: File,
        mimeType: String = "audio/mp4"
    ): Boolean {
        if (!audioFile.exists() || audioFile.length() == 0L) return false
        val uri = runCatching {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                audioFile
            )
        }.getOrNull() ?: return false

        val directIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            setPackage("com.whatsapp")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val directOk = runCatching {
            context.startActivity(directIntent)
        }.isSuccess
        if (directOk) return true

        return runCatching {
            val chooser = Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                },
                "Share voice note"
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        }.isSuccess
    }

    fun parseImportedContacts(fileName: String, content: String): List<Triple<String, String, String>> {
        val isVcf = fileName.lowercase().endsWith(".vcf") || content.contains("BEGIN:VCARD", ignoreCase = true)
        return if (isVcf) parseVcf(content) else parseCsv(content)
    }

    private fun parseVcf(content: String): List<Triple<String, String, String>> {
        val results = mutableListOf<Triple<String, String, String>>()
        val cards = content.split(Regex("END:VCARD", RegexOption.IGNORE_CASE))
        for (card in cards) {
            var name = ""
            var nickname = ""
            var phone = ""
            card.lineSequence().forEach { line ->
                val trimmed = line.trim()
                when {
                    trimmed.startsWith("FN:", ignoreCase = true) || trimmed.startsWith("FN;", ignoreCase = true) -> {
                        name = trimmed.substringAfter(":").trim()
                    }
                    trimmed.startsWith("NICKNAME:", ignoreCase = true) -> {
                        nickname = trimmed.substringAfter(":").trim()
                    }
                    trimmed.startsWith("TEL", ignoreCase = true) && phone.isEmpty() -> {
                        phone = cleanDigits(trimmed.substringAfter(":"))
                    }
                }
            }
            if (name.isNotBlank() && phone.length >= 3) {
                results.add(Triple(name.take(80), nickname.take(40), phone.take(20)))
            }
        }
        return results
    }

    private fun parseCsv(content: String): List<Triple<String, String, String>> {
        val results = mutableListOf<Triple<String, String, String>>()
        content.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEachIndexed { idx, line ->
                val parts = line.split(",").map { it.trim().trim('"') }
                if (idx == 0 && parts.firstOrNull()?.lowercase()?.contains("name") == true) return@forEachIndexed
                when {
                    parts.size >= 3 -> {
                        val digits = cleanDigits(parts[2])
                        if (parts[0].isNotBlank() && digits.length >= 3) {
                            results.add(Triple(parts[0].take(80), parts[1].take(40), digits.take(20)))
                        }
                    }
                    parts.size == 2 -> {
                        val digits = cleanDigits(parts[1])
                        if (parts[0].isNotBlank() && digits.length >= 3) {
                            results.add(Triple(parts[0].take(80), "", digits.take(20)))
                        }
                    }
                }
            }
        return results
    }
}

object ActionCardCodec {
    fun encode(card: MessageActionCard?): String? {
        if (card == null) return null
        return when (card) {
            is MessageActionCard.CallingCard -> JSONObject().apply {
                put("type", "calling_card")
                put("name", card.name)
                put("nickname", card.nickname)
                put("phone", card.phone)
                put("callMode", card.callMode)
            }.toString()
            is MessageActionCard.ContactChoices -> JSONObject().apply {
                put("type", "contact_choices")
                put("query", card.query)
                val arr = JSONArray()
                card.matches.forEach {
                    arr.put(JSONObject().apply {
                        put("id", it.id)
                        put("name", it.name)
                        put("nickname", it.nickname)
                        put("phone", it.phone)
                    })
                }
                put("matches", arr)
            }.toString()
            is MessageActionCard.SaveContactPrompt -> JSONObject().apply {
                put("type", "save_contact")
                put("suggestedName", card.suggestedName)
            }.toString()
            is MessageActionCard.WhatsAppDraftCard -> JSONObject().apply {
                put("type", "whatsapp_draft")
                put("name", card.name)
                put("nickname", card.nickname)
                put("phone", card.phone)
                put("messageText", card.messageText)
            }.toString()
            is MessageActionCard.WhatsAppContactChoices -> JSONObject().apply {
                put("type", "whatsapp_choices")
                put("query", card.query)
                put("messageText", card.messageText)
                val arr = JSONArray()
                card.matches.forEach {
                    arr.put(JSONObject().apply {
                        put("id", it.id)
                        put("name", it.name)
                        put("nickname", it.nickname)
                        put("phone", it.phone)
                    })
                }
                put("matches", arr)
            }.toString()
            is MessageActionCard.WeatherCard -> JSONObject().apply {
                val r = card.report
                put("type", "weather_card")
                put("city", r.city)
                put("region", r.region)
                put("country", r.country)
                put("temperatureC", r.temperatureC)
                put("feelsLikeC", r.feelsLikeC)
                put("humidityPercent", r.humidityPercent)
                put("windKmh", r.windKmh)
                put("weatherCode", r.weatherCode)
                put("conditionLabel", r.conditionLabel)
                put("isDay", r.isDay)
                put("localTimeIso", r.localTimeIso)
                put("effect", r.effect.id)
                put("fetchedAt", r.fetchedAt)
            }.toString()
        }
    }

    fun decode(raw: String?): MessageActionCard? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            when (obj.optString("type")) {
                "calling_card" -> MessageActionCard.CallingCard(
                    name = obj.optString("name"),
                    nickname = obj.optString("nickname"),
                    phone = obj.optString("phone"),
                    callMode = obj.optString("callMode", CallMode.DIALER.wireValue)
                        .ifBlank { CallMode.DIALER.wireValue }
                )
                "contact_choices" -> {
                    val arr = obj.optJSONArray("matches") ?: JSONArray()
                    val choices = buildList {
                        for (i in 0 until arr.length()) {
                            val item = arr.getJSONObject(i)
                            add(
                                com.example.data.model.ContactChoice(
                                    id = item.optString("id"),
                                    name = item.optString("name"),
                                    nickname = item.optString("nickname"),
                                    phone = item.optString("phone")
                                )
                            )
                        }
                    }
                    MessageActionCard.ContactChoices(
                        query = obj.optString("query"),
                        matches = choices
                    )
                }
                "save_contact" -> MessageActionCard.SaveContactPrompt(
                    suggestedName = obj.optString("suggestedName")
                )
                "whatsapp_draft" -> MessageActionCard.WhatsAppDraftCard(
                    name = obj.optString("name"),
                    nickname = obj.optString("nickname"),
                    phone = obj.optString("phone"),
                    messageText = obj.optString("messageText")
                )
                "whatsapp_choices" -> {
                    val arr = obj.optJSONArray("matches") ?: JSONArray()
                    val choices = buildList {
                        for (i in 0 until arr.length()) {
                            val item = arr.getJSONObject(i)
                            add(
                                com.example.data.model.ContactChoice(
                                    id = item.optString("id"),
                                    name = item.optString("name"),
                                    nickname = item.optString("nickname"),
                                    phone = item.optString("phone")
                                )
                            )
                        }
                    }
                    MessageActionCard.WhatsAppContactChoices(
                        query = obj.optString("query"),
                        messageText = obj.optString("messageText"),
                        matches = choices
                    )
                }
                "weather_card" -> MessageActionCard.WeatherCard(
                    report = WeatherReport(
                        city = obj.optString("city", "Weather"),
                        region = obj.optString("region"),
                        country = obj.optString("country"),
                        temperatureC = obj.optDouble("temperatureC", 0.0),
                        feelsLikeC = obj.optDouble("feelsLikeC", 0.0),
                        humidityPercent = obj.optInt("humidityPercent", 0),
                        windKmh = obj.optDouble("windKmh", 0.0),
                        weatherCode = obj.optInt("weatherCode", 0),
                        conditionLabel = obj.optString("conditionLabel", "Clear"),
                        isDay = obj.optBoolean("isDay", true),
                        localTimeIso = obj.optString("localTimeIso"),
                        effect = WeatherEffect.fromId(obj.optString("effect")),
                        fetchedAt = obj.optLong("fetchedAt", System.currentTimeMillis())
                    )
                )
                else -> null
            }
        }.getOrNull()
    }
}
