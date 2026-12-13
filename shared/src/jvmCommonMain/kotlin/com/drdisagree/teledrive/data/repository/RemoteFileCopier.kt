package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.AppError
import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.files.FileNameUtils
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramException
import com.drdisagree.teledrive.core.transfer.FileParts
import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.FilePartDao
import com.drdisagree.teledrive.data.local.entity.FileEntity
import com.drdisagree.teledrive.data.local.entity.FilePartEntity
import com.drdisagree.teledrive.data.remote.telegram.ExtraFields
import com.drdisagree.teledrive.data.remote.telegram.ManifestCodec
import com.drdisagree.teledrive.data.remote.telegram.RemoteFileManifest
import com.drdisagree.teledrive.domain.model.BackupState
import java.util.UUID

/**
 * Server-side copy of a file that already has a remote copy: one new Telegram message
 * per part, no byte re-upload, no duplicated local file. Dates, flags and caption
 * extra are preserved. A source with no remote copy yet is refused rather than
 * creating a local-only row nothing will ever upload; callers that copy after an
 * upload (migration album copies) must wait for the canonical message id.
 */
class RemoteFileCopier(
    private val telegramClient: TelegramClient,
    private val manifestCodec: ManifestCodec,
    private val folderPathResolver: FolderPathResolver,
    private val fileDao: FileDao,
    private val filePartDao: FilePartDao
) {

    suspend fun copy(
        source: FileEntity,
        targetFolderId: String?,
        desiredName: String = source.name
    ): AppResult<FileEntity> {
        val chatId = source.chatId ?: return AppResult.Failure(AppError.NoRemoteCopy)
        val remoteFileId = source.remoteFileId
            ?: return AppResult.Failure(AppError.NoRemoteCopy)
        if (source.messageId == null) return AppResult.Failure(AppError.NoRemoteCopy)

        val name = fileDao.freeNameIn(targetFolderId, FileNameUtils.sanitize(desiredName))
        val now = System.currentTimeMillis()
        val copy = source.copy(
            id = UUID.randomUUID().toString(),
            folderId = targetFolderId,
            name = name,
            chatId = null,
            messageId = null,
            remoteFileId = null,
            remoteUniqueId = null,
            backupState = BackupState.NONE,
            localPath = null,
            isAvailableOffline = false,
            trashedAt = null,
            preTrashFolderId = null,
            pendingPublish = false,
            iconFileId = null,
            addedAt = now,
            remoteBase = null
            // createdAt and modifiedAt are preserved from the source.
        )
        val manifest = RemoteFileManifest(
            fileId = copy.id,
            name = copy.name,
            folderPath = folderPathResolver.pathOf(copy.folderId),
            folderId = copy.folderId,
            mimeType = copy.mimeType,
            sizeBytes = copy.sizeBytes,
            contentHash = copy.contentHash,
            hidden = copy.isHidden,
            archived = copy.isArchived,
            favorite = copy.isFavorite,
            encrypted = copy.isEncrypted,
            createdAt = copy.createdAt,
            modifiedAt = copy.modifiedAt,
            width = copy.width,
            height = copy.height,
            durationMs = copy.durationMs,
            extra = ExtraFields.fromText(copy.manifestExtra)
        )

        val parts = filePartDao.partsOf(source.id)
        return try {
            if (parts.size > 1) {
                copyParts(copy, manifest, chatId, parts, now)
            } else {
                val document = telegramClient.copyDocument(
                    chatId = chatId,
                    remoteFileId = remoteFileId,
                    fileName = if (copy.isEncrypted) "${copy.id}.tde" else copy.name,
                    mimeType = if (copy.isEncrypted) {
                        "application/octet-stream"
                    } else {
                        copy.mimeType
                    },
                    caption = manifestCodec.encodeFitted(
                        manifest, copy.isEncrypted, chatId
                    ).caption
                )
                val stored = copy.copy(
                    chatId = document.chatId,
                    messageId = document.messageId,
                    remoteFileId = document.remoteFileId,
                    remoteUniqueId = document.uniqueFileId,
                    backupState = BackupState.BACKED_UP,
                    partCount = 0
                )
                fileDao.upsert(stored)
                fileDao.setRemoteBase(stored.id, FileBase.of(manifest).toText())
                AppResult.Success(stored)
            }
        } catch (e: TelegramException) {
            AppResult.Failure(
                if (e.isRateLimit) {
                    AppError.RateLimited(e.retryAfterSeconds ?: 0)
                } else {
                    AppError.TelegramError(e.code, e.message)
                }
            )
        }
    }

    private suspend fun copyParts(
        copy: FileEntity,
        manifest: RemoteFileManifest,
        chatId: Long,
        parts: List<FilePartEntity>,
        now: Long
    ): AppResult<FileEntity> {
        val copiedMessages = mutableListOf<Long>()
        val copiedParts = mutableListOf<FilePartEntity>()
        try {
            for (part in parts.sortedBy { it.partIndex }) {
                val partRemoteId = part.remoteFileId
                    ?: return AppResult.Failure(AppError.NoRemoteCopy)
                val partManifest = manifest.copy(
                    version = RemoteFileManifest.PART_VERSION,
                    partCount = parts.size,
                    partIndex = part.partIndex,
                    partOffset = part.plainOffset,
                    partSize = part.plainSize
                )
                val document = telegramClient.copyDocument(
                    chatId = chatId,
                    remoteFileId = partRemoteId,
                    fileName = if (copy.isEncrypted) {
                        FileParts.nameFor(copy.id, part.partIndex)
                    } else {
                        FileParts.nameFor(copy.name, part.partIndex)
                    },
                    mimeType = if (copy.isEncrypted) {
                        "application/octet-stream"
                    } else {
                        copy.mimeType
                    },
                    caption = manifestCodec.encodeFitted(
                        partManifest, copy.isEncrypted, chatId
                    ).caption
                )
                copiedMessages += document.messageId
                copiedParts += FilePartEntity(
                    fileId = copy.id,
                    partIndex = part.partIndex,
                    chatId = document.chatId,
                    messageId = document.messageId,
                    remoteFileId = document.remoteFileId,
                    remoteUniqueId = document.uniqueFileId,
                    plainOffset = part.plainOffset,
                    plainSize = part.plainSize,
                    storedSize = part.storedSize,
                    uploadedAt = now
                )
            }
        } catch (e: TelegramException) {
            // No row is written for a half-copied file; drop the orphan messages.
            if (copiedMessages.isNotEmpty()) {
                runCatching { telegramClient.deleteMessages(chatId, copiedMessages) }
            }
            throw e
        }
        val first = copiedParts.first()
        val stored = copy.copy(
            chatId = first.chatId,
            messageId = first.messageId,
            remoteFileId = first.remoteFileId,
            remoteUniqueId = first.remoteUniqueId,
            backupState = BackupState.BACKED_UP,
            partCount = copiedParts.size
        )
        fileDao.upsert(stored)
        copiedParts.forEach { filePartDao.upsert(it) }
        fileDao.setRemoteBase(
            stored.id,
            FileBase.of(FileParts.asFirstPart(manifest, copiedParts.size)).toText()
        )
        return AppResult.Success(stored)
    }
}
