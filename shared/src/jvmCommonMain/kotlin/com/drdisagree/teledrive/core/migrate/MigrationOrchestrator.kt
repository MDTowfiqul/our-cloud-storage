package com.drdisagree.teledrive.core.migrate

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.crypto.DriveKeys
import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.FileNameUtils
import com.drdisagree.teledrive.core.files.MimeTypes
import com.drdisagree.teledrive.core.files.StorageInspector
import com.drdisagree.teledrive.core.media.MediaMetadataExtractor
import com.drdisagree.teledrive.core.network.NetworkMonitor
import com.drdisagree.teledrive.core.power.PowerMonitor
import com.drdisagree.teledrive.core.publish.PublishScheduler
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.FolderDao
import com.drdisagree.teledrive.data.local.dao.ImportDao
import com.drdisagree.teledrive.data.local.dao.TransferDao
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.ImportItemEntity
import com.drdisagree.teledrive.data.local.entity.ImportSessionEntity
import com.drdisagree.teledrive.data.local.entity.ImportSourceEntity
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.data.remote.telegram.RemoteFileManifest
import com.drdisagree.teledrive.data.repository.FolderPathResolver
import com.drdisagree.teledrive.data.repository.RemoteFileCopier
import com.drdisagree.teledrive.data.repository.freeNameIn
import com.drdisagree.teledrive.domain.model.BackupState
import com.drdisagree.teledrive.domain.model.FileCategory
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.migration.ImportItemState
import com.drdisagree.teledrive.domain.model.migration.ImportSessionKind
import com.drdisagree.teledrive.domain.model.migration.ImportSessionStatus
import com.drdisagree.teledrive.domain.model.migration.MigrationCounts
import com.drdisagree.teledrive.domain.model.migration.MigrationOptions
import com.drdisagree.teledrive.domain.repository.TransferRepository
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.milliseconds

enum class MigrationRunOutcome {
    /** Session reached a terminal state. */
    DONE,

    /** Paused or cancelled from the UI; the worker should stop. */
    STOPPED,

    /** Wi-Fi/charging gate is holding transfers; resume when constraints pass. */
    GATE_HELD,

    /** Worker was stopped by the system; WorkManager will retry. */
    INTERRUPTED
}

/**
 * Drives one import session: reconcile item states against file rows, extract a
 * bounded staging window, hash and dedupe, register canonical files, enqueue
 * MIGRATION transfers, then make album copies (Takeout) or folder copies (generic
 * provider archive imports, whose target folder is stored in albumName) once
 * canonical uploads have message ids. Every step is persisted, so killing the
 * process at any point resumes by reconciling, never by starting over.
 * Re-importing the same archives dedupes by
 * hash against the drive and the session, so it uploads nothing twice.
 */
class MigrationOrchestrator(
    private val importDao: ImportDao,
    private val fileDao: FileDao,
    private val folderDao: FolderDao,
    private val transferDao: TransferDao,
    private val folderPathResolver: FolderPathResolver,
    private val remoteFileCopier: RemoteFileCopier,
    private val mediaMetadataExtractor: MediaMetadataExtractor,
    private val storagePaths: AppStoragePaths,
    private val storageInspector: StorageInspector,
    private val sourceAccess: TakeoutSourceAccess,
    private val zipReader: TakeoutZipReader,
    private val transferRepository: TransferRepository,
    private val publishScheduler: PublishScheduler,
    private val manifestCodec: ManifestCodec,
    private val driveKeys: DriveKeys,
    private val networkMonitor: NetworkMonitor,
    private val powerMonitor: PowerMonitor
) {

    suspend fun run(
        sessionId: String,
        isStopped: () -> Boolean,
        onProgress: (MigrationCounts) -> Unit = {}
    ): MigrationRunOutcome {
        while (true) {
            if (isStopped()) return MigrationRunOutcome.INTERRUPTED
            val session = importDao.sessionById(sessionId)
                ?: return MigrationRunOutcome.DONE
            if (session.status != ImportSessionStatus.RUNNING) {
                return if (session.status.isTerminal) {
                    MigrationRunOutcome.DONE
                } else {
                    MigrationRunOutcome.STOPPED
                }
            }
            val options = decodeOptions(session)
            try {
                reconcile(session, options)
                if (stillRunning(sessionId)) fillWindow(session, options)
                if (stillRunning(sessionId)) copyPass(session, options)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                SafeLog.w(TAG, "Migration pass failed for session $sessionId", e)
            }
            val counts = countsOf(sessionId)
            onProgress(counts)
            if (counts.remaining == 0) {
                val now = System.currentTimeMillis()
                importDao.setSessionStatus(
                    id = sessionId,
                    status = if (counts.failed == 0) {
                        ImportSessionStatus.COMPLETED
                    } else {
                        ImportSessionStatus.COMPLETED_WITH_FAILURES
                    },
                    updatedAt = now,
                    completedAt = now
                )
                return MigrationRunOutcome.DONE
            }
            val hold = MigrationGate.hold(
                options,
                networkMonitor.currentStatus(),
                powerMonitor.isCharging()
            )
            if (hold != null && !transferDao.hasRunningMigration()) {
                return MigrationRunOutcome.GATE_HELD
            }
            delay(POLL_MS.milliseconds)
        }
    }

    private suspend fun stillRunning(sessionId: String): Boolean =
        importDao.sessionById(sessionId)?.status == ImportSessionStatus.RUNNING

    suspend fun countsOf(sessionId: String): MigrationCounts {
        val byState = importDao.stateCounts(sessionId).associateBy { it.state }
        fun count(state: ImportItemState) = byState[state]?.count ?: 0
        fun bytes(state: ImportItemState) = byState[state]?.bytes ?: 0L
        return MigrationCounts(
            planned = count(ImportItemState.PLANNED),
            staged = count(ImportItemState.STAGED),
            queued = count(ImportItemState.QUEUED),
            uploaded = count(ImportItemState.UPLOADED),
            duplicates = count(ImportItemState.DUPLICATE),
            awaitingCopy = count(ImportItemState.AWAITING_COPY),
            copied = count(ImportItemState.COPIED),
            failed = count(ImportItemState.FAILED),
            skipped = count(ImportItemState.SKIPPED),
            // Album copies are server-side; counting their bytes as uploaded
            // overstated what actually left the phone.
            uploadedBytes = bytes(ImportItemState.UPLOADED),
            duplicateBytes = bytes(ImportItemState.DUPLICATE),
            totalBytes = byState.values.sumOf { it.bytes },
            warnings = importDao.warningCount(sessionId),
            truncatedMetadata = importDao.truncatedCount(sessionId),
            revivedFromTrash = importDao.revivedCount(sessionId)
        )
    }

    /**
     * Item states are reconciled against file rows and transfers, which are the truth
     * after process death, reboot, or the orphan sweep deleting staged files.
     */
    private suspend fun reconcile(session: ImportSessionEntity, options: MigrationOptions) {
        val queued = importDao.itemsInStates(
            session.id, listOf(ImportItemState.QUEUED, ImportItemState.STAGED), RECONCILE_LIMIT
        )
        val transfersByFile = transferDao.byImportSession(session.id)
            .groupBy { it.fileId }
        for (item in queued) {
            val file = item.canonicalFileId?.let { fileDao.byId(it) }
            when {
                file?.messageId != null -> settleUploaded(item, options)
                item.state == ImportItemState.STAGED -> {
                    val staged = item.stagedPath?.let(::File)
                    if (staged == null || !staged.isFile || item.contentHash == null) {
                        update(item.copy(state = ImportItemState.PLANNED, stagedPath = null))
                    } else {
                        registerStaged(session, options, item, staged, item.contentHash)
                    }
                }

                file == null -> update(
                    item.copy(
                        state = ImportItemState.PLANNED,
                        canonicalFileId = null,
                        stagedPath = null
                    )
                )

                else -> {
                    val transfers = transfersByFile[file.id].orEmpty()
                    val unfinished = transfers.any {
                        it.state == TransferState.QUEUED ||
                                it.state == TransferState.RUNNING ||
                                it.state == TransferState.PAUSED
                    }
                    val localExists = file.localPath?.let { File(it).isFile } == true
                    when {
                        unfinished -> Unit
                        localExists -> transferRepository.enqueueMigrationBatch(
                            listOf(file.id), session.id
                        )

                        transfers.any { it.state == TransferState.FAILED } -> update(
                            item.copy(
                                state = ImportItemState.FAILED,
                                error = transfers.lastOrNull {
                                    it.state == TransferState.FAILED
                                }?.errorMessage ?: "upload failed",
                                stagedPath = null
                            )
                        )

                        else -> {
                            // Registered but its bytes are gone and nothing queued it:
                            // drop the phantom row and extract again.
                            fileDao.deleteByIds(listOf(file.id))
                            update(
                                item.copy(
                                    state = ImportItemState.PLANNED,
                                    canonicalFileId = null,
                                    stagedPath = null
                                )
                            )
                        }
                    }
                }
            }
        }

        val awaiting = importDao.itemsInStates(
            session.id, listOf(ImportItemState.AWAITING_COPY), RECONCILE_LIMIT
        )
        for (item in awaiting) {
            val canonical = item.canonicalFileId?.let { fileDao.byId(it) }
            when {
                canonical == null -> update(
                    item.copy(state = ImportItemState.PLANNED, canonicalFileId = null)
                )

                // The canonical upload failed for good: this copy can never be
                // made, so fail it too instead of holding the session open.
                // Retry replans both items.
                canonical.messageId == null && run {
                    val transfers = transfersByFile[canonical.id].orEmpty()
                    transfers.any { it.state == TransferState.FAILED } &&
                            transfers.none {
                                it.state == TransferState.QUEUED ||
                                        it.state == TransferState.RUNNING ||
                                        it.state == TransferState.PAUSED
                            }
                } -> update(
                    item.copy(
                        state = ImportItemState.FAILED,
                        error = "the original upload failed",
                        stagedPath = null
                    )
                )
            }
        }
    }

    private suspend fun settleUploaded(item: ImportItemEntity, options: MigrationOptions) {
        val needsAlbumCopy = item.kind == OccurrenceKind.ALBUM &&
                options.albumCopies && item.albumName != null && item.albumFileId == null
        update(
            item.copy(
                state = if (needsAlbumCopy) {
                    ImportItemState.AWAITING_COPY
                } else {
                    ImportItemState.UPLOADED
                },
                stagedPath = null,
                error = null
            )
        )
    }

    private suspend fun fillWindow(session: ImportSessionEntity, options: MigrationOptions) {
        val planned = importDao.itemsInStates(
            session.id, listOf(ImportItemState.PLANNED), FILL_LIMIT
        )
        if (planned.isEmpty()) return
        val free = withContext(Dispatchers.IO) { storageInspector.availableBytes() }
        var stagedBytes = importDao.stagedBytes(session.id)
        var stagedFiles = importDao.stagedCount(session.id)
        val batch = mutableListOf<ImportItemEntity>()
        for (item in planned) {
            if (!StagingWindow.canStage(stagedBytes, stagedFiles, item.sizeBytes, free)) break
            batch += item
            stagedBytes += item.sizeBytes
            stagedFiles++
        }
        if (batch.isEmpty()) return

        val sources = importDao.sourcesOf(session.id).associateBy { it.id }
        val stagingDir = File(storagePaths.filesDir, IMPORT_DIR)
        for ((sourceId, items) in batch.groupBy { it.sourceId }) {
            val source = sources[sourceId]
            if (source == null) {
                items.forEach {
                    update(
                        it.copy(
                            state = ImportItemState.FAILED,
                            error = TakeoutZipReader.SOURCE_UNAVAILABLE,
                            attempts = it.attempts + 1
                        )
                    )
                }
                continue
            }
            val wanted = items.map { WantedEntry(it.id, it.entryPath, it.fileName) }
            val results = withContext(Dispatchers.IO) {
                extract(source, wanted, stagingDir)
            }
            for (item in items) {
                when (val result = results[item.id]) {
                    is ExtractResult.Staged -> {
                        val stagedItem = item.copy(
                            state = ImportItemState.STAGED,
                            contentHash = result.sha256,
                            stagedPath = result.file.absolutePath,
                            attempts = item.attempts + 1
                        )
                        update(stagedItem)
                        if (result.sizeBytes == 0L) {
                            result.file.delete()
                            update(
                                stagedItem.copy(
                                    state = ImportItemState.SKIPPED,
                                    stagedPath = null,
                                    warning = listOfNotNull(
                                        item.warning, "empty file in archive"
                                    ).joinToString("; ")
                                )
                            )
                        } else {
                            registerStaged(
                                session, options, stagedItem, result.file, result.sha256
                            )
                        }
                    }

                    is ExtractResult.Failed -> update(
                        item.copy(
                            state = ImportItemState.FAILED,
                            error = result.reason,
                            attempts = item.attempts + 1
                        )
                    )

                    null -> update(
                        item.copy(
                            state = ImportItemState.FAILED,
                            error = TakeoutZipReader.SOURCE_UNAVAILABLE,
                            attempts = item.attempts + 1
                        )
                    )
                }
            }
        }
    }

    private fun extract(
        source: ImportSourceEntity,
        wanted: List<WantedEntry>,
        stagingDir: File
    ): Map<String, ExtractResult> =
        if (source.kind == TakeoutSourceKind.FOLDER.name) {
            val files = sourceAccess.listFolder(source.reference)
                .filter { !it.relativePath.endsWith(".zip", ignoreCase = true) }
            zipReader.extractFromFiles(files, wanted, stagingDir)
        } else {
            zipReader.extractFromZip(
                TakeoutSourceInfo(
                    reference = source.reference,
                    displayName = source.displayName,
                    sizeBytes = source.sizeBytes,
                    kind = TakeoutSourceKind.ZIP
                ),
                wanted,
                stagingDir
            )
        }

    /**
     * Hash is known: dedupe against the session, the drive (including queued rows)
     * and the trash, or register the canonical file and queue its upload.
     */
    private suspend fun registerStaged(
        session: ImportSessionEntity,
        options: MigrationOptions,
        item: ImportItemEntity,
        staged: File,
        contentHash: String
    ) {
        val chatId = session.chatId
        val sessionMatch = importDao.itemByHash(session.id, contentHash, item.id)
            ?.canonicalFileId
            ?.let { fileDao.byId(it) }
        val driveMatch = sessionMatch
            ?: fileDao.byContentHash(contentHash, chatId).firstOrNull()
        if (driveMatch != null) {
            staged.delete()
            val merged = if (session.isArchive) {
                driveMatch
            } else {
                mergeMetadata(driveMatch, item, options)
            }
            settleDuplicate(session, options, item, merged, revived = false)
            return
        }
        val trashedMatch = fileDao.trashedByContentHash(contentHash, chatId).firstOrNull()
        if (trashedMatch != null) {
            staged.delete()
            fileDao.restoreFromTrash(listOf(trashedMatch.id))
            val revived = fileDao.byId(trashedMatch.id) ?: trashedMatch
            val merged = if (session.isArchive) {
                revived
            } else {
                mergeMetadata(revived, item, options)
            }
            settleDuplicate(session, options, item, merged, revived = true)
            return
        }
        registerCanonical(session, options, item, staged, contentHash)
    }

    /**
     * The folder a copy of this item belongs in, or null when no copy is needed:
     * Takeout album occurrences copy into the album folder; archive duplicates
     * copy into the folder the export had them in, so the same file in two
     * folders exists in both without a second upload.
     */
    private fun copyTargetPath(
        session: ImportSessionEntity,
        options: MigrationOptions,
        item: ImportItemEntity
    ): String? = when {
        session.isArchive -> archiveFolderPath(options, item)
        item.kind == OccurrenceKind.ALBUM && options.albumCopies &&
                item.albumName != null -> "$ROOT_FOLDER/${item.albumName}"

        else -> null
    }

    /** Provider root plus the item's export-relative folder (stored in albumName). */
    private fun archiveFolderPath(
        options: MigrationOptions,
        item: ImportItemEntity
    ): String {
        val relative = item.albumName.orEmpty()
        return if (relative.isEmpty()) {
            options.provider.rootFolderName
        } else {
            "${options.provider.rootFolderName}/$relative"
        }
    }

    private suspend fun settleDuplicate(
        session: ImportSessionEntity,
        options: MigrationOptions,
        item: ImportItemEntity,
        canonical: FileEntity,
        revived: Boolean
    ) {
        val targetPath = copyTargetPath(session, options, item)
        if (targetPath != null) {
            val targetFolderId = resolveFolder(session, targetPath)
            val alreadyThere = item.contentHash?.let { hash ->
                fileDao.byHashInFolder(hash, targetFolderId)
            }
            if (alreadyThere != null) {
                update(
                    item.copy(
                        state = ImportItemState.DUPLICATE,
                        canonicalFileId = canonical.id,
                        albumFileId = alreadyThere.id,
                        stagedPath = null,
                        revivedFromTrash = revived
                    )
                )
            } else {
                update(
                    item.copy(
                        state = ImportItemState.AWAITING_COPY,
                        canonicalFileId = canonical.id,
                        stagedPath = null,
                        revivedFromTrash = revived
                    )
                )
            }
        } else {
            update(
                item.copy(
                    state = ImportItemState.DUPLICATE,
                    canonicalFileId = canonical.id,
                    stagedPath = null,
                    revivedFromTrash = revived
                )
            )
        }
    }

    private suspend fun registerCanonical(
        session: ImportSessionEntity,
        options: MigrationOptions,
        item: ImportItemEntity,
        staged: File,
        contentHash: String
    ) {
        val now = System.currentTimeMillis()
        val mime = MimeTypes.fromFileName(item.fileName)
        val mediaInfo = withContext(Dispatchers.IO) {
            runCatching { mediaMetadataExtractor.extract(staged, mime) }.getOrNull()
        }
        val takenMs = TakenDate.resolve(
            sidecar = if (session.isArchive) null else item.toSidecar(),
            exifMs = mediaInfo?.capturedAt,
            entryTimeMs = item.entryTimeMs,
            now = now
        )
        val targetFolderId = if (session.isArchive) {
            resolveFolder(session, archiveFolderPath(options, item))
        } else {
            val year = Instant.ofEpochMilli(takenMs).atZone(ZoneId.systemDefault()).year
            resolveFolder(session, "$ROOT_FOLDER/Photos from $year")
        }
        val name = fileDao.freeNameIn(targetFolderId, FileNameUtils.sanitize(item.fileName))
        val metadata = if (session.isArchive) {
            CaptionExtra.Metadata()
        } else {
            CaptionExtra.fromSidecar(item.toSidecar(), options)
        }
        val entity = FileEntity(
            id = UUID.randomUUID().toString(),
            folderId = if (item.trashed) null else targetFolderId,
            name = name,
            sizeBytes = staged.length(),
            mimeType = mime,
            category = FileCategory.fromMimeType(mime, name),
            localPath = staged.absolutePath,
            contentHash = contentHash,
            chatId = session.chatId,
            messageId = null,
            remoteFileId = null,
            remoteUniqueId = null,
            backupState = BackupState.QUEUED,
            isArchived = item.archived,
            isFavorite = options.favorites && item.favorited,
            trashedAt = if (item.trashed) now else null,
            preTrashFolderId = if (item.trashed) targetFolderId else null,
            width = mediaInfo?.width,
            height = mediaInfo?.height,
            durationMs = mediaInfo?.durationMs,
            createdAt = takenMs,
            modifiedAt = takenMs,
            addedAt = now,
            manifestExtra = CaptionExtra.toText(metadata)
        )
        fileDao.upsert(entity)
        val truncated = captionWouldReduce(session, entity, targetFolderId)
        update(
            item.copy(
                state = ImportItemState.QUEUED,
                canonicalFileId = entity.id,
                stagedPath = staged.absolutePath,
                metadataTruncated = truncated,
                error = null
            )
        )
        transferRepository.enqueueMigrationBatch(listOf(entity.id), session.id)
    }

    /** Measures the real caption so truncation is reported, not discovered later. */
    private suspend fun captionWouldReduce(
        session: ImportSessionEntity,
        entity: FileEntity,
        folderId: String?
    ): Boolean {
        if (entity.manifestExtra == null) return false
        val manifest = RemoteFileManifest(
            fileId = entity.id,
            name = entity.name,
            folderPath = folderPathResolver.pathOf(folderId),
            folderId = folderId,
            mimeType = entity.mimeType,
            sizeBytes = entity.sizeBytes,
            contentHash = entity.contentHash,
            archived = entity.isArchived,
            favorite = entity.isFavorite,
            trashedAt = entity.trashedAt,
            encrypted = driveKeys.shouldEncrypt(session.chatId),
            createdAt = entity.createdAt,
            modifiedAt = entity.modifiedAt,
            width = entity.width,
            height = entity.height,
            durationMs = entity.durationMs,
            extra = CaptionExtra.toExtra(CaptionExtra.fromText(entity.manifestExtra))
        )
        return manifestCodec.encodeFitted(
            manifest,
            driveKeys.shouldEncrypt(session.chatId),
            session.chatId
        ).reduced
    }

    private suspend fun copyPass(
        session: ImportSessionEntity,
        options: MigrationOptions
    ) {
        val awaiting = importDao.itemsInStates(
            session.id, listOf(ImportItemState.AWAITING_COPY), COPY_LIMIT
        )
        for (item in awaiting) {
            val targetPath = copyTargetPath(session, options, item) ?: continue
            val canonical = item.canonicalFileId?.let { fileDao.byId(it) } ?: continue
            if (canonical.messageId == null) continue
            val targetFolderId = resolveFolder(session, targetPath)
            val alreadyThere = item.contentHash?.let { hash ->
                fileDao.byHashInFolder(hash, targetFolderId)
            }
            if (alreadyThere != null) {
                update(
                    item.copy(
                        state = ImportItemState.COPIED,
                        albumFileId = alreadyThere.id,
                        error = null
                    )
                )
                continue
            }
            when (val result = remoteFileCopier.copy(canonical, targetFolderId, item.fileName)) {
                is AppResult.Success -> update(
                    item.copy(
                        state = ImportItemState.COPIED,
                        albumFileId = result.value.id,
                        error = null
                    )
                )

                is AppResult.Failure -> {
                    val attempts = item.attempts + 1
                    update(
                        item.copy(
                            state = if (attempts >= MAX_COPY_ATTEMPTS) {
                                ImportItemState.FAILED
                            } else {
                                ImportItemState.AWAITING_COPY
                            },
                            attempts = attempts,
                            error = "copy failed: ${result.error}"
                        )
                    )
                }
            }
        }
    }

    /**
     * Duplicate occurrences merge into the canonical row: favorite is OR, the earliest
     * taken date wins, the longest description wins. Merging before the upload lands
     * in the caption; merging after marks the caption for republishing.
     */
    private suspend fun mergeMetadata(
        existing: FileEntity,
        item: ImportItemEntity,
        options: MigrationOptions
    ): FileEntity {
        val result = MetadataMerge.merge(
            existingFavorite = existing.isFavorite,
            existingCreatedAt = existing.createdAt,
            existingExtra = CaptionExtra.fromText(existing.manifestExtra),
            incoming = item.toSidecar(),
            options = options,
            now = System.currentTimeMillis()
        )
        if (!result.changed) return existing
        val merged = existing.copy(
            isFavorite = result.favorite,
            createdAt = result.createdAt,
            manifestExtra = CaptionExtra.toText(result.extra),
            pendingPublish = existing.pendingPublish || existing.messageId != null
        )
        fileDao.upsert(merged)
        if (merged.pendingPublish) publishScheduler.kick()
        return merged
    }

    private suspend fun resolveFolder(session: ImportSessionEntity, path: String): String? {
        val folderId = folderPathResolver.resolveOrCreate(path, chatId = session.chatId)
        folderDao.markPendingPublish()
        publishScheduler.kick()
        return folderId
    }

    private val ImportSessionEntity.isArchive: Boolean
        get() = kind == ImportSessionKind.ARCHIVE

    private suspend fun update(item: ImportItemEntity) {
        importDao.updateItem(item.copy(updatedAt = System.currentTimeMillis()))
    }

    private fun decodeOptions(session: ImportSessionEntity): MigrationOptions =
        runCatching {
            Json.decodeFromString(MigrationOptions.serializer(), session.optionsJson)
        }.getOrDefault(MigrationOptions())

    private fun ImportItemEntity.toSidecar(): TakeoutSidecar = TakeoutSidecar(
        title = fileName,
        description = description,
        photoTakenMs = sidecarTakenMs,
        creationMs = sidecarCreationMs,
        favorited = favorited,
        geo = if (geoLatitude != null && geoLongitude != null) {
            GeoPoint(geoLatitude, geoLongitude, geoAltitude)
        } else {
            null
        },
        people = peopleJson?.let { text ->
            runCatching {
                (Json.parseToJsonElement(text) as? kotlinx.serialization.json.JsonArray)
                    ?.mapNotNull {
                        (it as? kotlinx.serialization.json.JsonPrimitive)?.content
                    }
            }.getOrNull()
        }.orEmpty()
    )

    companion object {
        const val ROOT_FOLDER = "Google Photos"
        private const val TAG = "MigrationOrchestrator"
        private const val IMPORT_DIR = "imports"
        private const val POLL_MS = 2_000L
        private const val FILL_LIMIT = 200
        private const val COPY_LIMIT = 20
        private const val RECONCILE_LIMIT = 500
        private const val MAX_COPY_ATTEMPTS = 5
    }
}
