package com.drdisagree.teledrive.core.migrate

import java.io.File
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Synthetic Takeout fixture: two zip parts with a year folder, an album duplicate,
 * an edited pair sharing a sidecar, a (1) suffix pair, a truncated sidecar, an
 * Archive and a Trash item, a zero-byte file, and a second part repeating an item.
 * Exercises the real zip reader (random access and streamed) plus the planner.
 */
class TakeoutFixtureTest {

    @get:Rule
    val temp = TemporaryFolder()

    private class FileSourceAccess : TakeoutSourceAccess {
        override fun describe(reference: String): TakeoutSourceInfo? {
            val file = File(reference)
            if (!file.exists()) return null
            return TakeoutSourceInfo(
                reference,
                file.name,
                file.length(),
                if (file.isDirectory) TakeoutSourceKind.FOLDER else TakeoutSourceKind.ZIP
            )
        }

        override fun takePersistableGrant(reference: String): Boolean = true
        override fun realFile(reference: String): File? =
            File(reference).takeIf { it.isFile }

        override fun openStream(reference: String): InputStream? =
            File(reference).takeIf { it.isFile }?.inputStream()

        override fun listFolder(reference: String): List<TakeoutFolderFile> =
            emptyList()
    }

    /** Same files, but no real-file path: forces the streamed zip reader. */
    private class StreamOnlySourceAccess(
        private val delegate: FileSourceAccess
    ) : TakeoutSourceAccess by delegate {
        override fun realFile(reference: String): File? = null
    }

    private fun sidecar(
        title: String,
        takenSeconds: Long,
        favorited: Boolean = false,
        description: String? = null
    ): String {
        val desc = description?.let { ""","description":"$it"""" }.orEmpty()
        return """{"title":"$title","photoTakenTime":{"timestamp":"$takenSeconds"},""" +
                """"favorited":$favorited$desc,""" +
                """"geoData":{"latitude":23.810331,"longitude":90.412521}}"""
    }

    private fun writeZip(name: String, entries: List<Pair<String, ByteArray>>): File {
        // Not temp.newFile: planWith() may run twice in one test, and
        // TemporaryFolder.newFile throws if the name already exists.
        // ZipOutputStream truncates on open, so reuse is safe.
        val file = File(temp.root, name)
        ZipOutputStream(file.outputStream().buffered()).use { zip ->
            for ((path, bytes) in entries) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return file
    }

    private fun fixtureZips(): Pair<File, File> {
        val root = "Takeout/Google Photos"
        val photo = ByteArray(2_048) { 7 }
        val part1 = writeZip(
            "takeout-20240101T000000Z-001.zip",
            listOf(
                "$root/Photos from 2023/IMG_1.jpg" to photo,
                "$root/Photos from 2023/IMG_1.jpg.json" to sidecar(
                    "IMG_1.jpg", 1_672_531_200, favorited = true,
                    description = "Eid at home"
                ).toByteArray(),
                "$root/Photos from 2023/IMG_1-edited.jpg" to ByteArray(1_024) { 9 },
                "$root/Photos from 2023/IMG(1).jpg" to ByteArray(512) { 3 },
                "$root/Photos from 2023/IMG.jpg(1).json" to sidecar(
                    "IMG(1).jpg", 1_672_531_300
                ).toByteArray(),
                "$root/Family/IMG_1.jpg" to photo,
                "$root/Family/metadata.json" to
                        """{"albumData":{"title":"Family"}}""".toByteArray(),
                "$root/Archive/IMG_2.jpg" to ByteArray(256) { 5 },
                "$root/Trash/IMG_3.jpg" to ByteArray(128) { 6 },
                "$root/Photos from 2023/empty.jpg" to ByteArray(0),
                "$root/Photos from 2023/clip.mp4" to ByteArray(4_096) { 11 }
            )
        )
        val part2 = writeZip(
            "takeout-20240101T000000Z-002.zip",
            listOf(
                "$root/Photos from 2023/IMG_1.jpg" to photo,
                "$root/Photos from 2024/IMG_4.jpg" to ByteArray(777) { 13 },
                "$root/Photos from 2024/IMG_4.jpg.supplemental-metadata.json" to sidecar(
                    "IMG_4.jpg", 1_704_067_200
                ).toByteArray()
            )
        )
        return part1 to part2
    }

    private fun planWith(access: TakeoutSourceAccess): TakeoutPlan {
        val (part1, part2) = fixtureZips()
        val reader = TakeoutZipReader(access)
        val scans = listOf(part1, part2).mapIndexed { index, file ->
            reader.scanZip(access.describe(file.absolutePath)!!, index).getOrThrow()
        }
        return TakeoutPlanner.plan(scans)
    }

    @Test
    fun `fixture plans canonical album archive trash and duplicates`() {
        val plan = planWith(FileSourceAccess())
        // IMG_1 year, IMG_1-edited, IMG(1), IMG_1 album, IMG_2 archive, IMG_3 trash,
        // empty, clip, IMG_1 part2, IMG_4 = 10 occurrences.
        assertEquals(10, plan.items.size)
        assertEquals(9, plan.photoCount)
        assertEquals(1, plan.videoCount)
        assertEquals(listOf("Family"), plan.albumNames)
        assertEquals(1, plan.albumOccurrences)
        assertEquals(1, plan.archiveCount)
        assertEquals(1, plan.trashCount)
        // IMG_1 appears three times at the same size: two estimated duplicates.
        assertEquals(2, plan.estimatedDuplicates)

        val favorite = plan.items.first {
            it.fileName == "IMG_1.jpg" && it.kind == OccurrenceKind.CANONICAL &&
                    it.sourceIndex == 0
        }
        assertTrue(favorite.sidecar?.favorited == true)
        assertEquals("Eid at home", favorite.sidecar?.description)
        assertEquals(23.810331, favorite.sidecar?.geo?.latitude)

        val edited = plan.items.first { it.fileName == "IMG_1-edited.jpg" }
        assertEquals("IMG_1.jpg", edited.sidecar?.title)

        val duplicate = plan.items.first { it.fileName == "IMG(1).jpg" }
        assertEquals(1_672_531_300_000L, duplicate.sidecar?.photoTakenMs)

        val supplemental = plan.items.first { it.fileName == "IMG_4.jpg" }
        assertEquals(1_704_067_200_000L, supplemental.sidecar?.photoTakenMs)
    }

    @Test
    fun `streamed reader plans the same as random access`() {
        val random = planWith(FileSourceAccess())
        val streamed = planWith(StreamOnlySourceAccess(FileSourceAccess()))
        assertEquals(random.items.size, streamed.items.size)
        assertEquals(random.totalBytes, streamed.totalBytes)
        assertEquals(
            random.items.map { it.entryPath to it.sizeBytes },
            streamed.items.map { it.entryPath to it.sizeBytes }
        )
    }

    @Test
    fun `extraction stages bytes and hashes them`() {
        val access = FileSourceAccess()
        val (part1, _) = fixtureZips()
        val reader = TakeoutZipReader(access)
        val staging = temp.newFolder("staging")
        val results = reader.extractFromZip(
            access.describe(part1.absolutePath)!!,
            listOf(
                WantedEntry(
                    "item-1",
                    "Takeout/Google Photos/Family/IMG_1.jpg",
                    "IMG_1.jpg"
                ),
                WantedEntry(
                    "item-2",
                    "Takeout/Google Photos/Photos from 2023/empty.jpg",
                    "empty.jpg"
                ),
                WantedEntry("item-3", "Takeout/Google Photos/Nope.jpg", "Nope.jpg")
            ),
            staging
        )
        val staged = results["item-1"] as ExtractResult.Staged
        assertEquals(2_048L, staged.sizeBytes)
        assertEquals(64, staged.sha256.length)
        assertTrue(staged.file.isFile)
        assertEquals("mig-item-1.jpg", staged.file.name)

        val empty = results["item-2"] as ExtractResult.Staged
        assertEquals(0L, empty.sizeBytes)

        assertTrue(results["item-3"] is ExtractResult.Failed)
    }

    @Test
    fun `streamed extraction matches wanted entries in one pass`() {
        val access = StreamOnlySourceAccess(FileSourceAccess())
        val (part1, _) = fixtureZips()
        val reader = TakeoutZipReader(access)
        val staging = temp.newFolder("staging-stream")
        val results = reader.extractFromZip(
            access.describe(part1.absolutePath)!!,
            listOf(
                WantedEntry(
                    "a",
                    "Takeout/Google Photos/Photos from 2023/clip.mp4",
                    "clip.mp4"
                ),
                WantedEntry(
                    "b",
                    "Takeout/Google Photos/Archive/IMG_2.jpg",
                    "IMG_2.jpg"
                )
            ),
            staging
        )
        assertEquals(4_096L, (results["a"] as ExtractResult.Staged).sizeBytes)
        assertEquals(256L, (results["b"] as ExtractResult.Staged).sizeBytes)
    }

    @Test
    fun `unreadable and empty zips are errors, never silent zero`() {
        val access = FileSourceAccess()
        val reader = TakeoutZipReader(access)
        val notZip = File(temp.root, "not-a-zip.zip")
        notZip.writeBytes(ByteArray(512) { 3 })
        val corrupt = reader.scanZip(access.describe(notZip.absolutePath)!!, 0)
        assertTrue(corrupt.isFailure)

        val empty = writeZip("empty.zip", emptyList())
        val emptyResult = reader.scanZip(access.describe(empty.absolutePath)!!, 0)
        assertTrue(emptyResult.isFailure)
        assertTrue(
            emptyResult.exceptionOrNull()?.message?.contains("no entries") == true
        )

        // Streamed path must fail the same way (ZipInputStream alone would
        // happily report zero entries for garbage).
        val streamed = TakeoutZipReader(StreamOnlySourceAccess(access))
        assertTrue(
            streamed.scanZip(access.describe(notZip.absolutePath)!!, 0).isFailure
        )
        assertFalse(
            streamed.scanZip(access.describe(empty.absolutePath)!!, 0).isSuccess
        )
    }

    @Test
    fun `localized takeout layout plans through the real reader`() {
        val access = FileSourceAccess()
        val root = "Takeout/Google \u09ab\u099f\u09cb"
        val part = writeZip(
            "takeout-localized.zip",
            listOf(
                "$root/\u09e8\u09e6\u09e8\u09e9 \u09b8\u09be\u09b2\u09c7\u09b0 \u099b\u09ac\u09bf/IMG_1.jpg" to ByteArray(100) { 1 },
                "$root/\u09e8\u09e6\u09e8\u09e9 \u09b8\u09be\u09b2\u09c7\u09b0 \u099b\u09ac\u09bf/IMG_1.jpg.json" to
                        sidecar("IMG_1.jpg", 1_672_531_200).toByteArray(),
                "$root/Family/IMG_1.jpg" to ByteArray(100) { 1 },
                "$root/Family/metadata.json" to
                        """{"albumData":{"title":"Family"}}""".toByteArray(),
                "Takeout/Mail/messages.mbox" to ByteArray(999) { 2 }
            )
        )
        val reader = TakeoutZipReader(access)
        val scan = reader.scanZip(access.describe(part.absolutePath)!!, 0).getOrThrow()
        val plan = TakeoutPlanner.plan(listOf(scan))
        assertEquals(2, plan.items.size)
        assertEquals(1, plan.albumOccurrences)
        assertEquals(1, plan.ignoredEntries)
        assertEquals(5, plan.totalEntries)
        assertTrue(plan.topFolders.any { it.startsWith("Takeout/Mail") })
    }
}
