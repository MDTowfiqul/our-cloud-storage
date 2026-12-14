package com.drdisagree.teledrive.presentation.migrate

import com.drdisagree.teledrive.domain.model.migration.ArchiveScanSummary
import com.drdisagree.teledrive.domain.model.migration.ImportProvider
import com.drdisagree.teledrive.domain.model.migration.MigrationCounts
import com.drdisagree.teledrive.domain.model.migration.MigrationOptions
import com.drdisagree.teledrive.domain.model.migration.MigrationReport
import com.drdisagree.teledrive.domain.model.migration.MigrationSession
import com.drdisagree.teledrive.domain.model.migration.TakeoutScanSummary

enum class MigrateStep {
    EXPLAIN,
    PICK,
    SUMMARY,
    OPTIONS,
    PROGRESS,
    REPORT
}

data class MigrateUiState(
    val provider: ImportProvider = ImportProvider.GOOGLE_PHOTOS,
    val step: MigrateStep = MigrateStep.EXPLAIN,
    val pickedReferences: List<String> = emptyList(),
    val scanning: Boolean = false,
    val scanSourceName: String? = null,
    val scanEntriesSeen: Int = 0,
    val summary: TakeoutScanSummary? = null,
    val archiveSummary: ArchiveScanSummary? = null,
    val options: MigrationOptions = MigrationOptions(),
    val session: MigrationSession? = null,
    val counts: MigrationCounts? = null,
    val speedBytesPerSecond: Long = 0,
    val report: MigrationReport? = null,
    val activeSession: MigrationSession? = null,
    val error: String? = null,
    val starting: Boolean = false
)
