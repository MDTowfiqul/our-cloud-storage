package com.drdisagree.teledrive.domain.model

enum class TransferType {
    UPLOAD,
    DOWNLOAD,
    BACKUP,
    RESTORE,
    MIGRATION;

    val isIncoming: Boolean
        get() = this == DOWNLOAD || this == RESTORE
}
