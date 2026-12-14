package com.drdisagree.teledrive.presentation.navigation

import kotlinx.serialization.Serializable

sealed interface Route {

    @Serializable
    data object Onboarding : Route

    @Serializable
    data object Home : Route

    @Serializable
    data class Files(
        val folderId: String? = null,
        val focusFileId: String? = null
    ) : Route

    @Serializable
    data object Gallery : Route

    @Serializable
    data class GalleryAlbum(
        val folderId: String?,
        val title: String,
        val favorites: Boolean = false
    ) : Route

    @Serializable
    /**
     * The fields besides [fileId] reproduce the grid's list, so paging sideways keeps the order the
     * user saw.
     */
    data class Preview(
        val fileId: String,
        val folderId: String? = null,
        val filterByFolder: Boolean = false,
        val nameQuery: String? = null,
        val categories: String? = null,
        val favoritesOnly: Boolean = false,
        val availableOfflineOnly: Boolean = false,
        val hiddenOnly: Boolean = false,
        val archivedOnly: Boolean = false,
        val showHidden: Boolean = false,
        val showArchived: Boolean = false,
        val sortField: String? = null,
        val sortDescending: Boolean = false
    ) : Route

    @Serializable
    data object Transfers : Route

    @Serializable
    data class Search(val category: String? = null, val folderId: String? = null) : Route

    @Serializable
    data object Trash : Route

    @Serializable
    data object Channels : Route

    @Serializable
    data class NoteEditor(
        val fileId: String? = null,
        val folderId: String? = null,
        val title: String? = null,
        val sharedText: String? = null
    ) : Route

    @Serializable
    data class Collection(val type: String) : Route

    @Serializable
    data object Settings : Route

    @Serializable
    data class SettingsSection(val section: String) : Route

    @Serializable
    data object Exclusions : Route

    @Serializable
    data object Proxy : Route

    /** Provider list: Google Photos plus the generic export-then-import providers. */
    @Serializable
    data object MigrateHub : Route

    /** Google Photos Takeout wizard (kept as its own route for existing links). */
    @Serializable
    data object Migrate : Route

    /** Generic provider wizard; [providerId] is an ImportProvider id. */
    @Serializable
    data class MigrateProvider(val providerId: String) : Route

    @Serializable
    data class MigrateReport(val sessionId: String) : Route
}
