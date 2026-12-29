package com.drdisagree.teledrive.core.migrate

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.files.FileNameUtils
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream

data class WantedEntry(
    val itemId: String,
    val entryPath: String,
    val fileName: String
)

sealed interface ExtractResult {
    data class Staged(val file: File, val sizeBytes: Long, val sha256: String) : ExtractResult
    data class Failed(val reason: String) : ExtractResult
}

/**
 * Reads Takeout sources without extracting whole archives. A zip that resolves to a
 * real file gets ZipFile random access: planning reads headers and sidecars only, and
 * entries extract on demand in any order. A streamed zip (cloud provider) is read
 * sequentially; planning inflates through media bodies, extraction picks wanted
 * entries in encounter order in one pass. Entry names are never used as filesystem
 * paths, so a hostile archive cannot write outside the staging directory.
 *
 * All functions block on I/O; call them on an IO dispatcher.
 */
class TakeoutZipReader(
    private val sourceAccess: TakeoutSourceAccess
) {

    fun scanZip(
        info: TakeoutSourceInfo,
        sourceIndex: Int,
        onProgress: (entriesSeen: Int) -> Unit = {},
        // Generic archive imports have no sidecars; skip reading JSON bodies.
        readJsonBodies: Boolean = true
    ): Result<TakeoutSourceScan> {
        val real = sourceAccess.realFile(info.reference)
        val result = if (real != null) {
            scanZipFile(real, sourceIndex, onProgress, readJsonBodies)
        } else {
            val stream = sourceAccess.openStream(info.reference)
                ?: return Result.failure(
                    IllegalStateException("could not open the file")
                )
            stream.use { scanZipStream(it, sourceIndex, onProgress, readJsonBodies) }
        }
        // A zip with no entries is a failed/incomplete download, not an
        // empty library: surface it instead of a silent zero scan.
        return result.mapCatching { scan ->
            require(scan.entries.isNotEmpty()) {
                "no entries found in zip — the download may be incomplete"
            }
            scan
        }
    }

    private fun scanZipFile(
        file: File,
        sourceIndex: Int,
        onProgress: (Int) -> Unit,
        readJsonBodies: Boolean
    ): Result<TakeoutSourceScan> = runCatching {
        ZipFile(file).use { zip ->
            val entries = mutableListOf<TakeoutEntry>()
            val jsonBodies = mutableMapOf<String, String>()
            val enumeration = zip.entries()
            var index = 0
            while (enumeration.hasMoreElements()) {
                val entry = enumeration.nextElement()
                if (!entry.isDirectory) {
                    entries += entry.toTakeoutEntry(index)
                    if (readJsonBodies && isJsonEntry(entry.name) &&
                        entry.size in 0..MAX_JSON_BYTES
                    ) {
                        zip.getInputStream(entry).use { input ->
                            jsonBodies[entry.name] = input.readBytes()
                                .toString(Charsets.UTF_8)
                        }
                    }
                }
                index++
                if (index % PROGRESS_EVERY == 0) onProgress(index)
            }
            TakeoutSourceScan(sourceIndex, entries, jsonBodies)
        }
    }.onFailure { SafeLog.w(TAG, "Zip scan failed for ${file.name}", it) }

    private fun scanZipStream(
        stream: InputStream,
        sourceIndex: Int,
        onProgress: (Int) -> Unit,
        readJsonBodies: Boolean
    ): Result<TakeoutSourceScan> = runCatching {
        val entries = mutableListOf<TakeoutEntry>()
        val jsonBodies = mutableMapOf<String, String>()
        ZipInputStream(stream.buffered()).use { zip ->
            var index = 0
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory) {
                    // Streamed entries may not know their size up front; count media
                    // bytes while skipping so the plan still has real totals.
                    if (readJsonBodies && isJsonEntry(entry.name)) {
                        val bytes = zip.readBytesCapped(MAX_JSON_BYTES)
                        jsonBodies[entry.name] = bytes.toString(Charsets.UTF_8)
                        entries += TakeoutEntry(
                            path = entry.name,
                            sizeBytes = entry.size.takeIf { it >= 0 } ?: bytes.size.toLong(),
                            entryTimeMs = entry.time.takeIf { it > 0 },
                            index = index
                        )
                    } else {
                        val counted = zip.skipCounting()
                        entries += TakeoutEntry(
                            path = entry.name,
                            sizeBytes = entry.size.takeIf { it >= 0 } ?: counted,
                            entryTimeMs = entry.time.takeIf { it > 0 },
                            index = index
                        )
                    }
                }
                zip.closeEntry()
                index++
                if (index % PROGRESS_EVERY == 0) onProgress(index)
            }
        }
        TakeoutSourceScan(sourceIndex, entries, jsonBodies)
    }.onFailure { SafeLog.w(TAG, "Streamed zip scan failed", it) }

    /** An extracted tree: entries are the files themselves, sidecars read in place. */
    fun scanFiles(
        files: List<TakeoutFolderFile>,
        sourceIndex: Int,
        readJsonBodies: Boolean = true
    ): TakeoutSourceScan {
        val entries = files.mapIndexed { index, file ->
            TakeoutEntry(
                path = file.relativePath,
                sizeBytes = file.sizeBytes,
                entryTimeMs = file.modifiedMs,
                index = index
            )
        }
        val jsonBodies = mutableMapOf<String, String>()
        for (file in if (readJsonBodies) files else emptyList()) {
            if (isJsonEntry(file.relativePath) && file.sizeBytes in 0..MAX_JSON_BYTES) {
                val body = runCatching {
                    sourceAccess.openStream(file.reference)?.use { input ->
                        input.readBytesCapped(MAX_JSON_BYTES).toString(Charsets.UTF_8)
                    }
                }.getOrNull()
                if (body != null) jsonBodies[file.relativePath] = body
            }
        }
        return TakeoutSourceScan(sourceIndex, entries, jsonBodies)
    }

    fun extractFromZip(
        info: TakeoutSourceInfo,
        wanted: List<WantedEntry>,
        stagingDir: File
    ): Map<String, ExtractResult> {
        if (wanted.isEmpty()) return emptyMap()
        stagingDir.mkdirs()
        val real = sourceAccess.realFile(info.reference)
        return if (real != null) {
            extractFromZipFile(real, wanted, stagingDir)
        } else {
            val stream = sourceAccess.openStream(info.reference)
                ?: return wanted.associate {
                    it.itemId to ExtractResult.Failed(SOURCE_UNAVAILABLE)
                }
            stream.use { extractFromZipStream(it, wanted, stagingDir) }
        }
    }

    private fun extractFromZipFile(
        file: File,
        wanted: List<WantedEntry>,
        stagingDir: File
    ): Map<String, ExtractResult> {
        val results = mutableMapOf<String, ExtractResult>()
        val remaining = wanted.groupBy { it.entryPath }
            .mapValues { ArrayDeque(it.value) }
            .toMutableMap()
        runCatching {
            ZipFile(file).use { zip ->
                val enumeration = zip.entries()
                while (enumeration.hasMoreElements() && remaining.isNotEmpty()) {
                    val entry = enumeration.nextElement()
                    val queue = remaining[entry.name] ?: continue
                    val want = queue.removeFirst()
                    if (queue.isEmpty()) remaining.remove(entry.name)
                    results[want.itemId] = runCatching {
                        zip.getInputStream(entry).use { input ->
                            stage(input, want, stagingDir, entry.size)
                        }
                    }.getOrElse { ExtractResult.Failed(corruptReason(it)) }
                }
            }
        }.onFailure { SafeLog.w(TAG, "Zip extraction failed for ${file.name}", it) }
        remaining.values.flatten().forEach { want ->
            results.putIfAbsent(want.itemId, ExtractResult.Failed(SOURCE_UNAVAILABLE))
        }
        return results
    }

    private fun extractFromZipStream(
        stream: InputStream,
        wanted: List<WantedEntry>,
        stagingDir: File
    ): Map<String, ExtractResult> {
        val results = mutableMapOf<String, ExtractResult>()
        val remaining = wanted.groupBy { it.entryPath }
            .mapValues { ArrayDeque(it.value) }
            .toMutableMap()
        runCatching {
            ZipInputStream(stream.buffered()).use { zip ->
                while (remaining.isNotEmpty()) {
                    val entry = zip.nextEntry ?: break
                    val queue = remaining[entry.name]
                    if (queue == null) {
                        zip.skipCounting()
                    } else {
                        val want = queue.removeFirst()
                        if (queue.isEmpty()) remaining.remove(entry.name)
                        results[want.itemId] = runCatching {
                            stage(zip, want, stagingDir, entry.size)
                        }.getOrElse { ExtractResult.Failed(corruptReason(it)) }
                    }
                    runCatching { zip.closeEntry() }
                }
            }
        }.onFailure { SafeLog.w(TAG, "Streamed zip extraction failed", it) }
        remaining.values.flatten().forEach { want ->
            results.putIfAbsent(want.itemId, ExtractResult.Failed(SOURCE_UNAVAILABLE))
        }
        return results
    }

    fun extractFromFiles(
        files: List<TakeoutFolderFile>,
        wanted: List<WantedEntry>,
        stagingDir: File
    ): Map<String, ExtractResult> {
        if (wanted.isEmpty()) return emptyMap()
        stagingDir.mkdirs()
        val byPath = files.groupBy { it.relativePath }
            .mapValues { ArrayDeque(it.value) }
        return wanted.associate { want ->
            val file = byPath[want.entryPath]?.removeFirstOrNull()
            val result = if (file == null) {
                ExtractResult.Failed(SOURCE_UNAVAILABLE)
            } else {
                runCatching {
                    val input = sourceAccess.openStream(file.reference)
                        ?: return@runCatching ExtractResult.Failed(SOURCE_UNAVAILABLE)
                    input.use { stage(it, want, stagingDir, file.sizeBytes) }
                }.getOrElse { ExtractResult.Failed(corruptReason(it)) }
            }
            want.itemId to result
        }
    }

    /** Writes one entry to a generated staging name, hashing as it goes. */
    private fun stage(
        input: InputStream,
        want: WantedEntry,
        stagingDir: File,
        expectedSize: Long
    ): ExtractResult {
        val extension = FileNameUtils.extensionOf(want.fileName)
            .takeIf { it.isNotEmpty() && it.length <= 10 }
        val target = File(
            stagingDir,
            "mig-${want.itemId}" + if (extension != null) ".$extension" else ""
        )
        val digest = MessageDigest.getInstance("SHA-256")
        var written = 0L
        try {
            target.outputStream().buffered().use { output ->
                val buffer = ByteArray(128 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    output.write(buffer, 0, read)
                    digest.update(buffer, 0, read)
                    written += read
                }
            }
        } catch (e: Exception) {
            target.delete()
            throw e
        }
        if (expectedSize >= 0 && written != expectedSize) {
            target.delete()
            return ExtractResult.Failed(
                "entry size mismatch: expected $expectedSize bytes, read $written"
            )
        }
        val hash = digest.digest().joinToString("") { "%02x".format(it) }
        return ExtractResult.Staged(target, written, hash)
    }

    private fun ZipEntry.toTakeoutEntry(index: Int): TakeoutEntry = TakeoutEntry(
        path = name,
        sizeBytes = size.coerceAtLeast(0),
        entryTimeMs = time.takeIf { it > 0 },
        index = index
    )

    private fun isJsonEntry(path: String): Boolean =
        path.substringAfterLast('/').endsWith(".json", ignoreCase = true)

    private fun corruptReason(error: Throwable): String =
        "corrupt entry: ${error.message ?: error.javaClass.simpleName}"

    companion object {
        const val SOURCE_UNAVAILABLE = "source unavailable, re-pick it to resume"
        private const val TAG = "TakeoutZipReader"
        private const val MAX_JSON_BYTES = 2L * 1024 * 1024
        private const val PROGRESS_EVERY = 200
    }
}

private fun InputStream.readBytesCapped(cap: Long): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(32 * 1024)
    var total = 0L
    while (true) {
        val read = read(buffer)
        if (read == -1) break
        total += read
        if (total <= cap) {
            out.write(buffer, 0, read)
        }
    }
    return out.toByteArray()
}

private fun InputStream.skipCounting(): Long {
    val buffer = ByteArray(128 * 1024)
    var total = 0L
    while (true) {
        val read = read(buffer)
        if (read == -1) break
        total += read
    }
    return total
}
