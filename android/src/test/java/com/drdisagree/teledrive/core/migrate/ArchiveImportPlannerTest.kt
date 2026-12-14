package com.drdisagree.teledrive.core.migrate

import com.drdisagree.teledrive.domain.model.migration.ImportProvider
import com.drdisagree.teledrive.domain.model.migration.MigrationOptions
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchiveImportPlannerTest {

    private fun scanOf(
        entries: List<Pair<String, Long>>,
        sourceIndex: Int = 0
    ): TakeoutSourceScan = TakeoutSourceScan(
        sourceIndex = sourceIndex,
        entries = entries.mapIndexed { index, (path, size) ->
            TakeoutEntry(path, size, entryTimeMs = 1_700_000_000_000L, index = index)
        },
        jsonBodies = emptyMap()
    )

    @Test
    fun `folder structure is preserved for every file type`() {
        val plan = ArchiveImportPlanner.plan(
            listOf(
                scanOf(
                    listOf(
                        "Documents/tax/2024.pdf" to 100L,
                        "Documents/notes.txt" to 10L,
                        "Photos/IMG_1.jpg" to 500L,
                        "loose.bin" to 5L
                    )
                )
            ),
            ImportProvider.DROPBOX
        )
        assertEquals(4, plan.fileCount)
        assertEquals(615L, plan.totalBytes)
        val byName = plan.items.associateBy { it.fileName }
        assertEquals("Documents/tax", byName.getValue("2024.pdf").targetDirectory)
        assertEquals("Documents", byName.getValue("notes.txt").targetDirectory)
        assertEquals("", byName.getValue("loose.bin").targetDirectory)
        // Documents/tax, Documents, Photos, and the provider root.
        assertEquals(4, plan.folderCount)
        assertTrue(plan.items.all { it.kind == OccurrenceKind.CANONICAL })
        assertTrue(plan.items.all { it.sidecar == null && !it.archived && !it.trashed })
    }

    @Test
    fun `google drive takeout wrapper is stripped`() {
        val plan = ArchiveImportPlanner.plan(
            listOf(
                scanOf(
                    listOf(
                        "Takeout/Drive/Documents/a.docx" to 10L,
                        "Takeout/Drive/b.txt" to 10L
                    )
                )
            ),
            ImportProvider.GOOGLE_DRIVE
        )
        val byName = plan.items.associateBy { it.fileName }
        assertEquals("Documents", byName.getValue("a.docx").targetDirectory)
        assertEquals("", byName.getValue("b.txt").targetDirectory)
    }

    @Test
    fun `wrapper is not stripped when a root file shows real structure`() {
        val plan = ArchiveImportPlanner.plan(
            listOf(
                scanOf(
                    listOf(
                        "Drive/kept.txt" to 10L,
                        "root.txt" to 10L
                    )
                )
            ),
            ImportProvider.GOOGLE_DRIVE
        )
        val byName = plan.items.associateBy { it.fileName }
        assertEquals("Drive", byName.getValue("kept.txt").targetDirectory)
        assertEquals("", byName.getValue("root.txt").targetDirectory)
    }

    @Test
    fun `zip named after its single top folder is unwrapped`() {
        val plan = ArchiveImportPlanner.plan(
            sources = listOf(
                scanOf(
                    listOf(
                        "Family/a.jpg" to 10L,
                        "Family/2023/b.jpg" to 10L
                    )
                )
            ),
            provider = ImportProvider.ONEDRIVE,
            wrapperNames = mapOf(0 to "Family.zip")
        )
        val byName = plan.items.associateBy { it.fileName }
        assertEquals("", byName.getValue("a.jpg").targetDirectory)
        assertEquals("2023", byName.getValue("b.jpg").targetDirectory)
    }

    @Test
    fun `icloud drive wrapper is stripped`() {
        val plan = ArchiveImportPlanner.plan(
            listOf(scanOf(listOf("iCloud Drive/Pages/a.pages" to 10L))),
            ImportProvider.ICLOUD
        )
        assertEquals("Pages", plan.items.single().targetDirectory)
    }

    @Test
    fun `junk and unsafe paths are ignored, nested zips import as files`() {
        val plan = ArchiveImportPlanner.plan(
            listOf(
                scanOf(
                    listOf(
                        "__MACOSX/._a.txt" to 1L,
                        "Docs/.DS_Store" to 1L,
                        "Docs/Thumbs.db" to 1L,
                        "../escape.txt" to 1L,
                        "Docs/backup.zip" to 999L,
                        "Docs/real.txt" to 10L
                    )
                )
            ),
            ImportProvider.BOX
        )
        assertEquals(2, plan.fileCount)
        assertEquals(4, plan.ignoredEntries)
        assertEquals(1, plan.nestedArchives)
        assertEquals(
            setOf("backup.zip", "real.txt"),
            plan.items.map { it.fileName }.toSet()
        )
    }

    @Test
    fun `same file in two folders plans both with a duplicate estimate`() {
        // Hash dedupe during the run uploads once and copies into the second
        // folder; the planner must keep both occurrences for that to happen.
        val plan = ArchiveImportPlanner.plan(
            listOf(
                scanOf(
                    listOf(
                        "A/report.pdf" to 100L,
                        "B/report.pdf" to 100L,
                        "B/other.pdf" to 100L
                    )
                )
            ),
            ImportProvider.MEGA
        )
        assertEquals(3, plan.fileCount)
        assertEquals(1, plan.estimatedDuplicates)
        assertEquals(
            listOf("A", "B"),
            plan.items.filter { it.fileName == "report.pdf" }
                .map { it.targetDirectory }
        )
        assertEquals(0, plan.warnings)
    }

    @Test
    fun `same folder and name from two parts warns but plans both`() {
        val plan = ArchiveImportPlanner.plan(
            listOf(
                scanOf(listOf("Docs/a.txt" to 10L), sourceIndex = 0),
                scanOf(listOf("Docs/a.txt" to 12L), sourceIndex = 1)
            ),
            ImportProvider.PCLOUD
        )
        assertEquals(2, plan.fileCount)
        assertEquals(1, plan.warnings)
        assertTrue(plan.items[1].warning != null)
        // Source keys stay distinct, so the session can hold both rows.
        assertEquals(2, plan.items.map { it.sourceKey }.distinct().size)
    }

    @Test
    fun `deep paths are capped and segments sanitized`() {
        val deep = (1..40).joinToString("/") { "level$it" } + "/file.txt"
        val plan = ArchiveImportPlanner.plan(
            listOf(
                scanOf(
                    listOf(
                        deep to 10L,
                        "bad:name?/file.txt" to 10L
                    )
                )
            ),
            ImportProvider.OTHER
        )
        val deepItem = plan.items.first { it.entryPath == deep }
        assertEquals(32, deepItem.targetDirectory!!.split('/').size)
        val badItem = plan.items.first { it.entryPath.startsWith("bad") }
        assertEquals("bad_name_", badItem.targetDirectory)
    }

    @Test
    fun `backslashes and dot segments normalize`() {
        val plan = ArchiveImportPlanner.plan(
            listOf(scanOf(listOf("Docs\\Sub\\.\\a.txt" to 10L))),
            ImportProvider.DROPBOX
        )
        assertEquals("Docs/Sub", plan.items.single().targetDirectory)
        assertEquals("a.txt", plan.items.single().fileName)
    }
}

class ImportProviderOptionsTest {

    @Test
    fun `v0_2 options json without provider still decodes as google photos`() {
        val legacy = """{"albumCopies":true,"wifiOnly":true}"""
        val options = Json.decodeFromString(MigrationOptions.serializer(), legacy)
        assertEquals(ImportProvider.GOOGLE_PHOTOS, options.provider)
        assertTrue(options.wifiOnly)
    }

    @Test
    fun `provider round trips through options json`() {
        val options = MigrationOptions(providerId = ImportProvider.DROPBOX.id)
        val decoded = Json.decodeFromString(
            MigrationOptions.serializer(),
            Json.encodeToString(MigrationOptions.serializer(), options)
        )
        assertEquals(ImportProvider.DROPBOX, decoded.provider)
        assertEquals("Dropbox", decoded.provider.rootFolderName)
    }

    @Test
    fun `unknown provider id falls back to google photos`() {
        assertEquals(ImportProvider.GOOGLE_PHOTOS, ImportProvider.fromId("nope"))
        assertEquals(ImportProvider.GOOGLE_PHOTOS, ImportProvider.fromId(null))
    }
}
