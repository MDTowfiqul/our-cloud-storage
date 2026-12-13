package com.drdisagree.teledrive.core.migrate

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.files.DocumentTreePaths
import java.io.File
import java.io.InputStream

class AndroidTakeoutSourceAccess(
    private val context: Context
) : TakeoutSourceAccess {

    override fun describe(reference: String): TakeoutSourceInfo? {
        val file = File(reference)
        if (file.exists()) {
            return TakeoutSourceInfo(
                reference = reference,
                displayName = file.name,
                sizeBytes = if (file.isFile) file.length() else 0L,
                kind = if (file.isDirectory) {
                    TakeoutSourceKind.FOLDER
                } else {
                    TakeoutSourceKind.ZIP
                }
            )
        }
        val uri = runCatching { reference.toUri() }.getOrNull() ?: return null
        if (uri.scheme != "content") return null
        if (DocumentsContract.isTreeUri(uri)) {
            return TakeoutSourceInfo(
                reference = reference,
                displayName = treeDisplayName(uri),
                sizeBytes = 0L,
                kind = TakeoutSourceKind.FOLDER
            )
        }
        val (name, size) = queryNameSize(uri)
        return TakeoutSourceInfo(
            reference = reference,
            displayName = name ?: uri.lastPathSegment ?: "takeout.zip",
            sizeBytes = size,
            kind = TakeoutSourceKind.ZIP
        )
    }

    override fun takePersistableGrant(reference: String): Boolean {
        val uri = runCatching { reference.toUri() }.getOrNull() ?: return true
        if (uri.scheme != "content") return true
        val taken = runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            true
        }.getOrDefault(false)
        if (!taken) {
            SafeLog.w(TAG, "Persistable grant refused for a Takeout source")
        }
        return taken
    }

    override fun realFile(reference: String): File? {
        val direct = File(reference)
        if (direct.isFile && direct.canRead()) return direct
        val uri = runCatching { reference.toUri() }.getOrNull() ?: return null
        if (uri.scheme != "content") return null
        val path = DocumentTreePaths.documentToFilePath(context, uri) ?: return null
        return File(path).takeIf { it.isFile && it.canRead() }
    }

    override fun openStream(reference: String): InputStream? {
        val direct = File(reference)
        if (direct.isFile) return runCatching { direct.inputStream() }.getOrNull()
        val uri = runCatching { reference.toUri() }.getOrNull() ?: return null
        return runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()
    }

    override fun listFolder(reference: String): List<TakeoutFolderFile> {
        val dir = File(reference)
        if (dir.isDirectory) {
            return dir.walkTopDown()
                .maxDepth(MAX_DEPTH)
                .filter { it.isFile }
                .map { file ->
                    TakeoutFolderFile(
                        relativePath = file.relativeTo(dir).path.replace('\\', '/'),
                        reference = file.absolutePath,
                        sizeBytes = file.length(),
                        modifiedMs = file.lastModified().takeIf { it > 0 }
                    )
                }
                .toList()
        }
        val uri = runCatching { reference.toUri() }.getOrNull() ?: return emptyList()
        if (!DocumentsContract.isTreeUri(uri)) return emptyList()
        val files = mutableListOf<TakeoutFolderFile>()
        val rootId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
            ?: return emptyList()
        walkTree(uri, rootId, "", 0, files)
        return files
    }

    private fun walkTree(
        treeUri: Uri,
        parentId: String,
        prefix: String,
        depth: Int,
        out: MutableList<TakeoutFolderFile>
    ) {
        if (depth > MAX_DEPTH) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)
                ?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val documentId = cursor.getString(0) ?: continue
                        val name = cursor.getString(1) ?: continue
                        val mime = cursor.getString(2)
                        val relative = if (prefix.isEmpty()) name else "$prefix/$name"
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            walkTree(treeUri, documentId, relative, depth + 1, out)
                        } else {
                            val documentUri = DocumentsContract
                                .buildDocumentUriUsingTree(treeUri, documentId)
                            out += TakeoutFolderFile(
                                relativePath = relative,
                                reference = documentUri.toString(),
                                sizeBytes = if (cursor.isNull(3)) 0L else cursor.getLong(3),
                                modifiedMs = if (cursor.isNull(4)) {
                                    null
                                } else {
                                    cursor.getLong(4).takeIf { it > 0 }
                                }
                            )
                        }
                    }
                }
        }.onFailure { SafeLog.w(TAG, "Takeout folder listing failed", it) }
    }

    private fun queryNameSize(uri: Uri): Pair<String?, Long> {
        var name: String? = null
        var size = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    if (!cursor.isNull(0)) name = cursor.getString(0)
                    if (!cursor.isNull(1)) size = cursor.getLong(1)
                }
            }
        }
        return name to size
    }

    private fun treeDisplayName(uri: Uri): String {
        val documentId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
        return documentId?.substringAfterLast('/')?.substringAfterLast(':')
            ?.takeIf { it.isNotBlank() } ?: "Takeout folder"
    }

    private companion object {
        const val TAG = "TakeoutSourceAccess"
        const val MAX_DEPTH = 8
    }
}
