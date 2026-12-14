package com.drdisagree.teledrive.domain.model.migration

data class MigrationSession(
    val id: String,
    val status: ImportSessionStatus,
    val chatId: Long?,
    val options: MigrationOptions,
    val totalItems: Int,
    val totalBytes: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val completedAt: Long?,
    val dismissed: Boolean,
    val lastError: String? = null
) {
    val provider: ImportProvider
        get() = options.provider
}

/** Live counts by item state; the progress and report screens read only this. */
data class MigrationCounts(
    val planned: Int = 0,
    val staged: Int = 0,
    val queued: Int = 0,
    val uploaded: Int = 0,
    val duplicates: Int = 0,
    val awaitingCopy: Int = 0,
    val copied: Int = 0,
    val failed: Int = 0,
    val skipped: Int = 0,
    val uploadedBytes: Long = 0,
    val duplicateBytes: Long = 0,
    val totalBytes: Long = 0,
    val warnings: Int = 0,
    val truncatedMetadata: Int = 0,
    val revivedFromTrash: Int = 0
) {
    val total: Int
        get() = planned + staged + queued + uploaded + duplicates +
                awaitingCopy + copied + failed + skipped

    val settled: Int
        get() = uploaded + duplicates + copied + failed + skipped

    val remaining: Int
        get() = total - settled

    /** Settled share for the progress bar; duplicates count as done, they need no upload. */
    val fraction: Float
        get() = if (total == 0) 1f else settled.toFloat() / total.toFloat()

    /**
     * The report may only tell the user the Takeout zips and the Google Photos originals
     * are safe to delete when nothing failed and nothing is still outstanding.
     */
    val safeToDeleteSource: Boolean
        get() = total > 0 && failed == 0 && remaining == 0
}

data class MigrationFailure(
    val itemId: String,
    val fileName: String,
    val albumName: String?,
    val reason: String?
)

data class MigrationReport(
    val session: MigrationSession,
    val counts: MigrationCounts,
    val failures: List<MigrationFailure>,
    val sourceNames: List<String>
)
