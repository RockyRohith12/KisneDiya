package com.kisnediya.app.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import java.io.File

/**
 * Writes the flattened copy as PNG into cache/shared (never the gallery) and opens the share sheet.
 * clearShared() runs when the app starts and after each share, so no copy is left lying around.
 */
object ShareHelper {
    private fun dir(context: Context) = File(context.cacheDir, "shared").apply { mkdirs() }

    fun share(context: Context, image: Bitmap, code: String) {
        clearShared(context)
        val file = File(dir(context), "KisneDiya-$code.png")
        file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share protected copy"))
    }

    fun clearShared(context: Context) {
        dir(context).listFiles()?.forEach { it.delete() }
    }
}
