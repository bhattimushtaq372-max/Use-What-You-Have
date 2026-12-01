package com.dreamedge.usewhatyouhave.data.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/**
 * The one entry point `:app` uses. Keeps [MyDataExporter] and its DTOs internal to
 * `:data`, so the app layer only knows "produce a shareable file".
 */
class ExportMyDataUseCase internal constructor(
    private val context: Context,
    private val exporter: MyDataExporter,
) {

    /**
     * Writes the export and returns a chooser ready to launch, or null if the file could
     * not be produced.
     *
     * The URI is a `content://` from our own FileProvider scoped to `cacheDir/exports`,
     * granted read permission for this one send. No other directory is reachable.
     */
    suspend operator fun invoke(): Intent? {
        val file = exporter.export() ?: return null
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull() ?: return null

        val send = Intent(Intent.ACTION_SEND).apply {
            type = if (file.extension.equals("zip", ignoreCase = true)) ZIP else JSON
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, null).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /** Re-imports a previously exported file. Additive; it never wipes existing data. */
    suspend fun import(file: File): ImportResult? = exporter.import(file)

    private companion object {
        const val JSON = "application/json"
        const val ZIP = "application/zip"
    }
}
