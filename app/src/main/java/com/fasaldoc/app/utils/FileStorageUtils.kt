package com.fasaldoc.app.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream

object FileStorageUtils {
    fun saveBitmapToInternalStorage(context: Context, bitmap: Bitmap, fileName: String): String {
        val imagesDir = File(context.filesDir, "images")
        if (!imagesDir.exists()) imagesDir.mkdirs()
        val safeFileName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val imageFile = File(imagesDir, safeFileName)
        FileOutputStream(imageFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, stream)
        }
        return imageFile.absolutePath
    }

    fun loadBitmapFromPath(path: String): Bitmap? {
        val file = File(path)
        return if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
    }

    fun deleteImageFile(path: String): Boolean {
        val file = File(path)
        return file.exists() && file.delete()
    }
}
