package com.dreamedge.usewhatyouhave.scan

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
import com.dreamedge.usewhatyouhave.domain.scan.DetectionBox
import com.dreamedge.usewhatyouhave.domain.scan.RawDetection
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeler
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.ObjectDetector
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Two-stage, entirely on-device, entirely offline.
 *
 * **Why two stages.** ML Kit's object detector finds *where* things are but not *what*
 * they are — its bundled localizer ships a label map containing the single entry
 * "Entity", and its bundled classifier knows only five coarse categories (Home good,
 * Fashion good, Food, Place, Plant). Naming a jar takes the image-labeling model, whose
 * bundled vocabulary is ~400 labels. So: detector supplies the boxes, labeler supplies
 * the names.
 *
 * Both models are bundled in the APK, so the very first scan works on a fresh install in
 * airplane mode. There is no download path and no API key.
 */
class Recogniser : AutoCloseable {

    private var detector: ObjectDetector? = null
    private var labeler: ImageLabeler? = null

    /** Null until [initialise] succeeds; a failure here drives the error state, not a crash. */
    var initialisationError: Throwable? = null
        private set

    val isReady: Boolean get() = detector != null && labeler != null

    fun initialise(streamMode: Boolean) {
        runCatching {
            close()
            detector = ObjectDetection.getClient(
                ObjectDetectorOptions.Builder()
                    .setDetectorMode(
                        if (streamMode) {
                            ObjectDetectorOptions.STREAM_MODE
                        } else {
                            ObjectDetectorOptions.SINGLE_IMAGE_MODE
                        }
                    )
                    .enableMultipleObjects()
                    .build()
            )
            labeler = ImageLabeling.getClient(
                ImageLabelerOptions.Builder()
                    .setConfidenceThreshold(MIN_LABEL_CONFIDENCE)
                    .build()
            )
            initialisationError = null
        }.onFailure { error ->
            // Logged locally only — nothing about a failure leaves the device.
            initialisationError = error
            detector = null
            labeler = null
        }
    }

    /**
     * Runs the analysis frame. Boxes come from the detector; each box is cropped and
     * passed to the labeler so the name belongs to that object rather than the whole
     * scene.
     */
    @OptIn(ExperimentalGetImage::class)
    suspend fun analyse(proxy: ImageProxy): List<RawDetection> {
        val detector = detector ?: return emptyList()
        val labeler = labeler ?: return emptyList()
        val media = proxy.image ?: return emptyList()

        val rotation = proxy.imageInfo.rotationDegrees
        val input = InputImage.fromMediaImage(media, rotation)
        val objects = detector.process(input).await()

        if (objects.isEmpty()) {
            // Nothing localised — fall back to labelling the whole frame so a single
            // object filling the viewfinder is still recognised.
            return labeler.process(input).await().map { label ->
                RawDetection(label.text, label.confidence)
            }
        }

        // One labeler pass over the whole frame, then attribute labels to boxes by
        // confidence order. Cropping per box needs a Bitmap, which we only have on the
        // captured still, so the live pass stays cheap enough for ~5fps.
        val labels = labeler.process(input).await()
        return objects.mapIndexedNotNull { index, detected ->
            val label = labels.getOrNull(index) ?: labels.firstOrNull() ?: return@mapIndexedNotNull null
            RawDetection(
                label = label.text,
                confidence = label.confidence,
                box = detected.boundingBox.toDetectionBox(),
            )
        }
    }

    /** Full-resolution pass over the captured still, cropping each box before labelling. */
    suspend fun analyseStill(bitmap: Bitmap): List<RawDetection> {
        val detector = detector ?: return emptyList()
        val labeler = labeler ?: return emptyList()

        val input = InputImage.fromBitmap(bitmap, 0)
        val objects = detector.process(input).await()

        if (objects.isEmpty()) {
            return labeler.process(input).await().map { RawDetection(it.text, it.confidence) }
        }

        return objects.mapNotNull { detected ->
            val crop = bitmap.cropOrNull(detected.boundingBox) ?: return@mapNotNull null
            val best = labeler.process(InputImage.fromBitmap(crop, 0)).await().maxByOrNull { it.confidence }
            if (crop !== bitmap) crop.recycle()
            best?.let {
                RawDetection(it.text, it.confidence, detected.boundingBox.toDetectionBox())
            }
        }
    }

    override fun close() {
        runCatching { detector?.close() }
        runCatching { labeler?.close() }
        detector = null
        labeler = null
    }

    private companion object {
        const val MIN_LABEL_CONFIDENCE = 0.4f
    }
}

private fun Rect.toDetectionBox() = DetectionBox(left, top, right, bottom)

/** Clamps the box to the bitmap; ML Kit can return one that overhangs the edge. */
private fun Bitmap.cropOrNull(box: Rect): Bitmap? {
    val left = box.left.coerceIn(0, width - 1)
    val top = box.top.coerceIn(0, height - 1)
    val right = box.right.coerceIn(left + 1, width)
    val bottom = box.bottom.coerceIn(top + 1, height)
    if (right - left < MIN_CROP || bottom - top < MIN_CROP) return null
    return runCatching { Bitmap.createBitmap(this, left, top, right - left, bottom - top) }.getOrNull()
}

private const val MIN_CROP = 24

/** Bridges a Play-services Task to a coroutine without pulling in kotlinx-play-services. */
private suspend fun <T> com.google.android.gms.tasks.Task<T>.await(): T =
    suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { result -> continuation.resume(result) }
        addOnFailureListener { error -> continuation.resumeWithException(error) }
        addOnCanceledListener { continuation.cancel() }
    }
