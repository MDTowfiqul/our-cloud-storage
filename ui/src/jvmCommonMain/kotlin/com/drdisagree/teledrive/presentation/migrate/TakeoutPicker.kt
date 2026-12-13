package com.drdisagree.teledrive.presentation.migrate

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Migration's own picker: unlike the general file picker it asks for persistable
 * URI grants, so picked Takeout parts stay readable across reboot while a multi-day
 * import resumes. References are content URI strings or plain paths.
 */
interface TakeoutPicker {

    fun pickZips(onPicked: (List<String>) -> Unit)

    fun pickFolder(onPicked: (String?) -> Unit)
}

val LocalTakeoutPicker = staticCompositionLocalOf<TakeoutPicker?> { null }
