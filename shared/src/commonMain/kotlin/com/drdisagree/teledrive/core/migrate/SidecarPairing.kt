package com.drdisagree.teledrive.core.migrate

/**
 * Pairs media files with their JSON sidecars inside one Takeout directory.
 *
 * Google's naming is mostly `<file>.json` or `<file>.supplemental-metadata.json`, but
 * long names are truncated, duplicate files move their `(1)` suffix across the
 * extension in the sidecar name (`IMG(1).jpg` pairs with `IMG.jpg(1).json`), and
 * `-edited` versions share the original's sidecar. The sidecar's own `title` field is
 * the authoritative original filename and rescues truncated names. Anything ambiguous
 * is left unpaired and counted as a warning; it never blocks the item.
 */
object SidecarPairing {

    data class Result(
        /** Media name to sidecar name. An edited file may share its original's sidecar. */
        val pairs: Map<String, String>,
        val unpairedSidecars: List<String>,
        val warnings: Int
    )

    private val duplicateSuffix = Regex("""^(.*)\((\d+)\)(\.[^.]+)$""")
    private val editedSuffix = Regex("""^(.*)-edited(\(\d+\))?(\.[^.]+)$""", RegexOption.IGNORE_CASE)

    fun pair(
        mediaNames: List<String>,
        sidecars: Map<String, TakeoutSidecar?>
    ): Result {
        val media = mediaNames.distinct()
        val sidecarNames = sidecars.keys.toList()
        val pairs = mutableMapOf<String, String>()
        val claimed = mutableSetOf<String>()
        var warnings = 0

        fun claim(mediaName: String, sidecarName: String) {
            pairs[mediaName] = sidecarName
            claimed += sidecarName
        }

        val sidecarByLower = sidecarNames.groupBy { it.lowercase() }
        fun findSidecar(candidate: String): String? =
            if (candidate in sidecars) {
                candidate
            } else {
                sidecarByLower[candidate.lowercase()]?.singleOrNull()
            }

        // 1. Exact names.
        for (name in media) {
            val exact = listOf("$name.json", "$name.supplemental-metadata.json")
                .firstNotNullOfOrNull { findSidecar(it)?.takeIf { found -> found !in claimed } }
            if (exact != null) claim(name, exact)
        }

        // 2. Duplicate suffix moved across the extension, both directions.
        for (name in media) {
            if (name in pairs) continue
            val candidates = suffixMigrationCandidates(name)
            val found = candidates.firstNotNullOfOrNull { candidate ->
                findSidecar(candidate)?.takeIf { it !in claimed }
            }
            if (found != null) claim(name, found)
        }

        // 3. The sidecar's title is the original filename; this rescues truncation.
        val unclaimedByTitle = sidecarNames
            .filter { it !in claimed }
            .mapNotNull { sidecar -> sidecars[sidecar]?.title?.let { title -> title to sidecar } }
            .groupBy({ it.first }, { it.second })
        for (name in media) {
            if (name in pairs) continue
            val candidates = unclaimedByTitle[name].orEmpty().filter { it !in claimed }
            when {
                candidates.size == 1 -> claim(name, candidates.single())
                candidates.size > 1 -> warnings++
            }
        }

        // 4. Truncated sidecar names: what is left is a prefix of the full candidate.
        for (name in media) {
            if (name in pairs) continue
            val fullCandidates = listOf("$name.json", "$name.supplemental-metadata.json")
            val matches = sidecarNames.filter { sidecar ->
                sidecar !in claimed && sidecar.length >= MIN_TRUNCATED_LENGTH &&
                        fullCandidates.any { full ->
                            full.startsWith(sidecar.removeSuffix(".json")) &&
                                    sidecar.endsWith(".json")
                        }
            }
            when {
                matches.size == 1 -> claim(name, matches.single())
                matches.size > 1 -> warnings++
            }
        }

        // 5. Edited versions fall back to the original's sidecar, shared not claimed.
        for (name in media) {
            if (name in pairs) continue
            val base = editedBaseOf(name) ?: continue
            val shared = pairs[base]
                ?: listOf("$base.json", "$base.supplemental-metadata.json")
                    .firstNotNullOfOrNull { findSidecar(it) }
            if (shared != null) {
                pairs[name] = shared
                claimed += shared
            }
        }

        return Result(
            pairs = pairs,
            unpairedSidecars = sidecarNames.filter { it !in claimed },
            warnings = warnings
        )
    }

    /** `IMG(1).jpg` also answers to `IMG.jpg(1).json`; plain `IMG.jpg` to `IMG(1).jpg.json`. */
    internal fun suffixMigrationCandidates(mediaName: String): List<String> {
        val duplicate = duplicateSuffix.matchEntire(mediaName)
        if (duplicate != null) {
            val (base, number, extension) = duplicate.destructured
            return listOf(
                "$base$extension($number).json",
                "$base$extension.supplemental-metadata($number).json",
                "$base$extension($number).supplemental-metadata.json"
            )
        }
        val dot = mediaName.lastIndexOf('.')
        if (dot <= 0) return emptyList()
        val base = mediaName.substring(0, dot)
        val extension = mediaName.substring(dot)
        return (1..MAX_DUPLICATE_INDEX).flatMap { number ->
            listOf(
                "$base($number)$extension.json",
                "$base($number)$extension.supplemental-metadata.json"
            )
        }
    }

    internal fun editedBaseOf(mediaName: String): String? {
        val match = editedSuffix.matchEntire(mediaName) ?: return null
        val (base, _, extension) = match.destructured
        return base + extension
    }

    fun isSidecarName(name: String): Boolean =
        name.endsWith(".json", ignoreCase = true) &&
                !name.equals("metadata.json", ignoreCase = true)

    fun isAlbumMetadataName(name: String): Boolean =
        name.equals("metadata.json", ignoreCase = true)

    private const val MIN_TRUNCATED_LENGTH = 24
    private const val MAX_DUPLICATE_INDEX = 9
}
