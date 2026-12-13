package com.drdisagree.teledrive.core.migrate

import com.drdisagree.teledrive.domain.model.migration.MigrationOptions

/**
 * How a duplicate occurrence's metadata merges into the canonical row: favorite is
 * OR, the earliest taken date wins, the longest description wins, geo fills a gap,
 * people union. Pure, so the rules are unit-tested without a database.
 */
object MetadataMerge {

    data class Result(
        val favorite: Boolean,
        val createdAt: Long,
        val extra: CaptionExtra.Metadata,
        val changed: Boolean
    )

    fun merge(
        existingFavorite: Boolean,
        existingCreatedAt: Long,
        existingExtra: CaptionExtra.Metadata,
        incoming: TakeoutSidecar?,
        options: MigrationOptions,
        now: Long
    ): Result {
        val favorite = existingFavorite ||
                (options.favorites && incoming?.favorited == true)
        val createdAt = incoming?.photoTakenMs?.let { taken ->
            TakenDate.earliestOf(existingCreatedAt, taken, now)
        } ?: existingCreatedAt
        val extra = CaptionExtra.merge(
            existingExtra,
            CaptionExtra.fromSidecar(incoming, options)
        )
        return Result(
            favorite = favorite,
            createdAt = createdAt,
            extra = extra,
            changed = favorite != existingFavorite ||
                    createdAt != existingCreatedAt ||
                    extra != existingExtra
        )
    }
}
