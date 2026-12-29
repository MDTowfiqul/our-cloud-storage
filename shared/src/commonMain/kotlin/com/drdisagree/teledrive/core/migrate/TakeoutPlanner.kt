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
    val warnings: Int,
    /** Every entry seen across all sources, recognized or not. Never silent. */
    val totalEntries: Int = 0,
    val sourceEntryCounts: List<Int> = emptyList(),
    /** Most common top folders ("Takeout/Mail"), for zero-result diagnosis. */
    val topFolders: List<String> = emptyList(),
    /**
     * Media-like entries that were NOT recognized as Google Photos. Non-zero
     * means part of the picked export was not imported, so the report must
     * never claim the source is safe to delete.
     */
    val ignoredMediaEntries: Int = 0,
    val ignoredMediaBytes: Long = 0,
    /** Folders holding ignored media, largest first: "Takeout/Drive (12, 3.1 GB)" style counts only. */
    val ignoredMediaFolders: List<String> = emptyList()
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
        val ignoredMedia = mutableListOf<TakeoutEntry>()
        var missing = 0
        var warnings = 0

        // Evidence is global across parts: a zip part may hold media whose
        // sidecars (or album metadata) landed in another part, and vice versa.
        val roots = detectRoots(sources)
        val globalBodies = mutableMapOf<String, String>()
        for (source in sources) globalBodies.putAll(source.jsonBodies)
        val pairedSidecarPaths = mutableSetOf<String>()
        val acceptedSidecarPaths = mutableSetOf<String>()

        for (source in sources) {
            val rooted = source.entries.mapNotNull { entry ->
                val relative = roots.relative(entry.path)
                if (relative == null) {
                    ignored++
                    if (isMediaName(fileNameOf(entry.path))) {
                        ignoredMedia += entry
                    }
                    null
                } else {
                    entry to relative
                }
            }
            val byDirectory = rooted.groupBy { (_, relative) ->
                relative.substringBeforeLast('/', "")
            }
            for ((directory, entries) in byDirectory) {
                val media = entries.filter { (entry, _) -> isMediaName(fileNameOf(entry.path)) }
                // Sidecars for this directory from every part, not just this one.
                val fullDir = entries.firstOrNull()?.first?.path
                    ?.replace('\\', '/')?.substringBeforeLast('/', "").orEmpty()
                val globalSidecars = roots.sidecarsByDirectory[fullDir].orEmpty()
                val sidecarEntries = entries.filter { (entry, _) ->
                    SidecarPairing.isSidecarName(fileNameOf(entry.path))
                }
                sidecarEntries.forEach { (entry, _) -> acceptedSidecarPaths += entry.path }
                val albumMetadata = entries.firstOrNull { (entry, _) ->
                    SidecarPairing.isAlbumMetadataName(fileNameOf(entry.path))
                }
                val hasAlbumMetadata = albumMetadata != null ||
                        roots.albumMetadataDirectories.contains(fullDir)
                ignored += entries.size - media.size - sidecarEntries.size -
                        if (albumMetadata != null) 1 else 0

                val classification = classify(directory, hasAlbumMetadata, roots.knownRoot)
                val sidecarsByName = globalSidecars.associateWith { path ->
                    globalBodies[path]?.let(TakeoutSidecarParser::parse)
                }.mapKeys { (path, _) -> fileNameOf(path) }
                val pairing = SidecarPairing.pair(
                    mediaNames = media.map { (entry, _) -> fileNameOf(entry.path) },
                    sidecars = sidecarsByName
                )
                pairing.pairs.values.forEach { name ->
                    globalSidecars.firstOrNull { fileNameOf(it) == name }
                        ?.let { pairedSidecarPaths += it }
                }
                warnings += pairing.warnings

                val albumName = if (classification.kind == OccurrenceKind.ALBUM) {
                    val title = albumMetadata?.let { (entry, _) ->
                        globalBodies[entry.path]?.let(TakeoutSidecarParser::albumTitle)
                    } ?: roots.albumTitles[fullDir]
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

        val topFolders = sources.flatMap { it.entries }
            .groupingBy { entry ->
                segmentsOf(entry.path).take(2).joinToString("/")
                    .ifEmpty { "(root)" }
            }
            .eachCount().entries
            .sortedByDescending { it.value }
            .take(8)
            .map { "${it.key} (${it.value})" }

        return TakeoutPlan(
            items = items,
            albumNames = items.mapNotNull { it.albumName }.distinct().sorted(),
            ignoredEntries = ignored,
            unpairedSidecars = (acceptedSidecarPaths - pairedSidecarPaths).size,
            missingSidecars = missing,
            warnings = warnings,
            totalEntries = sources.sumOf { it.entries.size },
            sourceEntryCounts = sources.map { it.entries.size },
            topFolders = topFolders,
            ignoredMediaEntries = ignoredMedia.size,
            ignoredMediaBytes = ignoredMedia.sumOf { it.sizeBytes },
            ignoredMediaFolders = ignoredMedia
                .groupingBy { entry ->
                    segmentsOf(entry.path).dropLast(1).take(3)
                        .joinToString("/").ifEmpty { "(root)" }
                }
                .eachCount().entries
                .sortedByDescending { it.value }
                .take(8)
                .map { "${it.key} (${it.value})" }
        )
    }

    private data class Classification(
        val kind: OccurrenceKind,
        val albumName: String? = null,
        val archived: Boolean = false,
        val trashed: Boolean = false
    )

    private fun classify(
        directory: String,
        hasAlbumMetadata: Boolean,
        knownRoot: Boolean
    ): Classification {
        val first = directory.substringBefore('/').trim()
        return when {
            first.isEmpty() -> Classification(OccurrenceKind.CANONICAL)
            // An album named "Eid 2023" is still an album: metadata wins.
            hasAlbumMetadata ->
                Classification(OccurrenceKind.ALBUM, albumName = first)

            isYearFolder(first) -> Classification(OccurrenceKind.CANONICAL)
            first.lowercase() in archiveNames ->
                Classification(OccurrenceKind.CANONICAL, archived = true)

            first.lowercase() in trashNames ->
                Classification(OccurrenceKind.CANONICAL, trashed = true)

            // Under a recognized Google Photos root, any other folder is an
            // album. Under an evidence-detected (localized) root, an album
            // folder carries metadata.json; a folder without one is a
            // localized year/archive/trash folder, i.e. canonical.
            knownRoot ->
                Classification(OccurrenceKind.ALBUM, albumName = first)

            else -> Classification(OccurrenceKind.CANONICAL)
        }
    }

    private class Roots(
        /** Prefixes (segment lists) that are a Google Photos folder. */
        private val photosRoots: List<List<String>>,
        /** True when a root was recognized by name, not only by evidence. */
        val knownRoot: Boolean,
        /** Directories proven to be Photos folders by sidecar/album evidence. */
        private val evidenceDirectories: Set<List<String>>,
        private val shallowSources: Boolean,
        val sidecarsByDirectory: Map<String, List<String>>,
        val albumMetadataDirectories: Set<String>,
        val albumTitles: Map<String, String>
    ) {
        /** Path relative to the Photos root, or null when not Photos content. */
        fun relative(path: String): String? {
            val segments = segmentsOf(path)
            if (segments.isEmpty()) return null
            for (root in photosRoots) {
                if (segments.size > root.size &&
                    segments.subList(0, root.size) == root
                ) {
                    return segments.drop(root.size).joinToString("/")
                }
            }
            val directory = segments.dropLast(1)
            // Evidence folder itself or nested inside one: keep the evidence
            // folder's own name as the classification folder.
            val evidence = evidenceDirectories
                .filter { directory.size >= it.size &&
                        directory.subList(0, it.size) == it }
                .maxByOrNull { it.size }
            if (evidence != null) {
                return segments.drop(evidence.size - 1).joinToString("/")
            }
            if (shallowSources && segments.size <= 2 &&
                (isMediaName(segments.last()) ||
                        segments.last().endsWith(".json", ignoreCase = true))
            ) {
                return segments.joinToString("/")
            }
            return null
        }
    }

    /**
     * Finds the Google Photos root(s) in any layout: `Takeout/Google Photos/…`,
     * localized product folders (Google Fotos, Google ফটো, …), no prefix, or a
     * folder name we do not know at all — the last is proven by content:
     * media paired with photoTakenTime sidecars, or album metadata.json.
     * Other Takeout products (Mail, Drive, …) have neither, so they stay
     * ignored rather than guessed at.
     */
    private fun detectRoots(sources: List<TakeoutSourceScan>): Roots {
        val photosRoots = mutableSetOf<List<String>>()
        var knownRoot = false
        val evidenceDirectories = mutableSetOf<List<String>>()
        val sidecarsByDirectory = mutableMapOf<String, MutableList<String>>()
        val albumMetadataDirectories = mutableSetOf<String>()
        val albumTitles = mutableMapOf<String, String>()

        // Per-directory media/sidecar inventory across all parts.
        val mediaByDirectory = mutableMapOf<List<String>, MutableList<String>>()
        val sidecarNamesByDirectory = mutableMapOf<List<String>, MutableList<String>>()
        val takenTimeDirectories = mutableSetOf<List<String>>()
        for (source in sources) {
            for (entry in source.entries) {
                val segments = segmentsOf(entry.path)
                if (segments.isEmpty()) continue
                val directory = segments.dropLast(1)
                val name = segments.last()
                when {
                    isMediaName(name) ->
                        mediaByDirectory.getOrPut(directory) { mutableListOf() } += name

                    SidecarPairing.isSidecarName(name) -> {
                        if (source.jsonBodies[entry.path]
                                ?.contains("\"photoTakenTime\"") == true
                        ) {
                            takenTimeDirectories += directory
                        }
                        sidecarNamesByDirectory.getOrPut(directory) { mutableListOf() } += name
                        sidecarsByDirectory.getOrPut(
                            directory.joinToString("/")
                        ) { mutableListOf() } += entry.path
                    }

                    SidecarPairing.isAlbumMetadataName(name) -> {
                        val body = source.jsonBodies[entry.path]
                        val title = body?.let(TakeoutSidecarParser::albumTitle)
                        if (title != null || body?.contains("\"albumData\"") == true) {
                            albumMetadataDirectories += directory.joinToString("/")
                            if (title != null) {
                                albumTitles[directory.joinToString("/")] = title
                            }
                            evidenceDirectories += directory
                        }
                    }
                }
                val gpIndex = segments.indexOfFirst {
                    it.lowercase() in googlePhotosNames
                }
                if (gpIndex >= 0 && gpIndex < segments.lastIndex) {
                    photosRoots += segments.subList(0, gpIndex + 1)
                    knownRoot = true
                }
            }
        }

        for ((directory, media) in mediaByDirectory) {
            if (directory.isEmpty()) continue
            val sidecars = sidecarNamesByDirectory[directory].orEmpty()
            val pairedByName = media.any { name ->
                sidecars.any { it.startsWith("$name.", ignoreCase = true) ||
                        it.startsWith(name, ignoreCase = true) }
            }
            // A bare year in a folder name is not proof (Drive has those);
            // the "Photos from YYYY" shape or paired sidecars are.
            val yearLike = isYearFolder(directory.last().trim())
            // A sidecar body carrying photoTakenTime beside media proves a
            // Photos folder even when names do not pair (truncation, renames).
            val bodyProof = directory in takenTimeDirectories
            if (pairedByName || yearLike || bodyProof) {
                evidenceDirectories += directory
            }
        }

        // One evidence folder proves its product parent is the Photos root
        // (Takeout/<product>/<folder>), so sibling year/album folders whose
        // sidecars are missing or in another part still count. Previously
        // 2+ were required, which could recognize only the album folders
        // carrying metadata.json and silently ignore every canonical year
        // folder beside them. A lone evidence folder directly under
        // "Takeout" (parent size 1) does not promote the whole export:
        // other products live there too.
        val evidenceParents = evidenceDirectories
            .filter { it.size >= 2 }
            .map { it.dropLast(1) }
            .toSet()
        for (parent in evidenceParents) {
            photosRoots += parent
        }
        // Year folder at the top: the source root itself is the Photos folder.
        val extractedRoot =
            evidenceDirectories.any { it.size == 1 && isYearFolder(it.single()) }
        if (extractedRoot) {
            photosRoots.add(emptyList())
        }

        val allSegments = sources.flatMap { source ->
            source.entries.map { segmentsOf(it.path) }
        }
        val shallow = allSegments.isNotEmpty() && allSegments.all { segments ->
            segments.size <= 2 &&
                    (isMediaName(segments.last()) ||
                            segments.last().endsWith(".json", ignoreCase = true))
        }

        return Roots(
            photosRoots = photosRoots.sortedByDescending { it.size },
            // Extracted/shallow layouts: unknown folders are albums, as
            // before. Only evidence-detected localized roots need the
            // metadata.json test to tell albums from year folders.
            knownRoot = knownRoot || extractedRoot || shallow,
            evidenceDirectories = evidenceDirectories,
            shallowSources = shallow,
            sidecarsByDirectory = sidecarsByDirectory,
            albumMetadataDirectories = albumMetadataDirectories,
            albumTitles = albumTitles
        )
    }

    /** "Photos from 2023", localized variants, Bengali digits included. */
    internal fun isYearFolder(name: String): Boolean {
        val ascii = name.map { char ->
            if (char in '০'..'৯') ('0' + (char - '০')) else char
        }.joinToString("")
        return yearFolder.matches(ascii.trim()) ||
                yearInName.containsMatchIn(ascii)
    }

    private val yearInName = Regex("""(?<!\d)(19|20)\d{2}(?!\d)""")

    private val googlePhotosNames = setOf(
        "google photos", "google fotos", "google foto", "google foto's",
        "google fotoğraflar", "google фото", "google フォト", "google 포토",
        "google 相簿", "google 相册", "google फ़ोटो", "google ফটো",
        "গুগল ফটো", "صور google", "google الصور", "google zdjęcia",
        "google foto's", "google fényképek", "google φωτογραφίες",
        "google תמונות", "google รูปภาพ", "google ảnh", "google foto's"
    )

    private val archiveNames = setOf(
        "archive", "archiv", "archivo", "arquivo", "archief", "আর্কাইভ",
        "архив", "アーカイブ", "보관함", "存档", "封存"
    )

    private val trashNames = setOf(
        "trash", "papierkorb", "papelera", "lixeira", "corbeille",
        "prullenbak", "ট্র্যাশ", "корзина", "ゴミ箱", "휴지통", "回收站",
        "垃圾桶", "çöp kutusu", "kosz"
    )

    internal fun segmentsOf(path: String): List<String> =
        path.replace('\\', '/').split('/').filter { it.isNotEmpty() && it != "." }


    private fun fileNameOf(path: String): String =
        path.replace('\\', '/').substringAfterLast('/')
}
