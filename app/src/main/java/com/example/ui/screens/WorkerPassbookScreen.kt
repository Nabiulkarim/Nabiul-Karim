package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PaymentEntity
import com.example.data.local.RateChangeEntity
import com.example.data.local.WorkLogEntity
import com.example.domain.BalanceStatus
import com.example.domain.WageCalculator
import com.example.ui.WorkerPassbookUiState
import com.example.ui.components.AvatarPhoto
import com.example.ui.components.BalanceBadge
import com.example.ui.components.LiveStopwatchBanner
import com.example.ui.components.RateBreakdownSection
import com.example.ui.components.WorkingStatusBadge
import com.example.ui.theme.AdvanceBlue
import com.example.ui.theme.DueRed
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.KajMonoFont
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.SaffronAmber
import com.example.util.Formatters
import com.example.util.PhotoUtils

private enum class PassbookSectionTab {
  WORK_LOGS,
  PAYMENTS,
  RATE_HISTORY,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerPassbookScreen(
  state: WorkerPassbookUiState,
  nowMillis: Long,
  onUpdateOwnPhoto: (workerId: String, photoUri: String) -> Unit,
  onLogout: () -> Unit,
) {
  val context = LocalContext.current
  var selectedTab by remember { mutableStateOf(PassbookSectionTab.WORK_LOGS) }
  var showLogoutConfirm by remember { mutableStateOf(false) }

  BackHandler { showLogoutConfirm = true }

  val worker = state.summary.worker
  val liveAccrued = WageCalculator.liveAccruedAmount(worker, nowMillis)

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri ->
        if (uri != null) {
          PhotoUtils.copyPickedImageToInternalStorage(context, uri)?.let { savedUri ->
            onUpdateOwnPhoto(worker.id, savedUri)
          }
        }
      },
    )

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = "My Passbook • আমার পাসবুক",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Private Worker Ledger • শুধুমাত্র আপনার হিসাব",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        actions = {
          IconButton(
            onClick = { showLogoutConfirm = true },
            modifier = Modifier.testTag("worker_logout_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Logout,
              contentDescription = "Sign Out",
            )
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
          ),
      )
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Digital Passbook Cover Card
        item {
          Card(
            shape = RoundedCornerShape(22.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
          ) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .background(
                    Brush.linearGradient(
                      colors = listOf(EmeraldDeep, EmeraldPrimary),
                    )
                  )
                  .padding(18.dp)
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.Top,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                  ) {
                    Box(
                      modifier =
                        Modifier.size(56.dp)
                          .clip(CircleShape)
                          .clickable {
                            photoPickerLauncher.launch(
                              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                          }
                          .testTag("worker_passbook_avatar_picker")
                    ) {
                      AvatarPhoto(
                        photoUri = worker.photoUri,
                        contentDescription = "Tap to update your photo",
                        size = 56.dp,
                        borderColor = Color.White.copy(alpha = 0.85f),
                      )
                      Surface(
                        color = SaffronAmber,
                        shape = CircleShape,
                        modifier = Modifier.size(20.dp).align(Alignment.BottomEnd),
                      ) {
                        Box(contentAlignment = Alignment.Center) {
                          Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = "Change photo",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp),
                          )
                        }
                      }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      if (worker.employeeId.isNotBlank()) {
                        Surface(
                          color = Color.White.copy(alpha = 0.18f),
                          shape = RoundedCornerShape(6.dp),
                          modifier = Modifier.testTag("passbook_employee_id"),
                        ) {
                          Text(
                            text = "Employee ID: ${worker.employeeId}",
                            fontFamily = KajMonoFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD1FAE5),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                          )
                        }
                      }
                      Text(
                        text = worker.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                      )
                      Text(
                        text = "${worker.role} • ${worker.mobile}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD1FAE5),
                      )
                    }
                  }
                  WorkingStatusBadge(isCheckedIn = worker.isCheckedIn)
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column {
                    Text(
                      text = "Current Hourly Rate • বর্তমান রেট",
                      style = MaterialTheme.typography.labelSmall,
                      color = Color(0xFFA7F3D0),
                    )
                    Text(
                      text = Formatters.formatRate(worker.hourlyRate),
                      fontFamily = KajMonoFont,
                      fontSize = 20.sp,
                      fontWeight = FontWeight.Bold,
                      color = SaffronAmber,
                    )
                  }
                  BalanceBadge(
                    status = state.summary.balanceStatus,
                    netBalance = state.summary.netBalance,
                  )
                }

                if (worker.isCheckedIn && worker.activeStartTime != null) {
                  LiveStopwatchBanner(
                    startTimeMillis = worker.activeStartTime,
                    rateApplied = worker.activeRateApplied ?: worker.hourlyRate,
                    nowMillis = nowMillis,
                    recordedByName = worker.activeRecordedByName,
                  )
                }
              }
            }
          }
        }

        // 2x2 Summary KPI Grid
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              PassbookStatTile(
                title = "Hours Worked",
                bengali = "মোট কাজের সময়",
                value = Formatters.formatHoursShort(state.summary.totalHoursMillis),
                icon = Icons.Rounded.Schedule,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
              )
              PassbookStatTile(
                title = "Total Earned",
                bengali = "মোট অর্জিত মজুরি",
                value =
                  Formatters.formatRupees(state.summary.totalEarnedCompleted + liveAccrued),
                subtitle =
                  if (liveAccrued > 0.01) "(incl. live shift)" else null,
                icon = Icons.Rounded.TrendingUp,
                accentColor = LiveGreen,
                modifier = Modifier.weight(1f),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              PassbookStatTile(
                title = "Payments Received",
                bengali = "মোট প্রাপ্ত টাকা",
                value = Formatters.formatRupees(state.summary.totalPaid),
                icon = Icons.Rounded.Payments,
                accentColor = SaffronAmber,
                modifier = Modifier.weight(1f),
              )
              val netLabel =
                when (state.summary.balanceStatus) {
                  BalanceStatus.DUE_TO_WORKER -> "Due to You • পাবেন"
                  BalanceStatus.PAID_IN_ADVANCE -> "Advance • অগ্রিম"
                  BalanceStatus.SETTLED -> "Settled • সমান"
                }
              val netColor =
                when (state.summary.balanceStatus) {
                  BalanceStatus.DUE_TO_WORKER -> DueRed
                  BalanceStatus.PAID_IN_ADVANCE -> AdvanceBlue
                  BalanceStatus.SETTLED -> LiveGreen
                }
              PassbookStatTile(
                title = "Net Balance",
                bengali = netLabel,
                value = WageCalculator.absRupees(state.summary.netBalance),
                icon = Icons.Rounded.AccountBalanceWallet,
                accentColor = netColor,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }

        // Rate-Wise Breakdown Card
        item {
          RateBreakdownSection(
            rateTiers = state.summary.rateTiers,
            totalEarned = state.summary.totalEarnedCompleted,
          )
        }

        // Personal Ledger Tabs
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = selectedTab == PassbookSectionTab.WORK_LOGS,
              onClick = { selectedTab = PassbookSectionTab.WORK_LOGS },
              label = { Text("Work Logs (${state.logs.size})") },
              leadingIcon = {
                Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              modifier = Modifier.testTag("passbook_tab_logs"),
            )
            FilterChip(
              selected = selectedTab == PassbookSectionTab.PAYMENTS,
              onClick = { selectedTab = PassbookSectionTab.PAYMENTS },
              label = { Text("Payments (${state.payments.size})") },
              leadingIcon = {
                Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              modifier = Modifier.testTag("passbook_tab_payments"),
            )
            if (state.rateChanges.isNotEmpty()) {
              FilterChip(
                selected = selectedTab == PassbookSectionTab.RATE_HISTORY,
                onClick = { selectedTab = PassbookSectionTab.RATE_HISTORY },
                label = { Text("Rates (${state.rateChanges.size})") },
                modifier = Modifier.testTag("passbook_tab_rates"),
              )
            }
          }
        }

        when (selectedTab) {
          PassbookSectionTab.WORK_LOGS -> {
            if (state.logs.isEmpty()) {
              item { EmptyPassbookCard("No completed work logs yet • এখনো কোনো কাজের লগ নেই") }
            } else {
              items(state.logs, key = { it.id }) { log -> PassbookWorkLogRow(log) }
            }
          }
          PassbookSectionTab.PAYMENTS -> {
            if (state.payments.isEmpty()) {
              item { EmptyPassbookCard("No payments recorded yet • এখনো কোনো পেমেন্ট হয়নি") }
            } else {
              items(state.payments, key = { it.id }) { payment -> PassbookPaymentRow(payment) }
            }
          }
          PassbookSectionTab.RATE_HISTORY -> {
            items(state.rateChanges, key = { it.id }) { rc -> PassbookRateChangeRow(rc) }
          }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
      }
    }
  }

  if (showLogoutConfirm) {
    AlertDialog(
      onDismissRequest = { showLogoutConfirm = false },
      title = { Text("Sign Out • প্রস্থান করুন") },
      text = { Text("Return to the KajHisab login portal?") },
      confirmButton = {
        TextButton(
          onClick = {
            showLogoutConfirm = false
            onLogout()
          }
        ) {
          Text("Sign Out")
        }
      },
      dismissButton = {
        TextButton(onClick = { showLogoutConfirm = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun PassbookStatTile(
  title: String,
  bengali: String,
  value: String,
  icon: ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.SemiBold,
        )
      }
      Text(
        text = value,
        fontFamily = KajMonoFont,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = accentColor,
      )
      Text(
        text = if (subtitle != null) "$bengali $subtitle" else bengali,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun PassbookWorkLogRow(log: WorkLogEntity) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = Formatters.formatDate(log.endTime),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = Formatters.formatRupees(log.earnedAmount),
          fontFamily = KajMonoFont,
          fontSize = 16.sp,
          fontWeight = FontWeight.Bold,
          color = LiveGreen,
        )
      }
      Text(
        text =
          "${Formatters.formatTime(log.startTime)} – ${Formatters.formatTime(log.endTime)} • ${Formatters.formatHoursShort(log.durationMillis)} @ ${Formatters.formatRate(log.rateApplied)}",
        fontFamily = KajMonoFont,
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (log.note.isNotBlank()) {
        Text(
          text = log.note,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          Icons.Rounded.Verified,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "Recorded By: ${log.recordedByName}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun PassbookPaymentRow(payment: PaymentEntity) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = payment.mode,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        Text(
          text = Formatters.formatRupees(payment.amount),
          fontFamily = KajMonoFont,
          fontSize = 16.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Text(
        text = Formatters.formatDateTime(payment.paymentDate),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (payment.note.isNotBlank()) {
        Text(
          text = payment.note,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Text(
        text = "Recorded By: ${payment.recordedByName}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun PassbookRateChangeRow(rc: RateChangeEntity) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = "${Formatters.formatRate(rc.oldRate)} → ${Formatters.formatRate(rc.newRate)}",
          fontFamily = KajMonoFont,
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
        )
        Text(
          text = "Updated ${Formatters.formatDateTime(rc.changedAt)} • By ${rc.recordedByName}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun EmptyPassbookCard(message: String) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(20.dp),
    )
  }
}
