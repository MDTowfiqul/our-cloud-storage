package com.drdisagree.teledrive.core.migrate

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double? = null
) {
    /** Google writes 0,0 when it has no fix; that is not a place in the Atlantic. */
    val isReal: Boolean
        get() = !(latitude == 0.0 && longitude == 0.0) &&
                latitude in -90.0..90.0 && longitude in -180.0..180.0
}

/** The parts of a Takeout JSON sidecar the migration preserves. */
data class TakeoutSidecar(
    val title: String? = null,
    val description: String? = null,
    val photoTakenMs: Long? = null,
    val creationMs: Long? = null,
    val favorited: Boolean = false,
    val geo: GeoPoint? = null,
    val people: List<String> = emptyList()
)

object TakeoutSidecarParser {

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): TakeoutSidecar? {
        val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull()
            ?: return null
        if (root.containsKey("albumData")) return null
        return TakeoutSidecar(
            title = root.string("title"),
            description = root.string("description")?.takeIf { it.isNotBlank() },
            photoTakenMs = root.timestampMs("photoTakenTime"),
            creationMs = root.timestampMs("creationTime"),
            favorited = root["favorited"]?.jsonPrimitive?.booleanOrNull == true,
            geo = root.geo("geoData") ?: root.geo("geoDataExif"),
            people = root["people"]?.let { element ->
                runCatching {
                    element.jsonArray.mapNotNull { person ->
                        runCatching {
                            person.jsonObject.string("name")?.takeIf { it.isNotBlank() }
                        }.getOrNull()
                    }
                }.getOrNull()
            }.orEmpty()
        )
    }

    /** Album folder metadata.json carries the album's real title. */
    fun albumTitle(text: String): String? {
        val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull()
            ?: return null
        val album = runCatching { root["albumData"]?.jsonObject }.getOrNull() ?: return null
        return album.string("title")?.takeIf { it.isNotBlank() }
    }

    private fun JsonObject.string(key: String): String? =
        this[key]?.let { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull() }

    private fun JsonObject.timestampMs(key: String): Long? {
        val holder = runCatching { this[key]?.jsonObject }.getOrNull() ?: return null
        val seconds = holder["timestamp"]?.let { element ->
            runCatching {
                element.jsonPrimitive.longOrNull
                    ?: element.jsonPrimitive.contentOrNull?.toLongOrNull()
            }.getOrNull()
        } ?: return null
        return seconds.takeIf { it > 0 }?.times(1000L)
    }

    private fun JsonObject.geo(key: String): GeoPoint? {
        val holder = runCatching { this[key]?.jsonObject }.getOrNull() ?: return null
        val latitude = holder.double("latitude") ?: return null
        val longitude = holder.double("longitude") ?: return null
        return GeoPoint(latitude, longitude, holder.double("altitude"))
            .takeIf { it.isReal }
    }

    private fun JsonObject.double(key: String): Double? =
        this[key]?.let { element ->
            runCatching {
                element.jsonPrimitive.doubleOrNull
                    ?: element.jsonPrimitive.contentOrNull?.toDoubleOrNull()
            }.getOrNull()
        }
}
