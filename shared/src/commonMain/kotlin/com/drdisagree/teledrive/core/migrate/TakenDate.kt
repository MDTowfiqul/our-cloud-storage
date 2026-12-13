package com.drdisagree.teledrive.core.migrate

/**
 * Taken-date precedence: sidecar photoTakenTime, then EXIF, then the sidecar's
 * creation (upload) time, then the zip entry time, then now. Every candidate is
 * sanity-clamped so a corrupt timestamp cannot scatter a photo across the gallery.
 * File bytes are never rewritten to carry the date.
 */
object TakenDate {

    private const val EARLIEST_MS = 631_152_000_000L // 1990-01-01
    private const val FUTURE_SLACK_MS = 86_400_000L

    fun plausible(millis: Long?, now: Long): Long? =
        millis?.takeIf { it >= EARLIEST_MS && it <= now + FUTURE_SLACK_MS }

    fun resolve(
        sidecar: TakeoutSidecar?,
        exifMs: Long?,
        entryTimeMs: Long?,
        now: Long
    ): Long =
        plausible(sidecar?.photoTakenMs, now)
            ?: plausible(exifMs, now)
            ?: plausible(sidecar?.creationMs, now)
            ?: plausible(entryTimeMs, now)
            ?: now

    /** Earliest plausible taken date wins when duplicate occurrences merge. */
    fun earliestOf(first: Long, second: Long, now: Long): Long =
        listOfNotNull(plausible(first, now), plausible(second, now)).minOrNull() ?: first
}
