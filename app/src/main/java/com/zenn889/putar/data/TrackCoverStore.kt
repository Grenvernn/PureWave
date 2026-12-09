package com.zenn889.putar.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Store a bounded private copy so the original gallery photo can move or disappear. */
internal suspend fun importTrackCover(context: Context, uri: Uri): File = withContext(Dispatchers.IO) {
    require(uri.scheme == "content")
    val request = ImageRequest.Builder(context).data(uri).size(640, 640)
        .allowHardware(false).build()
    val result = context.imageLoader.execute(request) as? SuccessResult
        ?: throw IOException("Gambar tidak bisa dibaca")
    val folder = File(context.filesDir, "track-covers").apply { mkdirs() }
    val photo = File.createTempFile("cover-", ".jpg", folder)
    try {
        photo.outputStream().use {
            if (!result.drawable.toBitmap().compress(Bitmap.CompressFormat.JPEG, 88, it)) {
                throw IOException("Gagal menyimpan gambar")
            }
        }
        photo
    } catch (e: Exception) {
        photo.delete()
        throw e
    }
}
