package com.drdisagree.teledrive.core.migrate

import java.io.File
import java.io.InputStream

enum class TakeoutSourceKind {
    ZIP,
    FOLDER
}

data class TakeoutSourceInfo(
    val reference: String,
    val displayName: String,
    val sizeBytes: Long,
    val kind: TakeoutSourceKind
)

/** One file inside a picked folder; [reference] opens it again later. */
data class TakeoutFolderFile(
    val relativePath: String,
    val reference: String,
    val sizeBytes: Long,
    val modifiedMs: Long?
)

/**
 * Platform access to picked Takeout sources. References are content URI strings or
 * plain paths. A reference that resolves to a real readable file is preferred: zip
 * random access makes planning and resume cheap. Anything else is streamed.
 */
interface TakeoutSourceAccess {

    fun describe(reference: String): TakeoutSourceInfo?

    /** Keeps a content URI readable across reboot. True when access will persist. */
    fun takePersistableGrant(reference: String): Boolean

    fun realFile(reference: String): File?

    fun openStream(reference: String): InputStream?

    /** Recursive listing of a picked folder; empty when it cannot be read. */
    fun listFolder(reference: String): List<TakeoutFolderFile>
}

/** Schedules the orchestrator worker; implemented with WorkManager on Android. */
interface MigrationScheduler {

    fun kick(sessionId: String, wifiOnly: Boolean, chargingOnly: Boolean)

    fun cancel(sessionId: String)
}
