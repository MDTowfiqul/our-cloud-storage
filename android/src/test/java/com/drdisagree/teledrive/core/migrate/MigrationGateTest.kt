package com.drdisagree.teledrive.core.migrate

import com.drdisagree.teledrive.core.network.NetworkStatus
import com.drdisagree.teledrive.domain.model.BackupHold
import com.drdisagree.teledrive.domain.model.migration.MigrationCounts
import com.drdisagree.teledrive.domain.model.migration.MigrationOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MigrationGateTest {

    @Test
    fun `wifi only holds migration on metered network`() {
        val options = MigrationOptions(wifiOnly = true)
        assertEquals(
            BackupHold.WIFI,
            MigrationGate.hold(options, NetworkStatus.METERED, charging = true)
        )
        assertNull(MigrationGate.hold(options, NetworkStatus.UNMETERED, charging = true))
    }

    @Test
    fun `charging only holds migration on battery`() {
        val options = MigrationOptions(chargingOnly = true)
        assertEquals(
            BackupHold.CHARGER,
            MigrationGate.hold(options, NetworkStatus.UNMETERED, charging = false)
        )
        assertNull(MigrationGate.hold(options, NetworkStatus.METERED, charging = true))
    }

    @Test
    fun `no options never holds`() {
        assertNull(
            MigrationGate.hold(MigrationOptions(), NetworkStatus.METERED, charging = false)
        )
    }

    @Test
    fun `staging window is bounded and a huge file stages alone`() {
        val free = 3L * 1024 * 1024 * 1024
        assertEquals(free / 3, StagingWindow.windowBytes(free))
        assertEquals(
            StagingWindow.MAX_WINDOW_BYTES,
            StagingWindow.windowBytes(100L * 1024 * 1024 * 1024)
        )
        assertEquals(
            StagingWindow.MIN_WINDOW_BYTES,
            StagingWindow.windowBytes(100L * 1024 * 1024)
        )
        val huge = 5L * 1024 * 1024 * 1024
        assertTrue(StagingWindow.canStage(0, 0, huge, free))
        assertFalse(StagingWindow.canStage(free / 3, 1, huge, free))
        assertFalse(
            StagingWindow.canStage(0, StagingWindow.MAX_STAGED_FILES, 1, free)
        )
    }

    @Test
    fun `safe to delete only when nothing failed or remains`() {
        assertTrue(
            MigrationCounts(uploaded = 10, duplicates = 2, copied = 3)
                .safeToDeleteSource
        )
        assertFalse(
            MigrationCounts(uploaded = 10, failed = 1).safeToDeleteSource
        )
        assertFalse(
            MigrationCounts(uploaded = 10, planned = 1).safeToDeleteSource
        )
        assertFalse(MigrationCounts().safeToDeleteSource)
    }

    @Test
    fun `unrecognized media blocks safe to delete`() {
        // A completed run over a partially recognized export must never
        // tell the user the source is safe to delete.
        assertTrue(MigrationOptions().sourceFullyRecognized)
        assertFalse(
            MigrationOptions(scanIgnoredMediaEntries = 400)
                .sourceFullyRecognized
        )
        assertFalse(
            MigrationOptions(scanUnreadableSources = 1)
                .sourceFullyRecognized
        )
    }
}
