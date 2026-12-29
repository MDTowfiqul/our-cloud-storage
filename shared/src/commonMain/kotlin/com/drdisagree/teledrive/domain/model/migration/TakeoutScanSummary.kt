package com.drdisagree.teledrive.domain.model.migration

/**
 * What a scan of the picked sources found, before any session exists. Duplicate and
 * already-in-drive figures are estimates from name and size; only hashing during the
 * run proves them, and the wizard labels them as estimates.
 */
data class TakeoutScanSummary(
    val sourceNames: List<String>,
    val photoCount: Int,
    val videoCount: Int,
    val totalBytes: Long,
    val albumNames: List<String>,
    val albumOccurrences: Int,
    val archiveCount: Int,
    val trashCount: Int,
    val earliestTakenMs: Long?,
    val latestTakenMs: Long?,
    val estimatedDuplicates: Int,
    val estimatedAlreadyInDrive: Int,
    val unpairedSidecars: Int,
    val missingSidecars: Int,
    val ignoredEntries: Int,
    val unreadableSources: List<String>,
    val freeBytes: Long,
    val stagingWindowBytes: Long,
    val largestFileBytes: Long,
    /** All entries seen, recognized or not; shown so a zero is never silent. */
    val totalEntries: Int = 0,
    /** Most common top folders inside the sources, for zero diagnosis. */
    val topFolders: List<String> = emptyList(),
    /** Media-like entries not recognized as Google Photos; blocks safe-to-delete. */
    val ignoredMediaEntries: Int = 0,
    val ignoredMediaBytes: Long = 0,
    val ignoredMediaFolders: List<String> = emptyList()
) {
    val mediaCount: Int get() = photoCount + videoCount

    /** One very large video must fit staged once, whatever the window is. */
    val fitsOnDevice: Boolean
        get() = freeBytes >= stagingWindowBytes || freeBytes >= largestFileBytes
}
