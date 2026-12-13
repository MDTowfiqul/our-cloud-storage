package com.drdisagree.teledrive.core.migrate

import com.drdisagree.teledrive.core.network.NetworkMonitor
import com.drdisagree.teledrive.core.power.PowerMonitor
import com.drdisagree.teledrive.data.local.dao.ImportDao
import com.drdisagree.teledrive.domain.model.migration.ImportSessionStatus
import com.drdisagree.teledrive.domain.model.migration.MigrationOptions
import kotlinx.serialization.json.Json

/** Reads the active session's frozen options; no session means nothing to hold. */
class DbMigrationGateProvider(
    private val importDao: ImportDao,
    private val networkMonitor: NetworkMonitor,
    private val powerMonitor: PowerMonitor
) : MigrationGateProvider {

    override suspend fun migrationAllowed(): Boolean {
        val session = importDao.activeSession() ?: return true
        if (session.status != ImportSessionStatus.RUNNING) {
            return false
        }
        val options = runCatching {
            Json.decodeFromString(MigrationOptions.serializer(), session.optionsJson)
        }.getOrDefault(MigrationOptions())
        return MigrationGate.hold(
            options,
            networkMonitor.currentStatus(),
            powerMonitor.isCharging()
        ) == null
    }
}
