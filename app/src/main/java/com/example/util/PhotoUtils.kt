package com.example.util

import android.content.Context
import android.net.Uri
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
}
