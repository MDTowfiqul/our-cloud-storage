package com.drdisagree.teledrive.core.migrate

import com.drdisagree.teledrive.domain.model.migration.MigrationOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MetadataMergeTest {

    private val now = 1_735_689_600_000L

    @Test
    fun `favorite is OR across duplicate occurrences`() {
        val merged = MetadataMerge.merge(
            existingFavorite = false,
            existingCreatedAt = 1_700_000_000_000L,
            existingExtra = CaptionExtra.Metadata(),
            incoming = TakeoutSidecar(favorited = true),
            options = MigrationOptions(),
            now = now
        )
        assertTrue(merged.favorite)
        assertTrue(merged.changed)

        val kept = MetadataMerge.merge(
            existingFavorite = true,
            existingCreatedAt = 1_700_000_000_000L,
            existingExtra = CaptionExtra.Metadata(),
            incoming = TakeoutSidecar(favorited = false),
            options = MigrationOptions(),
            now = now
        )
        assertTrue(kept.favorite)
    }

    @Test
    fun `favorites option off does not merge favorite`() {
        val merged = MetadataMerge.merge(
            existingFavorite = false,
            existingCreatedAt = 1_700_000_000_000L,
            existingExtra = CaptionExtra.Metadata(),
            incoming = TakeoutSidecar(favorited = true),
            options = MigrationOptions(favorites = false),
            now = now
        )
        assertFalse(merged.favorite)
        assertFalse(merged.changed)
    }

    @Test
    fun `earliest taken date wins`() {
        val merged = MetadataMerge.merge(
            existingFavorite = false,
            existingCreatedAt = 1_700_000_000_000L,
            existingExtra = CaptionExtra.Metadata(),
            incoming = TakeoutSidecar(photoTakenMs = 1_672_531_200_000L),
            options = MigrationOptions(),
            now = now
        )
        assertEquals(1_672_531_200_000L, merged.createdAt)
    }
}
