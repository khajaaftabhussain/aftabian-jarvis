package com.example.feature.worldmonitor.data

import android.content.Context
import com.example.feature.worldmonitor.model.CountryEntry
import com.example.feature.worldmonitor.model.LatLon
import com.example.feature.worldmonitor.model.WorldPolygon
import org.json.JSONObject
import kotlin.math.abs

class CountryDirectory(context: Context) {

    val polygons: List<WorldPolygon>
    val countries: List<CountryEntry>
    private val byIso2: Map<String, CountryEntry>
    private val matchTerms: List<Pair<String, CountryEntry>>

    init {
        val raw = runCatching {
            context.assets.open("world_countries_lite.json").bufferedReader().use { it.readText() }
        }.getOrDefault("{}")

        val root = runCatching { JSONObject(raw) }.getOrNull() ?: JSONObject()

        val polyArr = root.optJSONArray("polygons")
        polygons = buildList {
            if (polyArr != null) {
                for (i in 0 until polyArr.length()) {
                    val o = polyArr.optJSONObject(i) ?: continue
                    val ptsArr = o.optJSONArray("pts") ?: continue
                    val pts = buildList {
                        for (j in 0 until ptsArr.length()) {
                            val pair = ptsArr.optJSONArray(j) ?: continue
                            if (pair.length() >= 2) {
                                add(LatLon(pair.getDouble(0), pair.getDouble(1)))
                            }
                        }
                    }
                    if (pts.size >= 3) {
                        add(
                            WorldPolygon(
                                id = o.optString("id"),
                                name = o.optString("name"),
                                iso2 = o.optString("iso2").ifBlank { null },
                                points = pts
                            )
                        )
                    }
                }
            }
        }

        val countryArr = root.optJSONArray("countries")
        countries = buildList {
            if (countryArr != null) {
                for (i in 0 until countryArr.length()) {
                    val o = countryArr.optJSONObject(i) ?: continue
                    val aliasArr = o.optJSONArray("aliases")
                    val aliases = buildList {
                        if (aliasArr != null) {
                            for (j in 0 until aliasArr.length()) {
                                val a = aliasArr.optString(j).trim().lowercase()
                                if (a.isNotEmpty()) add(a)
                            }
                        }
                    }
                    add(
                        CountryEntry(
                            iso2 = o.optString("iso2").uppercase(),
                            name = o.optString("name"),
                            continent = o.optString("continent"),
                            flagEmoji = o.optString("flag"),
                            lat = o.optDouble("lat", 0.0),
                            lon = o.optDouble("lon", 0.0),
                            aliases = aliases
                        )
                    )
                }
            }
        }

        byIso2 = countries.associateBy { it.iso2 }
        matchTerms = countries.flatMap { c ->
            (listOf(c.name.lowercase()) + c.aliases).map { it to c }
        }.sortedByDescending { it.first.length }
    }

    fun findByIso2(iso2: String?): CountryEntry? =
        iso2?.uppercase()?.let { byIso2[it] }

    fun findByNameOrAlias(text: String): CountryEntry? {
        val normalized = " " + text.lowercase().replace(Regex("[^a-z0-9. ]"), " ") + " "
        return matchTerms.firstOrNull { (term, _) ->
            normalized.contains(" $term ")
        }?.second
    }

    fun search(query: String): List<CountryEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return countries
        return countries.filter { c ->
            c.name.lowercase().contains(q) ||
                c.iso2.lowercase() == q ||
                c.continent.lowercase().contains(q) ||
                c.aliases.any { it.contains(q) }
        }
    }

    fun nearestCountry(lat: Double, lon: Double, maxDegDistance: Double = 28.0): CountryEntry? {
        var best: CountryEntry? = null
        var bestDist = Double.MAX_VALUE
        for (c in countries) {
            val dLat = c.lat - lat
            val dLonRaw = abs(c.lon - lon)
            val dLon = if (dLonRaw > 180.0) 360.0 - dLonRaw else dLonRaw
            val dist = dLat * dLat + dLon * dLon
            if (dist < bestDist) {
                bestDist = dist
                best = c
            }
        }
        return if (bestDist <= maxDegDistance * maxDegDistance) best else null
    }
}
