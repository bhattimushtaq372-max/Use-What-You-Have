package com.dreamedge.usewhatyouhave.presentation.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Decodes an image the user picked from the gallery at a size the detector can actually use.
 * Gallery originals are routinely 12 MP and ML Kit gains nothing from them, but holding one
 * costs ~48 MB.
 *
 * Shared by the Home "browse files" tile and the scanner's gallery button, which both feed
 * the same recognition pipeline.
 */
suspend fun decodePickedImage(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            decodeWithImageDecoder(context, uri)
        } else {
            decodeWithBitmapFactory(context, uri)
        }
    }.getOrNull()
}

@androidx.annotation.RequiresApi(Build.VERSION_CODES.P)
private fun decodeWithImageDecoder(context: Context, uri: Uri): Bitmap {
    val source = ImageDecoder.createSource(context.contentResolver, uri)
    return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        val longest = maxOf(info.size.width, info.size.height)
        if (longest > MAX_PICKED_PX) {
            val scale = MAX_PICKED_PX.toFloat() / longest
            decoder.setTargetSize(
                (info.size.width * scale).toInt().coerceAtLeast(1),
                (info.size.height * scale).toInt().coerceAtLeast(1),
            )
        }
        // ML Kit needs to read the pixels back, which a hardware bitmap will not allow.
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.isMutableRequired = false
    }
}

/**
 * API 24–27 has no ImageDecoder. Two passes: measure with `inJustDecodeBounds`, then decode
 * with the power-of-two `inSampleSize` that lands nearest under [MAX_PICKED_PX] — the same
 * ceiling the newer path uses, so the detector sees comparable input on every device.
 */
private fun decodeWithBitmapFactory(context: Context, uri: Uri): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, bounds)
    } ?: return null

    var sample = 1
    var longest = maxOf(bounds.outWidth, bounds.outHeight)
    while (longest / sample > MAX_PICKED_PX) sample *= 2

    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, options)
    }
}

private const val MAX_PICKED_PX = 1440
