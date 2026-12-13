package com.drdisagree.teledrive.core.migrate

import com.drdisagree.teledrive.domain.model.migration.MigrationOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptionExtraTest {

    @Test
    fun `people are off by default and description geo on`() {
        val sidecar = TakeoutSidecar(
            description = "Eid at home",
            geo = GeoPoint(23.810331, 90.412521),
            people = listOf("Amina")
        )
        val metadata = CaptionExtra.fromSidecar(sidecar, MigrationOptions())
        assertEquals("Eid at home", metadata.description)
        assertEquals(23.810331, metadata.geo?.latitude)
        assertTrue(metadata.people.isEmpty())

        val withPeople = CaptionExtra.fromSidecar(
            sidecar,
            MigrationOptions(people = true)
        )
        assertEquals(listOf("Amina"), withPeople.people)
    }

    @Test
    fun `extra round trips through text`() {
        val metadata = CaptionExtra.Metadata(
            description = "desc",
            geo = GeoPoint(23.810331, 90.412521, 12.0),
            people = listOf("Amina", "Bilal")
        )
        val restored = CaptionExtra.fromText(CaptionExtra.toText(metadata))
        assertEquals("desc", restored.description)
        assertEquals(23.810331, restored.geo?.latitude)
        assertEquals(listOf("Amina", "Bilal"), restored.people)
    }

    @Test
    fun `merge keeps longest description and unions people`() {
        val merged = CaptionExtra.merge(
            CaptionExtra.Metadata(description = "short", people = listOf("Amina")),
            CaptionExtra.Metadata(
                description = "a much longer description",
                geo = GeoPoint(1.0, 2.0),
                people = listOf("Bilal", "Amina")
            )
        )
        assertEquals("a much longer description", merged.description)
        assertEquals(1.0, merged.geo?.latitude)
        assertEquals(listOf("Amina", "Bilal"), merged.people)
    }

    @Test
    fun `reduction drops people then geo precision then description`() {
        var extra = CaptionExtra.toExtra(
            CaptionExtra.Metadata(
                description = "x".repeat(600),
                geo = GeoPoint(23.810331, 90.412521),
                people = listOf("Amina")
            )
        )
        extra = CaptionExtra.reduce(extra)!!
        assertTrue(CaptionExtra.fromExtra(extra).people.isEmpty())
        assertEquals(600, CaptionExtra.fromExtra(extra).description?.length)

        extra = CaptionExtra.reduce(extra)!!
        val reducedGeo = CaptionExtra.fromExtra(extra).geo
        assertEquals(23.81, reducedGeo?.latitude)

        extra = CaptionExtra.reduce(extra)!!
        val truncated = CaptionExtra.fromExtra(extra).description!!
        assertTrue(truncated.length < 600)
        assertTrue(truncated.endsWith(CaptionExtra.TRUNCATION_MARKER))
    }

    @Test
    fun `reduction eventually empties and then returns null`() {
        var extra = CaptionExtra.toExtra(
            CaptionExtra.Metadata(description = "hello", geo = GeoPoint(1.0, 2.0))
        )
        var steps = 0
        while (true) {
            val next = CaptionExtra.reduce(extra) ?: break
            extra = next
            steps++
            assertTrue(steps < 20)
        }
        assertTrue(extra.isEmpty())
        assertNull(CaptionExtra.reduce(emptyMap()))
    }

    @Test
    fun `truncate marks and respects the budget`() {
        val truncated = CaptionExtra.truncate("a".repeat(200), 80)
        assertEquals(80, truncated.length)
        assertTrue(truncated.endsWith(CaptionExtra.TRUNCATION_MARKER))
        assertEquals("short", CaptionExtra.truncate("short", 80))
    }
}
