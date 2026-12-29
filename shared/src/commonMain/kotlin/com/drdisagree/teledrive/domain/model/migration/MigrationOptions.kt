package com.drdisagree.teledrive.domain.model.migration

import kotlinx.serialization.Serializable

/**
 * Chosen in the wizard and frozen onto the session, so a migration resumed days later
 * keeps the choices it started with. Defaults are the approved v0.2 defaults.
 */
@Serializable
data class MigrationOptions(
    val albumCopies: Boolean = true,
    val favorites: Boolean = true,
    val descriptionAndGeo: Boolean = true,
    /** Names in a plaintext caption are visible to anyone with channel access. */
    val people: Boolean = false,
    val includeTrash: Boolean = false,
    val wifiOnly: Boolean = false,
    val chargingOnly: Boolean = false,
    val skipVideos: Boolean = false,
    val onlyAfterMs: Long? = null,
    /**
     * [ImportProvider.id] frozen at creation. Defaulted so options JSON written by
     * v0.2 (Google Photos only, no such field) still decodes.
     */
    val providerId: String = ImportProvider.GOOGLE_PHOTOS.id,
    /**
     * Scan diagnostics frozen at start. The report may only call the source
     * safe to delete when nothing media-like was left unrecognized and every
     * picked source was readable; defaults keep old sessions decodable
     * (they predate the check and are not re-judged).
     */
    val scanTotalEntries: Int = 0,
    val scanIgnoredEntries: Int = 0,
    val scanIgnoredMediaEntries: Int = 0,
    val scanIgnoredMediaBytes: Long = 0,
    val scanIgnoredMediaFolders: List<String> = emptyList(),
    val scanUnreadableSources: Int = 0
) {
    val provider: ImportProvider
        get() = ImportProvider.fromId(providerId)

    /** True when the scan recognized everything media-like it was given. */
    val sourceFullyRecognized: Boolean
        get() = scanIgnoredMediaEntries == 0 && scanUnreadableSources == 0
}
