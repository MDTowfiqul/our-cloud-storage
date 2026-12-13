package com.drdisagree.teledrive.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "import_sources",
    foreignKeys = [
        ForeignKey(
            entity = ImportSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId", "reference"], unique = true)]
)
data class ImportSourceEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    /** Content URI string on Android, plain path for a real file or folder. */
    val reference: String,
    val displayName: String,
    val sizeBytes: Long,
    /** ZIP or FOLDER. */
    val kind: String,
    val grantPersisted: Boolean = false,
    val addedAt: Long
)
