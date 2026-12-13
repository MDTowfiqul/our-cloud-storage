package com.drdisagree.teledrive.domain.model.migration

/**
 * One Takeout occurrence. An album occurrence that had to upload the canonical copy itself
 * passes through QUEUED and then AWAITING_COPY before its album copy is made.
 */
enum class ImportItemState {
    PLANNED,
    STAGED,
    QUEUED,
    UPLOADED,
    DUPLICATE,
    AWAITING_COPY,
    COPIED,
    FAILED,
    SKIPPED;

    val isTerminal: Boolean
        get() = this == UPLOADED || this == DUPLICATE || this == COPIED ||
                this == FAILED || this == SKIPPED

    /** Bytes for this item may still occupy the staging window. */
    val holdsStagedBytes: Boolean
        get() = this == STAGED || this == QUEUED
}
