package com.drdisagree.teledrive.core.common

import android.util.Log

// Logging must never crash the caller: android.util.Log throws "Stub!" in
// local unit tests, and a failed log line is never worth failing an operation
// (e.g. TakeoutZipReader.scanZip promises a Result, not an exception).
internal actual fun logDebug(tag: String, message: String) {
    runCatching { Log.d(tag, message) }
}

internal actual fun logWarn(tag: String, message: String, throwable: Throwable?) {
    runCatching { Log.w(tag, message, throwable) }
}

internal actual fun logError(tag: String, message: String, throwable: Throwable?) {
    runCatching { Log.e(tag, message, throwable) }
}
