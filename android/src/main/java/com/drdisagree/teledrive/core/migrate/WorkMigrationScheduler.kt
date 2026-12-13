package com.drdisagree.teledrive.core.migrate

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager

class WorkMigrationScheduler(
    private val context: Context
) : MigrationScheduler {

    override fun kick(sessionId: String, wifiOnly: Boolean, chargingOnly: Boolean) {
        val request = OneTimeWorkRequestBuilder<MigrationWorker>()
            .setInputData(MigrationWorker.inputData(sessionId))
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(
                        if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
                    )
                    .setRequiresCharging(chargingOnly)
                    .build()
            )
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()
        // Appending is safe: a second run reconciles and exits if the first finished
        // the session, and a gate-held run re-enqueues itself behind its own work.
        WorkManager.getInstance(context).enqueueUniqueWork(
            MigrationWorker.UNIQUE_NAME,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            request
        )
    }

    override fun cancel(sessionId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(MigrationWorker.UNIQUE_NAME)
    }
}
