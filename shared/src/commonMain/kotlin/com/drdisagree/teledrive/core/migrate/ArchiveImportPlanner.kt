package com.drdisagree.teledrive.core.migrate

import com.drdisagree.teledrive.core.files.FileNameUtils
import com.drdisagree.teledrive.domain.model.migration.ImportProvider

data class ArchivePlan(
    val provider: ImportProvider,
    val items: List<PlannedItem>,
    val ignoredEntries: Int,
    val nestedArchives: Int,
    val warnings: Int
) {
    val fileCount: Int get() = items.size
    val totalBytes: Long get() = items.sumOf { it.sizeBytes }
    val largestFileBytes: Long get() = items.maxOfOrNull { it.sizeBytes } ?: 0L

    /** Distinct target folders, counting the provider root as one. */
    val folderCount: Int
        get() = items.map { it.targetDirectory.orEmpty() }.distinct().size

    /**
     * Estimate only, from name and size. Hashing during the run is what proves a
     * duplicate; a proven duplicate is never re-uploaded, it is copied server-side
     * into each folder it belongs in.
     */
    val estimatedDuplicates: Int
        get() = items
            .groupBy { it.fileName.lowercase() to it.sizeBytes }
            .values
            .sumOf { group -> (group.size - 1).coerceAtLeast(0) }
}

/**
 * Turns scanned export ZIPs/folders into planned files for the generic provider
 * import. Pure: no I/O. Every regular file is planned (not just media), keeping
 * its folder structure relative to the provider root folder. Known export
 * wrappers are stripped so a Drive Takeout does not land in "Google Drive/Drive"
 * and a folder downloaded as "Folder.zip" does not gain a doubled "Folder" level.
 * Empty folders have no entries and are not recreated.
 */
object ArchiveImportPlanner {

    /** FolderPathResolver caps paths at 64; stay well inside it. */
    private const val MAX_DIRECTORY_DEPTH = 32

    private val junkFileNames = setOf(".ds_store", "thumbs.db", "desktop.ini")

    /**
     * @param wrapperNames per-source ZIP file name by source index; a single
     * shared top folder matching it is stripped. Picked folders are not passed:
     * their listings are already relative to the picked folder.
     */
    fun plan(
        sources: List<TakeoutSourceScan>,
        provider: ImportProvider,
        wrapperNames: Map<Int, String> = emptyMap()
    ): ArchivePlan {
        val items = mutableListOf<PlannedItem>()
        var ignored = 0
        var nestedArchives = 0
        var warnings = 0
        val seenTargets = mutableSetOf<String>()

        for (source in sources) {
            val segmented = source.entries.map { entry ->
                entry to segmentsOf(entry.path)
            }
            val stripCount = stripCount(
                provider = provider,
                paths = segmented.map { it.second },
                wrapperName = wrapperNames[source.sourceIndex]
            )
            for ((entry, segments) in segmented) {
                if (segments.isEmpty() || segments.any { it == ".." } ||
                    segments.any { it.equals("__MACOSX", ignoreCase = true) } ||
                    segments.last().lowercase() in junkFileNames
                ) {
                    ignored++
                    continue
                }
                val relative = segments.drop(stripCount)
                if (relative.isEmpty()) {
                    ignored++
                    continue
                }
                val fileName = relative.last()
                if (fileName.endsWith(".zip", ignoreCase = true)) nestedArchives++
                val directory = relative.dropLast(1)
                    .take(MAX_DIRECTORY_DEPTH)
                    .joinToString("/") { FileNameUtils.sanitize(it) }
                val warning = if (!seenTargets.add("$directory/${fileName.lowercase()}")) {
                    warnings++
                    "same folder and name as another file in the export"
                } else {
                    null
                }
                items += PlannedItem(
                    sourceIndex = source.sourceIndex,
                    entryPath = entry.path,
                    entryIndex = entry.index,
                    fileName = fileName,
                    sizeBytes = entry.sizeBytes,
                    entryTimeMs = entry.entryTimeMs,
                    kind = OccurrenceKind.CANONICAL,
                    albumName = null,
                    archived = false,
                    trashed = false,
                    sidecar = null,
                    warning = warning,
                    targetDirectory = directory
                )
            }
        }

        return ArchivePlan(
            provider = provider,
            items = items,
            ignoredEntries = ignored,
            nestedArchives = nestedArchives,
            warnings = warnings
        )
    }

    private fun segmentsOf(path: String): List<String> =
        path.replace('\\', '/')
            .split('/')
            .filter { it.isNotEmpty() && it != "." }

    /**
     * How many leading segments are export packaging rather than the user's own
     * folders. Only stripped when every entry in the source shares them, so a
     * mixed archive keeps its structure untouched.
     */
    private fun stripCount(
        provider: ImportProvider,
        paths: List<List<String>>,
        wrapperName: String?
    ): Int {
        val usable = paths.filter { it.size >= 2 }
        if (usable.isEmpty() || usable.size != paths.count { it.isNotEmpty() }) {
            // A file at the root means the top level is the user's structure.
            if (paths.any { it.size == 1 }) return 0
            if (usable.isEmpty()) return 0
        }
        fun sharedPrefix(prefix: List<String>): Boolean =
            usable.all { segments ->
                segments.size > prefix.size && prefix.indices.all { index ->
                    segments[index].equals(prefix[index], ignoreCase = true)
                }
            }

        val knownWrappers: List<List<String>> = when (provider) {
            ImportProvider.GOOGLE_DRIVE -> listOf(
                listOf("Takeout", "Drive"),
                listOf("Drive")
            )
            ImportProvider.ICLOUD -> listOf(
                listOf("iCloud Drive")
            )
            else -> emptyList()
        }
        for (wrapper in knownWrappers) {
            if (sharedPrefix(wrapper)) return wrapper.size
        }

        // "Folder.zip" containing "Folder/..." (or a picked folder whose listing
        // repeats its own name): the wrapper is packaging, not a real level.
        val wrapperBase = wrapperName
            ?.substringAfterLast('/')
            ?.removeSuffix(".zip")
            ?.removeSuffix(".ZIP")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        if (wrapperBase != null && sharedPrefix(listOf(wrapperBase))) return 1

        return 0
    }
}
