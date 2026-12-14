package com.drdisagree.teledrive.domain.model.migration

/**
 * What a scan of picked export ZIPs/folders found for a generic provider import,
 * before any session exists. Duplicate and already-in-drive figures are estimates
 * from name and size; only hashing during the run proves them, and the wizard
 * labels them as estimates.
 */
data class ArchiveScanSummary(
    val provider: ImportProvider,
    val sourceNames: List<String>,
    val fileCount: Int,
    /** Distinct folders the files land in, including the provider root folder. */
    val folderCount: Int,
    val totalBytes: Long,
    val estimatedDuplicates: Int,
    val estimatedAlreadyInDrive: Int,
    /** OS junk and unsafe paths that will not be imported. */
    val ignoredEntries: Int,
    /** ZIPs inside the export: imported as files, not unpacked. */
    val nestedArchives: Int,
    val unreadableSources: List<String>,
    val freeBytes: Long,
    val stagingWindowBytes: Long,
    val largestFileBytes: Long
) {
    /** One very large file must fit staged once, whatever the window is. */
    val fitsOnDevice: Boolean
        get() = freeBytes >= stagingWindowBytes || freeBytes >= largestFileBytes
}
