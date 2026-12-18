package com.example.letsgoapp.core.storage

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream

object DownloadFileWriter {
    fun saveXlsxToDownloads(context: Context, inputStream: InputStream, filename: String) {
        val outputStream = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                put(
                    MediaStore.MediaColumns.MIME_TYPE,
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                )
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = context.contentResolver.insert(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                contentValues
            ) ?: throw IOException("MediaStore tidak dapat membuat berkas unduhan.")
            context.contentResolver.openOutputStream(uri)
                ?: throw IOException("Berkas unduhan tidak dapat dibuka untuk ditulis.")
        } else {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            FileOutputStream(File(downloadsDir, filename))
        }

        inputStream.use { source ->
            outputStream.use { destination -> source.copyTo(destination) }
        }
    }
}
