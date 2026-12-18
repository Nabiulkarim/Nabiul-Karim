package com.example.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.local.SampleDataSeed
import java.io.File
import java.util.UUID

data class AvatarPresetOption(
  val token: String,
  val label: String,
  val drawableRes: Int,
)

object PhotoUtils {
  val presetOptions: List<AvatarPresetOption> =
    listOf(
      AvatarPresetOption(SampleDataSeed.PRESET_ARTISAN_1, "Carpenter", R.drawable.img_avatar_artisan_1),
      AvatarPresetOption(SampleDataSeed.PRESET_ELECTRICIAN, "Electrician", R.drawable.img_avatar_electrician),
      AvatarPresetOption(SampleDataSeed.PRESET_MASON, "Mason", R.drawable.img_avatar_mason),
      AvatarPresetOption(SampleDataSeed.PRESET_ARTISAN_2, "Painter", R.drawable.img_avatar_artisan_2),
      AvatarPresetOption(SampleDataSeed.PRESET_SUPERVISOR_1, "Supervisor 1", R.drawable.img_avatar_supervisor_1),
      AvatarPresetOption(SampleDataSeed.PRESET_SUPERVISOR_2, "Supervisor 2", R.drawable.img_avatar_supervisor_2),
    )

  fun resolvePresetDrawable(photoUri: String?, fallbackIsController: Boolean = false): Int? {
    return when (photoUri) {
      SampleDataSeed.PRESET_ARTISAN_1 -> R.drawable.img_avatar_artisan_1
      SampleDataSeed.PRESET_ARTISAN_2 -> R.drawable.img_avatar_artisan_2
      SampleDataSeed.PRESET_ELECTRICIAN -> R.drawable.img_avatar_electrician
      SampleDataSeed.PRESET_MASON -> R.drawable.img_avatar_mason
      SampleDataSeed.PRESET_SUPERVISOR_1 -> R.drawable.img_avatar_supervisor_1
      SampleDataSeed.PRESET_SUPERVISOR_2 -> R.drawable.img_avatar_supervisor_2
      null, "" ->
        if (fallbackIsController) R.drawable.img_avatar_supervisor_1
        else R.drawable.img_avatar_artisan_1
      else -> null
    }
  }

  fun hasCameraPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
      PackageManager.PERMISSION_GRANTED
  }

  fun createTempCameraImageUri(context: Context): Uri? {
    return runCatching {
        val dir = File(context.cacheDir, "camera").apply { if (!exists()) mkdirs() }
        val file = File(dir, "camera_${UUID.randomUUID()}.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      }
      .getOrNull()
  }

  fun copyPickedImageToInternalStorage(context: Context, sourceUri: Uri): String? {
    return runCatching {
        val dir = File(context.filesDir, "avatars").apply { if (!exists()) mkdirs() }
        val destFile = File(dir, "avatar_${UUID.randomUUID()}.jpg")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
          destFile.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        Uri.fromFile(destFile).toString()
      }
      .getOrNull()
  }

  fun loadBitmapForCrop(context: Context, sourceUri: Uri, maxSidePx: Int = 1600): Bitmap? {
    val cacheDir = File(context.cacheDir, "crop_tmp").apply { if (!exists()) mkdirs() }
    val tempFile = File(cacheDir, "crop_src_${UUID.randomUUID()}.img")

    return try {
      val copied =
        runCatching {
            if (sourceUri.scheme == "file") {
              val srcPath = sourceUri.path ?: return@runCatching false
              File(srcPath).inputStream().use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
              }
              true
            } else {
              context.contentResolver.openInputStream(sourceUri)?.use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
                true
              } ?: false
            }
          }
          .getOrDefault(false)

      if (!copied || !tempFile.exists() || tempFile.length() == 0L) {
        return null
      }

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val decoderResult =
          runCatching {
              val source = ImageDecoder.createSource(tempFile)
              ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                if (w > maxSidePx || h > maxSidePx) {
                  val scale = maxSidePx.toFloat() / maxOf(w, h).toFloat()
                  decoder.setTargetSize(
                    (w * scale).toInt().coerceAtLeast(1),
                    (h * scale).toInt().coerceAtLeast(1),
                  )
                }
              }
            }
            .getOrNull()
        if (decoderResult != null) return decoderResult
      }

      val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeFile(tempFile.absolutePath, boundsOpts)
      val rawW = boundsOpts.outWidth
      val rawH = boundsOpts.outHeight
      if (rawW <= 0 || rawH <= 0) return null

      var sampleSize = 1
      while (rawW / sampleSize > maxSidePx || rawH / sampleSize > maxSidePx) {
        sampleSize *= 2
      }

      val decodeOpts =
        BitmapFactory.Options().apply {
          inSampleSize = sampleSize
          inPreferredConfig = Bitmap.Config.ARGB_8888
        }
      val decoded = BitmapFactory.decodeFile(tempFile.absolutePath, decodeOpts) ?: return null

      val orientation =
        runCatching {
            ExifInterface(tempFile.absolutePath).getAttributeInt(
              ExifInterface.TAG_ORIENTATION,
              ExifInterface.ORIENTATION_NORMAL,
            )
          }
          .getOrDefault(ExifInterface.ORIENTATION_NORMAL)

      applyExifOrientation(decoded, orientation)
    } catch (_: Exception) {
      null
    } finally {
      tempFile.delete()
    }
  }

  fun rotateBitmap90(bitmap: Bitmap): Bitmap {
    val matrix = Matrix().apply { postRotate(90f) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
  }

  fun saveCroppedSquareBitmap(
    context: Context,
    source: Bitmap,
    srcLeft: Int,
    srcTop: Int,
    srcSize: Int,
    outputSize: Int = 512,
  ): String? {
    return runCatching {
        val safeLeft = srcLeft.coerceIn(0, (source.width - 1).coerceAtLeast(0))
        val safeTop = srcTop.coerceIn(0, (source.height - 1).coerceAtLeast(0))
        val maxAvailable = minOf(source.width - safeLeft, source.height - safeTop).coerceAtLeast(1)
        val safeSize = srcSize.coerceIn(1, maxAvailable)

        val square = Bitmap.createBitmap(source, safeLeft, safeTop, safeSize, safeSize)
        val finalBitmap =
          if (square.width != outputSize || square.height != outputSize) {
            Bitmap.createScaledBitmap(square, outputSize, outputSize, true)
          } else {
            square
          }

        val dir = File(context.filesDir, "avatars").apply { if (!exists()) mkdirs() }
        val destFile = File(dir, "avatar_${UUID.randomUUID()}.jpg")
        destFile.outputStream().use { out ->
          finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
          out.flush()
        }
        Uri.fromFile(destFile).toString()
      }
      .getOrNull()
  }

  private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
      ExifInterface.ORIENTATION_TRANSPOSE -> {
        matrix.postRotate(90f)
        matrix.postScale(-1f, 1f)
      }
      ExifInterface.ORIENTATION_TRANSVERSE -> {
        matrix.postRotate(270f)
        matrix.postScale(-1f, 1f)
      }
      else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
  }
}
