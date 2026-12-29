package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.files.StorageInspector
import com.drdisagree.teledrive.core.migrate.ArchiveImportPlanner
import com.drdisagree.teledrive.core.migrate.ArchivePlan
import com.drdisagree.teledrive.core.migrate.MigrationOrchestrator
import com.drdisagree.teledrive.core.migrate.MigrationScheduler
import com.drdisagree.teledrive.core.migrate.StagingWindow
import com.drdisagree.teledrive.core.migrate.PlannedItem
import com.drdisagree.teledrive.core.migrate.TakeoutPlan
import com.drdisagree.teledrive.core.migrate.TakeoutPlanner
import com.drdisagree.teledrive.core.migrate.TakeoutSourceAccess
import com.drdisagree.teledrive.core.migrate.TakeoutSourceScan
import com.drdisagree.teledrive.core.migrate.TakeoutSourceInfo
import com.drdisagree.teledrive.core.migrate.TakeoutSourceKind
import com.drdisagree.teledrive.core.migrate.TakeoutZipReader
import com.drdisagree.teledrive.core.transfer.TransferScheduler
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.ImportDao
import com.drdisagree.teledrive.data.local.dao.TransferDao
import com.drdisagree.teledrive.data.local.entity.ImportItemEntity
import com.drdisagree.teledrive.data.local.entity.ImportSessionEntity
import com.drdisagree.teledrive.data.local.entity.ImportSourceEntity
import com.drdisagree.teledrive.domain.model.migration.ArchiveScanSummary
import com.drdisagree.teledrive.domain.model.migration.ImportItemState
import com.drdisagree.teledrive.domain.model.migration.ImportProvider
import com.drdisagree.teledrive.domain.model.migration.ImportSessionKind
import com.drdisagree.teledrive.domain.model.migration.ImportSessionStatus
import com.drdisagree.teledrive.domain.model.migration.MigrationCounts
import com.drdisagree.teledrive.domain.model.migration.MigrationFailure
import com.drdisagree.teledrive.domain.model.migration.MigrationOptions
import com.drdisagree.teledrive.domain.model.migration.MigrationReport
import com.drdisagree.teledrive.domain.model.migration.MigrationSession
import com.drdisagree.teledrive.domain.model.migration.TakeoutScanSummary
import com.drdisagree.teledrive.domain.repository.MigrationRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive

class MigrationRepositoryImpl(
    private val importDao: ImportDao,
    private val fileDao: FileDao,
    private val transferDao: TransferDao,
    private val sourceAccess: TakeoutSourceAccess,
    private val zipReader: TakeoutZipReader,
    private val orchestrator: MigrationOrchestrator,
    private val scheduler: MigrationScheduler,
    private val transferRepository: TransferRepository,
    private val settingsRepository: SettingsRepository,
    private val storageInspector: StorageInspector,
    private val transferScheduler: TransferScheduler
) : MigrationRepository {

    /** A scanned source ready to become an import_sources row. */
    private data class ScannedSource(
        val info: TakeoutSourceInfo,
        val grantPersisted: Boolean
    )

    /** The last scan, held until [start] turns it into a session. */
    private sealed interface HeldScan {
        val sources: List<ScannedSource>
        val items: List<PlannedItem>
        val unreadableCount: Int

        data class Takeout(
            val plan: TakeoutPlan,
            override val sources: List<ScannedSource>,
            override val unreadableCount: Int = 0
        ) : HeldScan {
            override val items: List<PlannedItem> get() = plan.items
        }

        data class Archive(
            val plan: ArchivePlan,
            override val sources: List<ScannedSource>,
            override val unreadableCount: Int = 0
        ) : HeldScan {
            override val items: List<PlannedItem> get() = plan.items
        }
    }

    private data class ScannedSources(
        val readable: List<ScannedSource>,
        val scans: List<TakeoutSourceScan>,
        val unreadable: List<String>
    )

    @Volatile
    private var heldScan: HeldScan? = null

    override fun observeActiveSession(): Flow<MigrationSession?> =
        importDao.observeActiveSession().map { it?.toDomain() }

    override fun observeLatestSession(): Flow<MigrationSession?> =
        importDao.observeLatestSession().map { it?.toDomain() }

    override fun observeSession(sessionId: String): Flow<MigrationSession?> =
        importDao.observeSession(sessionId).map { it?.toDomain() }

    override fun observeCounts(sessionId: String): Flow<MigrationCounts> = combine(
        importDao.observeStateCounts(sessionId),
        importDao.observeSession(sessionId)
    ) { _, _ -> orchestrator.countsOf(sessionId) }

    override fun observeSpeed(sessionId: String): Flow<Long> =
        transferDao.observeImportSpeed(sessionId)

    override suspend fun scan(
        references: List<String>,
        onProgress: (sourceName: String, entriesSeen: Int) -> Unit
    ): AppResult<TakeoutScanSummary> = withContext(Dispatchers.IO) {
        val scanned = scanSources(references, readJsonBodies = true, onProgress)
            ?: return@withContext AppResult.Failure(
                AppError.UnsupportedOperation("No readable Takeout source was picked")
            )
        if (scanned.readable.isEmpty()) {
            return@withContext AppResult.Failure(
                AppError.UnsupportedOperation("The picked files could not be read as Takeout")
            )
        }
        val plan = TakeoutPlanner.plan(scanned.scans)
        heldScan = HeldScan.Takeout(plan, scanned.readable, scanned.unreadable.size)

        val inDrive = inDriveNameSizes()
        val free = storageInspector.availableBytes()
        AppResult.Success(
            TakeoutScanSummary(
                sourceNames = scanned.readable.map { it.info.displayName },
                photoCount = plan.photoCount,
                videoCount = plan.videoCount,
                totalBytes = plan.totalBytes,
                albumNames = plan.albumNames,
                albumOccurrences = plan.albumOccurrences,
                archiveCount = plan.archiveCount,
                trashCount = plan.trashCount,
                earliestTakenMs = plan.earliestTakenMs,
                latestTakenMs = plan.latestTakenMs,
                estimatedDuplicates = plan.estimatedDuplicates,
                estimatedAlreadyInDrive = plan.items.count {
                    (it.fileName.lowercase() to it.sizeBytes) in inDrive
                },
                unpairedSidecars = plan.unpairedSidecars,
                missingSidecars = plan.missingSidecars,
                ignoredEntries = plan.ignoredEntries,
                unreadableSources = scanned.unreadable,
                freeBytes = free,
                stagingWindowBytes = StagingWindow.windowBytes(free),
                largestFileBytes = plan.largestFileBytes,
                totalEntries = plan.totalEntries,
                topFolders = plan.topFolders,
                ignoredMediaEntries = plan.ignoredMediaEntries,
                ignoredMediaBytes = plan.ignoredMediaBytes,
                ignoredMediaFolders = plan.ignoredMediaFolders
            )
        )
    }

    override suspend fun scanArchive(
        provider: ImportProvider,
        references: List<String>,
        onProgress: (sourceName: String, entriesSeen: Int) -> Unit
    ): AppResult<ArchiveScanSummary> = withContext(Dispatchers.IO) {
        require(!provider.isTakeout) { "Google Photos uses scan(), not scanArchive()" }
        val scanned = scanSources(references, readJsonBodies = false, onProgress)
            ?: return@withContext AppResult.Failure(
                AppError.UnsupportedOperation("No readable export source was picked")
            )
        if (scanned.readable.isEmpty()) {
            return@withContext AppResult.Failure(
                AppError.UnsupportedOperation("The picked files could not be read as an export")
            )
        }
        val plan = ArchiveImportPlanner.plan(
            sources = scanned.scans,
            provider = provider,
            wrapperNames = scanned.readable.mapIndexedNotNull { index, source ->
                index.takeIf { source.info.kind == TakeoutSourceKind.ZIP }
                    ?.let { it to source.info.displayName }
            }.toMap()
        )
        heldScan = HeldScan.Archive(plan, scanned.readable, scanned.unreadable.size)

        val inDrive = inDriveNameSizes()
        val free = storageInspector.availableBytes()
        AppResult.Success(
            ArchiveScanSummary(
                provider = provider,
                sourceNames = scanned.readable.map { it.info.displayName },
                fileCount = plan.fileCount,
                folderCount = plan.folderCount,
                totalBytes = plan.totalBytes,
                estimatedDuplicates = plan.estimatedDuplicates,
                estimatedAlreadyInDrive = plan.items.count {
                    (it.fileName.lowercase() to it.sizeBytes) in inDrive
                },
                ignoredEntries = plan.ignoredEntries,
                nestedArchives = plan.nestedArchives,
                unreadableSources = scanned.unreadable,
                freeBytes = free,
                stagingWindowBytes = StagingWindow.windowBytes(free),
                largestFileBytes = plan.largestFileBytes
            )
        )
    }

    private suspend fun inDriveNameSizes(): Set<Pair<String, Long>> {
        val chatId = settingsRepository.preferences.first().storageChatId
        return fileDao.liveNameSizes(chatId)
            .mapTo(HashSet()) { it.name.lowercase() to it.sizeBytes }
    }

    /** Null when nothing readable was picked at all. */
    private fun scanSources(
        references: List<String>,
        readJsonBodies: Boolean,
        onProgress: (sourceName: String, entriesSeen: Int) -> Unit
    ): ScannedSources? {
        val expanded = expandReferences(references)
        if (expanded.isEmpty()) return null
        val scans = mutableListOf<TakeoutSourceScan>()
        val readable = mutableListOf<ScannedSource>()
        val unreadable = mutableListOf<String>()
        expanded.forEachIndexed { index, scanned ->
            onProgress(scanned.info.displayName, 0)
            val result = if (scanned.info.kind == TakeoutSourceKind.ZIP) {
                zipReader.scanZip(scanned.info, index, { seen ->
                    onProgress(scanned.info.displayName, seen)
                }, readJsonBodies = readJsonBodies)
            } else {
                val files = sourceAccess.listFolder(scanned.info.reference)
                    .filter { !it.relativePath.endsWith(".zip", ignoreCase = true) }
                if (files.isEmpty()) {
                    Result.failure(
                        IllegalStateException("folder is empty or could not be listed")
                    )
                } else {
                    Result.success(
                        zipReader.scanFiles(files, index, readJsonBodies = readJsonBodies)
                    )
                }
            }
            val scan = result.getOrNull()
            if (scan == null) {
                val reason = result.exceptionOrNull()?.message
                    ?: result.exceptionOrNull()?.javaClass?.simpleName
                    ?: "unknown error"
                unreadable += "${scanned.info.displayName} — $reason"
            } else {
                // Re-index so plan sourceIndex matches the readable source list.
                scans += scan.copy(sourceIndex = readable.size)
                readable += scanned
            }
        }
        return ScannedSources(readable, scans, unreadable)
    }

    /**
     * Picked zips stay zips. A picked folder expands: zips inside it become their own
     * sources, the extracted remainder is one folder source. Grants are taken here,
     * while the picker's permission is fresh.
     */
    private fun expandReferences(references: List<String>): List<ScannedSource> {
        val expanded = mutableListOf<ScannedSource>()
        for (reference in references.distinct()) {
            val info = sourceAccess.describe(reference) ?: continue
            val persisted = sourceAccess.takePersistableGrant(reference)
            if (info.kind == TakeoutSourceKind.ZIP) {
                expanded += ScannedSource(info, persisted)
                continue
            }
            val files = sourceAccess.listFolder(reference)
            val zips = files.filter { it.relativePath.endsWith(".zip", ignoreCase = true) }
            val extracted = files.filterNot {
                it.relativePath.endsWith(".zip", ignoreCase = true)
            }
            for (zip in zips) {
                expanded += ScannedSource(
                    TakeoutSourceInfo(
                        reference = zip.reference,
                        displayName = zip.relativePath.substringAfterLast('/'),
                        sizeBytes = zip.sizeBytes,
                        kind = TakeoutSourceKind.ZIP
                    ),
                    grantPersisted = persisted
                )
            }
            if (extracted.isNotEmpty()) {
                expanded += ScannedSource(
                    info.copy(sizeBytes = extracted.sumOf { it.sizeBytes }),
                    grantPersisted = persisted
                )
            }
        }
        return expanded
    }

    override suspend fun start(options: MigrationOptions): AppResult<String> {
        val held = heldScan ?: return AppResult.Failure(
            AppError.UnsupportedOperation("Scan the export files first")
        )
        importDao.activeSession()?.let { active ->
            return AppResult.Failure(
                AppError.UnsupportedOperation(
                    "A migration is already ${active.status.name.lowercase()}"
                )
            )
        }
        val chatId = settingsRepository.preferences.first().storageChatId
            ?: return AppResult.Failure(AppError.AuthenticationRequired)

        // The provider frozen into the options must be the one that was scanned.
        val scannedProvider = when (held) {
            is HeldScan.Takeout -> ImportProvider.GOOGLE_PHOTOS
            is HeldScan.Archive -> held.plan.provider
        }
        if (options.provider != scannedProvider) {
            return AppResult.Failure(
                AppError.UnsupportedOperation("Scan the export files first")
            )
        }
        val items = held.items.filter { item ->
            when {
                item.trashed && !options.includeTrash -> false
                options.skipVideos && item.isVideo -> false
                options.onlyAfterMs != null -> {
                    val taken = item.sidecar?.photoTakenMs ?: item.entryTimeMs ?: 0L
                    taken >= options.onlyAfterMs
                }

                else -> true
            }
        }
        if (items.isEmpty()) {
            return AppResult.Failure(
                AppError.UnsupportedOperation("Nothing to import with these options")
            )
        }

        // Freeze scan diagnostics onto the session: the report's
        // safe-to-delete verdict depends on them long after the scan is gone.
        val frozenOptions = when (held) {
            is HeldScan.Takeout -> options.copy(
                scanTotalEntries = held.plan.totalEntries,
                scanIgnoredEntries = held.plan.ignoredEntries,
                scanIgnoredMediaEntries = held.plan.ignoredMediaEntries,
                scanIgnoredMediaBytes = held.plan.ignoredMediaBytes,
                scanIgnoredMediaFolders = held.plan.ignoredMediaFolders,
                scanUnreadableSources = held.unreadableCount
            )

            is HeldScan.Archive -> options.copy(
                scanIgnoredEntries = held.plan.ignoredEntries,
                scanUnreadableSources = held.unreadableCount
            )
        }
        val now = System.currentTimeMillis()
        val sessionId = UUID.randomUUID().toString()
        val sourceIds = held.sources.map { UUID.randomUUID().toString() }
        importDao.upsertSession(
            ImportSessionEntity(
                id = sessionId,
                kind = when (held) {
                    is HeldScan.Takeout -> ImportSessionKind.TAKEOUT
                    is HeldScan.Archive -> ImportSessionKind.ARCHIVE
                },
                status = ImportSessionStatus.RUNNING,
                chatId = chatId,
                optionsJson = Json.encodeToString(MigrationOptions.serializer(), frozenOptions),
                totalItems = items.size,
                totalBytes = items.sumOf { it.sizeBytes },
                createdAt = now,
                updatedAt = now
            )
        )
        importDao.upsertSources(
            held.sources.mapIndexed { index, scanned ->
                ImportSourceEntity(
                    id = sourceIds[index],
                    sessionId = sessionId,
                    reference = scanned.info.reference,
                    displayName = scanned.info.displayName,
                    sizeBytes = scanned.info.sizeBytes,
                    kind = scanned.info.kind.name,
                    grantPersisted = scanned.grantPersisted,
                    addedAt = now
                )
            }
        )
        items.chunked(SQL_BATCH).forEach { chunk ->
            importDao.insertItems(chunk.map { item ->
                ImportItemEntity(
                    id = UUID.randomUUID().toString(),
                    sessionId = sessionId,
                    sourceId = sourceIds[item.sourceIndex],
                    sourceKey = item.sourceKey,
                    entryPath = item.entryPath,
                    entryIndex = item.entryIndex,
                    fileName = item.fileName,
                    sizeBytes = item.sizeBytes,
                    entryTimeMs = item.entryTimeMs,
                    kind = item.kind,
                    // Archive sessions store the target folder (relative to the
                    // provider root) in albumName; Takeout stores the album.
                    albumName = item.targetDirectory ?: item.albumName,
                    archived = item.archived,
                    trashed = item.trashed,
                    sidecarTakenMs = item.sidecar?.photoTakenMs,
                    sidecarCreationMs = item.sidecar?.creationMs,
                    favorited = item.sidecar?.favorited == true,
                    description = item.sidecar?.description,
                    geoLatitude = item.sidecar?.geo?.latitude,
                    geoLongitude = item.sidecar?.geo?.longitude,
                    geoAltitude = item.sidecar?.geo?.altitude,
                    peopleJson = item.sidecar?.people
                        ?.takeIf { it.isNotEmpty() }
                        ?.let { people ->
                            Json.encodeToString(
                                JsonArray.serializer(),
                                JsonArray(people.map(::JsonPrimitive))
                            )
                        },
                    warning = item.warning,
                    createdAt = now,
                    updatedAt = now
                )
            })
        }
        heldScan = null
        scheduler.kick(sessionId, frozenOptions.wifiOnly, frozenOptions.chargingOnly)
        return AppResult.Success(sessionId)
    }

    override suspend fun pause(sessionId: String) {
        val session = importDao.sessionById(sessionId) ?: return
        if (session.status != ImportSessionStatus.RUNNING) return
        transferDao.pauseImportSession(sessionId, System.currentTimeMillis())
        importDao.setSessionStatus(
            sessionId,
            ImportSessionStatus.PAUSED,
            System.currentTimeMillis(),
            completedAt = null
        )
        scheduler.cancel(sessionId)
    }

    override suspend fun resume(sessionId: String) {
        val session = importDao.sessionById(sessionId) ?: return
        if (session.status != ImportSessionStatus.PAUSED &&
            session.status != ImportSessionStatus.RUNNING
        ) {
            return
        }
        val options = decodeOptions(session)
        transferDao.resumeImportSession(sessionId, System.currentTimeMillis())
        importDao.setSessionStatus(
            sessionId,
            ImportSessionStatus.RUNNING,
            System.currentTimeMillis(),
            completedAt = null
        )
        scheduler.kick(sessionId, options.wifiOnly, options.chargingOnly)
        transferScheduler.kick(
            settingsRepository.preferences.first().allowMeteredTransfers
        )
    }

    override suspend fun cancel(sessionId: String) {
        val session = importDao.sessionById(sessionId) ?: return
        if (session.status.isTerminal) return
        scheduler.cancel(sessionId)
        val now = System.currentTimeMillis()
        // Status first, so a mid-pass orchestrator stops before touching more items.
        importDao.setSessionStatus(
            sessionId,
            ImportSessionStatus.CANCELLED,
            now,
            completedAt = now
        )
        // Already-uploaded files and album copies stay; only the run stops.
        transferDao.unfinishedByImportSession(sessionId).forEach { transfer ->
            transferRepository.cancel(transfer.id)
        }
        val open = importDao.itemsInStates(
            sessionId,
            listOf(
                ImportItemState.PLANNED,
                ImportItemState.STAGED,
                ImportItemState.QUEUED,
                ImportItemState.AWAITING_COPY
            ),
            CANCEL_LIMIT
        )
        withContext(Dispatchers.IO) {
            for (item in open) {
                item.stagedPath?.let { File(it).delete() }
                val canonical = item.canonicalFileId?.let { fileDao.byId(it) }
                if (canonical != null && canonical.messageId == null) {
                    canonical.localPath?.let { File(it).delete() }
                    fileDao.deleteByIds(listOf(canonical.id))
                }
                importDao.updateItem(
                    item.copy(
                        state = ImportItemState.SKIPPED,
                        stagedPath = null,
                        error = "cancelled",
                        updatedAt = now
                    )
                )
            }
        }
        importDao.setSessionStatus(
            sessionId,
            ImportSessionStatus.CANCELLED,
            now,
            completedAt = now
        )
    }

    override suspend fun retryFailed(sessionId: String) {
        val session = importDao.sessionById(sessionId) ?: return
        val replanned = importDao.replanFailed(sessionId, System.currentTimeMillis())
        if (replanned == 0) return
        val options = decodeOptions(session)
        importDao.setSessionStatus(
            sessionId,
            ImportSessionStatus.RUNNING,
            System.currentTimeMillis(),
            completedAt = null
        )
        scheduler.kick(sessionId, options.wifiOnly, options.chargingOnly)
    }

    override suspend fun dismiss(sessionId: String) {
        importDao.dismissSession(sessionId, System.currentTimeMillis())
    }

    override suspend fun report(sessionId: String): MigrationReport? {
        val session = importDao.sessionById(sessionId) ?: return null
        return MigrationReport(
            session = session.toDomain(),
            counts = orchestrator.countsOf(sessionId),
            failures = importDao.failedItems(sessionId, FAILURE_LIMIT).map { item ->
                MigrationFailure(
                    itemId = item.id,
                    fileName = item.fileName,
                    albumName = item.albumName,
                    reason = item.error
                )
            },
            sourceNames = importDao.sourcesOf(sessionId).map { it.displayName }
        )
    }

    override suspend fun resumeActiveIfNeeded() {
        val session = importDao.activeSession() ?: return
        if (session.status != ImportSessionStatus.RUNNING) return
        val options = decodeOptions(session)
        SafeLog.d(TAG, "Resuming migration session ${session.id}")
        scheduler.kick(session.id, options.wifiOnly, options.chargingOnly)
    }

    private fun decodeOptions(session: ImportSessionEntity): MigrationOptions =
        runCatching {
            Json.decodeFromString(MigrationOptions.serializer(), session.optionsJson)
        }.getOrDefault(MigrationOptions())

    private fun ImportSessionEntity.toDomain(): MigrationSession = MigrationSession(
        id = id,
        status = status,
        chatId = chatId,
        options = decodeOptions(this),
        totalItems = totalItems,
        totalBytes = totalBytes,
        createdAt = createdAt,
        updatedAt = updatedAt,
        completedAt = completedAt,
        dismissed = dismissed,
        lastError = lastError
    )

    private companion object {
        const val TAG = "MigrationRepository"
        const val SQL_BATCH = 500
        const val CANCEL_LIMIT = 100_000
        const val FAILURE_LIMIT = 200
    }
}
