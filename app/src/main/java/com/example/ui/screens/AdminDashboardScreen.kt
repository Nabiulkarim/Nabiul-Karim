package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ControllerRole
import com.example.data.local.PaymentEntity
import com.example.data.local.WorkLogEntity
import com.example.data.local.WorkerEntity
import com.example.domain.WorkerLedgerSummary
import com.example.ui.AdminDashboardUiState
import com.example.ui.AdminTab
import com.example.ui.WorkerStatusFilter
import com.example.ui.components.AvatarPhoto
import com.example.ui.components.BalanceBadge
import com.example.ui.components.LiveStopwatchBanner
import com.example.ui.components.RateBreakdownSection
import com.example.ui.components.WorkingStatusBadge
import com.example.ui.theme.DueRed
import com.example.ui.theme.KajMonoFont
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.SaffronAmber
import com.example.util.Formatters
import com.example.util.LocationUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
  state: AdminDashboardUiState,
  nowMillis: Long,
  snackbarHostState: SnackbarHostState,
  onSelectTab: (AdminTab) -> Unit,
  onWorkerSearchChanged: (String) -> Unit,
  onWorkerStatusFilterChanged: (WorkerStatusFilter) -> Unit,
  onWorkLogSearchChanged: (String) -> Unit,
  onPaymentSearchChanged: (String) -> Unit,
  onAddWorker:
    (
      name: String,
      role: String,
      mobile: String,
      rate: Double,
      employeeId: String,
      photoUri: String?,
    ) -> Unit,
  onUpdateWorker:
    (
      id: String,
      name: String,
      role: String,
      mobile: String,
      rate: Double,
      employeeId: String,
      photoUri: String?,
    ) -> Unit,
  onDeleteWorker: (id: String) -> Unit,
  onCheckInWorker: (id: String) -> Unit,
  onCheckOutWorker: (id: String, note: String) -> Unit,
  onRecordPayment: (workerId: String, amount: Double, mode: String, dateMillis: Long, note: String) -> Unit,
  onAddController:
    (
      name: String,
      mobile: String,
      pin: String,
      employeeId: String,
      role: String,
      photoUri: String?,
    ) -> Unit,
  onUpdateController:
    (
      id: String,
      name: String,
      mobile: String,
      pin: String,
      employeeId: String,
      role: String,
      photoUri: String?,
    ) -> Unit,
  onRemoveController: (id: String) -> Unit,
  onRestoreSampleData: () -> Unit,
  onClearAllData: () -> Unit,
  onBuildWorkLogsCsv: () -> String,
  onBuildPaymentsCsv: () -> String,
  onNotify: (String) -> Unit,
  onLogout: () -> Unit,
  onViewPublicBoard: () -> Unit = {},
  onUpgradeToOtpSync: () -> Unit = {},
  onUpdateRemoteSiteConfig:
    (
      siteTitle: String,
      siteSubtitle: String,
      noticeText: String,
      latestVersionCode: Int,
      updateUrl: String,
      updateMessage: String,
    ) -> Unit =
    { _, _, _, _, _, _ -> },
) {
  val context = LocalContext.current
  val canWriteLedger = ControllerRole.canWriteLedger(state.activeController.role)
  val canManageControllers = ControllerRole.canManageControllers(state.activeController.role)

  var showAddWorkerDialog by remember { mutableStateOf(false) }
  var editingWorker by remember { mutableStateOf<WorkerEntity?>(null) }
  var checkOutTarget by remember { mutableStateOf<WorkerEntity?>(null) }
  var paymentTargetWorker by remember { mutableStateOf<WorkerEntity?>(null) }
  var showGlobalPaymentDialog by remember { mutableStateOf(false) }
  var deleteConfirmWorker by remember { mutableStateOf<WorkerEntity?>(null) }
  var showManageControllers by remember { mutableStateOf(false) }
  var showRemoteConfigDialog by remember { mutableStateOf(false) }
  var showResetDialog by remember { mutableStateOf(false) }
  var showLogoutConfirm by remember { mutableStateOf(false) }

  var pendingCsvContent by remember { mutableStateOf<String?>(null) }
  var hasLocationPermission by remember {
    mutableStateOf(LocationUtils.hasLocationPermission(context))
  }
  var pendingLocationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

  val locationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
      hasLocationPermission = LocationUtils.hasLocationPermission(context)
      pendingLocationAction?.invoke()
      pendingLocationAction = null
    }

  fun runWithLocationCheck(action: () -> Unit) {
    if (!LocationUtils.hasLocationPermission(context)) {
      pendingLocationAction = action
      locationPermissionLauncher.launch(LocationUtils.FOREGROUND_LOCATION_PERMISSIONS)
    } else {
      hasLocationPermission = true
      action()
    }
  }

  val csvCreateLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
      val csv = pendingCsvContent
      pendingCsvContent = null
      if (uri != null && csv != null) {
        val ok = writeCsvToUri(context, uri, csv)
        onNotify(if (ok) "CSV exported successfully • CSV সংরক্ষিত" else "CSV export failed")
      }
    }

  BackHandler {
    if (state.currentTab != AdminTab.WORKERS) {
      onSelectTab(AdminTab.WORKERS)
    } else {
      showLogoutConfirm = true
    }
  }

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
              AvatarPhoto(
                photoUri = state.activeController.photoUri,
                contentDescription = state.activeController.name,
                size = 38.dp,
                isController = true,
                borderColor = MaterialTheme.colorScheme.primary,
              )
              Column {
                Text(
                  text = "KajHisab Admin • কন্ট্রোলার",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                val ctrlBadge =
                  state.activeController.employeeId.takeIf { it.isNotBlank() }?.let { "$it • " } ?: ""
                Text(
                  text = "$ctrlBadge${state.activeController.name}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          },
          actions = {
            IconButton(
              onClick = onViewPublicBoard,
              modifier = Modifier.testTag("admin_view_public_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Visibility,
                contentDescription = "View Public Board",
              )
            }
            IconButton(
              onClick = { showManageControllers = true },
              modifier = Modifier.testTag("manage_controllers_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.SupervisorAccount,
                contentDescription = "Manage Controllers",
              )
            }
            if (canManageControllers) {
              IconButton(
                onClick = { showRemoteConfigDialog = true },
                modifier = Modifier.testTag("admin_remote_config_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Campaign,
                  contentDescription = "Live Notice & Remote Config",
                )
              }
              IconButton(
                onClick = { showResetDialog = true },
                modifier = Modifier.testTag("reset_clear_data_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.RestartAlt,
                  contentDescription = "Reset or Clear Data",
                )
              }
            }
            IconButton(
              onClick = { showLogoutConfirm = true },
              modifier = Modifier.testTag("admin_logout_button"),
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
      },
      bottomBar = {
        if (!useRail) {
          NavigationBar {
            NavigationBarItem(
              selected = state.currentTab == AdminTab.WORKERS,
              onClick = { onSelectTab(AdminTab.WORKERS) },
              icon = { Icon(Icons.Rounded.Groups, contentDescription = null) },
              label = { Text("Workers (${state.allWorkers.size})") },
              modifier = Modifier.testTag("nav_tab_workers"),
            )
            NavigationBarItem(
              selected = state.currentTab == AdminTab.WORK_LOGS,
              onClick = { onSelectTab(AdminTab.WORK_LOGS) },
              icon = { Icon(Icons.Rounded.History, contentDescription = null) },
              label = { Text("Logs (${state.allWorkLogs.size})") },
              modifier = Modifier.testTag("nav_tab_logs"),
            )
            NavigationBarItem(
              selected = state.currentTab == AdminTab.PAYMENTS,
              onClick = { onSelectTab(AdminTab.PAYMENTS) },
              icon = { Icon(Icons.Rounded.Payments, contentDescription = null) },
              label = { Text("Payments (${state.allPayments.size})") },
              modifier = Modifier.testTag("nav_tab_payments"),
            )
          }
        }
      },
      floatingActionButton = {
        if (canWriteLedger) {
          when (state.currentTab) {
            AdminTab.WORKERS ->
              ExtendedFloatingActionButton(
                onClick = { showAddWorkerDialog = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Add Worker • কর্মী যোগ") },
                modifier = Modifier.testTag("fab_add_worker"),
              )
            AdminTab.PAYMENTS ->
              if (state.allWorkers.isNotEmpty()) {
                ExtendedFloatingActionButton(
                  onClick = { showGlobalPaymentDialog = true },
                  icon = { Icon(Icons.Rounded.Payments, contentDescription = null) },
                  text = { Text("Record Payment • পেমেন্ট") },
                  modifier = Modifier.testTag("fab_add_payment"),
                )
              }
            AdminTab.WORK_LOGS -> Unit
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            // Top KPI Strip
            item {
              AdminKpiStrip(
                workingNowCount = state.workingNowCount,
                totalDueAmount = state.totalDueAmount,
                totalPaidAmount = state.totalPaidAmount,
              )
            }

            // Role & Cloud Sync Status Strip
            item {
              RoleAndSyncBanner(
                role = state.activeController.role,
                isFirebaseConfigured = state.isFirebaseConfigured,
                isCloudSynced = state.isCloudSynced,
                onUpgradeToOtpSync = onUpgradeToOtpSync,
              )
            }

            // Location Permission Status Strip
            item {
              LocationStatusBanner(
                hasPermission = hasLocationPermission,
                isGpsEnabled = LocationUtils.isLocationEnabled(context),
                onRequestPermission = {
                  locationPermissionLauncher.launch(LocationUtils.FOREGROUND_LOCATION_PERMISSIONS)
                },
              )
            }

            when (state.currentTab) {
              AdminTab.WORKERS -> {
                item {
                  AdminSearchField(
                    query = state.workerSearchQuery,
                    onQueryChange = onWorkerSearchChanged,
                    placeholder = "Search ID, Name, Mobile, or Role • আইডি, নাম বা মোবাইল",
                    testTag = "workers_search_input",
                  )
                }
                item {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    FilterChip(
                      selected = state.workerStatusFilter == WorkerStatusFilter.ALL,
                      onClick = { onWorkerStatusFilterChanged(WorkerStatusFilter.ALL) },
                      label = { Text("All (${state.allWorkers.size})") },
                      modifier = Modifier.testTag("filter_all"),
                    )
                    FilterChip(
                      selected = state.workerStatusFilter == WorkerStatusFilter.WORKING_NOW,
                      onClick = { onWorkerStatusFilterChanged(WorkerStatusFilter.WORKING_NOW) },
                      label = { Text("Working Now (${state.workingNowCount})") },
                      modifier = Modifier.testTag("filter_working"),
                    )
                    FilterChip(
                      selected = state.workerStatusFilter == WorkerStatusFilter.OFF_DUTY,
                      onClick = { onWorkerStatusFilterChanged(WorkerStatusFilter.OFF_DUTY) },
                      label = {
                        Text("Off Duty (${state.allWorkers.size - state.workingNowCount})")
                      },
                      modifier = Modifier.testTag("filter_off_duty"),
                    )
                  }
                }
                if (state.filteredWorkerSummaries.isEmpty()) {
                  item {
                    EmptyAdminListCard(
                      "No workers match your search or filter • কোনো কর্মী পাওয়া যায়নি"
                    )
                  }
                } else {
                  items(state.filteredWorkerSummaries, key = { it.worker.id }) { summary ->
                    AdminWorkerLedgerCard(
                      summary = summary,
                      nowMillis = nowMillis,
                      canWriteLedger = canWriteLedger,
                      onCheckIn = { runWithLocationCheck { onCheckInWorker(summary.worker.id) } },
                      onCheckOut = { runWithLocationCheck { checkOutTarget = summary.worker } },
                      onPay = { paymentTargetWorker = summary.worker },
                      onEdit = { editingWorker = summary.worker },
                      onDelete = { deleteConfirmWorker = summary.worker },
                    )
                  }
                }
              }

              AdminTab.WORK_LOGS -> {
                item {
                  AdminSearchField(
                    query = state.workLogSearchQuery,
                    onQueryChange = onWorkLogSearchChanged,
                    placeholder = "Search ID, Worker, Rate (₹), or Controller • লগ খুঁজুন",
                    testTag = "logs_search_input",
                  )
                }
                item {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "Showing ${state.filteredWorkLogs.size} shifts",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                      onClick = {
                        pendingCsvContent = onBuildWorkLogsCsv()
                        csvCreateLauncher.launch("kajhisab_work_logs.csv")
                      },
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier.height(48.dp).testTag("export_work_logs_csv"),
                    ) {
                      Icon(
                        Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                      Text("Export CSV • CSV")
                    }
                  }
                }
                if (state.filteredWorkLogs.isEmpty()) {
                  item { EmptyAdminListCard("No work logs found • কোনো কাজের লগ নেই") }
                } else {
                  val workerMap = state.allWorkers.associateBy { it.id }
                  items(state.filteredWorkLogs, key = { it.id }) { log ->
                    val worker = workerMap[log.workerId]
                    AdminWorkLogCard(
                      log = log,
                      workerEmployeeId = worker?.employeeId ?: "",
                      workerPhotoUri = worker?.photoUri,
                    )
                  }
                }
              }

              AdminTab.PAYMENTS -> {
                item {
                  AdminSearchField(
                    query = state.paymentSearchQuery,
                    onQueryChange = onPaymentSearchChanged,
                    placeholder = "Search ID, Worker, Mode, Note, or Controller • পেমেন্ট খুঁজুন",
                    testTag = "payments_search_input",
                  )
                }
                item {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "Showing ${state.filteredPayments.size} entries",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                      onClick = {
                        pendingCsvContent = onBuildPaymentsCsv()
                        csvCreateLauncher.launch("kajhisab_payments.csv")
                      },
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier.height(48.dp).testTag("export_payments_csv"),
                    ) {
                      Icon(
                        Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                      Text("Export CSV • CSV")
                    }
                  }
                }
                if (state.filteredPayments.isEmpty()) {
                  item { EmptyAdminListCard("No payment entries found • কোনো পেমেন্ট এন্ট্রি নেই") }
                } else {
                  val workerMap = state.allWorkers.associateBy { it.id }
                  items(state.filteredPayments, key = { it.id }) { payment ->
                    val worker = workerMap[payment.workerId]
                    AdminPaymentCard(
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

  // ---- Modals & Dialogs ----
  if (showAddWorkerDialog) {
    val suggestedWorkerId =
      remember(state.allWorkers) {
        val maxNum =
          state.allWorkers
            .mapNotNull {
              Regex("^KH-W(\\d+)$", RegexOption.IGNORE_CASE).find(it.employeeId)?.groupValues?.getOrNull(1)?.toIntOrNull()
            }
            .maxOrNull() ?: state.allWorkers.size
        "KH-W${(maxNum + 1).coerceAtLeast(1).toString().padStart(3, '0')}"
      }
    AddEditWorkerDialog(
      initialWorker = null,
      suggestedEmployeeId = suggestedWorkerId,
      onDismiss = { showAddWorkerDialog = false },
      onSave = { name, role, mobile, rate, employeeId, photoUri ->
        onAddWorker(name, role, mobile, rate, employeeId, photoUri)
        showAddWorkerDialog = false
      },
    )
  }

  editingWorker?.let { worker ->
    AddEditWorkerDialog(
      initialWorker = worker,
      onDismiss = { editingWorker = null },
      onSave = { name, role, mobile, rate, employeeId, photoUri ->
        onUpdateWorker(worker.id, name, role, mobile, rate, employeeId, photoUri)
        editingWorker = null
      },
    )
  }

  checkOutTarget?.let { worker ->
    CheckOutDialog(
      worker = worker,
      nowMillis = nowMillis,
      onDismiss = { checkOutTarget = null },
      onConfirm = { note ->
        onCheckOutWorker(worker.id, note)
        checkOutTarget = null
      },
    )
  }

  paymentTargetWorker?.let { worker ->
    RecordPaymentDialog(
      workers = state.allWorkers,
      preselectedWorker = worker,
      onDismiss = { paymentTargetWorker = null },
      onSave = { wId, amt, mode, date, note ->
        onRecordPayment(wId, amt, mode, date, note)
        paymentTargetWorker = null
      },
    )
  }

  if (showGlobalPaymentDialog) {
    RecordPaymentDialog(
      workers = state.allWorkers,
      preselectedWorker = null,
      onDismiss = { showGlobalPaymentDialog = false },
      onSave = { wId, amt, mode, date, note ->
        onRecordPayment(wId, amt, mode, date, note)
        showGlobalPaymentDialog = false
      },
    )
  }

  deleteConfirmWorker?.let { worker ->
    AlertDialog(
      onDismissRequest = { deleteConfirmWorker = null },
      title = { Text("Remove Worker • কর্মী মুছুন") },
      text = {
        Text(
          "Delete ${worker.name} and all their work logs and payment records? This cannot be undone."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteWorker(worker.id)
            deleteConfirmWorker = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteConfirmWorker = null }) { Text("Cancel") }
      },
    )
  }

  if (showManageControllers) {
    ManageControllersDialog(
      controllers = state.controllers,
      activeControllerId = state.activeController.id,
      canManageControllers = canManageControllers,
      onDismiss = { showManageControllers = false },
      onAddController = onAddController,
      onUpdateController = onUpdateController,
      onRemoveController = onRemoveController,
    )
  }

  if (showRemoteConfigDialog) {
    RemoteSiteConfigDialog(
      initialConfig = state.remoteConfig,
      isCloudSynced = state.isCloudSynced,
      onDismiss = { showRemoteConfigDialog = false },
      onSave = { title, subtitle, notice, ver, url, msg ->
        onUpdateRemoteSiteConfig(title, subtitle, notice, ver, url, msg)
        showRemoteConfigDialog = false
      },
    )
  }

  if (showResetDialog) {
    ResetClearDataDialog(
      onDismiss = { showResetDialog = false },
      onRestoreSampleData = onRestoreSampleData,
      onClearAllData = onClearAllData,
    )
  }

  if (showLogoutConfirm) {
    AlertDialog(
      onDismissRequest = { showLogoutConfirm = false },
      title = { Text("Sign Out • প্রস্থান করুন") },
      text = { Text("Sign out of Controller Admin portal?") },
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
private fun AdminKpiStrip(
  workingNowCount: Int,
  totalDueAmount: Double,
  totalPaidAmount: Double,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    KpiCard(
      label = "Working • চালু",
      value = workingNowCount.toString(),
      accent = LiveGreen,
      modifier = Modifier.weight(1f),
    )
    KpiCard(
      label = "Total Due • বকেয়া",
      value = Formatters.formatRupees(totalDueAmount, showDecimalsIfNeeded = false),
      accent = DueRed,
      modifier = Modifier.weight(1f),
    )
    KpiCard(
      label = "Paid • প্রদত্ত",
      value = Formatters.formatRupees(totalPaidAmount, showDecimalsIfNeeded = false),
      accent = SaffronAmber,
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun KpiCard(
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
private fun AdminSearchField(
  query: String,
  onQueryChange: (String) -> Unit,
  placeholder: String,
  testTag: String,
) {
  OutlinedTextField(
    value = query,
    onValueChange = onQueryChange,
    placeholder = { Text(placeholder, fontSize = 13.sp) },
    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
    trailingIcon = {
      if (query.isNotEmpty()) {
        IconButton(onClick = { onQueryChange("") }) {
          Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
        }
      }
    },
    singleLine = true,
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier.fillMaxWidth().testTag(testTag),
  )
}

@Composable
private fun AdminWorkerLedgerCard(
  summary: WorkerLedgerSummary,
  nowMillis: Long,
  canWriteLedger: Boolean,
  onCheckIn: () -> Unit,
  onCheckOut: () -> Unit,
  onPay: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val worker = summary.worker
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth().testTag("worker_card_${worker.mobile}"),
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
              if (worker.isCheckedIn) LiveGreen else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (worker.employeeId.isNotBlank()) {
              EmployeeIdPill(employeeId = worker.employeeId)
            }
            Text(
              text = worker.name,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${worker.role} • ${worker.mobile}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "Current Rate: ${Formatters.formatRate(worker.hourlyRate)}",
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

      // Action Buttons Row (RBAC gated)
      if (canWriteLedger) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (!worker.isCheckedIn) {
            Button(
              onClick = onCheckIn,
              shape = RoundedCornerShape(12.dp),
              modifier =
                Modifier.weight(1f).height(48.dp).testTag("checkin_button_${worker.mobile}"),
            ) {
              Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Check In • শুরু", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
          } else {
            Button(
              onClick = onCheckOut,
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
              shape = RoundedCornerShape(12.dp),
              modifier =
                Modifier.weight(1f).height(48.dp).testTag("checkout_button_${worker.mobile}"),
            ) {
              Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Check Out • শেষ", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
          }

          OutlinedButton(
            onClick = onPay,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(48.dp).testTag("pay_button_${worker.mobile}"),
          ) {
            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Pay", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
          }

          IconButton(
            onClick = onEdit,
            modifier = Modifier.size(48.dp).testTag("edit_worker_${worker.mobile}"),
          ) {
            Icon(Icons.Rounded.Edit, contentDescription = "Edit worker or rate")
          }

          IconButton(
            onClick = onDelete,
            modifier = Modifier.size(48.dp).testTag("delete_worker_${worker.mobile}"),
          ) {
            Icon(
              Icons.Rounded.DeleteOutline,
              contentDescription = "Delete worker",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      } else {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Auditor View-Only Access • শুধুমাত্র দেখার অনুমতি",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun AdminWorkLogCard(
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
              EmployeeIdPill(employeeId = workerEmployeeId)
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
          "${Formatters.formatHoursShort(log.durationMillis)} @ ${Formatters.formatRate(log.rateApplied)} (Locked Rate)",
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
private fun AdminPaymentCard(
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
              EmployeeIdPill(employeeId = workerEmployeeId)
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
private fun RoleAndSyncBanner(
  role: String,
  isFirebaseConfigured: Boolean,
  isCloudSynced: Boolean,
  onUpgradeToOtpSync: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("role_and_sync_banner"),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Security,
          contentDescription = "Controller Role",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = ControllerRole.shortBadge(role),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector =
            if (isCloudSynced) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
          contentDescription = "Cloud Sync Status",
          tint =
            if (isCloudSynced) LiveGreen
            else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text =
            when {
              isCloudSynced -> "Cloud Sync Live"
              isFirebaseConfigured -> "Local Preview"
              else -> "Local Mode"
            },
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color =
            if (isCloudSynced) LiveGreen
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!isCloudSynced && isFirebaseConfigured) {
          TextButton(
            onClick = onUpgradeToOtpSync,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            modifier = Modifier.height(48.dp).testTag("admin_upgrade_otp_button"),
          ) {
            Text("Verify OTP", fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun LocationStatusBanner(
  hasPermission: Boolean,
  isGpsEnabled: Boolean,
  onRequestPermission: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("location_status_banner"),
    shape = RoundedCornerShape(14.dp),
    color =
      if (hasPermission) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
      else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector =
            if (hasPermission) Icons.Rounded.LocationOn else Icons.Rounded.LocationOff,
          contentDescription = "Site GPS Status",
          tint =
            if (hasPermission) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.error,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text =
            when {
              !hasPermission ->
                "Location permission required for Check-In GPS • লোকেশন পারমিশন দিন"
              !isGpsEnabled ->
                "Location granted (enable device GPS for coordinates)"
              else -> "Site GPS Active • চেক-ইন/আউটে লোকেশন সেভ হবে"
            },
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color =
            if (hasPermission) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onErrorContainer,
        )
      }
      if (!hasPermission) {
        Spacer(modifier = Modifier.width(8.dp))
        Button(
          onClick = onRequestPermission,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.height(48.dp).testTag("grant_location_button"),
        ) {
          Text("Allow • অনুমতি", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun EmployeeIdPill(employeeId: String) {
  Surface(
    color = MaterialTheme.colorScheme.primaryContainer,
    shape = RoundedCornerShape(6.dp),
  ) {
    Text(
      text = "ID: $employeeId",
      fontFamily = KajMonoFont,
      fontSize = 10.sp,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onPrimaryContainer,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}

@Composable
private fun EmptyAdminListCard(message: String) {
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

private fun writeCsvToUri(context: Context, uri: Uri, csv: String): Boolean {
  return runCatching {
      context.contentResolver.openOutputStream(uri)?.use { out ->
        out.write(csv.toByteArray(Charsets.UTF_8))
        out.flush()
      } ?: error("Cannot open output stream")
    }
    .isSuccess
}
