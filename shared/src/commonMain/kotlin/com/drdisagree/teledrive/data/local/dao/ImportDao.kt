package com.drdisagree.teledrive.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.drdisagree.teledrive.data.local.entity.ImportItemEntity
import com.drdisagree.teledrive.data.local.entity.ImportSessionEntity
import com.drdisagree.teledrive.data.local.entity.ImportSourceEntity
import com.drdisagree.teledrive.domain.model.migration.ImportItemState
import com.drdisagree.teledrive.domain.model.migration.ImportSessionStatus
import kotlinx.coroutines.flow.Flow

/** One row per item state, for progress and report counts. */
data class ImportStateCount(
    val state: ImportItemState,
    val count: Int,
    val bytes: Long
)

@Dao
interface ImportDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: ImportSessionEntity)

    @Update
    suspend fun updateSession(session: ImportSessionEntity)

    @Query("SELECT * FROM import_sessions WHERE id = :id")
    suspend fun sessionById(id: String): ImportSessionEntity?

    @Query("SELECT * FROM import_sessions WHERE id = :id")
    fun observeSession(id: String): Flow<ImportSessionEntity?>

    @Query(
        """SELECT * FROM import_sessions WHERE status IN ('RUNNING', 'PAUSED')
           ORDER BY createdAt DESC LIMIT 1"""
    )
    suspend fun activeSession(): ImportSessionEntity?

    @Query(
        """SELECT * FROM import_sessions WHERE status IN ('RUNNING', 'PAUSED')
           ORDER BY createdAt DESC LIMIT 1"""
    )
    fun observeActiveSession(): Flow<ImportSessionEntity?>

    @Query("SELECT * FROM import_sessions ORDER BY createdAt DESC LIMIT 1")
    fun observeLatestSession(): Flow<ImportSessionEntity?>

    @Query(
        """UPDATE import_sessions SET status = :status, updatedAt = :updatedAt,
           completedAt = :completedAt, lastError = :lastError WHERE id = :id"""
    )
    suspend fun setSessionStatus(
        id: String,
        status: ImportSessionStatus,
        updatedAt: Long,
        completedAt: Long?,
        lastError: String? = null
    )

    @Query("UPDATE import_sessions SET dismissed = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun dismissSession(id: String, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSources(sources: List<ImportSourceEntity>)

    @Query("SELECT * FROM import_sources WHERE sessionId = :sessionId ORDER BY addedAt ASC")
    suspend fun sourcesOf(sessionId: String): List<ImportSourceEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertItems(items: List<ImportItemEntity>)

    @Update
    suspend fun updateItem(item: ImportItemEntity)

    @Query("SELECT * FROM import_items WHERE id = :id")
    suspend fun itemById(id: String): ImportItemEntity?

    @Query(
        """SELECT * FROM import_items WHERE sessionId = :sessionId AND state IN (:states)
           ORDER BY createdAt ASC, entryIndex ASC LIMIT :limit"""
    )
    suspend fun itemsInStates(
        sessionId: String,
        states: List<ImportItemState>,
        limit: Int
    ): List<ImportItemEntity>

    @Query(
        """SELECT state, COUNT(*) AS count, COALESCE(SUM(sizeBytes), 0) AS bytes
           FROM import_items WHERE sessionId = :sessionId GROUP BY state"""
    )
    fun observeStateCounts(sessionId: String): Flow<List<ImportStateCount>>

    @Query(
        """SELECT state, COUNT(*) AS count, COALESCE(SUM(sizeBytes), 0) AS bytes
           FROM import_items WHERE sessionId = :sessionId GROUP BY state"""
    )
    suspend fun stateCounts(sessionId: String): List<ImportStateCount>

    @Query(
        """SELECT COUNT(*) FROM import_items
           WHERE sessionId = :sessionId AND warning IS NOT NULL"""
    )
    suspend fun warningCount(sessionId: String): Int

    @Query(
        """SELECT COUNT(*) FROM import_items
           WHERE sessionId = :sessionId AND metadataTruncated = 1"""
    )
    suspend fun truncatedCount(sessionId: String): Int

    @Query(
        """SELECT COUNT(*) FROM import_items
           WHERE sessionId = :sessionId AND revivedFromTrash = 1"""
    )
    suspend fun revivedCount(sessionId: String): Int

    @Query(
        """SELECT * FROM import_items WHERE sessionId = :sessionId AND state = 'FAILED'
           ORDER BY fileName ASC LIMIT :limit"""
    )
    suspend fun failedItems(sessionId: String, limit: Int): List<ImportItemEntity>

    /** Retry puts failed items back to PLANNED; their staged bytes are long gone. */
    @Query(
        """UPDATE import_items SET state = 'PLANNED', error = NULL, stagedPath = NULL,
           updatedAt = :updatedAt WHERE sessionId = :sessionId AND state = 'FAILED'"""
    )
    suspend fun replanFailed(sessionId: String, updatedAt: Long): Int

    @Query(
        """SELECT COALESCE(SUM(sizeBytes), 0) FROM import_items
           WHERE sessionId = :sessionId AND state IN ('STAGED', 'QUEUED')"""
    )
    suspend fun stagedBytes(sessionId: String): Long

    @Query(
        """SELECT COUNT(*) FROM import_items
           WHERE sessionId = :sessionId AND state IN ('STAGED', 'QUEUED')"""
    )
    suspend fun stagedCount(sessionId: String): Int

    /** Another item in this session already carrying these bytes, if any. */
    @Query(
        """SELECT * FROM import_items
           WHERE sessionId = :sessionId AND contentHash = :contentHash AND id != :excludeId
             AND canonicalFileId IS NOT NULL
           ORDER BY createdAt ASC LIMIT 1"""
    )
    suspend fun itemByHash(
        sessionId: String,
        contentHash: String,
        excludeId: String
    ): ImportItemEntity?
}
