package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ControllerEntity
import com.example.data.local.WorkerEntity
import com.example.ui.LoginPortalTab
import com.example.ui.LoginUiState
import com.example.ui.components.AvatarPhoto
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.KajMonoFont
import com.example.ui.theme.SaffronAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoginPortalScreen(
  state: LoginUiState,
  controllers: List<ControllerEntity>,
  demoWorkers: List<WorkerEntity>,
  onSelectPortal: (LoginPortalTab) -> Unit,
  onWorkerMobileChanged: (String) -> Unit,
  onSendOtp: () -> Unit,
  onResendOtp: () -> Unit,
  onAutofillOtp: () -> Unit,
  onWorkerOtpChanged: (String) -> Unit,
  onVerifyOtpLogin: () -> Unit,
  onPrefillDemoWorkerMobile: (String) -> Unit,
  onControllerMobileChanged: (String) -> Unit,
  onControllerPinChanged: (String) -> Unit,
  onLoginController: () -> Unit,
  onDemoLoginController: (ControllerEntity) -> Unit,
) {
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
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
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

      // Simulated SMS Toast Banner (when OTP is dispatched)
      AnimatedVisibility(visible = state.simulatedSmsBanner != null) {
        state.simulatedSmsBanner?.let { smsText ->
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
                  imageVector = Icons.Rounded.MarkEmailRead,
                  contentDescription = "Simulated SMS OTP",
                  tint = SaffronAmber,
                  modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text(
                    text = "Simulated SMS • ডেমো এসএমএস",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFA7F3D0),
                  )
                  Text(
                    text = smsText,
                    fontFamily = KajMonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.White,
                  )
                }
              }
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
            subtitle = "কন্ট্রোলার অ্যাডমিন (PIN)",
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
              demoWorkers = demoWorkers,
              onMobileChanged = onWorkerMobileChanged,
              onSendOtp = onSendOtp,
              onResendOtp = onResendOtp,
              onOtpChanged = onWorkerOtpChanged,
              onVerifyAndLogin = onVerifyOtpLogin,
              onPrefillDemoWorkerMobile = onPrefillDemoWorkerMobile,
            )
          }
          LoginPortalTab.CONTROLLER_ADMIN -> {
            ControllerPinPortalCard(
              state = state,
              controllers = controllers,
              onMobileChanged = onControllerMobileChanged,
              onPinChanged = onControllerPinChanged,
              onLogin = onLoginController,
              onDemoLogin = onDemoLoginController,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkerOtpPortalCard(
  state: LoginUiState,
  demoWorkers: List<WorkerEntity>,
  onMobileChanged: (String) -> Unit,
  onSendOtp: () -> Unit,
  onResendOtp: () -> Unit,
  onOtpChanged: (String) -> Unit,
  onVerifyAndLogin: () -> Unit,
  onPrefillDemoWorkerMobile: (String) -> Unit,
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
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("send_otp_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Send 6-Digit OTP • ওটিপি পাঠান", fontWeight = FontWeight.Bold)
        }
      } else {
        OutlinedTextField(
          value = state.otpInput,
          onValueChange = onOtpChanged,
          label = { Text("Enter 6-Digit OTP • ৬ সংখ্যার ওটিপি দিন") },
          placeholder = { Text("••••••") },
          leadingIcon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null) },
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
            enabled = state.resendSecondsRemaining == 0,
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
            shape = RoundedCornerShape(12.dp),
            modifier =
              Modifier.weight(1f).height(48.dp).testTag("verify_otp_login_button"),
          ) {
            Text("Open Passbook • পাসবুক খুলুন", fontWeight = FontWeight.Bold)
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

      if (demoWorkers.isNotEmpty()) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
              .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Registered Worker Mobiles (Quick Fill • দ্রুত পরীক্ষা):",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            demoWorkers.take(4).forEach { w ->
              AssistChip(
                onClick = { onPrefillDemoWorkerMobile(w.mobile) },
                leadingIcon = {
                  AvatarPhoto(
                    photoUri = w.photoUri,
                    contentDescription = w.name,
                    size = 22.dp,
                  )
                },
                label = {
                  val empPrefix = w.employeeId.takeIf { it.isNotBlank() }?.let { "$it • " } ?: ""
                  Text(
                    "$empPrefix${w.name.substringBefore(" (")} • ${w.mobile}",
                    fontSize = 12.sp,
                  )
                },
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
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControllerPinPortalCard(
  state: LoginUiState,
  controllers: List<ControllerEntity>,
  onMobileChanged: (String) -> Unit,
  onPinChanged: (String) -> Unit,
  onLogin: () -> Unit,
  onDemoLogin: (ControllerEntity) -> Unit,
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
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Column {
        Text(
          text = "Unlimited Controllers Portal • কন্ট্রোলার অ্যাডমিন পোর্টাল",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text =
            "Manage workers, live attendance timers, rate updates & payments. Every action records your name.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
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

      state.controllerAuthError?.let { error ->
        Text(
          text = error,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
          fontWeight = FontWeight.Medium,
        )
      }

      // One-Click Demo Login Chips
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(EmeraldPrimary.copy(alpha = 0.08f))
            .border(1.dp, EmeraldPrimary.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "One-Click Demo Controller Login • এক ক্লিকে ডেমো লগইন:",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = EmeraldPrimary,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          controllers.forEach { ctrl ->
            AssistChip(
              onClick = { onDemoLogin(ctrl) },
              label = {
                val empPrefix = ctrl.employeeId.takeIf { it.isNotBlank() }?.let { "$it • " } ?: ""
                Text(
                  text = "$empPrefix${ctrl.name.substringBefore(" (")} (${ctrl.mobile} • PIN ${ctrl.pin})",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                )
              },
              leadingIcon = {
                AvatarPhoto(
                  photoUri = ctrl.photoUri,
                  contentDescription = ctrl.name,
                  size = 24.dp,
                  isController = true,
                )
              },
              modifier = Modifier.testTag("demo_controller_chip_${ctrl.mobile}"),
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
}
