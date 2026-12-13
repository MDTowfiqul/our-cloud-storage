package com.drdisagree.teledrive.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.drdisagree.teledrive.domain.model.migration.ImportSessionStatus

@Entity(
    tableName = "import_sessions",
    indices = [Index("status"), Index("createdAt")]
)
data class ImportSessionEntity(
    @PrimaryKey val id: String,
    /** TAKEOUT today; a future Picker top-up reuses the same tables. */
    val kind: String,
    val status: ImportSessionStatus,
    val chatId: Long?,
    /** MigrationOptions as JSON, frozen at creation. */
    val optionsJson: String,
    val totalItems: Int = 0,
    val totalBytes: Long = 0,
    val createdAt: Long,
    val updatedAt: Long,
    val completedAt: Long? = null,
    val dismissed: Boolean = false,
    val lastError: String? = null
)
