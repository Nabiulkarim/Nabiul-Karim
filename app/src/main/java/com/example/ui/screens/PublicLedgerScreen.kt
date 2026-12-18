package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.local.PaymentEntity
import com.example.data.local.WorkLogEntity
import com.example.domain.WorkerLedgerSummary
import com.example.ui.AdminTab
import com.example.ui.PublicLedgerUiState
import com.example.ui.WorkerStatusFilter
import com.example.ui.components.AvatarPhoto
import com.example.ui.components.BalanceBadge
import com.example.ui.components.LiveStopwatchBanner
import com.example.ui.components.RateBreakdownSection
import com.example.ui.components.WorkingStatusBadge
import com.example.ui.theme.DueRed
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.KajMonoFont
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.SaffronAmber
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicLedgerScreen(
  state: PublicLedgerUiState,
  nowMillis: Long,
  snackbarHostState: SnackbarHostState,
  onSelectTab: (AdminTab) -> Unit,
  onSearchQueryChanged: (String) -> Unit,
  onStatusFilterChanged: (WorkerStatusFilter) -> Unit,
  onOpenWorkerPassbook: () -> Unit,
  onOpenAdminPortal: () -> Unit,
) {
  val context = LocalContext.current
  val remote = state.remoteConfig
  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 700.dp

    Scaffold(
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                color = SaffronAmber,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(36.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = "₹",
                    fontFamily = KajMonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = Color.White,
                  )
                }
              }
              Column {
                Text(
                  text = remote.siteTitle.ifBlank { "KajHisab • কাজহিসাব" },
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = remote.siteSubtitle.ifBlank { "Live Public Board • সবার জন্য খাতা" },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          },
          actions = {
            IconButton(
              onClick = onOpenWorkerPassbook,
              modifier = Modifier.testTag("public_open_passbook_icon"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Badge,
                contentDescription = "Worker Passbook",
              )
            }
            Button(
              onClick = onOpenAdminPortal,
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier =
                Modifier.padding(end = 8.dp)
                  .height(40.dp)
                  .testTag("public_open_admin_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.AdminPanelSettings,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = if (state.signedInControllerId != null) "Admin Open" else "Admin",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.background
            ),
        )
      },
      bottomBar = {
        if (!useRail) {
          NavigationBar {
            NavigationBarItem(
              selected = state.currentTab == AdminTab.WORKERS,
              onClick = { onSelectTab(AdminTab.WORKERS) },
              icon = { Icon(Icons.Rounded.Groups, contentDescription = null) },
              label = { Text("Workers (${state.allWorkers.size})") },
              modifier = Modifier.testTag("public_nav_workers"),
            )
            NavigationBarItem(
              selected = state.currentTab == AdminTab.WORK_LOGS,
              onClick = { onSelectTab(AdminTab.WORK_LOGS) },
              icon = { Icon(Icons.Rounded.History, contentDescription = null) },
              label = { Text("Work Logs (${state.allWorkLogs.size})") },
              modifier = Modifier.testTag("public_nav_logs"),
            )
            NavigationBarItem(
              selected = state.currentTab == AdminTab.PAYMENTS,
              onClick = { onSelectTab(AdminTab.PAYMENTS) },
              icon = { Icon(Icons.Rounded.Payments, contentDescription = null) },
              label = { Text("Payments (${state.allPayments.size})") },
              modifier = Modifier.testTag("public_nav_payments"),
            )
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail) {
          NavigationRail(modifier = Modifier.fillMaxHeight()) {
            NavigationRailItem(
              selected = state.currentTab == AdminTab.WORKERS,
              onClick = { onSelectTab(AdminTab.WORKERS) },
              icon = { Icon(Icons.Rounded.Groups, contentDescription = null) },
              label = { Text("Workers") },
            )
            NavigationRailItem(
              selected = state.currentTab == AdminTab.WORK_LOGS,
              onClick = { onSelectTab(AdminTab.WORK_LOGS) },
              icon = { Icon(Icons.Rounded.History, contentDescription = null) },
              label = { Text("Logs") },
            )
            NavigationRailItem(
              selected = state.currentTab == AdminTab.PAYMENTS,
              onClick = { onSelectTab(AdminTab.PAYMENTS) },
              icon = { Icon(Icons.Rounded.Payments, contentDescription = null) },
              label = { Text("Payments") },
            )
          }
        }

        Box(
          modifier = Modifier.weight(1f).fillMaxHeight(),
          contentAlignment = Alignment.TopCenter,
        ) {
          LazyColumn(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            // Public Live Board Banner + Quick Action Bar
            item {
              PublicHeroSyncCard(
                isFirebaseConfigured = state.isFirebaseConfigured,
                isCloudSynced = state.isCloudSynced,
                signedInControllerId = state.signedInControllerId,
                onOpenWorkerPassbook = onOpenWorkerPassbook,
                onOpenAdminPortal = onOpenAdminPortal,
              )
            }

            if (remote.latestVersionCode > BuildConfig.VERSION_CODE && remote.updateUrl.startsWith("https://")) {
              item {
                Card(
                  shape = RoundedCornerShape(16.dp),
                  colors =
                    CardDefaults.cardColors(
                      containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    ),
                  modifier = Modifier.fillMaxWidth().testTag("public_update_available_card"),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(
                      modifier = Modifier.weight(1f),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = "App Update Available",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(22.dp),
                      )
                      Column {
                        Text(
                          text = "App Update Available • নতুন ভার্সন এসেছে",
                          style = MaterialTheme.typography.labelLarge,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        Text(
                          text =
                            remote.updateMessage.ifBlank {
                              "Tap Update to install the latest app version"
                            },
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                      }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                      onClick = {
                        runCatching {
                          context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(remote.updateUrl))
                          )
                        }
                      },
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier.height(48.dp).testTag("public_download_update_btn"),
                    ) {
                      Text("Update", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                  }
                }
              }
            }

            if (remote.noticeText.isNotBlank()) {
              item {
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = SaffronAmber.copy(alpha = 0.14f),
                  modifier = Modifier.fillMaxWidth().testTag("public_live_notice_banner"),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Campaign,
                      contentDescription = "Live Notice",
                      tint = SaffronAmber,
                      modifier = Modifier.size(20.dp),
                    )
                    Column {
                      Text(
                        text = "Live Notice • লাইভ নোটিশ",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SaffronAmber,
                      )
                      Text(
                        text = remote.noticeText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }
                }
              }
            }

            // KPI Summary Row
            item {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                PublicKpiTile(
                  label = "Working • চালু",
                  value = state.workingNowCount.toString(),
                  accent = LiveGreen,
                  modifier = Modifier.weight(1f),
                )
                PublicKpiTile(
                  label = "Total Due • বকেয়া",
                  value = Formatters.formatRupees(state.totalDueAmount, showDecimalsIfNeeded = false),
                  accent = DueRed,
                  modifier = Modifier.weight(1f),
                )
                PublicKpiTile(
                  label = "Paid • প্রদত্ত",
                  value = Formatters.formatRupees(state.totalPaidAmount, showDecimalsIfNeeded = false),
                  accent = SaffronAmber,
                  modifier = Modifier.weight(1f),
                )
              }
            }

            // Search Field
            item {
              OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChanged,
                placeholder = {
                  Text(
                    text =
                      when (state.currentTab) {
                        AdminTab.WORKERS -> "Search Worker, ID, or Trade • কর্মী খুঁজুন"
                        AdminTab.WORK_LOGS -> "Search Shift, Worker, or Rate • কাজের লগ খুঁজুন"
                        AdminTab.PAYMENTS -> "Search Payment, Worker, or Mode • পেমেন্ট খুঁজুন"
                      },
                    fontSize = 13.sp,
                  )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                  if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChanged("") }) {
                      Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                    }
                  }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("public_search_input"),
              )
            }

            when (state.currentTab) {
              AdminTab.WORKERS -> {
                item {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    FilterChip(
                      selected = state.workerStatusFilter == WorkerStatusFilter.ALL,
                      onClick = { onStatusFilterChanged(WorkerStatusFilter.ALL) },
                      label = { Text("All (${state.allWorkers.size})") },
                      modifier = Modifier.testTag("public_filter_all"),
                    )
                    FilterChip(
                      selected = state.workerStatusFilter == WorkerStatusFilter.WORKING_NOW,
                      onClick = { onStatusFilterChanged(WorkerStatusFilter.WORKING_NOW) },
                      label = { Text("Working Now (${state.workingNowCount})") },
                      modifier = Modifier.testTag("public_filter_working"),
                    )
                    FilterChip(
                      selected = state.workerStatusFilter == WorkerStatusFilter.OFF_DUTY,
                      onClick = { onStatusFilterChanged(WorkerStatusFilter.OFF_DUTY) },
                      label = {
                        Text("Off Duty (${state.allWorkers.size - state.workingNowCount})")
                      },
                      modifier = Modifier.testTag("public_filter_off_duty"),
                    )
                  }
                }
                if (state.filteredWorkerSummaries.isEmpty()) {
                  item {
                    PublicEmptyStateCard(
                      "No workers published yet • এখনো কোনো কর্মীর তথ্য যোগ করা হয়নি"
                    )
                  }
                } else {
                  items(state.filteredWorkerSummaries, key = { it.worker.id }) { summary ->
                    PublicWorkerCard(summary = summary, nowMillis = nowMillis)
                  }
                }
              }

              AdminTab.WORK_LOGS -> {
                if (state.filteredWorkLogs.isEmpty()) {
                  item {
                    PublicEmptyStateCard("No work logs recorded yet • এখনো কোনো কাজের লগ নেই")
                  }
                } else {
                  val workerMap = state.allWorkers.associateBy { it.id }
                  items(state.filteredWorkLogs, key = { it.id }) { log ->
                    val worker = workerMap[log.workerId]
                    PublicWorkLogCard(
                      log = log,
                      workerEmployeeId = worker?.employeeId ?: "",
                      workerPhotoUri = worker?.photoUri,
                    )
                  }
                }
              }

              AdminTab.PAYMENTS -> {
                if (state.filteredPayments.isEmpty()) {
                  item {
                    PublicEmptyStateCard(
                      "No payment entries recorded yet • এখনো কোনো পেমেন্ট এন্ট্রি নেই"
                    )
                  }
                } else {
                  val workerMap = state.allWorkers.associateBy { it.id }
                  items(state.filteredPayments, key = { it.id }) { payment ->
                    val worker = workerMap[payment.workerId]
                    PublicPaymentCard(
                      payment = payment,
                      workerEmployeeId = worker?.employeeId ?: "",
                      workerPhotoUri = worker?.photoUri,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PublicHeroSyncCard(
  isFirebaseConfigured: Boolean,
  isCloudSynced: Boolean,
  signedInControllerId: String?,
  onOpenWorkerPassbook: () -> Unit,
  onOpenAdminPortal: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .background(Brush.linearGradient(colors = listOf(EmeraldDeep, EmeraldPrimary)))
          .padding(16.dp)
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = Color.White.copy(alpha = 0.16f),
            shape = RoundedCornerShape(20.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector =
                  if (isCloudSynced) Icons.Rounded.CloudDone else Icons.Rounded.CloudQueue,
                contentDescription = "Live Sync Status",
                tint = if (isCloudSynced) Color(0xFF6EE7B7) else Color(0xFFFDE68A),
                modifier = Modifier.size(15.dp),
              )
              Text(
                text =
                  when {
                    isCloudSynced -> "Cloud Live Sync • সরাসরি আপডেট"
                    isFirebaseConfigured -> "Cloud Ready • সংযোগ হচ্ছে..."
                    else -> "Local Mode • লোকাল প্রিভিউ"
                  },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text(
            text = "Live Public Ledger • সবার জন্য উন্মুক্ত হিসাব",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          Text(
            text =
              "Everything added by Admin updates here in real time for everyone • অ্যাডমিন যা যোগ করবেন তা সাথে সাথে সবাই দেখতে পাবেন।",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFD1FAE5),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onOpenWorkerPassbook,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            modifier = Modifier.weight(1f).height(44.dp).testTag("public_banner_passbook_btn"),
          ) {
            Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("My Passbook", fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }

          Button(
            onClick = onOpenAdminPortal,
            colors = ButtonDefaults.buttonColors(containerColor = SaffronAmber),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(44.dp).testTag("public_banner_admin_btn"),
          ) {
            Icon(
              Icons.Rounded.AdminPanelSettings,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (signedInControllerId != null) "Add / Manage" else "Admin Login",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PublicKpiTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        fontFamily = KajMonoFont,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
        color = accent,
      )
    }
  }
}

@Composable
private fun PublicWorkerCard(
  summary: WorkerLedgerSummary,
  nowMillis: Long,
) {
  val worker = summary.worker
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth().testTag("public_worker_card_${worker.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.Top,
        ) {
          AvatarPhoto(
            photoUri = worker.photoUri,
            contentDescription = worker.name,
            size = 52.dp,
            borderColor =
              if (worker.isCheckedIn) LiveGreen
              else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (worker.employeeId.isNotBlank()) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = "ID: ${worker.employeeId}",
                  fontFamily = KajMonoFont,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
            Text(
              text = worker.name,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = worker.role,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "Rate: ${Formatters.formatRate(worker.hourlyRate)}",
              fontFamily = KajMonoFont,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          WorkingStatusBadge(isCheckedIn = worker.isCheckedIn)
          BalanceBadge(status = summary.balanceStatus, netBalance = summary.netBalance)
        }
      }

      if (worker.isCheckedIn && worker.activeStartTime != null) {
        LiveStopwatchBanner(
          startTimeMillis = worker.activeStartTime,
          rateApplied = worker.activeRateApplied ?: worker.hourlyRate,
          nowMillis = nowMillis,
          recordedByName = worker.activeRecordedByName,
          checkInLocation = worker.activeCheckInLocation,
        )
      }

      RateBreakdownSection(
        rateTiers = summary.rateTiers,
        totalEarned = summary.totalEarnedCompleted,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            "Paid: ${Formatters.formatRupees(summary.totalPaid)} • Hours: ${Formatters.formatHoursShort(summary.totalHoursMillis)}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (worker.lastUpdatedBy.isNotBlank()) {
          Text(
            text = "By ${worker.lastUpdatedBy.substringBefore(" (")}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun PublicWorkLogCard(
  log: WorkLogEntity,
  workerEmployeeId: String,
  workerPhotoUri: String?,
) {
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
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AvatarPhoto(photoUri = workerPhotoUri, contentDescription = log.workerName, size = 34.dp)
          Column {
            if (workerEmployeeId.isNotBlank()) {
              Text(
                text = workerEmployeeId,
                fontFamily = KajMonoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Text(
              text = log.workerName,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
        }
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
          "${Formatters.formatDate(log.endTime)} (${Formatters.formatTime(log.startTime)} – ${Formatters.formatTime(log.endTime)})",
        style = MaterialTheme.typography.bodySmall,
      )
      Text(
        text =
          "${Formatters.formatHoursShort(log.durationMillis)} @ ${Formatters.formatRate(log.rateApplied)}",
        fontFamily = KajMonoFont,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
      )
      if (log.checkInLocation.isNotBlank() || log.checkOutLocation.isNotBlank()) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            Icons.Rounded.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp),
          )
          val locText =
            when {
              log.checkInLocation.isNotBlank() && log.checkOutLocation.isNotBlank() ->
                "In: ${log.checkInLocation} • Out: ${log.checkOutLocation}"
              log.checkInLocation.isNotBlank() -> "Check-In: ${log.checkInLocation}"
              else -> "Check-Out: ${log.checkOutLocation}"
            }
          Text(
            text = locText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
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
private fun PublicPaymentCard(
  payment: PaymentEntity,
  workerEmployeeId: String,
  workerPhotoUri: String?,
) {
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
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AvatarPhoto(photoUri = workerPhotoUri, contentDescription = payment.workerName, size = 34.dp)
          Column {
            if (workerEmployeeId.isNotBlank()) {
              Text(
                text = workerEmployeeId,
                fontFamily = KajMonoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Text(
              text = payment.workerName,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        Text(
          text = Formatters.formatRupees(payment.amount),
          fontFamily = KajMonoFont,
          fontSize = 16.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
          text = Formatters.formatDateTime(payment.paymentDate),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (payment.note.isNotBlank()) {
        Text(
          text = payment.note,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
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
          text = "Recorded By: ${payment.recordedByName}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun PublicEmptyStateCard(message: String) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(24.dp),
    )
  }
}
