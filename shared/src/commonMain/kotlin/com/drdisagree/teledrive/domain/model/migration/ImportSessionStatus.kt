package com.drdisagree.teledrive.domain.model.migration

enum class ImportSessionStatus {
    RUNNING,
    PAUSED,
    COMPLETED,
    COMPLETED_WITH_FAILURES,
    CANCELLED,
    FAILED;

    val isActive: Boolean
        get() = this == RUNNING || this == PAUSED

    val isTerminal: Boolean
        get() = !isActive
}
