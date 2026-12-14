package com.drdisagree.teledrive.domain.model.migration

/**
 * Where a migration's files come from. Google Photos keeps its dedicated Takeout
 * wizard; every other provider is an honest export-then-import: the user exports a
 * ZIP or folder from that provider and the generic archive import brings it in,
 * preserving the folder structure under [rootFolderName]. There is no OAuth or
 * direct account access for any provider.
 */
enum class ImportProvider(
    val id: String,
    /** Drive folder the import lands under. A folder name, so never localized. */
    val rootFolderName: String,
    /** True only for the Google Photos Takeout flow with sidecar metadata. */
    val isTakeout: Boolean = false
) {
    GOOGLE_PHOTOS("google_photos", "Google Photos", isTakeout = true),
    GOOGLE_DRIVE("google_drive", "Google Drive"),
    DROPBOX("dropbox", "Dropbox"),
    ONEDRIVE("onedrive", "OneDrive"),
    ICLOUD("icloud", "iCloud"),
    MEGA("mega", "MEGA"),
    PCLOUD("pcloud", "pCloud"),
    BOX("box", "Box"),
    OTHER("other", "Imported files");

    companion object {
        /** Unknown or missing ids (sessions from before providers existed) are Photos. */
        fun fromId(id: String?): ImportProvider =
            entries.firstOrNull { it.id == id } ?: GOOGLE_PHOTOS
    }
}

/** Values stored in import_sessions.kind. TAKEOUT is the original v0.2 flow. */
object ImportSessionKind {
    const val TAKEOUT = "TAKEOUT"
    const val ARCHIVE = "ARCHIVE"
}
