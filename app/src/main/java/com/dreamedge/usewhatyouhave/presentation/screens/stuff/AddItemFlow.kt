package com.dreamedge.usewhatyouhave.presentation.screens.stuff

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.components.UDialog
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import java.io.File
import java.util.UUID

/**
 * The whole "add an item" interaction: the sheet, the camera rationale, the permission
 * request and the capture. Home, My Stuff and the scanner all open it, so the wiring lives
 * here once rather than being duplicated in three nav entries.
 *
 * The capture writes into a file we create and hand to the camera through our own
 * `FileProvider`. The obvious alternative, `TakePicturePreview`, needs no provider at all —
 * but it asks the camera app to hand a thumbnail back in the result Intent, and a great
 * many OEM camera apps simply do not, returning null. That is silent data loss: the user
 * takes a photo, comes back, and nothing happened. Writing to a file we own is the only
 * way to be sure the picture exists.
 */
@Composable
fun AddItemFlow(
    onDismiss: () -> Unit,
    viewModel: AddItemViewModel,
) {
    val context = LocalContext.current

    var showPhotoDialog by rememberSaveable { mutableStateOf(false) }
    var photoUri by rememberSaveable { mutableStateOf<String?>(null) }
    // Survives the activity being recreated while the camera app is in front.
    var pendingPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }

    val camera = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { saved ->
        val path = pendingPhotoPath
        pendingPhotoPath = null
        val file = path?.let(::File)
        when {
            saved && file != null && file.length() > 0L -> photoUri = Uri.fromFile(file).toString()
            // Cancelled, or the camera claimed success but wrote nothing: drop the empty
            // file rather than leaving 0-byte litter in filesDir.
            else -> file?.delete()
        }
    }

    fun launchCamera() {
        showPhotoDialog = false
        val file = runCatching { newItemPhotoFile(context) }.getOrNull()
        if (file == null) {
            Toast.makeText(context, R.string.add_photo_failed, Toast.LENGTH_LONG).show()
            return
        }
        pendingPhotoPath = file.absolutePath
        val target = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        runCatching { camera.launch(target) }.onFailure {
            // No camera app on the device at all.
            pendingPhotoPath = null
            file.delete()
            Toast.makeText(context, R.string.add_photo_no_camera, Toast.LENGTH_LONG).show()
        }
    }

    val permission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchCamera()
        } else {
            showPhotoDialog = false
        }
    }

    AddItemSheet(
        onDismiss = onDismiss,
        onAddPhoto = { showPhotoDialog = true },
        photoAttached = photoUri != null,
        onAdd = { id, quantity ->
            viewModel.add(id, quantity, photoUri)
            onDismiss()
        },
        onAddNew = { name, quantity, kindOf ->
            viewModel.addNew(name, quantity, photoUri, kindOf)
            onDismiss()
        },
        viewModel = viewModel,
    )

    if (showPhotoDialog) {
        UDialog(
            title = stringResource(R.string.dialog_camera_title),
            body = stringResource(R.string.dialog_camera_body),
            confirmLabel = stringResource(R.string.dialog_camera_allow),
            onConfirm = {
                val alreadyGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA,
                ) == PackageManager.PERMISSION_GRANTED

                if (alreadyGranted) {
                    launchCamera()
                } else {
                    // Left open until the result arrives, so the sheet is not revealed
                    // underneath the system dialog mid-decision.
                    permission.launch(Manifest.permission.CAMERA)
                }
            },
            dismissLabel = stringResource(R.string.dialog_camera_skip),
            onDismiss = { showPhotoDialog = false },
            icon = UwyhIcons.Camera,
        )
    }
}

/**
 * An empty file under the app's own `filesDir`, never `MediaStore` — the photo is part of
 * the user's data, not a picture in their gallery, and "Clear my items" has to be able to
 * delete it.
 */
private fun newItemPhotoFile(context: Context): File {
    val dir = File(context.filesDir, "items").apply { mkdirs() }
    return File(dir, "${UUID.randomUUID()}.jpg").apply { createNewFile() }
}
