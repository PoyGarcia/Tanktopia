package com.example.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedTankPhoto(
  val uri: Uri,
  val displayName: String,
  val savedToPublicGallery: Boolean,
)

object TankPhotoUtils {

  suspend fun savePhoto(context: Context, bitmap: Bitmap): SavedTankPhoto? = withContext(Dispatchers.IO) {
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val fileName = "Tanktopia_$stamp.png"

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val resolver = context.contentResolver
      val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Tanktopia")
        put(MediaStore.Images.Media.IS_PENDING, 1)
      }
      val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
      try {
        resolver.openOutputStream(uri)?.use { out ->
          if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
            resolver.delete(uri, null, null)
            return@withContext null
          }
        } ?: run {
          resolver.delete(uri, null, null)
          return@withContext null
        }
        val complete = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
        resolver.update(uri, complete, null, null)
        SavedTankPhoto(uri = uri, displayName = fileName, savedToPublicGallery = true)
      } catch (_: Exception) {
        runCatching { resolver.delete(uri, null, null) }
        null
      }
    } else {
      // Android 7–9 fallback: save inside app-specific Pictures directory (zero runtime permission)
      try {
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "Tanktopia").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
          if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
            file.delete()
            return@withContext null
          }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        SavedTankPhoto(uri = uri, displayName = fileName, savedToPublicGallery = false)
      } catch (_: Exception) {
        null
      }
    }
  }

  fun sharePhoto(context: Context, uri: Uri, title: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = "image/png"
      putExtra(Intent.EXTRA_STREAM, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(shareIntent, title).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
  }
}
