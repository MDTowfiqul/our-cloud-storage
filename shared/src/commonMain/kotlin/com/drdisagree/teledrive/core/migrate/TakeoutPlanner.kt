package com.drdisagree.teledrive.core.migrate

import com.drdisagree.teledrive.core.files.FileNameUtils

/** One entry inside a source, as listed without extracting media bodies. */
data class TakeoutEntry(
    val path: String,
    val sizeBytes: Long,
    val entryTimeMs: Long?,
    /** Position inside the source, so duplicate entry names stay addressable. */
    val index: Int
)

/** Everything a scan read from one source: entry list plus sidecar bodies. */
data class TakeoutSourceScan(
    val sourceIndex: Int,
    val entries: List<TakeoutEntry>,
    /** Sidecar and album metadata bodies by entry path; media bodies are never read. */
    val jsonBodies: Map<String, String>
)

enum class OccurrenceKind {
    /** Year folder, Archive, Trash, or loose at the root: the canonical home. */
    CANONICAL,

    /** Album folder: becomes a server-side copy once the canonical upload exists. */
    ALBUM
}

data class PlannedItem(
    val sourceIndex: Int,
    val entryPath: String,
    val entryIndex: Int,
    val fileName: String,
    val sizeBytes: Long,
    val entryTimeMs: Long?,
    val kind: OccurrenceKind,
    val albumName: String?,
    val archived: Boolean,
    val trashed: Boolean,
    val sidecar: TakeoutSidecar?,
    val warning: String?,
    /**
     * Generic archive imports only: folder path relative to the provider root
     * folder, "" for the root itself. Null for Takeout items, whose folder comes
     * from the taken year / album instead. Persisted in import_items.albumName
     * for archive sessions, so no schema change was needed.
     */
    val targetDirectory: String? = null
) {
    val isVideo: Boolean
        get() = TakeoutPlanner.isVideoName(fileName)

    /** Stable inside a session; re-planning the same sources reproduces it. */
    val sourceKey: String
        get() = "$sourceIndex:$entryIndex:$entryPath"
}

data class TakeoutPlan(
    val items: List<PlannedItem>,
    val albumNames: List<String>,
    val ignoredEntries: Int,
    val unpairedSidecars: Int,
    val missingSidecars: Int,
    val warnings: Int
) {
    val photoCount: Int get() = items.count { !it.isVideo }
    val videoCount: Int get() = items.count { it.isVideo }
    val totalBytes: Long get() = items.sumOf { it.sizeBytes }
    val albumOccurrences: Int get() = items.count { it.kind == OccurrenceKind.ALBUM }
    val archiveCount: Int get() = items.count { it.archived }
    val trashCount: Int get() = items.count { it.trashed }
    val largestFileBytes: Long get() = items.maxOfOrNull { it.sizeBytes } ?: 0L

    val earliestTakenMs: Long?
        get() = items.mapNotNull { it.sidecar?.photoTakenMs }.minOrNull()

    val latestTakenMs: Long?
        get() = items.mapNotNull { it.sidecar?.photoTakenMs }.maxOrNull()

    /**
     * Estimate only, from name and size: the same photo in a year folder and albums
     * shares both. Hashing during the run is what proves a duplicate.
     */
    val estimatedDuplicates: Int
        get() = items
            .groupBy { it.fileName.lowercase() to it.sizeBytes }
            .values
            .sumOf { group -> (group.size - 1).coerceAtLeast(0) }
}

/**
 * Turns scanned sources into planned occurrences. Pure: no I/O, so the pairing,
 * classification and estimate rules are unit-tested against synthetic fixtures.
 */
object TakeoutPlanner {

    private val yearFolder = Regex("""^Photos from (\d{4})$""", RegexOption.IGNORE_CASE)

    private val imageExtensions = setOf(
        "jpg", "jpeg", "png", "gif", "webp", "heic", "heif", "bmp", "tif", "tiff",
        "dng", "cr2", "cr3", "nef", "arw", "orf", "rw2", "avif", "jxl"
    )
    private val videoExtensions = setOf(
        "mp4", "mov", "m4v", "3gp", "3gpp", "avi", "mkv", "webm", "mts", "m2ts",
        "mpg", "mpeg", "wmv", "flv"
    )
    private val audioExtensions = setOf("mp3", "m4a", "aac", "wav", "ogg", "flac", "opus")

    fun isVideoName(name: String): Boolean =
        name.substringAfterLast('.', "").lowercase() in videoExtensions

    fun isMediaName(name: String): Boolean {
        val extension = name.substringAfterLast('.', "").lowercase()
        return extension in imageExtensions || extension in videoExtensions ||
                extension in audioExtensions
    }

    fun plan(sources: List<TakeoutSourceScan>): TakeoutPlan {
        val items = mutableListOf<PlannedItem>()
        var ignored = 0
        var unpaired = 0
        var missing = 0
        var warnings = 0

        for (source in sources) {
            val stripRoot = rootStripper(source.entries)
            val rooted = source.entries.mapNotNull { entry ->
                val relative = stripRoot(entry.path)
                if (relative == null) {
                    ignored++
                    null
                } else {
                    entry to relative
                }
            }
            val byDirectory = rooted.groupBy { (_, relative) ->
                relative.substringBeforeLast('/', "")
            }
            for ((directory, entries) in byDirectory) {
                val classification = classify(directory)
                val media = entries.filter { (entry, _) -> isMediaName(fileNameOf(entry.path)) }
                val sidecarEntries = entries.filter { (entry, _) ->
                    SidecarPairing.isSidecarName(fileNameOf(entry.path))
                }
                val albumMetadata = entries.firstOrNull { (entry, _) ->
                    SidecarPairing.isAlbumMetadataName(fileNameOf(entry.path))
                }
                ignored += entries.size - media.size - sidecarEntries.size -
                        if (albumMetadata != null) 1 else 0

                val sidecarsByName = sidecarEntries.associate { (entry, _) ->
                    fileNameOf(entry.path) to
                            source.jsonBodies[entry.path]?.let(TakeoutSidecarParser::parse)
                }
                val pairing = SidecarPairing.pair(
                    mediaNames = media.map { (entry, _) -> fileNameOf(entry.path) },
                    sidecars = sidecarsByName
                )
                unpaired += pairing.unpairedSidecars.size
                warnings += pairing.warnings

                val albumName = if (classification.kind == OccurrenceKind.ALBUM) {
                    val title = albumMetadata?.let { (entry, _) ->
                        source.jsonBodies[entry.path]?.let(TakeoutSidecarParser::albumTitle)
                    }
                    FileNameUtils.sanitize(title ?: classification.albumName.orEmpty())
                } else {
                    null
                }

                val seenNames = mutableSetOf<String>()
                for ((entry, _) in media) {
                    val name = fileNameOf(entry.path)
                    val duplicateName = !seenNames.add(name)
                    val sidecarName = pairing.pairs[name]
                    val sidecar = sidecarName?.let { sidecarsByName[it] }
                    if (sidecar == null) missing++
                    val warning = when {
                        duplicateName -> "duplicate entry name in folder"
                        sidecarName != null && sidecar == null -> "sidecar unreadable"
                        sidecar == null -> "no sidecar"
                        else -> null
                    }
                    if (warning != null) warnings++
                    items += PlannedItem(
                        sourceIndex = source.sourceIndex,
                        entryPath = entry.path,
                        entryIndex = entry.index,
                        fileName = name,
                        sizeBytes = entry.sizeBytes,
                        entryTimeMs = entry.entryTimeMs,
                        kind = classification.kind,
                        albumName = albumName,
                        archived = classification.archived,
                        trashed = classification.trashed,
                        sidecar = sidecar,
                        warning = warning
                    )
                }
            }
        }

        return TakeoutPlan(
            items = items,
            albumNames = items.mapNotNull { it.albumName }.distinct().sorted(),
            ignoredEntries = ignored,
            unpairedSidecars = unpaired,
            missingSidecars = missing,
            warnings = warnings
        )
    }

    private data class Classification(
        val kind: OccurrenceKind,
        val albumName: String? = null,
        val archived: Boolean = false,
        val trashed: Boolean = false
    )

    private fun classify(directory: String): Classification {
        val first = directory.substringBefore('/').trim()
        return when {
            first.isEmpty() -> Classification(OccurrenceKind.CANONICAL)
            yearFolder.matches(first) -> Classification(OccurrenceKind.CANONICAL)
            first.equals("Archive", ignoreCase = true) ->
                Classification(OccurrenceKind.CANONICAL, archived = true)

            first.equals("Trash", ignoreCase = true) ->
                Classification(OccurrenceKind.CANONICAL, trashed = true)

            else -> Classification(OccurrenceKind.ALBUM, albumName = first)
        }
    }

    /**
     * Paths arrive as `Takeout/Google Photos/...` in zips, but an extracted folder the
     * user picked may start at `Google Photos/` or at the year folders themselves, and
     * a re-zipped export may have no prefix at all. The root is decided per source:
     * a `Google Photos` segment wins; otherwise a year/Archive/Trash folder at the top
     * means the source root is the photos folder; otherwise a shallow source of only
     * media and sidecars is albums and loose files. Anything else is another Takeout
     * product and is ignored rather than guessed at.
     */
    internal fun rootStripper(entries: List<TakeoutEntry>): (String) -> String? {
        val segmented = entries.map { entry ->
            entry.path.replace('\\', '/').split('/').filter { it.isNotEmpty() }
        }
        val hasGooglePhotos = segmented.any { segments ->
            segments.any { it.equals("Google Photos", ignoreCase = true) }
        }
        if (hasGooglePhotos) {
            return { path ->
                val segments = path.replace('\\', '/').split('/').filter { it.isNotEmpty() }
                val index = segments.indexOfFirst {
                    it.equals("Google Photos", ignoreCase = true)
                }
                if (index < 0) {
                    null
                } else {
                    segments.drop(index + 1).joinToString("/").takeIf { it.isNotEmpty() }
                }
            }
        }
        val hasYearRoot = segmented.any { segments ->
            val first = segments.firstOrNull().orEmpty()
            yearFolder.matches(first) ||
                    first.equals("Archive", ignoreCase = true) ||
                    first.equals("Trash", ignoreCase = true)
        }
        val shallowMediaOnly = segmented.isNotEmpty() && segmented.all { segments ->
            segments.size <= 2 &&
                    (isMediaName(segments.last()) ||
                            segments.last().endsWith(".json", ignoreCase = true))
        }
        if (hasYearRoot || shallowMediaOnly) {
            return { path ->
                path.replace('\\', '/').trim('/').takeIf { it.isNotEmpty() }
            }
        }
        return { null }
    }

    private fun fileNameOf(path: String): String =
        path.replace('\\', '/').substringAfterLast('/')
}
