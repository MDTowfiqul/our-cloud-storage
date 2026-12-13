package com.drdisagree.teledrive.core.migrate

import com.drdisagree.teledrive.core.network.NetworkStatus
import com.drdisagree.teledrive.domain.model.BackupHold
import com.drdisagree.teledrive.domain.model.migration.MigrationOptions

/**
 * Holds MIGRATION transfers per session options, the way BackupGate holds backups.
 * Uploads and downloads the user starts are never held by this.
 */
object MigrationGate {

    fun hold(
        options: MigrationOptions,
        network: NetworkStatus,
        charging: Boolean
    ): BackupHold? = when {
        options.chargingOnly && !charging -> BackupHold.CHARGER
        options.wifiOnly && network != NetworkStatus.UNMETERED -> BackupHold.WIFI
        else -> null
    }
}

/**
 * Asked by the transfer drainer before claiming work. True when migration transfers
 * may run now: no active session, or the active session's gate passes.
 */
fun interface MigrationGateProvider {
    suspend fun migrationAllowed(): Boolean
}

/**
 * The bounded staging window: extracted-but-not-yet-uploaded bytes never exceed this,
 * so a 15 GB library needs a working window of free space, not 15 GB.
 */
object StagingWindow {

    const val MAX_WINDOW_BYTES: Long = 2L * 1024 * 1024 * 1024
    const val MIN_WINDOW_BYTES: Long = 256L * 1024 * 1024
    const val MAX_STAGED_FILES: Int = 50

    fun windowBytes(freeBytes: Long): Long =
        (freeBytes / 3).coerceIn(MIN_WINDOW_BYTES, MAX_WINDOW_BYTES)

    /**
     * A single file larger than the window still stages, alone; otherwise the window
     * would deadlock on one very large video.
     */
    fun canStage(
        stagedBytes: Long,
        stagedFiles: Int,
        nextFileBytes: Long,
        freeBytes: Long
    ): Boolean {
        if (stagedFiles >= MAX_STAGED_FILES) return false
        if (stagedFiles == 0) return true
        return stagedBytes + nextFileBytes <= windowBytes(freeBytes)
    }
}
