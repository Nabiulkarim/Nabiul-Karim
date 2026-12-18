package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ControllerEntity
import com.example.data.local.ControllerRole
import com.example.data.local.KajHisabDatabase
import com.example.data.local.KajHisabRepository
import com.example.data.local.PaymentEntity
import com.example.data.local.RateChangeEntity
import com.example.data.local.SampleDataSeed
import com.example.data.local.WorkLogEntity
import com.example.data.local.WorkerEntity
import com.example.data.remote.FirebaseClient
import com.example.data.remote.FirebasePhoneAuthService
import com.example.data.remote.FirestoreSyncManager
import com.example.data.remote.PhoneOtpSendEvent
import com.example.data.remote.RemoteSiteConfig
import com.example.domain.WageCalculator
import com.example.domain.WorkerLedgerSummary
import com.example.util.CsvExporter
import com.example.util.Formatters
import com.example.util.LocationUtils
import com.example.util.OtpNotificationHelper
import com.google.firebase.auth.PhoneAuthProvider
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

enum class ControllerAuthMode {
  FIREBASE_PHONE_OTP,
  PIN_LOCAL,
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
  data object PublicHome : AuthSession

  data object AuthPortal : AuthSession

  data class WorkerSession(val workerId: String) : AuthSession

  data class ControllerSession(val controllerId: String) : AuthSession
}

data class LoginUiState(
  val selectedPortal: LoginPortalTab = LoginPortalTab.WORKER_PASSBOOK,
  val isFirebaseConfigured: Boolean = false,
  // Worker OTP portal
  val workerMobileInput: String = "",
  val otpSent: Boolean = false,
  val generatedOtp: String? = null,
  val otpInput: String = "",
  val resendSecondsRemaining: Int = 0,
  val systemNotificationDispatched: Boolean = false,
  val simulatedSmsBanner: String? = null,
  val workerAuthError: String? = null,
  val isSendingWorkerOtp: Boolean = false,
  val isVerifyingWorkerOtp: Boolean = false,
  val isWorkerUsingFirebaseOtp: Boolean = false,
  val workerFirebaseVerificationId: String? = null,
  // Controller portal (Phone OTP + PIN fallback)
  val controllerAuthMode: ControllerAuthMode = ControllerAuthMode.PIN_LOCAL,
  val controllerMobileInput: String = "",
  val controllerPinInput: String = "",
  val controllerOtpSent: Boolean = false,
  val controllerOtpInput: String = "",
  val controllerResendSecondsRemaining: Int = 0,
  val isSendingControllerOtp: Boolean = false,
  val isVerifyingControllerOtp: Boolean = false,
  val controllerFirebaseVerificationId: String? = null,
  val controllerOtpBanner: String? = null,
  val controllerAuthError: String? = null,
)

data class WorkerPassbookUiState(
  val summary: WorkerLedgerSummary,
  val logs: List<WorkLogEntity>,
  val payments: List<PaymentEntity>,
  val rateChanges: List<RateChangeEntity>,
  val isFirebaseConfigured: Boolean = false,
  val isCloudSynced: Boolean = false,
)

data class PublicLedgerUiState(
  val allWorkers: List<WorkerEntity>,
  val workerSummaries: List<WorkerLedgerSummary>,
  val filteredWorkerSummaries: List<WorkerLedgerSummary>,
  val filteredWorkLogs: List<WorkLogEntity>,
  val filteredPayments: List<PaymentEntity>,
  val allWorkLogs: List<WorkLogEntity>,
  val allPayments: List<PaymentEntity>,
  val currentTab: AdminTab,
  val searchQuery: String,
  val workerStatusFilter: WorkerStatusFilter,
  val workingNowCount: Int,
  val totalDueAmount: Double,
  val totalPaidAmount: Double,
  val isFirebaseConfigured: Boolean = false,
  val isCloudSynced: Boolean = false,
  val signedInControllerId: String? = null,
  val remoteConfig: RemoteSiteConfig = RemoteSiteConfig(),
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
  val isFirebaseConfigured: Boolean = false,
  val isCloudSynced: Boolean = false,
  val remoteConfig: RemoteSiteConfig = RemoteSiteConfig(),
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class KajHisabViewModel(application: Application) : AndroidViewModel(application) {
  private val db = KajHisabDatabase.getInstance(application)
  private val syncManager = FirestoreSyncManager(application, db)
  private val repository = KajHisabRepository(db, syncManager)

  private val firebaseReady = syncManager.isFirebaseReady()

  private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
  val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

  private val _session = MutableStateFlow<AuthSession>(AuthSession.PublicHome)
  val session: StateFlow<AuthSession> = _session.asStateFlow()

  private val authPrefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val _savedWorkerId = MutableStateFlow(authPrefs.getString(KEY_SAVED_WORKER_ID, null))
  private val _savedWorkerMobile =
    MutableStateFlow(authPrefs.getString(KEY_SAVED_WORKER_MOBILE, null))

  private val _isCloudSynced = MutableStateFlow(false)
  private val _remoteConfig = MutableStateFlow(RemoteSiteConfig())
  private val _signedInCloudControllerId = MutableStateFlow<String?>(null)
  private val _activeLocalControllerId = MutableStateFlow<String?>(null)
  private val _signedInCloudWorkerId = MutableStateFlow<String?>(null)

  private val _publicTab = MutableStateFlow(AdminTab.WORKERS)
  private val _publicSearch = MutableStateFlow("")
  private val _publicFilter = MutableStateFlow(WorkerStatusFilter.ALL)

  private val _loginState =
    MutableStateFlow(
      LoginUiState(
        isFirebaseConfigured = firebaseReady,
        workerMobileInput = authPrefs.getString(KEY_SAVED_WORKER_MOBILE, "") ?: "",
        controllerAuthMode =
          if (firebaseReady) ControllerAuthMode.FIREBASE_PHONE_OTP else ControllerAuthMode.PIN_LOCAL,
      )
    )
  val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

  private val _adminTab = MutableStateFlow(AdminTab.WORKERS)
  private val _workerSearch = MutableStateFlow("")
  private val _workerFilter = MutableStateFlow(WorkerStatusFilter.ALL)
  private val _workLogSearch = MutableStateFlow("")
  private val _paymentSearch = MutableStateFlow("")

  private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val snackbarEvents = _snackbarEvents.asSharedFlow()

  private var otpCountdownJob: Job? = null
  private var controllerOtpCountdownJob: Job? = null
  private var workerResendToken: PhoneAuthProvider.ForceResendingToken? = null
  private var controllerResendToken: PhoneAuthProvider.ForceResendingToken? = null

  val availableControllers: StateFlow<List<ControllerEntity>>
  val savedWorkerForLogin: StateFlow<WorkerEntity?>
  val publicLedgerState: StateFlow<PublicLedgerUiState>
  val workerPassbookState: StateFlow<WorkerPassbookUiState?>
  val adminDashboardState: StateFlow<AdminDashboardUiState?>

  init {
    OtpNotificationHelper.ensureChannel(application)

    if (firebaseReady) {
      syncManager.startRemoteConfigSync { cfg -> _remoteConfig.value = cfg }
      syncManager.startPublicSync(
        onCloudConnected = { connected -> if (connected) _isCloudSynced.value = true },
        onSyncError = { err -> viewModelScope.launch { _snackbarEvents.emit(err) } },
      )
    }

    viewModelScope.launch {
      repository.seedIfEmpty()
      restoreFirebaseSessionIfSignedIn()
    }

    // 1-second ticker for live stopwatch and accrued wage counter
    viewModelScope.launch {
      while (true) {
        _nowMillis.value = System.currentTimeMillis()
        delay(1000L)
      }
    }

    availableControllers =
      repository.controllers.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    savedWorkerForLogin =
      combine(repository.workers, _savedWorkerId, _savedWorkerMobile) { workers, savedId, savedMob ->
          when {
            savedId.isNullOrBlank() && savedMob.isNullOrBlank() -> null
            else ->
              workers.firstOrNull { w ->
                (!savedId.isNullOrBlank() && w.id == savedId) ||
                  (!savedMob.isNullOrBlank() && w.mobile == savedMob)
              }
          }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Strictly isolated Worker Passbook flow: observes ONLY the authenticated worker's records
    workerPassbookState =
      combine(_session, _isCloudSynced) { auth, cloudSynced -> auth to cloudSynced }
        .flatMapLatest { (auth, cloudSynced) ->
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
                  isFirebaseConfigured = firebaseReady,
                  isCloudSynced = cloudSynced,
                )
              }
            }
          } else {
            flowOf(null)
          }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Controller Admin Dashboard & Public Live Board shared flows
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

    val activeControllerFlow =
      combine(_signedInCloudControllerId, _activeLocalControllerId) { cloudId, localId ->
        cloudId ?: localId
      }

    val publicMetaFlow =
      combine(
        _publicTab,
        _publicSearch,
        _publicFilter,
        _isCloudSynced,
        activeControllerFlow,
      ) { tab, query, filter, cloudSynced, signedCtrlId ->
        Tuple5(tab, query, filter, cloudSynced, signedCtrlId)
      }

    publicLedgerState =
      combine(baseDataFlow, publicMetaFlow, _remoteConfig) { base, meta, remoteCfg ->
          val workers = base.second
          val logs = base.third
          val payments = base.fourth
          val summaries =
            workers.map { worker -> WageCalculator.calculateWorkerSummary(worker, logs, payments) }
          val empIdByWorker = workers.associate { it.id to it.employeeId.lowercase() }

          val q = meta.second.trim().lowercase()
          val filteredSummaries =
            summaries.filter { s ->
              val matchesStatus =
                when (meta.third) {
                  WorkerStatusFilter.ALL -> true
                  WorkerStatusFilter.WORKING_NOW -> s.worker.isCheckedIn
                  WorkerStatusFilter.OFF_DUTY -> !s.worker.isCheckedIn
                }
              val matchesQuery =
                q.isEmpty() ||
                  s.worker.name.lowercase().contains(q) ||
                  s.worker.employeeId.lowercase().contains(q) ||
                  s.worker.role.lowercase().contains(q)
              matchesStatus && matchesQuery
            }

          val filteredLogs =
            logs.filter { log ->
              q.isEmpty() ||
                log.workerName.lowercase().contains(q) ||
                (empIdByWorker[log.workerId]?.contains(q) == true) ||
                log.recordedByName.lowercase().contains(q) ||
                log.checkInLocation.lowercase().contains(q) ||
                log.checkOutLocation.lowercase().contains(q) ||
                Formatters.formatRate(log.rateApplied).lowercase().contains(q) ||
                log.rateApplied.toInt().toString().contains(q) ||
                log.note.lowercase().contains(q)
            }

          val filteredPayments =
            payments.filter { pay ->
              q.isEmpty() ||
                pay.workerName.lowercase().contains(q) ||
                (empIdByWorker[pay.workerId]?.contains(q) == true) ||
                pay.mode.lowercase().contains(q) ||
                pay.note.lowercase().contains(q) ||
                pay.recordedByName.lowercase().contains(q)
            }

          PublicLedgerUiState(
            allWorkers = workers,
            workerSummaries = summaries,
            filteredWorkerSummaries = filteredSummaries,
            filteredWorkLogs = filteredLogs,
            filteredPayments = filteredPayments,
            allWorkLogs = logs,
            allPayments = payments,
            currentTab = meta.first,
            searchQuery = meta.second,
            workerStatusFilter = meta.third,
            workingNowCount = workers.count { it.isCheckedIn },
            totalDueAmount = summaries.sumOf { it.netBalance.coerceAtLeast(0.0) },
            totalPaidAmount = payments.sumOf { it.amount },
            isFirebaseConfigured = firebaseReady,
            isCloudSynced = meta.fourth,
            signedInControllerId = meta.fifth,
            remoteConfig = remoteCfg,
          )
        }
        .stateIn(
          viewModelScope,
          SharingStarted.WhileSubscribed(5000),
          PublicLedgerUiState(
            allWorkers = emptyList(),
            workerSummaries = emptyList(),
            filteredWorkerSummaries = emptyList(),
            filteredWorkLogs = emptyList(),
            filteredPayments = emptyList(),
            allWorkLogs = emptyList(),
            allPayments = emptyList(),
            currentTab = AdminTab.WORKERS,
            searchQuery = "",
            workerStatusFilter = WorkerStatusFilter.ALL,
            workingNowCount = 0,
            totalDueAmount = 0.0,
            totalPaidAmount = 0.0,
            isFirebaseConfigured = firebaseReady,
            isCloudSynced = false,
            signedInControllerId = null,
          ),
        )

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
      combine(_session, _isCloudSynced, baseDataFlow, filterDataFlow, _remoteConfig) {
          auth,
          cloudSynced,
          base,
          filters,
          remoteCfg ->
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
                log.checkInLocation.lowercase().contains(lQuery) ||
                log.checkOutLocation.lowercase().contains(lQuery) ||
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
            isFirebaseConfigured = firebaseReady,
            isCloudSynced = cloudSynced,
            remoteConfig = remoteCfg,
          )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
  }

  private suspend fun restoreFirebaseSessionIfSignedIn() {
    if (!firebaseReady) return
    val verifiedPhone = syncManager.currentVerifiedPhoneE164() ?: return

    val ctrlRes = syncManager.resolveOrBootstrapController(verifiedPhone)
    ctrlRes.getOrNull()?.let { ctrl ->
      _signedInCloudControllerId.value = ctrl.id
      _signedInCloudWorkerId.value = null
      syncManager.startControllerSync { err -> viewModelScope.launch { _snackbarEvents.emit(err) } }
      _isCloudSynced.value = true
      return
    }

    val workerRes = syncManager.resolveWorkerByPhone(verifiedPhone)
    workerRes.getOrNull()?.let { worker ->
      rememberWorkerLogin(worker.id, worker.mobile)
      _signedInCloudWorkerId.value = worker.id
      _signedInCloudControllerId.value = null
      _activeLocalControllerId.value = null
      syncManager.startWorkerSync(worker.id) { err -> viewModelScope.launch { _snackbarEvents.emit(err) } }
      _isCloudSynced.value = true
    }
  }

  private fun rememberWorkerLogin(workerId: String, mobile: String) {
    authPrefs
      .edit()
      .putString(KEY_SAVED_WORKER_ID, workerId)
      .putString(KEY_SAVED_WORKER_MOBILE, mobile)
      .apply()
    _savedWorkerId.value = workerId
    _savedWorkerMobile.value = mobile
  }

  fun clearSavedWorkerLogin() {
    authPrefs.edit().remove(KEY_SAVED_WORKER_ID).remove(KEY_SAVED_WORKER_MOBILE).apply()
    _savedWorkerId.value = null
    _savedWorkerMobile.value = null
    onWorkerMobileChanged("")
  }

  // ---- Public Home Navigation & Filters ----

  fun selectPublicTab(tab: AdminTab) {
    _publicTab.value = tab
  }

  fun setPublicSearch(query: String) {
    _publicSearch.value = query
  }

  fun setPublicStatusFilter(filter: WorkerStatusFilter) {
    _publicFilter.value = filter
  }

  fun openAdminFromPublic() {
    val activeCtrl = _signedInCloudControllerId.value ?: _activeLocalControllerId.value
    if (activeCtrl != null) {
      _session.value = AuthSession.ControllerSession(activeCtrl)
    } else {
      resetLoginUi(LoginPortalTab.CONTROLLER_ADMIN)
      _session.value = AuthSession.AuthPortal
    }
  }

  fun openWorkerPassbookFromPublic() {
    val activeCloudWorker = _signedInCloudWorkerId.value
    if (activeCloudWorker != null) {
      _session.value = AuthSession.WorkerSession(activeCloudWorker)
    } else {
      resetLoginUi(LoginPortalTab.WORKER_PASSBOOK)
      _session.value = AuthSession.AuthPortal
    }
  }

  fun viewPublicBoard() {
    if (firebaseReady && !syncManager.isSignedIn()) {
      syncManager.startPublicSync(
        onCloudConnected = { connected -> if (connected) _isCloudSynced.value = true },
        onSyncError = { err -> viewModelScope.launch { _snackbarEvents.emit(err) } },
      )
    }
    _session.value = AuthSession.PublicHome
  }

  fun switchToControllerOtpUpgrade() {
    resetLoginUi(LoginPortalTab.CONTROLLER_ADMIN)
    _loginState.update { it.copy(controllerAuthMode = ControllerAuthMode.FIREBASE_PHONE_OTP) }
    _session.value = AuthSession.AuthPortal
  }

  // ---- Login Portal Actions ----

  fun selectLoginPortal(tab: LoginPortalTab) {
    _loginState.update {
      it.copy(
        selectedPortal = tab,
        workerMobileInput =
          if (tab == LoginPortalTab.WORKER_PASSBOOK && it.workerMobileInput.isBlank()) {
            _savedWorkerMobile.value ?: ""
          } else {
            it.workerMobileInput
          },
        workerAuthError = null,
        controllerAuthError = null,
      )
    }
  }

  fun selectControllerAuthMode(mode: ControllerAuthMode) {
    _loginState.update {
      it.copy(
        controllerAuthMode = mode,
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
        systemNotificationDispatched = false,
        isSendingWorkerOtp = false,
        isVerifyingWorkerOtp = false,
        isWorkerUsingFirebaseOtp = false,
        workerFirebaseVerificationId = null,
      )
    }
    workerResendToken = null
    otpCountdownJob?.cancel()
    OtpNotificationHelper.cancelOtpNotification(getApplication())
  }

  fun onWorkerOtpChanged(value: String) {
    val digits = value.filter { it.isDigit() }.take(6)
    _loginState.update { it.copy(otpInput = digits, workerAuthError = null) }
  }

  fun sendWorkerOtp(activity: Activity? = null) {
    val mobile = _loginState.value.workerMobileInput.trim()
    if (mobile.length != 10) {
      _loginState.update {
        it.copy(workerAuthError = "Enter a valid 10-digit mobile number • ১০ সংখ্যার মোবাইল নম্বর দিন")
      }
      return
    }

    if (firebaseReady && activity != null) {
      dispatchFirebaseWorkerOtp(activity, mobile, isResend = false)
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
      issueLocalOtpForMobile(mobile)
    }
  }

  fun resendWorkerOtp(activity: Activity? = null) {
    if (_loginState.value.resendSecondsRemaining > 0) return
    val mobile = _loginState.value.workerMobileInput.trim()
    if (mobile.length != 10) return

    if (firebaseReady && activity != null) {
      dispatchFirebaseWorkerOtp(activity, mobile, isResend = true)
    } else {
      issueLocalOtpForMobile(mobile)
    }
  }

  private fun dispatchFirebaseWorkerOtp(
    activity: Activity,
    mobile: String,
    isResend: Boolean,
  ) {
    _loginState.update { it.copy(isSendingWorkerOtp = true, workerAuthError = null) }
    FirebasePhoneAuthService.sendOtp(
      activity = activity,
      rawMobile = mobile,
      resendToken = if (isResend) workerResendToken else null,
    ) { event ->
      when (event) {
        is PhoneOtpSendEvent.CodeSent -> {
          workerResendToken = event.resendingToken
          _loginState.update {
            it.copy(
              isSendingWorkerOtp = false,
              otpSent = true,
              isWorkerUsingFirebaseOtp = true,
              workerFirebaseVerificationId = event.verificationId,
              generatedOtp = null,
              otpInput = "",
              resendSecondsRemaining = 60,
              systemNotificationDispatched = true,
              simulatedSmsBanner =
                "Firebase SMS OTP sent to ${event.phoneE164} • আপনার ফোনে SMS OTP পাঠানো হয়েছে",
              workerAuthError = null,
            )
          }
          startWorkerCountdown(60)
        }
        is PhoneOtpSendEvent.AutoVerified -> {
          viewModelScope.launch {
            completeFirebaseWorkerSignIn(event.user.phoneNumber ?: FirebaseClient.toPhoneE164(mobile))
          }
        }
        is PhoneOtpSendEvent.Failed -> {
          _loginState.update {
            it.copy(
              isSendingWorkerOtp = false,
              workerAuthError = event.message,
            )
          }
        }
      }
    }
  }

  private fun issueLocalOtpForMobile(mobile: String) {
    val otp = Random.nextInt(100000, 999999).toString()
    val sentToSystemNotification =
      OtpNotificationHelper.showOtpNotification(getApplication(), mobile, otp)
    val bannerText =
      if (sentToSystemNotification) {
        "System OTP sent to notification bar for +91 $mobile • ফোনের নোটিফিকেশনে OTP এসেছে"
      } else {
        "Notifications off — OTP for $mobile: $otp"
      }
    _loginState.update {
      it.copy(
        otpSent = true,
        generatedOtp = otp,
        otpInput = "",
        isWorkerUsingFirebaseOtp = false,
        workerFirebaseVerificationId = null,
        resendSecondsRemaining = 30,
        systemNotificationDispatched = sentToSystemNotification,
        simulatedSmsBanner = bannerText,
        workerAuthError = null,
      )
    }
    startWorkerCountdown(30)
  }

  private fun startWorkerCountdown(seconds: Int) {
    otpCountdownJob?.cancel()
    otpCountdownJob =
      viewModelScope.launch {
        for (sec in (seconds - 1) downTo 0) {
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
    if (!state.otpSent) {
      _loginState.update { it.copy(workerAuthError = "Please request an OTP first • আগে OTP পাঠান") }
      return
    }

    if (state.isWorkerUsingFirebaseOtp && state.workerFirebaseVerificationId != null) {
      if (state.otpInput.length != 6) {
        _loginState.update { it.copy(workerAuthError = "Enter the 6-digit SMS OTP • ৬ সংখ্যার OTP দিন") }
        return
      }
      _loginState.update { it.copy(isVerifyingWorkerOtp = true, workerAuthError = null) }
      viewModelScope.launch {
        val verifyRes =
          FirebasePhoneAuthService.verifyOtpCode(
            getApplication(),
            state.workerFirebaseVerificationId,
            state.otpInput,
          )
        verifyRes
          .onSuccess { user ->
            val phone = user.phoneNumber ?: FirebaseClient.toPhoneE164(state.workerMobileInput)
            completeFirebaseWorkerSignIn(phone)
          }
          .onFailure { ex ->
            _loginState.update {
              it.copy(
                isVerifyingWorkerOtp = false,
                workerAuthError = ex.localizedMessage ?: "Invalid OTP code",
              )
            }
          }
      }
      return
    }

    if (state.generatedOtp == null || state.otpInput != state.generatedOtp) {
      _loginState.update {
        it.copy(workerAuthError = "Invalid 6-digit OTP. Check system notification • ভুল OTP")
      }
      return
    }
    viewModelScope.launch {
      val worker = repository.findWorkerByMobile(state.workerMobileInput)
      if (worker == null) {
        _loginState.update { it.copy(workerAuthError = "Worker account not found") }
      } else {
        otpCountdownJob?.cancel()
        OtpNotificationHelper.cancelOtpNotification(getApplication())
        rememberWorkerLogin(worker.id, worker.mobile)
        _isCloudSynced.value = false
        resetLoginUi(LoginPortalTab.WORKER_PASSBOOK)
        _session.value = AuthSession.WorkerSession(worker.id)
      }
    }
  }

  private suspend fun completeFirebaseWorkerSignIn(phoneE164: String) {
    val res = syncManager.resolveWorkerByPhone(phoneE164)
    res
      .onSuccess { worker ->
        otpCountdownJob?.cancel()
        OtpNotificationHelper.cancelOtpNotification(getApplication())
        rememberWorkerLogin(worker.id, worker.mobile)
        syncManager.startWorkerSync(worker.id) { err ->
          viewModelScope.launch { _snackbarEvents.emit(err) }
        }
        _signedInCloudWorkerId.value = worker.id
        _signedInCloudControllerId.value = null
        _activeLocalControllerId.value = null
        _isCloudSynced.value = true
        resetLoginUi(LoginPortalTab.WORKER_PASSBOOK)
        _session.value = AuthSession.WorkerSession(worker.id)
      }
      .onFailure { ex ->
        FirebasePhoneAuthService.signOut(getApplication())
        _loginState.update {
          it.copy(
            isSendingWorkerOtp = false,
            isVerifyingWorkerOtp = false,
            workerAuthError = ex.message ?: "Worker not registered in cloud ledger",
          )
        }
      }
  }

  fun prefillSavedWorkerMobile(mobile: String) {
    onWorkerMobileChanged(mobile)
  }

  fun onControllerMobileChanged(value: String) {
    val digits = value.filter { it.isDigit() }.take(10)
    _loginState.update {
      it.copy(
        controllerMobileInput = digits,
        controllerAuthError = null,
        controllerOtpSent = false,
        controllerOtpInput = "",
        controllerFirebaseVerificationId = null,
        controllerOtpBanner = null,
      )
    }
    controllerResendToken = null
    controllerOtpCountdownJob?.cancel()
  }

  fun onControllerPinChanged(value: String) {
    val digits = value.filter { it.isDigit() }.take(4)
    _loginState.update { it.copy(controllerPinInput = digits, controllerAuthError = null) }
  }

  fun onControllerOtpChanged(value: String) {
    val digits = value.filter { it.isDigit() }.take(6)
    _loginState.update { it.copy(controllerOtpInput = digits, controllerAuthError = null) }
  }

  fun sendControllerOtp(activity: Activity? = null) {
    val mobile = _loginState.value.controllerMobileInput.trim()
    if (mobile.length != 10) {
      _loginState.update {
        it.copy(controllerAuthError = "Enter 10-digit mobile number • ১০ সংখ্যার মোবাইল দিন")
      }
      return
    }
    if (!firebaseReady) {
      _loginState.update {
        it.copy(
          controllerAuthError =
            "Upload app/google-services.json first, or switch to PIN / Local Demo"
        )
      }
      return
    }
    if (activity == null) {
      _loginState.update {
        it.copy(controllerAuthError = "Unable to launch Firebase OTP from current context")
      }
      return
    }
    dispatchFirebaseControllerOtp(activity, mobile, isResend = false)
  }

  fun resendControllerOtp(activity: Activity? = null) {
    if (_loginState.value.controllerResendSecondsRemaining > 0) return
    val mobile = _loginState.value.controllerMobileInput.trim()
    if (mobile.length == 10 && firebaseReady && activity != null) {
      dispatchFirebaseControllerOtp(activity, mobile, isResend = true)
    }
  }

  private fun dispatchFirebaseControllerOtp(
    activity: Activity,
    mobile: String,
    isResend: Boolean,
  ) {
    _loginState.update { it.copy(isSendingControllerOtp = true, controllerAuthError = null) }
    FirebasePhoneAuthService.sendOtp(
      activity = activity,
      rawMobile = mobile,
      resendToken = if (isResend) controllerResendToken else null,
    ) { event ->
      when (event) {
        is PhoneOtpSendEvent.CodeSent -> {
          controllerResendToken = event.resendingToken
          _loginState.update {
            it.copy(
              isSendingControllerOtp = false,
              controllerOtpSent = true,
              controllerFirebaseVerificationId = event.verificationId,
              controllerOtpInput = "",
              controllerResendSecondsRemaining = 60,
              controllerOtpBanner = "Firebase SMS OTP sent to ${event.phoneE164}",
              controllerAuthError = null,
            )
          }
          controllerOtpCountdownJob?.cancel()
          controllerOtpCountdownJob =
            viewModelScope.launch {
              for (sec in 59 downTo 0) {
                delay(1000L)
                _loginState.update { it.copy(controllerResendSecondsRemaining = sec) }
              }
            }
        }
        is PhoneOtpSendEvent.AutoVerified -> {
          viewModelScope.launch {
            completeFirebaseControllerSignIn(
              event.user.phoneNumber ?: FirebaseClient.toPhoneE164(mobile)
            )
          }
        }
        is PhoneOtpSendEvent.Failed -> {
          _loginState.update {
            it.copy(
              isSendingControllerOtp = false,
              controllerAuthError = event.message,
            )
          }
        }
      }
    }
  }

  fun verifyControllerOtpAndLogin() {
    val state = _loginState.value
    val verificationId = state.controllerFirebaseVerificationId
    if (!state.controllerOtpSent || verificationId == null) {
      _loginState.update {
        it.copy(controllerAuthError = "Please request an OTP first • আগে OTP পাঠান")
      }
      return
    }
    if (state.controllerOtpInput.length != 6) {
      _loginState.update {
        it.copy(controllerAuthError = "Enter 6-digit SMS OTP • ৬ সংখ্যার OTP দিন")
      }
      return
    }
    _loginState.update { it.copy(isVerifyingControllerOtp = true, controllerAuthError = null) }
    viewModelScope.launch {
      FirebasePhoneAuthService.verifyOtpCode(getApplication(), verificationId, state.controllerOtpInput)
        .onSuccess { user ->
          val phone = user.phoneNumber ?: FirebaseClient.toPhoneE164(state.controllerMobileInput)
          completeFirebaseControllerSignIn(phone)
        }
        .onFailure { ex ->
          _loginState.update {
            it.copy(
              isVerifyingControllerOtp = false,
              controllerAuthError = ex.localizedMessage ?: "OTP verification failed",
            )
          }
        }
    }
  }

  private suspend fun completeFirebaseControllerSignIn(phoneE164: String) {
    val res = syncManager.resolveOrBootstrapController(phoneE164)
    res
      .onSuccess { controller ->
        controllerOtpCountdownJob?.cancel()
        syncManager.startControllerSync { err ->
          viewModelScope.launch { _snackbarEvents.emit(err) }
        }
        _signedInCloudControllerId.value = controller.id
        _signedInCloudWorkerId.value = null
        _isCloudSynced.value = true
        resetLoginUi(LoginPortalTab.CONTROLLER_ADMIN)
        _session.value = AuthSession.ControllerSession(controller.id)
      }
      .onFailure { ex ->
        FirebasePhoneAuthService.signOut(getApplication())
        _loginState.update {
          it.copy(
            isSendingControllerOtp = false,
            isVerifyingControllerOtp = false,
            controllerAuthError = ex.message ?: "Not an authorized controller",
          )
        }
      }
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
        _activeLocalControllerId.value = controller.id
        _isCloudSynced.value = false
        syncManager.stopSync()
        resetLoginUi(LoginPortalTab.CONTROLLER_ADMIN)
        _session.value = AuthSession.ControllerSession(controller.id)
      }
    }
  }

  fun logout() {
    otpCountdownJob?.cancel()
    controllerOtpCountdownJob?.cancel()
    OtpNotificationHelper.cancelOtpNotification(getApplication())
    syncManager.stopSync()
    FirebasePhoneAuthService.signOut(getApplication())
    _signedInCloudControllerId.value = null
    _activeLocalControllerId.value = null
    _signedInCloudWorkerId.value = null
    _isCloudSynced.value = false
    if (firebaseReady) {
      syncManager.startPublicSync(
        onCloudConnected = { connected -> if (connected) _isCloudSynced.value = true },
        onSyncError = { err -> viewModelScope.launch { _snackbarEvents.emit(err) } },
      )
    }
    resetLoginUi(LoginPortalTab.WORKER_PASSBOOK)
    _session.value = AuthSession.PublicHome
  }

  private fun resetLoginUi(selectedPortal: LoginPortalTab) {
    _loginState.value =
      LoginUiState(
        selectedPortal = selectedPortal,
        isFirebaseConfigured = firebaseReady,
        workerMobileInput =
          if (selectedPortal == LoginPortalTab.WORKER_PASSBOOK) {
            _savedWorkerMobile.value ?: ""
          } else {
            ""
          },
        controllerAuthMode =
          if (firebaseReady) ControllerAuthMode.FIREBASE_PHONE_OTP else ControllerAuthMode.PIN_LOCAL,
      )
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

  private fun cloudSyncSuffix(): String {
    return if (firebaseReady && !syncManager.isSignedIn()) {
      " (Local only — use Phone OTP for Public Cloud Sync)"
    } else if (firebaseReady) {
      " • Live on Public Board"
    } else {
      ""
    }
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
        .onSuccess { _snackbarEvents.emit("Worker added by ${controller.name}${cloudSyncSuffix()}") }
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
          _snackbarEvents.emit("Worker updated • By ${controller.name}${cloudSyncSuffix()}")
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
    val controller = currentController() ?: return
    viewModelScope.launch {
      repository
        .deleteWorker(workerId, controller)
        .onSuccess { _snackbarEvents.emit("Worker removed • কর্মী মুছে ফেলা হয়েছে${cloudSyncSuffix()}") }
        .onFailure { _snackbarEvents.emit(it.message ?: "Failed to remove worker") }
    }
  }

  fun checkInWorker(workerId: String) {
    val controller = currentController() ?: return
    viewModelScope.launch {
      val locationLabel = LocationUtils.getCurrentLocationLabel(getApplication())
      repository
        .checkInWorker(workerId, controller, locationLabel)
        .onSuccess {
          val locSuffix = if (locationLabel.isNotBlank()) " • $locationLabel" else ""
          _snackbarEvents.emit("Checked In • By ${controller.name}$locSuffix${cloudSyncSuffix()}")
        }
        .onFailure { _snackbarEvents.emit(it.message ?: "Check-in failed") }
    }
  }

  fun checkOutWorker(workerId: String, note: String = "") {
    val controller = currentController() ?: return
    viewModelScope.launch {
      val locationLabel = LocationUtils.getCurrentLocationLabel(getApplication())
      repository
        .checkOutWorker(workerId, controller, note, locationLabel)
        .onSuccess { log ->
          _snackbarEvents.emit(
            "Checked Out (${Formatters.formatRupees(log.earnedAmount)}) • By ${controller.name}${cloudSyncSuffix()}"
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
            "Payment ${Formatters.formatRupees(amount)} ($mode) • By ${controller.name}${cloudSyncSuffix()}"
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
    role: String = ControllerRole.SITE_CONTROLLER,
    photoUri: String? = null,
  ) {
    val acting = currentController()
    viewModelScope.launch {
      repository
        .addController(name, mobile, pin, employeeId, role, photoUri, acting)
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
    role: String = ControllerRole.SITE_CONTROLLER,
    photoUri: String? = null,
  ) {
    val acting = currentController()
    viewModelScope.launch {
      repository
        .updateController(id, name, mobile, pin, employeeId, role, photoUri, acting)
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
    val acting = currentController()
    viewModelScope.launch {
      repository
        .removeController(id, acting)
        .onSuccess { _snackbarEvents.emit("Controller removed • কন্ট্রোলার বাদ দেওয়া হয়েছে") }
        .onFailure { _snackbarEvents.emit(it.message ?: "Failed to remove controller") }
    }
  }

  fun restoreSampleData() {
    val acting = currentController()
    if (acting != null && !ControllerRole.canManageControllers(acting.role)) {
      viewModelScope.launch { _snackbarEvents.emit("Only Primary Admin can restore sample data") }
      return
    }
    viewModelScope.launch {
      repository
        .restoreSampleData()
        .onSuccess {
          val controllers = availableControllers.value
          val currentId = (_session.value as? AuthSession.ControllerSession)?.controllerId
          if (currentId != null && controllers.none { it.id == currentId }) {
            _session.value =
              AuthSession.ControllerSession(
                controllers.firstOrNull()?.id ?: SampleDataSeed.CONTROLLER_1_ID
              )
          }
          _snackbarEvents.emit("Sample Indian dataset restored • ডেমো ডেটা লোড হয়েছে")
        }
        .onFailure { _snackbarEvents.emit(it.message ?: "Restore failed") }
    }
  }

  fun clearAllData() {
    val acting = currentController()
    if (acting != null && !ControllerRole.canManageControllers(acting.role)) {
      viewModelScope.launch { _snackbarEvents.emit("Only Primary Admin can clear all data") }
      return
    }
    viewModelScope.launch {
      repository
        .clearAllTransactionalData()
        .onSuccess {
          _snackbarEvents.emit("All workers, logs & payments cleared • সব ডেটা মুছে ফেলা হয়েছে")
        }
        .onFailure { _snackbarEvents.emit(it.message ?: "Clear failed") }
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

  fun updateRemoteSiteConfig(
    siteTitle: String,
    siteSubtitle: String,
    noticeText: String,
    latestVersionCode: Int,
    updateUrl: String,
    updateMessage: String,
  ) {
    val acting = currentController() ?: return
    if (!ControllerRole.canManageControllers(acting.role)) {
      viewModelScope.launch { _snackbarEvents.emit("Only Primary Admin can publish site updates") }
      return
    }
    val cfg =
      RemoteSiteConfig(
        siteTitle = siteTitle.trim(),
        siteSubtitle = siteSubtitle.trim(),
        noticeText = noticeText.trim(),
        latestVersionCode = latestVersionCode.coerceAtLeast(1),
        updateUrl = updateUrl.trim(),
        updateMessage = updateMessage.trim(),
      )
    viewModelScope.launch {
      syncManager
        .syncUpdateRemoteSiteConfig(cfg)
        .onSuccess {
          _remoteConfig.value = cfg
          _snackbarEvents.emit("Live notice & site settings published to all users • সবার অ্যাপে আপডেট হয়েছে")
        }
        .onFailure { _snackbarEvents.emit(it.message ?: "Failed to publish site update") }
    }
  }

  fun notifyMessage(message: String) {
    viewModelScope.launch { _snackbarEvents.emit(message) }
  }

  override fun onCleared() {
    super.onCleared()
    syncManager.stopSync()
    syncManager.stopRemoteConfigSync()
  }

  companion object {
    private const val PREFS_NAME = "kajhisab_auth_prefs"
    private const val KEY_SAVED_WORKER_ID = "saved_worker_id"
    private const val KEY_SAVED_WORKER_MOBILE = "saved_worker_mobile"
  }
}

private data class Tuple5<A, B, C, D, E>(
  val first: A,
  val second: B,
  val third: C,
  val fourth: D,
  val fifth: E,
)
