package com.drdisagree.teledrive.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.drdisagree.teledrive.core.migrate.OccurrenceKind
import com.drdisagree.teledrive.domain.model.migration.ImportItemState

@Entity(
    tableName = "import_items",
    foreignKeys = [
        ForeignKey(
            entity = ImportSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["sessionId", "sourceKey"], unique = true),
        Index(value = ["sessionId", "state"]),
        Index("contentHash")
    ]
)
data class ImportItemEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val sourceId: String,
    val sourceKey: String,
    val entryPath: String,
    val entryIndex: Int,
    val fileName: String,
    val sizeBytes: Long,
    val entryTimeMs: Long?,
    val kind: OccurrenceKind,
    val albumName: String?,
    val archived: Boolean = false,
    val trashed: Boolean = false,
    val state: ImportItemState = ImportItemState.PLANNED,
    val contentHash: String? = null,
    /** The drive file holding the canonical copy, once known. */
    val canonicalFileId: String? = null,
    /** The drive file holding this item's album copy, once made. */
    val albumFileId: String? = null,
    val stagedPath: String? = null,
    // Sidecar snapshot, so resume never needs to re-read the archive for metadata.
    val sidecarTakenMs: Long? = null,
    val sidecarCreationMs: Long? = null,
    val favorited: Boolean = false,
    val description: String? = null,
    val geoLatitude: Double? = null,
    val geoLongitude: Double? = null,
    val geoAltitude: Double? = null,
    val peopleJson: String? = null,
    val warning: String? = null,
    val error: String? = null,
    val attempts: Int = 0,
    val metadataTruncated: Boolean = false,
    val revivedFromTrash: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)
