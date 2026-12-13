package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.files.StorageInspector
import com.drdisagree.teledrive.core.migrate.MigrationOrchestrator
import com.drdisagree.teledrive.core.migrate.MigrationScheduler
import com.drdisagree.teledrive.core.migrate.StagingWindow
import com.drdisagree.teledrive.core.migrate.TakeoutPlan
import com.drdisagree.teledrive.core.migrate.TakeoutPlanner
import com.drdisagree.teledrive.core.migrate.TakeoutSourceAccess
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
import com.drdisagree.teledrive.domain.model.migration.ImportItemState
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

    private data class HeldScan(
        val plan: TakeoutPlan,
        val sources: List<ScannedSource>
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
        val expanded = expandReferences(references)
        if (expanded.isEmpty()) {
            return@withContext AppResult.Failure(
                AppError.UnsupportedOperation("No readable Takeout source was picked")
            )
        }
        val scans = mutableListOf<com.drdisagree.teledrive.core.migrate.TakeoutSourceScan>()
        val readable = mutableListOf<ScannedSource>()
        val unreadable = mutableListOf<String>()
        expanded.forEachIndexed { index, scanned ->
            onProgress(scanned.info.displayName, 0)
            val scan = if (scanned.info.kind == TakeoutSourceKind.ZIP) {
                zipReader.scanZip(scanned.info, index) { seen ->
                    onProgress(scanned.info.displayName, seen)
                }
            } else {
                val files = sourceAccess.listFolder(scanned.info.reference)
                    .filter { !it.relativePath.endsWith(".zip", ignoreCase = true) }
                zipReader.scanFiles(files, index)
            }
            if (scan == null) {
                unreadable += scanned.info.displayName
            } else {
                // Re-index so plan sourceIndex matches the readable source list.
                scans += scan.copy(sourceIndex = readable.size)
                readable += scanned
            }
        }
        if (readable.isEmpty()) {
            return@withContext AppResult.Failure(
                AppError.UnsupportedOperation("The picked files could not be read as Takeout")
            )
        }
        val plan = TakeoutPlanner.plan(scans)
        heldScan = HeldScan(plan, readable)

        val chatId = settingsRepository.preferences.first().storageChatId
        val inDrive = fileDao.liveNameSizes(chatId)
            .mapTo(HashSet()) { it.name.lowercase() to it.sizeBytes }
        val free = storageInspector.availableBytes()
        AppResult.Success(
            TakeoutScanSummary(
                sourceNames = readable.map { it.info.displayName },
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
                unreadableSources = unreadable,
                freeBytes = free,
                stagingWindowBytes = StagingWindow.windowBytes(free),
                largestFileBytes = plan.largestFileBytes
            )
        )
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
            AppError.UnsupportedOperation("Scan the Takeout files first")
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

        val items = held.plan.items.filter { item ->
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

        val now = System.currentTimeMillis()
        val sessionId = UUID.randomUUID().toString()
        val sourceIds = held.sources.map { UUID.randomUUID().toString() }
        importDao.upsertSession(
            ImportSessionEntity(
                id = sessionId,
                kind = KIND_TAKEOUT,
                status = ImportSessionStatus.RUNNING,
                chatId = chatId,
                optionsJson = Json.encodeToString(MigrationOptions.serializer(), options),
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
                    albumName = item.albumName,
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
        scheduler.kick(sessionId, options.wifiOnly, options.chargingOnly)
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
        const val KIND_TAKEOUT = "TAKEOUT"
        const val SQL_BATCH = 500
        const val CANCEL_LIMIT = 100_000
        const val FAILURE_LIMIT = 200
    }
}
