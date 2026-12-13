package com.drdisagree.teledrive.presentation.platform

import android.content.Context
import com.drdisagree.teledrive.domain.model.LauncherIcon

/**
 * Our Cloud Storage has a single monochrome launcher icon, so there is
 * nothing to switch. Kept as a no-op for call-site compatibility.
 */
object LauncherIconSwitcher {

    val supportedIcons: List<LauncherIcon> = listOf(LauncherIcon.CLASSIC)

    fun apply(context: Context, icon: LauncherIcon) {
        // Single icon: no alias switching.
    }
}
