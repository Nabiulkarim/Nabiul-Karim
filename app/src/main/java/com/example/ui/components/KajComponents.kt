package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.BalanceStatus
import com.example.domain.RateTierBreakdown
import com.example.domain.WageCalculator
import com.example.ui.theme.AdvanceBlue
import com.example.ui.theme.AdvanceBlueBg
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedBg
import com.example.ui.theme.KajMonoFont
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.LiveGreenBg
import com.example.util.Formatters
import com.example.util.PhotoUtils

@Composable
fun WorkingStatusBadge(isCheckedIn: Boolean, modifier: Modifier = Modifier) {
  val bg by
    animateColorAsState(
      targetValue = if (isCheckedIn) LiveGreenBg else MaterialTheme.colorScheme.surfaceVariant,
      label = "status_bg",
    )
  val fg = if (isCheckedIn) LiveGreen else MaterialTheme.colorScheme.onSurfaceVariant

  val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
  val pulseAlpha by
    infiniteTransition.animateFloat(
      initialValue = 1f,
      targetValue = 0.25f,
      animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
      label = "pulse_alpha",
    )

  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(50))
        .background(bg)
        .padding(horizontal = 10.dp, vertical = 5.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(
      modifier =
        Modifier.size(8.dp)
          .alpha(if (isCheckedIn) pulseAlpha else 1f)
          .clip(CircleShape)
          .background(fg)
    )
    Text(
      text = if (isCheckedIn) "Working • কাজ চলছে" else "Off Duty • বিশ্রাম",
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = fg,
    )
  }
}

@Composable
fun BalanceBadge(
  status: BalanceStatus,
  netBalance: Double,
  modifier: Modifier = Modifier,
) {
  val (bg, fg, label) =
    when (status) {
      BalanceStatus.DUE_TO_WORKER ->
        Triple(
          DueRedBg,
          DueRed,
          "Due • বকেয়া ${WageCalculator.absRupees(netBalance)}",
        )
      BalanceStatus.PAID_IN_ADVANCE ->
        Triple(
          AdvanceBlueBg,
          AdvanceBlue,
          "Advance • অগ্রিম ${WageCalculator.absRupees(netBalance)}",
        )
      BalanceStatus.SETTLED ->
        Triple(
          LiveGreenBg,
          LiveGreen,
          "Settled • হিসাব সমান ₹0",
        )
    }

  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(50))
        .background(bg)
        .padding(horizontal = 10.dp, vertical = 5.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Icon(
      imageVector =
        when (status) {
          BalanceStatus.DUE_TO_WORKER -> Icons.Rounded.AccountBalanceWallet
          BalanceStatus.PAID_IN_ADVANCE -> Icons.Rounded.TrendingUp
          BalanceStatus.SETTLED -> Icons.Rounded.CheckCircle
        },
      contentDescription = null,
      tint = fg,
      modifier = Modifier.size(14.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = fg,
    )
  }
}

@Composable
fun LiveStopwatchBanner(
  startTimeMillis: Long,
  rateApplied: Double,
  nowMillis: Long,
  recordedByName: String?,
  checkInLocation: String = "",
  modifier: Modifier = Modifier,
) {
  val elapsed = (nowMillis - startTimeMillis).coerceAtLeast(0L)
  val accrued = ((elapsed.toDouble() / 3_600_000.0) * rateApplied)

  Surface(
    modifier = modifier.fillMaxWidth(),
    color = LiveGreenBg.copy(alpha = 0.72f),
    shape = RoundedCornerShape(14.dp),
    border = androidx.compose.foundation.BorderStroke(1.dp, LiveGreen.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = "Live Shift Timer",
            tint = LiveGreen,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = Formatters.formatStopwatch(elapsed),
            fontFamily = KajMonoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = LiveGreen,
          )
        }
        if (!recordedByName.isNullOrBlank()) {
          Text(
            text = "Started ${Formatters.formatTime(startTimeMillis)} • By $recordedByName",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF14532D),
          )
        }
        if (checkInLocation.isNotBlank()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.LocationOn,
              contentDescription = null,
              tint = Color(0xFF14532D),
              modifier = Modifier.size(12.dp),
            )
            Text(
              text = checkInLocation,
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFF14532D),
            )
          }
        }
      }

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = "Live • চালু আয়",
          style = MaterialTheme.typography.labelSmall,
          color = Color(0xFF14532D),
        )
        Text(
          text = "+${Formatters.formatRupees(accrued)}",
          fontFamily = KajMonoFont,
          fontWeight = FontWeight.Bold,
          fontSize = 16.sp,
          color = LiveGreen,
        )
        Text(
          text = "@ ${Formatters.formatRate(rateApplied)}",
          style = MaterialTheme.typography.labelSmall,
          color = Color(0xFF166534),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RateBreakdownSection(
  rateTiers: List<RateTierBreakdown>,
  totalEarned: Double,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
        .padding(12.dp)
  ) {
    Text(
      text = "Rate-Wise Earnings Breakdown • রেট অনুযায়ী মজুরি হিসাব",
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(8.dp))
    if (rateTiers.isEmpty()) {
      Text(
        text = "No completed shifts yet • এখনো কোনো কাজ সম্পূর্ণ হয়নি",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        rateTiers.forEach { tier ->
          Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(10.dp),
            border =
              androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
              ),
          ) {
            Text(
              text =
                "${Formatters.formatHoursShort(tier.totalDurationMillis)} @ ${Formatters.formatRate(tier.ratePerHour)} = ${Formatters.formatRupees(tier.totalEarned)}",
              fontFamily = KajMonoFont,
              fontSize = 12.sp,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = "Total Earned • মোট উপার্জন: ${Formatters.formatRupees(totalEarned)}",
        fontFamily = KajMonoFont,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
fun AvatarPhoto(
  photoUri: String?,
  contentDescription: String,
  size: Dp = 48.dp,
  isController: Boolean = false,
  borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
  modifier: Modifier = Modifier,
) {
  val presetRes = PhotoUtils.resolvePresetDrawable(photoUri, fallbackIsController = isController)
  Box(
    modifier =
      modifier
        .size(size)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceVariant)
        .border(1.5.dp, borderColor, CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    if (presetRes != null) {
      Image(
        painter = painterResource(id = presetRes),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      AsyncImage(
        model = photoUri,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

@Composable
fun AvatarPickerSection(
  selectedPhotoUri: String?,
  isController: Boolean,
  onPhotoSelected: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
  var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
  var cameraMessage by remember { mutableStateOf<String?>(null) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri ->
        if (uri != null) {
          cameraMessage = null
          pendingCropUri = uri
        }
      },
    )

  val galleryIntentLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartActivityForResult(),
      onResult = { result ->
        if (result.resultCode == Activity.RESULT_OK) {
          result.data?.data?.let { uri ->
            cameraMessage = null
            pendingCropUri = uri
          }
        }
      },
    )

  val takePictureLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.TakePicture(),
      onResult = { success ->
        val captured = pendingCameraUri
        pendingCameraUri = null
        if (success && captured != null) {
          cameraMessage = null
          pendingCropUri = captured
        }
      },
    )

  fun launchCameraCapture() {
    val uri = PhotoUtils.createTempCameraImageUri(context)
    if (uri != null) {
      pendingCameraUri = uri
      runCatching { takePictureLauncher.launch(uri) }
        .onFailure {
          pendingCameraUri = null
          cameraMessage = "Camera app not available on this device"
        }
    } else {
      cameraMessage = "Could not prepare camera file"
    }
  }

  val cameraPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        cameraMessage = null
        launchCameraCapture()
      } else {
        cameraMessage = "Camera permission denied • ক্যামেরা পারমিশন দিন"
      }
    }

  fun launchGalleryPicker() {
    if (ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context)) {
      photoPickerLauncher.launch(
        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
      )
    } else {
      val pickIntent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
      if (pickIntent.resolveActivity(context.packageManager) != null) {
        galleryIntentLauncher.launch(pickIntent)
      } else {
        photoPickerLauncher.launch(
          PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
      }
    }
  }

  pendingCropUri?.let { sourceUri ->
    ImageCropDialog(
      sourceUri = sourceUri,
      onDismiss = { pendingCropUri = null },
      onCropped = { savedUri ->
        pendingCropUri = null
        onPhotoSelected(savedUri)
      },
    )
  }

  val isCustomLocalPhoto =
    !selectedPhotoUri.isNullOrBlank() &&
      PhotoUtils.resolvePresetDrawable(selectedPhotoUri, fallbackIsController = isController) == null

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
        .padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      AvatarPhoto(
        photoUri = selectedPhotoUri,
        contentDescription = "Selected profile photo",
        size = 64.dp,
        isController = isController,
        borderColor = MaterialTheme.colorScheme.primary,
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Profile Photo • প্রোফাইল ফটো",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          OutlinedButton(
            onClick = {
              if (PhotoUtils.hasCameraPermission(context)) {
                launchCameraCapture()
              } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
              }
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.height(48.dp),
          ) {
            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Camera", fontSize = 12.sp)
          }
          OutlinedButton(
            onClick = { launchGalleryPicker() },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.height(48.dp),
          ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Gallery", fontSize = 12.sp)
          }
        }
        if (isCustomLocalPhoto) {
          OutlinedButton(
            onClick = { selectedPhotoUri?.let { pendingCropUri = Uri.parse(it) } },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.height(48.dp),
          ) {
            Icon(Icons.Rounded.Crop, contentDescription = "Crop current photo", modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Crop Current • ক্রপ", fontSize = 12.sp)
          }
        }
      }
    }

    cameraMessage?.let { msg ->
      Text(
        text = msg,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.error,
      )
    }

    Text(
      text = "Or choose an avatar • অথবা একটি ছবি বাছুন:",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      PhotoUtils.presetOptions.forEach { preset ->
        val isSelected = selectedPhotoUri == preset.token
        Box(
          modifier =
            Modifier.size(48.dp)
              .clip(CircleShape)
              .border(
                width = if (isSelected) 3.dp else 1.dp,
                color =
                  if (isSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = CircleShape,
              )
              .clickable { onPhotoSelected(preset.token) }
        ) {
          Image(
            painter = painterResource(id = preset.drawableRes),
            contentDescription = preset.label,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
    }
  }
}
