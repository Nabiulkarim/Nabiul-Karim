package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ControllerRole
import com.example.data.local.WorkerEntity
import com.example.ui.ControllerAuthMode
import com.example.ui.LoginPortalTab
import com.example.ui.LoginUiState
import com.example.ui.components.AvatarPhoto
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.KajMonoFont
import com.example.ui.theme.SaffronAmber
import com.example.util.OtpNotificationHelper

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

@Composable
fun LoginPortalScreen(
  state: LoginUiState,
  savedWorker: WorkerEntity?,
  onSelectPortal: (LoginPortalTab) -> Unit,
  onSelectControllerAuthMode: (ControllerAuthMode) -> Unit,
  onWorkerMobileChanged: (String) -> Unit,
  onSendOtp: (Activity?) -> Unit,
  onResendOtp: (Activity?) -> Unit,
  onAutofillOtp: () -> Unit,
  onWorkerOtpChanged: (String) -> Unit,
  onVerifyOtpLogin: () -> Unit,
  onPrefillSavedWorkerMobile: (String) -> Unit,
  onClearSavedWorker: () -> Unit,
  onControllerMobileChanged: (String) -> Unit,
  onControllerPinChanged: (String) -> Unit,
  onControllerOtpChanged: (String) -> Unit,
  onSendControllerOtp: (Activity?) -> Unit,
  onResendControllerOtp: (Activity?) -> Unit,
  onVerifyControllerOtp: () -> Unit,
  onLoginController: () -> Unit,
  onBackToPublic: () -> Unit = {},
) {
  BackHandler { onBackToPublic() }
  val context = LocalContext.current
  val activity = remember(context) { context.findActivity() }
  var pendingOtpAction by remember { mutableStateOf<(() -> Unit)?>(null) }
  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
      pendingOtpAction?.invoke()
      pendingOtpAction = null
    }

  fun runWithNotificationPermission(action: () -> Unit) {
    val mobileValid = state.workerMobileInput.trim().length == 10
    if (
      !state.isFirebaseConfigured &&
        mobileValid &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        !OtpNotificationHelper.hasNotificationPermission(context)
    ) {
      pendingOtpAction = action
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      action()
    }
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 580.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        OutlinedButton(
          onClick = onBackToPublic,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.height(48.dp).testTag("login_back_to_public_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back to Public Board",
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Public Live Board • পাবলিক বোর্ড",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      // Hero Banner Card
      Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
      ) {
        Column {
          Box(modifier = Modifier.fillMaxWidth().height(145.dp)) {
            Image(
              painter = painterResource(id = R.drawable.img_login_hero),
              contentDescription = "KajHisab Artisans and Ledger Illustration",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      colors = listOf(Color.Transparent, EmeraldDeep.copy(alpha = 0.92f)),
                      startY = 60f,
                    )
                  )
            )
            Row(
              modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                color = SaffronAmber,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(42.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = "₹",
                    fontFamily = KajMonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = Color.White,
                  )
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = "KajHisab • কাজহিসাব",
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
                Text(
                  text = "Work Hours, Attendance & Wage Ledger • কাজের ও মজুরির খাতা",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color(0xFFD1FAE5),
                )
              }
            }
          }
        }
      }

      // Firebase Cloud Readiness Indicator
      Surface(
        modifier = Modifier.fillMaxWidth().testTag("firebase_status_strip"),
        shape = RoundedCornerShape(12.dp),
        color =
          if (state.isFirebaseConfigured) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
          else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector =
              if (state.isFirebaseConfigured) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
            contentDescription = "Firebase Cloud Status",
            tint =
              if (state.isFirebaseConfigured) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text =
              if (state.isFirebaseConfigured) {
                "Firebase Phone OTP & Cloud Sync Active • ক্লাউড সিঙ্ক চালু"
              } else {
                "Local Mode • Upload app/google-services.json to enable Cloud Sync & SMS OTP"
              },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color =
              if (state.isFirebaseConfigured) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // System Notification / Firebase SMS Status Banner (when OTP is dispatched)
      AnimatedVisibility(visible = state.simulatedSmsBanner != null) {
        state.simulatedSmsBanner?.let { bannerMessage ->
          Surface(
            modifier = Modifier.fillMaxWidth().testTag("simulated_sms_toast"),
            color = Color(0xFF064E3B),
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 6.dp,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector =
                    if (state.systemNotificationDispatched || state.isWorkerUsingFirebaseOtp) {
                      Icons.Rounded.NotificationsActive
                    } else {
                      Icons.Rounded.MarkEmailRead
                    },
                  contentDescription = "OTP Status",
                  tint = SaffronAmber,
                  modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text(
                    text =
                      when {
                        state.isWorkerUsingFirebaseOtp -> "Firebase SMS OTP • এসএমএস ওটিপি"
                        state.systemNotificationDispatched ->
                          "System Message Sent • সিস্টেম নোটিফিকেশন"
                        else -> "Fallback OTP Alert • নোটিফিকেশন বন্ধ"
                      },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFA7F3D0),
                  )
                  Text(
                    text = bannerMessage,
                    fontFamily =
                      if (state.systemNotificationDispatched || state.isWorkerUsingFirebaseOtp) null
                      else KajMonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color.White,
                  )
                }
              }
              if (!state.isWorkerUsingFirebaseOtp && state.generatedOtp != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                  onClick = onAutofillOtp,
                  colors = ButtonDefaults.buttonColors(containerColor = SaffronAmber),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("autofill_otp_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.AutoFixHigh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Auto-Fill", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }

      // Dual Portal Switcher
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(5.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          PortalSwitcherTab(
            selected = state.selectedPortal == LoginPortalTab.WORKER_PASSBOOK,
            title = "Worker Passbook",
            subtitle = "কর্মী পাসবুক (OTP)",
            icon = Icons.Rounded.Badge,
            onClick = { onSelectPortal(LoginPortalTab.WORKER_PASSBOOK) },
            modifier = Modifier.weight(1f).testTag("portal_tab_worker"),
          )
          PortalSwitcherTab(
            selected = state.selectedPortal == LoginPortalTab.CONTROLLER_ADMIN,
            title = "Controller Admin",
            subtitle =
              if (state.isFirebaseConfigured) "কন্ট্রোলার (OTP / PIN)"
              else "কন্ট্রোলার অ্যাডমিন (PIN)",
            icon = Icons.Rounded.AdminPanelSettings,
            onClick = { onSelectPortal(LoginPortalTab.CONTROLLER_ADMIN) },
            modifier = Modifier.weight(1f).testTag("portal_tab_controller"),
          )
        }
      }

      // Portal Forms
      AnimatedContent(targetState = state.selectedPortal, label = "portal_content") { portal ->
        when (portal) {
          LoginPortalTab.WORKER_PASSBOOK -> {
            WorkerOtpPortalCard(
              state = state,
              savedWorker = savedWorker,
              onMobileChanged = onWorkerMobileChanged,
              onSendOtp = { runWithNotificationPermission { onSendOtp(activity) } },
              onResendOtp = { runWithNotificationPermission { onResendOtp(activity) } },
              onOtpChanged = onWorkerOtpChanged,
              onVerifyAndLogin = onVerifyOtpLogin,
              onPrefillSavedWorkerMobile = onPrefillSavedWorkerMobile,
              onClearSavedWorker = onClearSavedWorker,
            )
          }
          LoginPortalTab.CONTROLLER_ADMIN -> {
            ControllerPinPortalCard(
              state = state,
              onSelectAuthMode = onSelectControllerAuthMode,
              onMobileChanged = onControllerMobileChanged,
              onPinChanged = onControllerPinChanged,
              onOtpChanged = onControllerOtpChanged,
              onSendControllerOtp = { onSendControllerOtp(activity) },
              onResendControllerOtp = { onResendControllerOtp(activity) },
              onVerifyControllerOtp = onVerifyControllerOtp,
              onLogin = onLoginController,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@Composable
private fun PortalSwitcherTab(
  selected: Boolean,
  title: String,
  subtitle: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bg = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent
  val fg =
    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(12.dp))
        .background(bg)
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
    Spacer(modifier = Modifier.width(8.dp))
    Column {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = fg,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = fg.copy(alpha = 0.85f),
      )
    }
  }
}

@Composable
private fun WorkerOtpPortalCard(
  state: LoginUiState,
  savedWorker: WorkerEntity?,
  onMobileChanged: (String) -> Unit,
  onSendOtp: () -> Unit,
  onResendOtp: () -> Unit,
  onOtpChanged: (String) -> Unit,
  onVerifyAndLogin: () -> Unit,
  onPrefillSavedWorkerMobile: (String) -> Unit,
  onClearSavedWorker: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Column {
        Text(
          text = "Worker Personal Passbook • কর্মীর ব্যক্তিগত পাসবুক",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text =
            "View only your own hours, rate breakdown, and payments. Strictly private • শুধুমাত্র আপনার নিজের হিসাব দেখুন।",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      OutlinedTextField(
        value = state.workerMobileInput,
        onValueChange = onMobileChanged,
        label = { Text("10-Digit Mobile Number • ১০ সংখ্যার মোবাইল") },
        placeholder = { Text("e.g. 9874100101") },
        leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = null) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth().testTag("worker_mobile_input"),
      )

      if (!state.otpSent) {
        Button(
          onClick = onSendOtp,
          enabled = !state.isSendingWorkerOtp,
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("send_otp_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          if (state.isSendingWorkerOtp) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = Color.White,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sending OTP...", fontWeight = FontWeight.Bold)
          } else {
            Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Send 6-Digit OTP • ওটিপি পাঠান", fontWeight = FontWeight.Bold)
          }
        }
      } else {
        val otpContext = LocalContext.current
        OutlinedTextField(
          value = state.otpInput,
          onValueChange = onOtpChanged,
          label = { Text("Enter 6-Digit OTP • ৬ সংখ্যার ওটিপি দিন") },
          placeholder = { Text("••••••") },
          leadingIcon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null) },
          trailingIcon = {
            IconButton(
              onClick = {
                val cm = otpContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(otpContext)?.toString()
                val digits = clipText?.filter { it.isDigit() }?.take(6)
                if (!digits.isNullOrEmpty()) {
                  onOtpChanged(digits)
                }
              },
              modifier = Modifier.testTag("paste_otp_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.ContentPaste,
                contentDescription = "Paste copied OTP",
              )
            }
          },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          textStyle =
            MaterialTheme.typography.titleMedium.copy(
              fontFamily = KajMonoFont,
              letterSpacing = 4.sp,
            ),
          modifier = Modifier.fillMaxWidth().testTag("worker_otp_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = onResendOtp,
            enabled = state.resendSecondsRemaining == 0 && !state.isSendingWorkerOtp,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(48.dp).testTag("resend_otp_button"),
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text =
                if (state.resendSecondsRemaining > 0) {
                  "Resend (${state.resendSecondsRemaining}s)"
                } else {
                  "Resend OTP"
                },
              fontSize = 13.sp,
            )
          }

          Button(
            onClick = onVerifyAndLogin,
            enabled = !state.isVerifyingWorkerOtp,
            shape = RoundedCornerShape(12.dp),
            modifier =
              Modifier.weight(1f).height(48.dp).testTag("verify_otp_login_button"),
          ) {
            if (state.isVerifyingWorkerOtp) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = Color.White,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Verifying...", fontWeight = FontWeight.Bold)
            } else {
              Text("Open Passbook • পাসবুক খুলুন", fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      state.workerAuthError?.let { error ->
        Text(
          text = error,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
          fontWeight = FontWeight.Medium,
        )
      }

      if (savedWorker != null) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
              .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Your Saved Account • আপনার সেভ করা অ্যাকাউন্ট:",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.SemiBold,
            )
            IconButton(
              onClick = onClearSavedWorker,
              modifier = Modifier.size(48.dp).testTag("clear_saved_worker_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Clear saved mobile",
                modifier = Modifier.size(16.dp),
              )
            }
          }
          AssistChip(
            onClick = { onPrefillSavedWorkerMobile(savedWorker.mobile) },
            leadingIcon = {
              AvatarPhoto(
                photoUri = savedWorker.photoUri,
                contentDescription = savedWorker.name,
                size = 24.dp,
              )
            },
            label = {
              val empPrefix =
                savedWorker.employeeId.takeIf { it.isNotBlank() }?.let { "$it • " } ?: ""
              Text(
                "$empPrefix${savedWorker.name.substringBefore(" (")} • ${savedWorker.mobile}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
              )
            },
            modifier = Modifier.testTag("saved_worker_chip"),
            colors =
              AssistChipDefaults.assistChipColors(
                containerColor = MaterialTheme.colorScheme.surface
              ),
          )
        }
      }
    }
  }
}

@Composable
private fun ControllerPinPortalCard(
  state: LoginUiState,
  onSelectAuthMode: (ControllerAuthMode) -> Unit,
  onMobileChanged: (String) -> Unit,
  onPinChanged: (String) -> Unit,
  onOtpChanged: (String) -> Unit,
  onSendControllerOtp: () -> Unit,
  onResendControllerOtp: () -> Unit,
  onVerifyControllerOtp: () -> Unit,
  onLogin: () -> Unit,
) {
  var showPin by remember { mutableStateOf(false) }

  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column {
        Text(
          text = "Authorized Controllers (Max ${ControllerRole.MAX_AUTHORIZED_CONTROLLERS}) • অনুমোদিত কন্ট্রোলার",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text =
            "Role-based access across Primary Admin, Site Controllers & Auditors. All changes sync in real time.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // Auth Mode Toggle: Firebase Phone OTP vs Local PIN
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = state.controllerAuthMode == ControllerAuthMode.FIREBASE_PHONE_OTP,
          onClick = { onSelectAuthMode(ControllerAuthMode.FIREBASE_PHONE_OTP) },
          leadingIcon = {
            Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          label = { Text("Phone OTP (Cloud)") },
          modifier = Modifier.testTag("controller_mode_otp"),
        )
        FilterChip(
          selected = state.controllerAuthMode == ControllerAuthMode.PIN_LOCAL,
          onClick = { onSelectAuthMode(ControllerAuthMode.PIN_LOCAL) },
          leadingIcon = {
            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          label = { Text("PIN (Local)") },
          modifier = Modifier.testTag("controller_mode_pin"),
        )
      }

      OutlinedTextField(
        value = state.controllerMobileInput,
        onValueChange = onMobileChanged,
        label = { Text("Controller Mobile • কন্ট্রোলার মোবাইল") },
        placeholder = { Text("e.g. 9830011223") },
        leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = null) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth().testTag("controller_mobile_input"),
      )

      if (state.controllerAuthMode == ControllerAuthMode.FIREBASE_PHONE_OTP) {
        if (!state.controllerOtpSent) {
          Button(
            onClick = onSendControllerOtp,
            enabled = !state.isSendingControllerOtp,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("controller_send_otp_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            if (state.isSendingControllerOtp) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = Color.White,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Sending Controller OTP...", fontWeight = FontWeight.Bold)
            } else {
              Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Send Controller OTP • ওটিপি পাঠান", fontWeight = FontWeight.Bold)
            }
          }
        } else {
          state.controllerOtpBanner?.let { banner ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = banner,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(10.dp),
              )
            }
          }

          val otpContext = LocalContext.current
          OutlinedTextField(
            value = state.controllerOtpInput,
            onValueChange = onOtpChanged,
            label = { Text("6-Digit Controller OTP • ওটিপি দিন") },
            placeholder = { Text("••••••") },
            leadingIcon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null) },
            trailingIcon = {
              IconButton(
                onClick = {
                  val cm = otpContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                  val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(otpContext)?.toString()
                  val digits = clipText?.filter { it.isDigit() }?.take(6)
                  if (!digits.isNullOrEmpty()) {
                    onOtpChanged(digits)
                  }
                }
              ) {
                Icon(
                  imageVector = Icons.Rounded.ContentPaste,
                  contentDescription = "Paste copied OTP",
                )
              }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle =
              MaterialTheme.typography.titleMedium.copy(
                fontFamily = KajMonoFont,
                letterSpacing = 4.sp,
              ),
            modifier = Modifier.fillMaxWidth().testTag("controller_otp_input"),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedButton(
              onClick = onResendControllerOtp,
              enabled = state.controllerResendSecondsRemaining == 0 && !state.isSendingControllerOtp,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.height(48.dp).testTag("controller_resend_otp_button"),
            ) {
              Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text =
                  if (state.controllerResendSecondsRemaining > 0) {
                    "Resend (${state.controllerResendSecondsRemaining}s)"
                  } else {
                    "Resend"
                  },
                fontSize = 13.sp,
              )
            }

            Button(
              onClick = onVerifyControllerOtp,
              enabled = !state.isVerifyingControllerOtp,
              shape = RoundedCornerShape(12.dp),
              modifier =
                Modifier.weight(1f).height(48.dp).testTag("controller_verify_otp_button"),
            ) {
              if (state.isVerifyingControllerOtp) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = Color.White,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Verifying...", fontWeight = FontWeight.Bold)
              } else {
                Text("Verify & Open Admin", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      } else {
        OutlinedTextField(
          value = state.controllerPinInput,
          onValueChange = onPinChanged,
          label = { Text("4-Digit PIN • ৪ সংখ্যার পিন") },
          placeholder = { Text("••••") },
          leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
          trailingIcon = {
            IconButton(onClick = { showPin = !showPin }) {
              Icon(
                imageVector = if (showPin) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = if (showPin) "Hide PIN" else "Show PIN",
              )
            }
          },
          visualTransformation =
            if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          textStyle =
            MaterialTheme.typography.titleMedium.copy(
              fontFamily = KajMonoFont,
              letterSpacing = 4.sp,
            ),
          modifier = Modifier.fillMaxWidth().testTag("controller_pin_input"),
        )

        Button(
          onClick = onLogin,
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("controller_login_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Sign In to Admin Portal • অ্যাডমিন প্রবেশ", fontWeight = FontWeight.Bold)
        }
      }

      state.controllerAuthError?.let { error ->
        Text(
          text = error,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
          fontWeight = FontWeight.Medium,
        )
      }
    }
  }
}

