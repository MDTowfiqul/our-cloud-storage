package com.drdisagree.teledrive.presentation.migrate

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.drdisagree.teledrive.presentation.platform.CallbackHolder

/**
 * SAF pickers that request persistable read grants. The grant itself is taken by
 * AndroidTakeoutSourceAccess when the source is scanned, while it is still fresh.
 */
private class OpenMultipleDocumentsPersistable :
    ActivityResultContracts.OpenMultipleDocuments() {

    override fun createIntent(context: Context, input: Array<String>): Intent =
        super.createIntent(context, input).addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        )
}

private class OpenDocumentTreePersistable :
    ActivityResultContracts.OpenDocumentTree() {

    override fun createIntent(context: Context, input: Uri?): Intent =
        super.createIntent(context, input).addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        )
}

@Composable
fun ProvideTakeoutPicker(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val zipsCallback = remember { CallbackHolder<List<String>>() }
    val zipsLauncher = rememberLauncherForActivityResult(
        OpenMultipleDocumentsPersistable()
    ) { uris ->
        uris.forEach { uri -> takeGrant(context, uri) }
        zipsCallback.fire(uris.map { it.toString() })
    }
    val folderCallback = remember { CallbackHolder<String?>() }
    val folderLauncher = rememberLauncherForActivityResult(
        OpenDocumentTreePersistable()
    ) { uri ->
        uri?.let { takeGrant(context, it) }
        folderCallback.fire(uri?.toString())
    }
    val picker = remember {
        object : TakeoutPicker {
            override fun pickZips(onPicked: (List<String>) -> Unit) {
                zipsCallback.arm(onPicked)
                zipsLauncher.launch(
                    arrayOf("application/zip", "application/x-zip-compressed", "*/*")
                )
            }

            override fun pickFolder(onPicked: (String?) -> Unit) {
                folderCallback.arm(onPicked)
                folderLauncher.launch(null)
            }
        }
    }
    CompositionLocalProvider(LocalTakeoutPicker provides picker) {
        content()
    }
}

private fun takeGrant(context: Context, uri: Uri) {
    runCatching {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
    }
}
