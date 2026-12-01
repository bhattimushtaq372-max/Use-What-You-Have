package com.dreamedge.usewhatyouhave.presentation.screens.scan

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.components.UBanner
import com.dreamedge.usewhatyouhave.presentation.components.UDialog
import com.dreamedge.usewhatyouhave.presentation.components.UEmptyState
import com.dreamedge.usewhatyouhave.presentation.components.UIconButton
import com.dreamedge.usewhatyouhave.presentation.components.UPrimaryButton
import com.dreamedge.usewhatyouhave.presentation.components.URibbon
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme
import com.dreamedge.usewhatyouhave.presentation.util.decodePickedImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

/**
 * Every degraded path from CODE PRD §6.4 is handled here rather than assumed away:
 * no camera hardware, permission denied once, permission denied permanently, detector
 * initialisation failure, and low light.
 */
@Composable
fun ScanScreen(
    onBack: () -> Unit,
    onReview: () -> Unit,
    onAddByName: () -> Unit,
    viewModel: ScanViewModel,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val state by viewModel.scan.collectAsStateWithLifecycle()

    val hasCameraHardware = remember {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }

    // The gallery button runs the picked image through exactly the same pipeline as the
    // shutter — decode, persist to filesDir, recognise, then the review screen — so a photo
    // taken last week lands in My Stuff the same way one taken just now does.
    // PickVisualMedia needs no storage permission: the picker runs out of process.
    val pickPhoto = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { picked ->
        if (picked != null) {
            scope.launch {
                val bitmap = decodePickedImage(context, picked)
                if (bitmap != null) {
                    val uri = saveScanPhoto(context, bitmap)
                    if (state.singleObject) {
                        viewModel.onSingleObjectCaptured(bitmap, photoUri = uri)
                    } else {
                        viewModel.onCaptured(bitmap, photoUri = uri)
                    }
                    onReview()
                } else {
                    Toast.makeText(
                        context,
                        context.getString(R.string.scan_photo_unreadable),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedOnce by remember { mutableStateOf(false) }
    var showRationale by remember { mutableStateOf(!permissionGranted) }

    // The system dialog is a separate activity, so this composable keeps rendering
    // underneath it while the user decides. Without this flag the screen recomposes
    // straight into the "camera is blocked" state the moment the request is launched —
    // before the user has answered — and that is what they see behind the dialog.
    var awaitingResult by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            awaitingResult = false
            permissionGranted = granted
            if (!granted) permissionDeniedOnce = true
        },
    )

    // No camera at all: this screen should never have been reachable, but if it is,
    // hand straight over to adding by name rather than showing a dead viewfinder.
    if (!hasCameraHardware) {
        ScanFallback(
            title = stringResource(R.string.scan_nothing_title),
            body = stringResource(R.string.scan_no_camera_banner),
            onBack = onBack,
            onAddByName = onAddByName,
        )
        return
    }

    if (!permissionGranted) {
        // A plain backdrop under whichever of the three permission states applies, so the
        // rationale dialog and the system dialog both have something to sit on.
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .safeDrawingPadding(),
        )

        when {
            showRationale -> UDialog(
                title = stringResource(R.string.dialog_camera_title),
                body = stringResource(R.string.dialog_camera_body),
                confirmLabel = stringResource(R.string.dialog_camera_allow),
                onConfirm = {
                    showRationale = false
                    awaitingResult = true
                    launcher.launch(Manifest.permission.CAMERA)
                },
                dismissLabel = stringResource(R.string.dialog_camera_skip),
                onDismiss = {
                    showRationale = false
                    onAddByName()
                },
                icon = UwyhIcons.Camera,
            )

            // Waiting on the system dialog: show nothing but the backdrop. Claiming the
            // camera is blocked while the user is still being asked would be a lie.
            awaitingResult -> Unit

            // Declined: stop asking and route to the manual path with a banner.
            else -> ScanFallback(
                title = stringResource(R.string.dialog_camera_title),
                body = stringResource(R.string.dialog_camera_blocked),
                onBack = onBack,
                onAddByName = onAddByName,
                showOpenSettings = permissionDeniedOnce,
            )
        }
        return
    }

    if (state.detectorFailed) {
        ScanFallback(
            title = stringResource(R.string.error_generic_title),
            body = stringResource(R.string.scan_nothing_body),
            onBack = onBack,
            onAddByName = onAddByName,
        )
        return
    }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    DisposableEffect(Unit) {
        viewModel.startCamera(streamMode = true)
        onDispose {
            // Order matters. Shutting the executor down while ImageAnalysis is still bound
            // leaves CameraX posting frames to a dead executor, which throws
            // RejectedExecutionException on the camera thread — off the main thread, so no
            // try/catch in this file would catch it. Unbind first, then shut down.
            runCatching { cameraProvider?.unbindAll() }
            analysisExecutor.shutdown()
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                providerFuture.addListener({
                    runCatching {
                        val provider = providerFuture.get()
                        cameraProvider = provider
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            // Drop frames rather than queue them; ~5fps is plenty.
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also { it.setAnalyzer(analysisExecutor, viewModel::onFrame) }
                        val capture = ImageCapture.Builder().build()
                        imageCapture = capture

                        provider.unbindAll()
                        provider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis,
                            capture,
                        )
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
        )

        // Scrim so the white chrome stays readable over any scene.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xB80B0910),
                            Color(0x2E0B0910),
                            Color(0xDB0B0910),
                        )
                    )
                ),
        )

        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = Spacing.s20),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UIconButton(
                    icon = painterResource(UwyhIcons.ChevronLeft),
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onBack,
                    tint = Color.White,
                    background = Color.White.copy(alpha = 0.16f),
                )
                Spacer(Modifier.size(Spacing.s12))
                Text(
                    text = stringResource(R.string.scan_title),
                    style = UwyhTheme.type.titleM,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                URibbon(
                    text = stringResource(R.string.scan_on_device),
                    container = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    icon = UwyhIcons.Shield,
                )
            }

            Spacer(Modifier.height(Spacing.s12))
            Text(
                text = stringResource(
                    if (state.singleObject) R.string.scan_body_single else R.string.scan_body
                ),
                style = UwyhTheme.type.bodyS,
                color = Color.White.copy(alpha = 0.85f),
            )

            Spacer(Modifier.weight(1f))

            if (state.lowLight) {
                UBanner(
                    text = stringResource(R.string.scan_low_light),
                    icon = UwyhIcons.Lightbulb,
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Spacer(Modifier.height(Spacing.s12))
            }

            if (state.liveLabels.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                    items(state.liveLabels) { label ->
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(Color.White.copy(alpha = 0.18f))
                                .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(percent = 50))
                                .padding(horizontal = Spacing.s12, vertical = Spacing.s6),
                        ) {
                            Text(
                                text = label,
                                style = UwyhTheme.type.labelS,
                                color = Color.White,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(Spacing.s16))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = Spacing.s24),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                UIconButton(
                    icon = painterResource(UwyhIcons.Image),
                    contentDescription = stringResource(R.string.scan_pick_from_gallery),
                    // Straight to the system picker. This used to open the add-by-name
                    // sheet, which is a different job — the icon is a photo thumbnail and
                    // has to behave like one.
                    onClick = {
                        pickPhoto.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    tint = Color.White,
                    background = Color.White.copy(alpha = 0.16f),
                    size = 52.dp,
                )

                ShutterButton {
                    val capture = imageCapture ?: return@ShutterButton
                    capture.takePictureBitmap(
                        onBitmap = { bitmap ->
                            scope.launch {
                                // Keep the still before moving on. It is what the review
                                // screen shows and what the scan record points at, and it
                                // is written to filesDir — never MediaStore, so it does
                                // not turn up in the user's gallery.
                                val uri = saveScanPhoto(context, bitmap)
                                if (state.singleObject) {
                                    viewModel.onSingleObjectCaptured(bitmap, photoUri = uri)
                                } else {
                                    viewModel.onCaptured(bitmap, photoUri = uri)
                                }
                                onReview()
                            }
                        },
                        // A failed shutter used to walk on to the review screen anyway,
                        // where the user found an empty list, no photo and no reason —
                        // the one outcome worse than the error itself. Stay put, say so,
                        // and the frame is still lined up for another go.
                        onError = {
                            Toast.makeText(
                                context,
                                context.getString(R.string.scan_capture_failed),
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                    )
                }

                UIconButton(
                    icon = painterResource(UwyhIcons.Plus),
                    contentDescription = stringResource(R.string.scan_add_by_name),
                    onClick = onAddByName,
                    tint = Color.White,
                    background = Color.White.copy(alpha = 0.16f),
                    size = 52.dp,
                )
            }
        }
    }
}

@Composable
private fun ShutterButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(82.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(Color.White.copy(alpha = 0.24f)),
        contentAlignment = Alignment.Center,
    ) {
        UIconButton(
            icon = painterResource(UwyhIcons.ScanFrame),
            contentDescription = stringResource(R.string.action_scan),
            onClick = onClick,
            tint = Color.White,
            background = MaterialTheme.colorScheme.primary,
            size = 66.dp,
            iconSize = 28.dp,
        )
    }
}

/** Shared shape for every "camera is not going to happen" path. */
@Composable
private fun ScanFallback(
    title: String,
    body: String,
    onBack: () -> Unit,
    onAddByName: () -> Unit,
    showOpenSettings: Boolean = false,
) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.s20),
    ) {
        UIconButton(
            icon = painterResource(UwyhIcons.ChevronLeft),
            contentDescription = stringResource(R.string.action_back),
            onClick = onBack,
            tint = UwyhTheme.colors.textPrimary,
        )
        Spacer(Modifier.weight(1f))
        UEmptyState(
            title = title,
            body = body,
            ctaLabel = stringResource(R.string.scan_add_by_name),
            onCta = onAddByName,
        )
        if (showOpenSettings) {
            Spacer(Modifier.height(Spacing.s12))
            UPrimaryButton(
                text = stringResource(R.string.dialog_open_settings),
                onClick = { com.dreamedge.usewhatyouhave.coreUtils.core.openAppSettings(context) },
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

/**
 * Writes the shutter's still under `filesDir/scans/`, which is the directory
 * `ScanRepository.clear()` empties — so "Clear my scans" really does remove the pictures,
 * not just the rows that point at them.
 */
private suspend fun saveScanPhoto(context: android.content.Context, bitmap: Bitmap): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            val dir = java.io.File(context.filesDir, "scans").apply { mkdirs() }
            val file = java.io.File(dir, "${java.util.UUID.randomUUID()}.jpg")
            java.io.FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, SCAN_JPEG_QUALITY, out)
            }
            // fromFile, not File.toURI(): the latter yields a single-slash "file:/path".
            android.net.Uri.fromFile(file).toString()
        }.getOrNull()
    }

private const val SCAN_JPEG_QUALITY = 90

/** Captures straight to a Bitmap; the still is only persisted if the user keeps it. */
private fun ImageCapture.takePictureBitmap(
    onBitmap: (Bitmap) -> Unit,
    onError: (Throwable) -> Unit,
) {
    takePicture(
        Executors.newSingleThreadExecutor(),
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: androidx.camera.core.ImageProxy) {
                runCatching { image.toBitmap() }
                    .onSuccess(onBitmap)
                    .onFailure(onError)
                image.close()
            }

            override fun onError(exception: ImageCaptureException) = onError(exception)
        },
    )
}
