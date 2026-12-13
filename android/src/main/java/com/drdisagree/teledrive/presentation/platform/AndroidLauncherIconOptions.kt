package com.drdisagree.teledrive.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import coil3.compose.AsyncImage
import com.drdisagree.teledrive.R
import com.drdisagree.teledrive.domain.model.LauncherIcon
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.settings_app_icon_note_android
import org.jetbrains.compose.resources.StringResource

object AndroidLauncherIconOptions : LauncherIconOptions {

    override val icons: List<LauncherIcon> = LauncherIconSwitcher.supportedIcons

    override val note: StringResource = Res.string.settings_app_icon_note_android

    @Composable
    override fun Preview(icon: LauncherIcon, modifier: Modifier) {
        AsyncImage(
            model = icon.mipmap,
            contentDescription = null,
            modifier = modifier
        )
    }

    // Our Cloud Storage has a single monochrome icon; every variant maps to it.
    private val LauncherIcon.mipmap: Int
        get() = R.mipmap.ic_launcher
}
