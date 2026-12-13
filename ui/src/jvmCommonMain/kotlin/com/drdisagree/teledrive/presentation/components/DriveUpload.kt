package com.drdisagree.teledrive.presentation.components

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.core.files.FileImporter
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.presentation.common.UiText
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.files_import_copied
import com.drdisagree.teledrive.resources.files_import_duplicates
import com.drdisagree.teledrive.resources.files_import_failed
import com.drdisagree.teledrive.resources.files_import_preparing
import com.drdisagree.teledrive.resources.files_import_restored
import com.drdisagree.teledrive.resources.files_import_uploading
import com.drdisagree.teledrive.resources.files_import_uploading_copied
import com.drdisagree.teledrive.resources.files_import_uploading_duplicates
import com.drdisagree.teledrive.resources.files_import_uploading_failed
import com.drdisagree.teledrive.resources.files_import_uploading_restored

/**
 * The upload sink behind the Home and Gallery pickers, so "Upload" there does
 * the same thing it does in Files: expand the pick, import each file into
 * [targetFolderId] (root when null), and queue it for upload.
 *
 * Files additionally asks about folder/file name clashes with dialogs; here a
 * clash simply keeps both copies (`importLocalFile` picks a free name), which
 * is Files' own default choice. Nothing is overwritten either way.
 */
internal suspend fun importAndUploadToDrive(
    uris: List<String>,
    targetFolderId: String?,
    fileImporter: FileImporter,
    fileRepository: FileRepository,
    transferRepository: TransferRepository,
    report: (UiText) -> Unit
) {
    if (uris.isEmpty()) return
    report(UiText.Resource(Res.string.files_import_preparing))
    var imported = 0
    var restored = 0
    var duplicates = 0
    var copied = 0
    var failed = 0
    for (source in uris.flatMap { fileImporter.expand(it) }) {
        val destination = fileRepository.resolveImportFolder(source.relativeFolder, targetFolderId)
        val file = fileImporter.import(source.reference)
        if (file == null) {
            failed++
            continue
        }
        val existing = fileRepository.findDuplicate(file.path)
        if (existing != null) {
            when {
                existing.folderId == destination -> duplicates++
                fileRepository.copyFiles(listOf(existing.id), destination) is AppResult.Success ->
                    copied++

                else -> failed++
            }
            fileImporter.discard(file)
            continue
        }
        when (val result = fileRepository.importLocalFile(file.path, destination, file.name)) {
            is AppResult.Success -> if (result.value.hasRemoteCopy) {
                restored++
            } else {
                transferRepository.enqueueUpload(result.value.id)
                imported++
            }

            is AppResult.Failure -> {
                fileImporter.discard(file)
                failed++
            }
        }
    }
    if (imported + restored + duplicates + copied + failed > 0) {
        report(importSummary(imported, restored, duplicates, copied, failed))
    }
}

private fun importSummary(
    imported: Int,
    restored: Int,
    duplicates: Int,
    copied: Int,
    failed: Int
): UiText = when {
    imported == 0 && restored == 0 && duplicates == 0 && copied > 0 ->
        UiText.Resource(Res.string.files_import_copied, copied)

    imported > 0 && copied > 0 ->
        UiText.Resource(Res.string.files_import_uploading_copied, imported, copied)

    imported == 0 && restored == 0 && duplicates > 0 ->
        UiText.Resource(Res.string.files_import_duplicates, duplicates)

    imported > 0 && duplicates > 0 ->
        UiText.Resource(Res.string.files_import_uploading_duplicates, imported, duplicates)

    imported == 0 && restored > 0 && failed == 0 ->
        UiText.Resource(Res.string.files_import_restored, restored)

    imported == 0 && restored == 0 ->
        UiText.Resource(Res.string.files_import_failed)

    restored > 0 && failed == 0 ->
        UiText.Resource(Res.string.files_import_uploading_restored, imported, restored)

    failed == 0 -> UiText.Resource(Res.string.files_import_uploading, imported)
    else -> UiText.Resource(Res.string.files_import_uploading_failed, imported, failed)
}
