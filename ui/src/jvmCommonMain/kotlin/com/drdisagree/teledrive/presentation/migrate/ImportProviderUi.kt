package com.drdisagree.teledrive.presentation.migrate

import com.drdisagree.teledrive.domain.model.migration.ImportProvider
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.migrate_export_box_steps
import com.drdisagree.teledrive.resources.migrate_export_dropbox_steps
import com.drdisagree.teledrive.resources.migrate_export_google_drive_steps
import com.drdisagree.teledrive.resources.migrate_export_icloud_steps
import com.drdisagree.teledrive.resources.migrate_export_mega_steps
import com.drdisagree.teledrive.resources.migrate_export_onedrive_steps
import com.drdisagree.teledrive.resources.migrate_export_other_steps
import com.drdisagree.teledrive.resources.migrate_export_pcloud_steps
import com.drdisagree.teledrive.resources.migrate_provider_box
import com.drdisagree.teledrive.resources.migrate_provider_dropbox
import com.drdisagree.teledrive.resources.migrate_provider_google_drive
import com.drdisagree.teledrive.resources.migrate_provider_google_photos
import com.drdisagree.teledrive.resources.migrate_provider_icloud
import com.drdisagree.teledrive.resources.migrate_provider_mega
import com.drdisagree.teledrive.resources.migrate_provider_onedrive
import com.drdisagree.teledrive.resources.migrate_provider_other
import com.drdisagree.teledrive.resources.migrate_provider_pcloud
import org.jetbrains.compose.resources.StringResource

/**
 * Presentation data for one migration provider. No brand logos: a monogram tile
 * in theme colors, so rows stay honest (no implied integration) and follow the
 * app theme. [exportUrl] is the provider's own export/download page, opened in
 * the browser; the import itself only ever reads the ZIP/folder the user picks.
 */
data class ImportProviderUi(
    val provider: ImportProvider,
    val nameRes: StringResource,
    val monogram: String,
    /** Export instructions; null for Google Photos, whose wizard has its own. */
    val exportStepsRes: StringResource?,
    val exportUrl: String?
)

val IMPORT_PROVIDER_UI: List<ImportProviderUi> = listOf(
    ImportProviderUi(
        provider = ImportProvider.GOOGLE_PHOTOS,
        nameRes = Res.string.migrate_provider_google_photos,
        monogram = "GP",
        exportStepsRes = null,
        exportUrl = "https://takeout.google.com"
    ),
    ImportProviderUi(
        provider = ImportProvider.GOOGLE_DRIVE,
        nameRes = Res.string.migrate_provider_google_drive,
        monogram = "GD",
        exportStepsRes = Res.string.migrate_export_google_drive_steps,
        exportUrl = "https://takeout.google.com"
    ),
    ImportProviderUi(
        provider = ImportProvider.DROPBOX,
        nameRes = Res.string.migrate_provider_dropbox,
        monogram = "Db",
        exportStepsRes = Res.string.migrate_export_dropbox_steps,
        exportUrl = "https://www.dropbox.com/home"
    ),
    ImportProviderUi(
        provider = ImportProvider.ONEDRIVE,
        nameRes = Res.string.migrate_provider_onedrive,
        monogram = "OD",
        exportStepsRes = Res.string.migrate_export_onedrive_steps,
        exportUrl = "https://onedrive.live.com"
    ),
    ImportProviderUi(
        provider = ImportProvider.ICLOUD,
        nameRes = Res.string.migrate_provider_icloud,
        monogram = "iC",
        exportStepsRes = Res.string.migrate_export_icloud_steps,
        exportUrl = "https://privacy.apple.com"
    ),
    ImportProviderUi(
        provider = ImportProvider.MEGA,
        nameRes = Res.string.migrate_provider_mega,
        monogram = "M",
        exportStepsRes = Res.string.migrate_export_mega_steps,
        exportUrl = "https://mega.nz"
    ),
    ImportProviderUi(
        provider = ImportProvider.PCLOUD,
        nameRes = Res.string.migrate_provider_pcloud,
        monogram = "pC",
        exportStepsRes = Res.string.migrate_export_pcloud_steps,
        exportUrl = "https://my.pcloud.com"
    ),
    ImportProviderUi(
        provider = ImportProvider.BOX,
        nameRes = Res.string.migrate_provider_box,
        monogram = "B",
        exportStepsRes = Res.string.migrate_export_box_steps,
        exportUrl = "https://app.box.com"
    ),
    ImportProviderUi(
        provider = ImportProvider.OTHER,
        nameRes = Res.string.migrate_provider_other,
        monogram = "ZIP",
        exportStepsRes = Res.string.migrate_export_other_steps,
        exportUrl = null
    )
)

fun ImportProvider.ui(): ImportProviderUi =
    IMPORT_PROVIDER_UI.first { it.provider == this }
