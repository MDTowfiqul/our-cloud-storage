package com.drdisagree.teledrive.domain.repository

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.migration.ArchiveScanSummary
import com.drdisagree.teledrive.domain.model.migration.ImportProvider
import com.drdisagree.teledrive.domain.model.migration.MigrationCounts
import com.drdisagree.teledrive.domain.model.migration.MigrationOptions
import com.drdisagree.teledrive.domain.model.migration.MigrationReport
import com.drdisagree.teledrive.domain.model.migration.MigrationSession
import com.drdisagree.teledrive.domain.model.migration.TakeoutScanSummary
import kotlinx.coroutines.flow.Flow

interface MigrationRepository {

    fun observeActiveSession(): Flow<MigrationSession?>

    fun observeLatestSession(): Flow<MigrationSession?>

    fun observeSession(sessionId: String): Flow<MigrationSession?>

    fun observeCounts(sessionId: String): Flow<MigrationCounts>

    /** Measured upload speed of the running migration transfer, bytes per second. */
    fun observeSpeed(sessionId: String): Flow<Long>

    /**
     * Scans picked sources (zip references and/or one folder reference) without
     * extracting media. The plan is held for [start] until the next scan.
     */
    suspend fun scan(
        references: List<String>,
        onProgress: (sourceName: String, entriesSeen: Int) -> Unit = { _, _ -> }
    ): AppResult<TakeoutScanSummary>

    /**
     * Generic provider import: scans exported ZIPs/folders for [provider] (never
     * Google Photos, which uses [scan]). The plan is held for [start] until the
     * next scan, exactly like the Takeout plan.
     */
    suspend fun scanArchive(
        provider: ImportProvider,
        references: List<String>,
        onProgress: (sourceName: String, entriesSeen: Int) -> Unit = { _, _ -> }
    ): AppResult<ArchiveScanSummary>

    /** Creates the session from the last scan and starts the orchestrator. */
    suspend fun start(options: MigrationOptions): AppResult<String>

    suspend fun pause(sessionId: String)

    suspend fun resume(sessionId: String)

    /** Stops the run; already-uploaded files stay, and the report says so. */
    suspend fun cancel(sessionId: String)

    suspend fun retryFailed(sessionId: String)

    suspend fun dismiss(sessionId: String)

    suspend fun report(sessionId: String): MigrationReport?

    /** App-start and boot resume: re-kicks the worker for a running session. */
    suspend fun resumeActiveIfNeeded()
}
