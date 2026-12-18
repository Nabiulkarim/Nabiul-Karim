package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.KajMonoFont
import com.example.util.PhotoUtils
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ImageCropDialog(
  sourceUri: Uri,
  onDismiss: () -> Unit,
  onCropped: (savedPhotoUri: String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var bitmap by remember(sourceUri) { mutableStateOf<Bitmap?>(null) }
  var loadFailed by remember(sourceUri) { mutableStateOf(false) }
  var isSaving by remember { mutableStateOf(false) }

  var zoom by remember { mutableFloatStateOf(1f) }
  var panOffset by remember { mutableStateOf(Offset.Zero) }
  var viewportPx by remember { mutableIntStateOf(0) }

  LaunchedEffect(sourceUri) {
    loadFailed = false
    val loaded = withContext(Dispatchers.IO) { PhotoUtils.loadBitmapForCrop(context, sourceUri) }
    if (loaded == null) {
      loadFailed = true
    } else {
      bitmap = loaded
      zoom = 1f
      panOffset = Offset.Zero
    }
  }

  fun clampOffset(candidate: Offset, targetZoom: Float, bmp: Bitmap, boxPx: Int): Offset {
    if (boxPx <= 0) return Offset.Zero
    val baseScale = maxOf(boxPx / bmp.width.toFloat(), boxPx / bmp.height.toFloat())
    val totalScale = baseScale * targetZoom
    val drawnW = bmp.width * totalScale
    val drawnH = bmp.height * totalScale
    val maxDx = ((drawnW - boxPx) / 2f).coerceAtLeast(0f)
    val maxDy = ((drawnH - boxPx) / 2f).coerceAtLeast(0f)
    return Offset(
      x = candidate.x.coerceIn(-maxDx, maxDx),
      y = candidate.y.coerceIn(-maxDy, maxDy),
    )
  }

  Dialog(
    onDismissRequest = { if (!isSaving) onDismiss() },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier.fillMaxWidth(0.94f).widthIn(max = 460.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Crop,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Column {
            Text(
              text = "Crop Profile Photo • ছবি ক্রপ করুন",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Drag or pinch to adjust inside the circle • টেনে বা জুম করে সেট করুন",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .aspectRatio(1f)
              .clip(RoundedCornerShape(16.dp))
              .background(Color.Black)
              .onSizeChanged { size ->
                viewportPx = size.width
                bitmap?.let { bmp -> panOffset = clampOffset(panOffset, zoom, bmp, size.width) }
              },
          contentAlignment = Alignment.Center,
        ) {
          val activeBmp = bitmap
          when {
            loadFailed -> {
              Text(
                text = "Could not load selected image\nছবিটি লোড করা যায়নি",
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp),
              )
            }
            activeBmp == null -> {
              CircularProgressIndicator(color = Color.White)
            }
            else -> {
              val imageBitmap = remember(activeBmp) { activeBmp.asImageBitmap() }
              val vp = viewportPx.toFloat().coerceAtLeast(1f)
              val baseScale =
                maxOf(vp / activeBmp.width.toFloat(), vp / activeBmp.height.toFloat())
              val drawnScale = baseScale * zoom

              Canvas(
                modifier =
                  Modifier.fillMaxSize()
                    .pointerInput(activeBmp, viewportPx) {
                      detectTransformGestures { _, pan, gestureZoom, _ ->
                        val nextZoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                        val nextOffset =
                          clampOffset(panOffset + pan, nextZoom, activeBmp, viewportPx)
                        zoom = nextZoom
                        panOffset = nextOffset
                      }
                    },
              ) {
                val drawnW = activeBmp.width * drawnScale
                val drawnH = activeBmp.height * drawnScale
                val imgLeft = (size.width - drawnW) / 2f + panOffset.x
                val imgTop = (size.height - drawnH) / 2f + panOffset.y
                drawImage(
                  image = imageBitmap,
                  dstOffset = IntOffset(imgLeft.roundToInt(), imgTop.roundToInt()),
                  dstSize =
                    IntSize(
                      drawnW.roundToInt().coerceAtLeast(1),
                      drawnH.roundToInt().coerceAtLeast(1),
                    ),
                )
              }

              // Circular spotlight mask + grid guides
              Canvas(modifier = Modifier.fillMaxSize()) {
                val r = minOf(size.width, size.height) / 2f
                val circleRect =
                  Rect(
                    left = size.width / 2f - r,
                    top = size.height / 2f - r,
                    right = size.width / 2f + r,
                    bottom = size.height / 2f + r,
                  )
                val overlayPath =
                  Path().apply {
                    fillType = PathFillType.EvenOdd
                    addRect(Rect(0f, 0f, size.width, size.height))
                    addOval(circleRect)
                  }
                drawPath(path = overlayPath, color = Color.Black.copy(alpha = 0.56f))

                drawCircle(
                  color = Color.White.copy(alpha = 0.9f),
                  radius = r,
                  style = Stroke(width = 2.dp.toPx()),
                )

                val thirdW = size.width / 3f
                val thirdH = size.height / 3f
                val guideColor = Color.White.copy(alpha = 0.28f)
                drawLine(guideColor, Offset(thirdW, 0f), Offset(thirdW, size.height), strokeWidth = 1f)
                drawLine(guideColor, Offset(thirdW * 2, 0f), Offset(thirdW * 2, size.height), strokeWidth = 1f)
                drawLine(guideColor, Offset(0f, thirdH), Offset(size.width, thirdH), strokeWidth = 1f)
                drawLine(guideColor, Offset(0f, thirdH * 2), Offset(size.width, thirdH * 2), strokeWidth = 1f)
              }
            }
          }
        }

        if (bitmap != null) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Zoom • জুম",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = String.format("%.1fx", zoom),
                fontFamily = KajMonoFont,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Slider(
              value = zoom,
              onValueChange = { nextZoom ->
                zoom = nextZoom
                bitmap?.let { bmp -> panOffset = clampOffset(panOffset, nextZoom, bmp, viewportPx) }
              },
              valueRange = 1f..4f,
              modifier = Modifier.fillMaxWidth().testTag("crop_zoom_slider"),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                bitmap?.let { current ->
                  bitmap = PhotoUtils.rotateBitmap90(current)
                  zoom = 1f
                  panOffset = Offset.Zero
                }
              },
              enabled = !isSaving,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).height(48.dp).testTag("crop_rotate_button"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Rotate 90°", fontSize = 13.sp)
            }

            OutlinedButton(
              onClick = {
                zoom = 1f
                panOffset = Offset.Zero
              },
              enabled = !isSaving,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).height(48.dp).testTag("crop_reset_button"),
            ) {
              Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Reset", fontSize = 13.sp)
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = onDismiss,
            enabled = !isSaving,
            modifier = Modifier.height(48.dp),
          ) {
            Text("Cancel")
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              val bmp = bitmap ?: return@Button
              if (viewportPx <= 0 || isSaving) return@Button
              isSaving = true
              scope.launch {
                val vp = viewportPx.toFloat()
                val baseScale = maxOf(vp / bmp.width.toFloat(), vp / bmp.height.toFloat())
                val totalScale = baseScale * zoom
                val drawnW = bmp.width * totalScale
                val drawnH = bmp.height * totalScale
                val imgLeft = (vp - drawnW) / 2f + panOffset.x
                val imgTop = (vp - drawnH) / 2f + panOffset.y
                val srcLeft = ((0f - imgLeft) / totalScale).roundToInt().coerceIn(0, bmp.width - 1)
                val srcTop = ((0f - imgTop) / totalScale).roundToInt().coerceIn(0, bmp.height - 1)
                val srcSize =
                  (vp / totalScale)
                    .roundToInt()
                    .coerceIn(1, minOf(bmp.width - srcLeft, bmp.height - srcTop))

                val savedUri =
                  withContext(Dispatchers.IO) {
                    PhotoUtils.saveCroppedSquareBitmap(context, bmp, srcLeft, srcTop, srcSize)
                  }
                isSaving = false
                if (savedUri != null) {
                  onCropped(savedUri)
                }
              }
            },
            enabled = bitmap != null && !isSaving,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(48.dp).testTag("crop_save_button"),
          ) {
            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isSaving) "Saving..." else "Crop & Save • সেভ", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
