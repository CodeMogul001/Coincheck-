package com.example.utils

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

object CardImageSaver {

    fun buildFileName(symbol: String): String {
        val safeSymbol = symbol
            .lowercase()
            .replace(Regex("[^a-z0-9]"), "")
            .ifEmpty { "token" }
        return "coincheck_${safeSymbol}_${System.currentTimeMillis()}.png"
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    suspend fun saveBitmapToPictures(
        context: Context,
        bitmap: Bitmap,
        fileName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Coincheck")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            ?: return@withContext Result.failure(IOException("Failed to create MediaStore entry."))

        return@withContext try {
            resolver.openOutputStream(uri)?.use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    throw IOException("Failed to encode PNG bitmap.")
                }
            } ?: throw IOException("Unable to open output stream.")

            val completedValues = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, completedValues, null, null)
            Result.success(uri)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            Result.failure(e)
        }
    }

    suspend fun saveBitmapToUri(
        context: Context,
        bitmap: Bitmap,
        uri: Uri
    ): Result<Uri> = withContext(Dispatchers.IO) {
        return@withContext try {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    throw IOException("Failed to encode PNG bitmap.")
                }
            } ?: throw IOException("Unable to open destination file.")
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
