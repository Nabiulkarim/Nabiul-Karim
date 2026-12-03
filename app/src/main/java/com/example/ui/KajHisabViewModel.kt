package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ControllerEntity
import com.example.data.local.KajHisabDatabase
import com.example.data.local.KajHisabRepository
import com.example.data.local.PaymentEntity
import com.example.data.local.RateChangeEntity
import com.example.data.local.WorkLogEntity
import com.example.data.local.WorkerEntity
import com.example.domain.WageCalculator
import com.example.domain.WorkerLedgerSummary
import com.example.util.CsvExporter
import com.example.util.Formatters
import kotlin.random.Random
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LoginPortalTab {
  WORKER_PASSBOOK,
  CONTROLLER_ADMIN,
}

enum class AdminTab {
  WORKERS,
  WORK_LOGS,
  PAYMENTS,
}

enum class WorkerStatusFilter {
  ALL,
  WORKING_NOW,
  OFF_DUTY,
}

sealed interface AuthSession {
  data object LoggedOut : AuthSession

  data class WorkerSession(val workerId: String) : AuthSession

  data class ControllerSession(val controllerId: String) : AuthSession
}

data class LoginUiState(
  val selectedPortal: LoginPortalTab = LoginPortalTab.WORKER_PASSBOOK,
  // Worker OTP portal
  val workerMobileInput: String = "",
  val otpSent: Boolean = false,
  val generatedOtp: String? = null,
  val otpInput: String = "",
  val resendSecondsRemaining: Int = 0,
  val simulatedSmsBanner: String? = null,
  val workerAuthError: String? = null,
  // Controller PIN portal
  val controllerMobileInput: String = "",
  val controllerPinInput: String = "",
  val controllerAuthError: String? = null,
)

data class WorkerPassbookUiState(
  val summary: WorkerLedgerSummary,
  val logs: List<WorkLogEntity>,
  val payments: List<PaymentEntity>,
  val rateChanges: List<RateChangeEntity>,
)

data class AdminDashboardUiState(
  val activeController: ControllerEntity,
  val controllers: List<ControllerEntity>,
  val allWorkers: List<WorkerEntity>,
  val workerSummaries: List<WorkerLedgerSummary>,
  val filteredWorkerSummaries: List<WorkerLedgerSummary>,
  val filteredWorkLogs: List<WorkLogEntity>,
  val filteredPayments: List<PaymentEntity>,
  val allWorkLogs: List<WorkLogEntity>,
  val allPayments: List<PaymentEntity>,
  val allRateChanges: List<RateChangeEntity>,
  val currentTab: AdminTab,
  val workerSearchQuery: String,
  val workerStatusFilter: WorkerStatusFilter,
  val workLogSearchQuery: String,
  val paymentSearchQuery: String,
  val workingNowCount: Int,
  val totalDueAmount: Double,
  val totalPaidAmount: Double,
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class KajHisabViewModel(application: Application) : AndroidViewModel(application) {
  private val repository: KajHisabRepository

  private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
  val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

  private val _session = MutableStateFlow<AuthSession>(AuthSession.LoggedOut)
  val session: StateFlow<AuthSession> = _session.asStateFlow()

  private val _loginState = MutableStateFlow(LoginUiState())
  val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

  private val _adminTab = MutableStateFlow(AdminTab.WORKERS)
  private val _workerSearch = MutableStateFlow("")
  private val _workerFilter = MutableStateFlow(WorkerStatusFilter.ALL)
  private val _workLogSearch = MutableStateFlow("")
  private val _paymentSearch = MutableStateFlow("")

  private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val snackbarEvents = _snackbarEvents.asSharedFlow()

  private var otpCountdownJob: Job? = null

  val availableControllers: StateFlow<List<ControllerEntity>>
  val availableWorkersForDemo: StateFlow<List<WorkerEntity>>
  val workerPassbookState: StateFlow<WorkerPassbookUiState?>
  val adminDashboardState: StateFlow<AdminDashboardUiState?>

  init {
    val db = KajHisabDatabase.getInstance(application)
    repository = KajHisabRepository(db)

    viewModelScope.launch { repository.seedIfEmpty() }

    // 1-second ticker for live stopwatch and accrued wage counter
    viewModelScope.launch {
      while (true) {
        _nowMillis.value = System.currentTimeMillis()
        delay(1000L)
      }
    }

    availableControllers =
      repository.controllers.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    availableWorkersForDemo =
      repository.workers.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Strictly isolated Worker Passbook flow: observes ONLY the authenticated worker's records
    workerPassbookState =
      _session
        .flatMapLatest { auth ->
          if (auth is AuthSession.WorkerSession) {
            combine(
              repository.observeWorker(auth.workerId),
              repository.observeWorkerLogs(auth.workerId),
              repository.observeWorkerPayments(auth.workerId),
              repository.observeWorkerRateChanges(auth.workerId),
            ) { worker, logs, payments, rateChanges ->
              if (worker == null) {
                null
              } else {
                val summary = WageCalculator.calculateWorkerSummary(worker, logs, payments)
                WorkerPassbookUiState(
                  summary = summary,
                  logs = logs,
                  payments = payments,
                  rateChanges = rateChanges,
                )
              }
            }
          } else {
            flowOf(null)
          }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Controller Admin Dashboard flow
    val baseDataFlow =
      combine(
        repository.controllers,
        repository.workers,
        repository.workLogs,
        repository.payments,
        repository.rateChanges,
      ) { controllers, workers, logs, payments, rateChanges ->
        Tuple5(controllers, workers, logs, payments, rateChanges)
      }

    val filterDataFlow =
      combine(
        _adminTab,
        _workerSearch,
        _workerFilter,
        _workLogSearch,
        _paymentSearch,
      ) { tab, wSearch, wFilter, logSearch, paySearch ->
        Tuple5(tab, wSearch, wFilter, logSearch, paySearch)
      }

    adminDashboardState =
      combine(_session, baseDataFlow, filterDataFlow) { auth, base, filters ->
          val controllerId = (auth as? AuthSession.ControllerSession)?.controllerId ?: return@combine null
          val activeController =
            base.first.firstOrNull { it.id == controllerId } ?: return@combine null

          val workers = base.second
          val logs = base.third
          val payments = base.fourth
          val rateChanges = base.fifth

          val summaries =
            workers.map { worker -> WageCalculator.calculateWorkerSummary(worker, logs, payments) }

          val empIdByWorker = workers.associate { it.id to it.employeeId.lowercase() }

          val wQuery = filters.second.trim().lowercase()
          val filteredSummaries =
            summaries.filter { s ->
              val matchesStatus =
                when (filters.third) {
                  WorkerStatusFilter.ALL -> true
                  WorkerStatusFilter.WORKING_NOW -> s.worker.isCheckedIn
                  WorkerStatusFilter.OFF_DUTY -> !s.worker.isCheckedIn
                }
              val matchesQuery =
                wQuery.isEmpty() ||
                  s.worker.name.lowercase().contains(wQuery) ||
                  s.worker.employeeId.lowercase().contains(wQuery) ||
                  s.worker.mobile.contains(wQuery) ||
                  s.worker.role.lowercase().contains(wQuery)
              matchesStatus && matchesQuery
            }

          val lQuery = filters.fourth.trim().lowercase()
          val filteredLogs =
            logs.filter { log ->
              lQuery.isEmpty() ||
                log.workerName.lowercase().contains(lQuery) ||
                (empIdByWorker[log.workerId]?.contains(lQuery) == true) ||
                log.recordedByName.lowercase().contains(lQuery) ||
                Formatters.formatRate(log.rateApplied).lowercase().contains(lQuery) ||
                log.rateApplied.toInt().toString().contains(lQuery) ||
                log.note.lowercase().contains(lQuery)
            }

          val pQuery = filters.fifth.trim().lowercase()
          val filteredPayments =
            payments.filter { pay ->
              pQuery.isEmpty() ||
                pay.workerName.lowercase().contains(pQuery) ||
                (empIdByWorker[pay.workerId]?.contains(pQuery) == true) ||
                pay.mode.lowercase().contains(pQuery) ||
                pay.note.lowercase().contains(pQuery) ||
                pay.recordedByName.lowercase().contains(pQuery)
            }

          AdminDashboardUiState(
            activeController = activeController,
            controllers = base.first,
            allWorkers = workers,
            workerSummaries = summaries,
            filteredWorkerSummaries = filteredSummaries,
            filteredWorkLogs = filteredLogs,
            filteredPayments = filteredPayments,
            allWorkLogs = logs,
            allPayments = payments,
            allRateChanges = rateChanges,
            currentTab = filters.first,
            workerSearchQuery = filters.second,
            workerStatusFilter = filters.third,
            workLogSearchQuery = filters.fourth,
            paymentSearchQuery = filters.fifth,
            workingNowCount = workers.count { it.isCheckedIn },
            totalDueAmount = summaries.sumOf { it.netBalance.coerceAtLeast(0.0) },
            totalPaidAmount = payments.sumOf { it.amount },
          )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
  }

  // ---- Login Portal Actions ----

  fun selectLoginPortal(tab: LoginPortalTab) {
    _loginState.update {
      it.copy(
        selectedPortal = tab,
        workerAuthError = null,
        controllerAuthError = null,
      )
    }
  }

  fun onWorkerMobileChanged(value: String) {
    val digits = value.filter { it.isDigit() }.take(10)
    _loginState.update {
      it.copy(
        workerMobileInput = digits,
        workerAuthError = null,
        otpSent = false,
        generatedOtp = null,
        otpInput = "",
        simulatedSmsBanner = null,
      )
    }
    otpCountdownJob?.cancel()
  }

  fun onWorkerOtpChanged(value: String) {
    val digits = value.filter { it.isDigit() }.take(6)
    _loginState.update { it.copy(otpInput = digits, workerAuthError = null) }
  }

  fun sendWorkerOtp() {
    val mobile = _loginState.value.workerMobileInput.trim()
    if (mobile.length != 10) {
      _loginState.update {
        it.copy(workerAuthError = "Enter a valid 10-digit mobile number • ১০ সংখ্যার মোবাইল নম্বর দিন")
      }
      return
    }
    viewModelScope.launch {
      val worker = repository.findWorkerByMobile(mobile)
      if (worker == null) {
        _loginState.update {
          it.copy(
            workerAuthError =
              "Mobile number not registered. Ask your Controller to add you • নম্বরটি নিবন্ধিত নয়"
          )
        }
        return@launch
      }
      issueOtpForMobile(mobile)
    }
  }

  fun resendWorkerOtp() {
    if (_loginState.value.resendSecondsRemaining > 0) return
    val mobile = _loginState.value.workerMobileInput.trim()
    if (mobile.length == 10) {
      issueOtpForMobile(mobile)
    }
  }

  private fun issueOtpForMobile(mobile: String) {
    val otp = Random.nextInt(100000, 999999).toString()
    _loginState.update {
      it.copy(
        otpSent = true,
        generatedOtp = otp,
        otpInput = "",
        resendSecondsRemaining = 30,
        simulatedSmsBanner = "SMS OTP for $mobile: $otp",
        workerAuthError = null,
      )
    }
    otpCountdownJob?.cancel()
    otpCountdownJob =
      viewModelScope.launch {
        for (sec in 29 downTo 0) {
          delay(1000L)
          _loginState.update { it.copy(resendSecondsRemaining = sec) }
        }
      }
  }

  fun autofillWorkerOtp() {
    val otp = _loginState.value.generatedOtp ?: return
    _loginState.update { it.copy(otpInput = otp, workerAuthError = null) }
  }

  fun verifyWorkerOtpAndLogin() {
    val state = _loginState.value
    if (!state.otpSent || state.generatedOtp == null) {
      _loginState.update { it.copy(workerAuthError = "Please request an OTP first • আগে OTP পাঠান") }
      return
    }
    if (state.otpInput != state.generatedOtp) {
      _loginState.update {
        it.copy(workerAuthError = "Invalid 6-digit OTP. Check the SMS toast • ভুল OTP")
      }
      return
    }
    viewModelScope.launch {
      val worker = repository.findWorkerByMobile(state.workerMobileInput)
      if (worker == null) {
        _loginState.update { it.copy(workerAuthError = "Worker account not found") }
      } else {
        otpCountdownJob?.cancel()
        _loginState.value = LoginUiState(selectedPortal = LoginPortalTab.WORKER_PASSBOOK)
        _session.value = AuthSession.WorkerSession(worker.id)
      }
    }
  }

  fun prefillDemoWorkerMobile(mobile: String) {
    onWorkerMobileChanged(mobile)
  }

  fun onControllerMobileChanged(value: String) {
    val digits = value.filter { it.isDigit() }.take(10)
    _loginState.update { it.copy(controllerMobileInput = digits, controllerAuthError = null) }
  }

  fun onControllerPinChanged(value: String) {
    val digits = value.filter { it.isDigit() }.take(4)
    _loginState.update { it.copy(controllerPinInput = digits, controllerAuthError = null) }
  }

  fun loginController() {
    val state = _loginState.value
    if (state.controllerMobileInput.length != 10) {
      _loginState.update {
        it.copy(controllerAuthError = "Enter 10-digit mobile number • ১০ সংখ্যার মোবাইল দিন")
      }
      return
    }
    if (state.controllerPinInput.length != 4) {
      _loginState.update { it.copy(controllerAuthError = "Enter 4-digit PIN • ৪ সংখ্যার পিন দিন") }
      return
    }
    viewModelScope.launch {
      val controller =
        repository.authenticateController(state.controllerMobileInput, state.controllerPinInput)
      if (controller == null) {
        _loginState.update {
          it.copy(
            controllerAuthError = "Invalid Mobile Number or 4-Digit PIN • মোবাইল বা পিন সঠিক নয়"
          )
        }
      } else {
        _loginState.value = LoginUiState(selectedPortal = LoginPortalTab.CONTROLLER_ADMIN)
        _session.value = AuthSession.ControllerSession(controller.id)
      }
    }
  }

  fun demoLoginController(controller: ControllerEntity) {
    _loginState.value = LoginUiState(selectedPortal = LoginPortalTab.CONTROLLER_ADMIN)
    _session.value = AuthSession.ControllerSession(controller.id)
  }

  fun logout() {
    otpCountdownJob?.cancel()
    _loginState.value = LoginUiState()
    _session.value = AuthSession.LoggedOut
  }

  // ---- Admin Dashboard Filters ----

  fun selectAdminTab(tab: AdminTab) {
    _adminTab.value = tab
  }

  fun setWorkerSearch(query: String) {
    _workerSearch.value = query
  }

  fun setWorkerStatusFilter(filter: WorkerStatusFilter) {
    _workerFilter.value = filter
  }

  fun setWorkLogSearch(query: String) {
    _workLogSearch.value = query
  }

  fun setPaymentSearch(query: String) {
    _paymentSearch.value = query
  }

  // ---- Admin Business Actions ----

  private fun currentController(): ControllerEntity? {
    val id = (_session.value as? AuthSession.ControllerSession)?.controllerId ?: return null
    return adminDashboardState.value?.controllers?.firstOrNull { it.id == id }
  }

  fun addWorker(
    name: String,
    role: String,
    mobile: String,
    rate: Double,
    employeeId: String = "",
    photoUri: String? = null,
  ) {
    val controller = currentController() ?: return
    viewModelScope.launch {
      repository
        .addWorker(name, role, mobile, rate, employeeId, photoUri, controller)
        .onSuccess { _snackbarEvents.emit("Worker added by ${controller.name}") }
        .onFailure { _snackbarEvents.emit(it.message ?: "Failed to add worker") }
    }
  }

  fun updateWorker(
    workerId: String,
    name: String,
    role: String,
    mobile: String,
    rate: Double,
    employeeId: String = "",
    photoUri: String? = null,
  ) {
    val controller = currentController() ?: return
    viewModelScope.launch {
      repository
        .updateWorker(workerId, name, role, mobile, rate, employeeId, photoUri, controller)
        .onSuccess {
          _snackbarEvents.emit("Worker updated • Recorded by ${controller.name}")
        }
        .onFailure { _snackbarEvents.emit(it.message ?: "Failed to update worker") }
    }
  }

  fun updateOwnWorkerPhoto(workerId: String, photoUri: String) {
    viewModelScope.launch {
      repository
        .updateWorkerSelfPhoto(workerId, photoUri)
        .onSuccess { _snackbarEvents.emit("Profile photo updated • ফটো আপডেট হয়েছে") }
        .onFailure { _snackbarEvents.emit(it.message ?: "Failed to update photo") }
    }
  }

  fun deleteWorker(workerId: String) {
    viewModelScope.launch {
      repository
        .deleteWorker(workerId)
        .onSuccess { _snackbarEvents.emit("Worker removed • কর্মী মুছে ফেলা হয়েছে") }
        .onFailure { _snackbarEvents.emit(it.message ?: "Failed to remove worker") }
    }
  }

  fun checkInWorker(workerId: String) {
    val controller = currentController() ?: return
    viewModelScope.launch {
      repository
        .checkInWorker(workerId, controller)
        .onSuccess {
          _snackbarEvents.emit("Checked In • Recorded by ${controller.name}")
        }
        .onFailure { _snackbarEvents.emit(it.message ?: "Check-in failed") }
    }
  }

  fun checkOutWorker(workerId: String, note: String = "") {
    val controller = currentController() ?: return
    viewModelScope.launch {
      repository
        .checkOutWorker(workerId, controller, note)
        .onSuccess { log ->
          _snackbarEvents.emit(
            "Checked Out (${Formatters.formatRupees(log.earnedAmount)}) • By ${controller.name}"
          )
        }
        .onFailure { _snackbarEvents.emit(it.message ?: "Check-out failed") }
    }
  }

  fun recordPayment(workerId: String, amount: Double, mode: String, dateMillis: Long, note: String) {
    val controller = currentController() ?: return
    viewModelScope.launch {
      repository
        .recordPayment(workerId, amount, mode, dateMillis, note, controller)
        .onSuccess {
          _snackbarEvents.emit(
            "Payment ${Formatters.formatRupees(amount)} ($mode) • By ${controller.name}"
          )
        }
        .onFailure { _snackbarEvents.emit(it.message ?: "Failed to record payment") }
    }
  }

  fun addController(
    name: String,
    mobile: String,
    pin: String,
    employeeId: String = "",
    photoUri: String? = null,
  ) {
    viewModelScope.launch {
      repository
        .addController(name, mobile, pin, employeeId, photoUri)
        .onSuccess { _snackbarEvents.emit("Controller added • কন্ট্রোলার যোগ হয়েছে") }
        .onFailure { _snackbarEvents.emit(it.message ?: "Failed to add controller") }
    }
  }

  fun updateController(
    id: String,
    name: String,
    mobile: String,
    pin: String,
    employeeId: String = "",
    photoUri: String? = null,
  ) {
    viewModelScope.launch {
      repository
        .updateController(id, name, mobile, pin, employeeId, photoUri)
        .onSuccess { _snackbarEvents.emit("Controller updated • কন্ট্রোলার আপডেট হয়েছে") }
        .onFailure { _snackbarEvents.emit(it.message ?: "Failed to update controller") }
    }
  }

  fun removeController(id: String) {
    val activeId = (_session.value as? AuthSession.ControllerSession)?.controllerId
    if (id == activeId) {
      viewModelScope.launch {
        _snackbarEvents.emit("Cannot remove currently signed-in controller")
      }
      return
    }
    viewModelScope.launch {
      repository
        .removeController(id)
        .onSuccess { _snackbarEvents.emit("Controller removed • কন্ট্রোলার বাদ দেওয়া হয়েছে") }
        .onFailure { _snackbarEvents.emit(it.message ?: "Failed to remove controller") }
    }
  }

  fun restoreSampleData() {
    viewModelScope.launch {
      repository.restoreSampleData()
      val controllers = availableControllers.value
      val currentId = (_session.value as? AuthSession.ControllerSession)?.controllerId
      if (currentId != null && controllers.none { it.id == currentId }) {
        _session.value =
          AuthSession.ControllerSession(controllers.firstOrNull()?.id ?: com.example.data.local.SampleDataSeed.CONTROLLER_1_ID)
      }
      _snackbarEvents.emit("Sample Indian dataset restored • ডেমো ডেটা লোড হয়েছে")
    }
  }

  fun clearAllData() {
    viewModelScope.launch {
      repository.clearAllTransactionalData()
      _snackbarEvents.emit("All workers, logs & payments cleared • সব ডেটা মুছে ফেলা হয়েছে")
    }
  }

  fun buildWorkLogsCsv(): String {
    val state = adminDashboardState.value
    val logs = state?.filteredWorkLogs ?: emptyList()
    val empIds = state?.allWorkers?.associate { it.id to it.employeeId } ?: emptyMap()
    return CsvExporter.buildWorkLogsCsv(logs, empIds)
  }

  fun buildPaymentsCsv(): String {
    val state = adminDashboardState.value
    val payments = state?.filteredPayments ?: emptyList()
    val empIds = state?.allWorkers?.associate { it.id to it.employeeId } ?: emptyMap()
    return CsvExporter.buildPaymentsCsv(payments, empIds)
  }

  fun notifyMessage(message: String) {
    viewModelScope.launch { _snackbarEvents.emit(message) }
  }
}

private data class Tuple5<A, B, C, D, E>(
  val first: A,
  val second: B,
  val third: C,
  val fourth: D,
  val fifth: E,
)
