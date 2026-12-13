package com.drdisagree.teledrive.core.migrate

import com.drdisagree.teledrive.domain.model.migration.MigrationOptions
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlin.math.round

/**
 * Google Photos metadata preserved in the caption manifest's extra fields, under one
 * `gp` object so it survives reinstall and other-device sync like the rest of the
 * catalog. The caption budget is 1024 characters, so reduction is deterministic:
 * people go first, then geo precision, then the description is truncated with a
 * marker, then geo, then the description. Every reduction is reported.
 */
object CaptionExtra {

    const val KEY = "gp"
    const val TRUNCATION_MARKER = "…"

    data class Metadata(
        val description: String? = null,
        val geo: GeoPoint? = null,
        val people: List<String> = emptyList()
    ) {
        val isEmpty: Boolean
            get() = description.isNullOrBlank() && geo == null && people.isEmpty()
    }

    fun fromSidecar(sidecar: TakeoutSidecar?, options: MigrationOptions): Metadata {
        if (sidecar == null) return Metadata()
        return Metadata(
            description = sidecar.description?.takeIf { options.descriptionAndGeo },
            geo = sidecar.geo?.takeIf { options.descriptionAndGeo },
            people = if (options.people) sidecar.people else emptyList()
        )
    }

    /** Longest description wins, geo fills a gap, people union. */
    fun merge(existing: Metadata, incoming: Metadata): Metadata = Metadata(
        description = listOfNotNull(existing.description, incoming.description)
            .maxByOrNull { it.length },
        geo = existing.geo ?: incoming.geo,
        people = (existing.people + incoming.people).distinct()
    )

    fun toExtra(metadata: Metadata): Map<String, JsonElement> {
        if (metadata.isEmpty) return emptyMap()
        return mapOf(KEY to encode(metadata, geoDecimals = FULL_GEO_DECIMALS))
    }

    fun toText(metadata: Metadata): String? {
        val extra = toExtra(metadata)
        if (extra.isEmpty()) return null
        return Json.encodeToString(JsonObject.serializer(), JsonObject(extra))
    }

    fun fromExtra(extra: Map<String, JsonElement>): Metadata {
        val gp = runCatching { extra[KEY]?.jsonObject }.getOrNull() ?: return Metadata()
        val geo = runCatching {
            val holder = gp["geo"]?.jsonObject ?: return@runCatching null
            val latitude = holder["lat"]?.jsonPrimitive?.doubleOrNull ?: return@runCatching null
            val longitude = holder["lng"]?.jsonPrimitive?.doubleOrNull ?: return@runCatching null
            GeoPoint(latitude, longitude, holder["alt"]?.jsonPrimitive?.doubleOrNull)
        }.getOrNull()
        return Metadata(
            description = gp["desc"]?.let {
                runCatching { it.jsonPrimitive.contentOrNull }.getOrNull()
            },
            geo = geo,
            people = gp["people"]?.let { element ->
                runCatching {
                    element.jsonArray.mapNotNull {
                        runCatching { it.jsonPrimitive.contentOrNull }.getOrNull()
                    }
                }.getOrNull()
            }.orEmpty()
        )
    }

    fun fromText(text: String?): Metadata {
        if (text.isNullOrBlank()) return Metadata()
        val extra = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull()
            ?: return Metadata()
        return fromExtra(extra)
    }

    /**
     * One reduction step, or null when nothing is left to reduce. [extra] is the whole
     * manifest extra map; keys other than `gp` are only dropped as a last resort,
     * largest first, so a caption can never exceed the limit because of extra fields.
     */
    fun reduce(extra: Map<String, JsonElement>): Map<String, JsonElement>? {
        val metadata = fromExtra(extra)
        if (!metadata.isEmpty) {
            val reduced = when {
                metadata.people.isNotEmpty() -> metadata.copy(people = emptyList())
                metadata.geo != null && geoDecimalsOf(extra) > REDUCED_GEO_DECIMALS ->
                    return extra + (KEY to encode(metadata, REDUCED_GEO_DECIMALS))

                metadata.description != null &&
                        metadata.description.length > MIN_DESCRIPTION_CHARS ->
                    metadata.copy(
                        description = truncate(
                            metadata.description,
                            maxOf(MIN_DESCRIPTION_CHARS, metadata.description.length / 2)
                        )
                    )

                metadata.geo != null -> metadata.copy(geo = null)
                metadata.description != null -> metadata.copy(description = null)
                else -> return extra - KEY
            }
            return if (reduced.isEmpty) {
                extra - KEY
            } else {
                extra + (KEY to encode(reduced, geoDecimalsOf(extra)))
            }
        }
        if (KEY in extra) return extra - KEY
        val largest = extra.maxByOrNull { (_, value) -> value.toString().length }
            ?: return null
        return extra - largest.key
    }

    fun truncate(text: String, maxChars: Int): String {
        if (text.length <= maxChars) return text
        val keep = (maxChars - TRUNCATION_MARKER.length).coerceAtLeast(0)
        return text.take(keep).trimEnd() + TRUNCATION_MARKER
    }

    private fun encode(metadata: Metadata, geoDecimals: Int): JsonObject = buildJsonObject {
        metadata.description?.takeIf { it.isNotBlank() }?.let { put("desc", it) }
        metadata.geo?.let { geo ->
            putJsonObject("geo") {
                put("lat", roundTo(geo.latitude, geoDecimals))
                put("lng", roundTo(geo.longitude, geoDecimals))
                geo.altitude?.let { put("alt", roundTo(it, 1)) }
            }
        }
        if (metadata.people.isNotEmpty()) {
            putJsonArray("people") {
                metadata.people.forEach { add(JsonPrimitive(it)) }
            }
        }
    }

    private fun geoDecimalsOf(extra: Map<String, JsonElement>): Int {
        val latitude = runCatching {
            extra[KEY]?.jsonObject?.get("geo")?.jsonObject?.get("lat")
                ?.jsonPrimitive?.contentOrNull
        }.getOrNull() ?: return FULL_GEO_DECIMALS
        return latitude.substringAfter('.', "").length
    }

    private fun roundTo(value: Double, decimals: Int): Double {
        var factor = 1.0
        repeat(decimals) { factor *= 10.0 }
        return round(value * factor) / factor
    }

    private const val FULL_GEO_DECIMALS = 6
    private const val REDUCED_GEO_DECIMALS = 3
    private const val MIN_DESCRIPTION_CHARS = 80
}
