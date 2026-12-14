package com.drdisagree.teledrive.core.migrate

import android.app.Notification
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.drdisagree.teledrive.R
import com.drdisagree.teledrive.core.common.AppNotifications
import com.drdisagree.teledrive.core.telegram.TelegramSession
import com.drdisagree.teledrive.data.local.dao.ImportDao
import com.drdisagree.teledrive.domain.model.migration.ImportProvider
import com.drdisagree.teledrive.domain.model.migration.ImportSessionStatus
import com.drdisagree.teledrive.domain.model.migration.MigrationCounts
import com.drdisagree.teledrive.domain.model.migration.MigrationOptions
import kotlinx.serialization.json.Json

/**
 * Long-running orchestrator host. The transfer queue does the uploading under its own
 * foreground service; this worker extracts, dedupes, registers and makes album or
 * folder copies, and survives process death and reboot through WorkManager plus
 * item reconciliation.
 */
class MigrationWorker(
    appContext: Context,
    params: WorkerParameters,
    private val orchestrator: MigrationOrchestrator,
    private val importDao: ImportDao,
    private val scheduler: MigrationScheduler,
    private val appNotifications: AppNotifications,
    private val telegramSession: TelegramSession
) : CoroutineWorker(appContext, params) {

    /** Provider display name for notifications, once the session is loaded. */
    @Volatile
    private var providerName: String? = null

    override suspend fun doWork(): Result {
        val sessionId = inputData.getString(KEY_SESSION_ID) ?: return Result.success()
        val session = importDao.sessionById(sessionId) ?: return Result.success()
        if (session.status != ImportSessionStatus.RUNNING) return Result.success()
        providerName = providerDisplayName(session.optionsJson)
        if (!telegramSession.ensureReady()) return Result.retry()
        appNotifications.createChannels()
        runCatching { setForeground(getForegroundInfo()) }

        var lastNotified = -1
        val outcome = orchestrator.run(
            sessionId = sessionId,
            isStopped = { isStopped },
            onProgress = { counts ->
                if (counts.settled != lastNotified) {
                    lastNotified = counts.settled
                    runCatching {
                        setForegroundAsync(foregroundInfo(progressNotification(counts)))
                    }
                }
            }
        )
        return when (outcome) {
            MigrationRunOutcome.DONE -> {
                notifyFinished(sessionId)
                Result.success()
            }

            MigrationRunOutcome.STOPPED -> Result.success()
            MigrationRunOutcome.INTERRUPTED -> Result.retry()
            MigrationRunOutcome.GATE_HELD -> {
                val options = runCatching {
                    Json.decodeFromString(
                        MigrationOptions.serializer(),
                        importDao.sessionById(sessionId)?.optionsJson.orEmpty()
                    )
                }.getOrDefault(MigrationOptions())
                // Re-enqueue behind this run with Wi-Fi/charging constraints; the
                // system wakes it when they pass, across reboot too.
                scheduler.kick(sessionId, options.wifiOnly, options.chargingOnly)
                Result.success()
            }
        }
    }

    override suspend fun getForegroundInfo(): ForegroundInfo =
        foregroundInfo(
            baseNotification()
                .setContentTitle(migrationTitle())
                .setProgress(0, 0, true)
                .build()
        )

    private fun migrationTitle(): String {
        val provider = providerName
        return if (provider == null) {
            applicationContext.getString(R.string.notification_migration_title_generic)
        } else {
            applicationContext.getString(
                R.string.notification_migration_provider_title,
                provider
            )
        }
    }

    private fun progressNotification(counts: MigrationCounts): Notification =
        baseNotification()
            .setContentTitle(migrationTitle())
            .setContentText(
                applicationContext.getString(
                    R.string.notification_migration_progress,
                    counts.settled,
                    counts.total
                )
            )
            .setProgress(counts.total.coerceAtLeast(1), counts.settled, false)
            .build()

    private suspend fun notifyFinished(sessionId: String) {
        val counts = orchestrator.countsOf(sessionId)
        val session = importDao.sessionById(sessionId) ?: return
        if (session.status == ImportSessionStatus.CANCELLED) return
        val provider = providerDisplayName(session.optionsJson)
        val title = if (counts.failed == 0) {
            applicationContext.getString(
                R.string.notification_migration_provider_complete,
                provider
            )
        } else {
            applicationContext.getString(
                R.string.notification_migration_complete_failures,
                counts.failed
            )
        }
        appNotifications.notifyBackupResult(
            title = title,
            message = applicationContext.getString(
                R.string.notification_migration_progress,
                counts.settled,
                counts.total
            )
        )
    }

    private fun providerDisplayName(optionsJson: String): String {
        val provider = runCatching {
            Json.decodeFromString(MigrationOptions.serializer(), optionsJson)
        }.getOrDefault(MigrationOptions()).provider
        return if (provider == ImportProvider.OTHER) {
            "ZIP file"
        } else {
            provider.rootFolderName
        }
    }

    private fun baseNotification(): NotificationCompat.Builder =
        NotificationCompat.Builder(applicationContext, AppNotifications.CHANNEL_TRANSFERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

    private fun foregroundInfo(notification: Notification): ForegroundInfo {
        val id = AppNotifications.NOTIFICATION_ID_TRANSFER_QUEUE + 100
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(id, notification)
        }
    }

    companion object {
        const val UNIQUE_NAME = "google_photos_migration"
        const val KEY_SESSION_ID = "session_id"

        fun inputData(sessionId: String) = workDataOf(KEY_SESSION_ID to sessionId)
    }
}
