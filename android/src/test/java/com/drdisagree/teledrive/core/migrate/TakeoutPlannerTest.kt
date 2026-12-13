package com.drdisagree.teledrive.core.migrate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TakeoutPlannerTest {

    private fun scanOf(
        entries: List<Triple<String, Long, String?>>,
        sourceIndex: Int = 0
    ): TakeoutSourceScan {
        val takeoutEntries = entries.mapIndexed { index, (path, size, _) ->
            TakeoutEntry(path, size, entryTimeMs = 1_700_000_000_000L, index = index)
        }
        val bodies = entries.mapNotNull { (path, _, body) ->
            body?.let { path to it }
        }.toMap()
        return TakeoutSourceScan(sourceIndex, takeoutEntries, bodies)
    }

    private fun sidecarJson(
        title: String,
        takenSeconds: Long = 1_672_531_200,
        favorited: Boolean = false
    ): String =
        """{"title":"$title","photoTakenTime":{"timestamp":"$takenSeconds"},""" +
                """"favorited":$favorited}"""

    @Test
    fun `year album archive trash and other products classify`() {
        val plan = TakeoutPlanner.plan(
            listOf(
                scanOf(
                    listOf(
                        Triple(
                            "Takeout/Google Photos/Photos from 2023/IMG_1.jpg", 100L, null
                        ),
                        Triple(
                            "Takeout/Google Photos/Photos from 2023/IMG_1.jpg.json",
                            50L,
                            sidecarJson("IMG_1.jpg", favorited = true)
                        ),
                        Triple("Takeout/Google Photos/Family/IMG_1.jpg", 100L, null),
                        Triple(
                            "Takeout/Google Photos/Family/metadata.json",
                            40L,
                            """{"albumData":{"title":"Family 2023"}}"""
                        ),
                        Triple("Takeout/Google Photos/Archive/IMG_2.jpg", 90L, null),
                        Triple("Takeout/Google Photos/Trash/IMG_3.jpg", 80L, null),
                        Triple("Takeout/Google Photos/Photos from 2023/clip.mp4", 500L, null),
                        Triple("Takeout/Mail/messages.mbox", 999L, null)
                    )
                )
            )
        )
        assertEquals(5, plan.items.size)
        assertEquals(4, plan.photoCount)
        assertEquals(1, plan.videoCount)
        assertEquals(listOf("Family 2023"), plan.albumNames)
        assertEquals(1, plan.albumOccurrences)
        assertEquals(1, plan.archiveCount)
        assertEquals(1, plan.trashCount)
        assertEquals(1, plan.ignoredEntries)
        assertEquals(1, plan.estimatedDuplicates)
        val canonical = plan.items.first { it.kind == OccurrenceKind.CANONICAL }
        assertTrue(canonical.sidecar?.favorited == true)
        assertEquals(1_672_531_200_000L, canonical.sidecar?.photoTakenMs)
    }

    @Test
    fun `extracted folder without prefix still plans albums`() {
        val plan = TakeoutPlanner.plan(
            listOf(
                scanOf(
                    listOf(
                        Triple("Photos from 2024/IMG_9.jpg", 10L, null),
                        Triple("Trip/IMG_9.jpg", 10L, null),
                        Triple("Trip/IMG_10.jpg", 12L, null)
                    )
                )
            )
        )
        assertEquals(3, plan.items.size)
        assertEquals(listOf("Trip"), plan.albumNames)
        assertEquals(1, plan.estimatedDuplicates)
    }

    @Test
    fun `album only item is planned as album occurrence`() {
        val plan = TakeoutPlanner.plan(
            listOf(
                scanOf(
                    listOf(
                        Triple(
                            "Takeout/Google Photos/Solo/IMG_7.jpg", 10L, null
                        ),
                        Triple(
                            "Takeout/Google Photos/Solo/IMG_7.jpg.json",
                            10L,
                            sidecarJson("IMG_7.jpg")
                        )
                    )
                )
            )
        )
        assertEquals(1, plan.items.size)
        assertEquals(OccurrenceKind.ALBUM, plan.items.single().kind)
        assertEquals("Solo", plan.items.single().albumName)
        assertFalse(plan.items.single().archived)
    }

    @Test
    fun `missing sidecar warns but still plans`() {
        val plan = TakeoutPlanner.plan(
            listOf(
                scanOf(
                    listOf(
                        Triple(
                            "Takeout/Google Photos/Photos from 2022/IMG_5.jpg", 10L, null
                        )
                    )
                )
            )
        )
        assertEquals(1, plan.items.size)
        assertEquals(1, plan.missingSidecars)
        assertEquals("no sidecar", plan.items.single().warning)
    }
}

class TakenDateTest {

    private val now = 1_735_689_600_000L // 2025-01-01

    @Test
    fun `sidecar taken time wins over exif and entry time`() {
        val sidecar = TakeoutSidecar(
            photoTakenMs = 1_672_531_200_000L,
            creationMs = 1_700_000_000_000L
        )
        val resolved = TakenDate.resolve(
            sidecar = sidecar,
            exifMs = 1_600_000_000_000L,
            entryTimeMs = 1_710_000_000_000L,
            now = now
        )
        assertEquals(1_672_531_200_000L, resolved)
    }

    @Test
    fun `exif wins when sidecar has no taken time`() {
        val resolved = TakenDate.resolve(
            sidecar = TakeoutSidecar(creationMs = 1_700_000_000_000L),
            exifMs = 1_600_000_000_000L,
            entryTimeMs = 1_710_000_000_000L,
            now = now
        )
        assertEquals(1_600_000_000_000L, resolved)
    }

    @Test
    fun `implausible dates are clamped away`() {
        val resolved = TakenDate.resolve(
            sidecar = TakeoutSidecar(photoTakenMs = 0L),
            exifMs = now + 86_400_000L * 365,
            entryTimeMs = 1_710_000_000_000L,
            now = now
        )
        assertEquals(1_710_000_000_000L, resolved)
        assertEquals(now, TakenDate.resolve(null, null, null, now))
    }
}
