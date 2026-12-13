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
    val onlyAfterMs: Long? = null
)
