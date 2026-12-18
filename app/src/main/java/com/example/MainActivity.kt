package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AuthSession
import com.example.ui.KajHisabViewModel
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.LoginPortalScreen
import com.example.ui.screens.PublicLedgerScreen
import com.example.ui.screens.WorkerPassbookScreen
import com.example.ui.theme.KajHisabTheme
import com.example.util.LocationUtils
import com.example.util.OtpNotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
  private val pendingAutofillOtp = MutableStateFlow<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    extractAutofillOtp(intent)
    setContent {
      KajHisabTheme {
        KajHisabApp(
          pendingAutofillOtpFlow = pendingAutofillOtp,
          onConsumedAutofillOtp = { pendingAutofillOtp.value = null },
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    extractAutofillOtp(intent)
  }

  private fun extractAutofillOtp(intent: Intent?) {
    if (intent?.action == OtpNotificationHelper.ACTION_AUTOFILL_OTP) {
      val otp = intent.getStringExtra(OtpNotificationHelper.EXTRA_OTP)
      if (!otp.isNullOrBlank()) {
        pendingAutofillOtp.value = otp
      }
    }
  }
}

@Composable
fun KajHisabApp(
  pendingAutofillOtpFlow: MutableStateFlow<String?> = MutableStateFlow(null),
  onConsumedAutofillOtp: () -> Unit = {},
  viewModel: KajHisabViewModel = viewModel(),
) {
  val pendingNotificationOtp by pendingAutofillOtpFlow.collectAsStateWithLifecycle()
  val session by viewModel.session.collectAsStateWithLifecycle()
  val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
  val loginState by viewModel.loginState.collectAsStateWithLifecycle()
  val savedWorker by viewModel.savedWorkerForLogin.collectAsStateWithLifecycle()
  val workerPassbookState by viewModel.workerPassbookState.collectAsStateWithLifecycle()
  val adminDashboardState by viewModel.adminDashboardState.collectAsStateWithLifecycle()
  val publicState by viewModel.publicLedgerState.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }

  val locationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ -> }

  LaunchedEffect(Unit) {
    if (!LocationUtils.hasLocationPermission(context)) {
      locationPermissionLauncher.launch(LocationUtils.FOREGROUND_LOCATION_PERMISSIONS)
    }
  }

  LaunchedEffect(pendingNotificationOtp) {
    val otp = pendingNotificationOtp
    if (!otp.isNullOrBlank()) {
      viewModel.onWorkerOtpChanged(otp)
      OtpNotificationHelper.cancelOtpNotification(context)
      onConsumedAutofillOtp()
    }
  }

  LaunchedEffect(viewModel) {
    viewModel.snackbarEvents.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  Crossfade(targetState = session, label = "root_portal_crossfade") { activeSession ->
    when (activeSession) {
      AuthSession.PublicHome -> {
        PublicLedgerScreen(
          state = publicState,
          nowMillis = nowMillis,
          snackbarHostState = snackbarHostState,
          onSelectTab = viewModel::selectPublicTab,
          onSearchQueryChanged = viewModel::setPublicSearch,
          onStatusFilterChanged = viewModel::setPublicStatusFilter,
          onOpenWorkerPassbook = viewModel::openWorkerPassbookFromPublic,
          onOpenAdminPortal = viewModel::openAdminFromPublic,
        )
      }

      AuthSession.AuthPortal -> {
        LoginPortalScreen(
          state = loginState,
          savedWorker = savedWorker,
          onSelectPortal = viewModel::selectLoginPortal,
          onSelectControllerAuthMode = viewModel::selectControllerAuthMode,
          onWorkerMobileChanged = viewModel::onWorkerMobileChanged,
          onSendOtp = viewModel::sendWorkerOtp,
          onResendOtp = viewModel::resendWorkerOtp,
          onAutofillOtp = viewModel::autofillWorkerOtp,
          onWorkerOtpChanged = viewModel::onWorkerOtpChanged,
          onVerifyOtpLogin = viewModel::verifyWorkerOtpAndLogin,
          onPrefillSavedWorkerMobile = viewModel::prefillSavedWorkerMobile,
          onClearSavedWorker = viewModel::clearSavedWorkerLogin,
          onControllerMobileChanged = viewModel::onControllerMobileChanged,
          onControllerPinChanged = viewModel::onControllerPinChanged,
          onControllerOtpChanged = viewModel::onControllerOtpChanged,
          onSendControllerOtp = viewModel::sendControllerOtp,
          onResendControllerOtp = viewModel::resendControllerOtp,
          onVerifyControllerOtp = viewModel::verifyControllerOtpAndLogin,
          onLoginController = viewModel::loginController,
          onBackToPublic = viewModel::viewPublicBoard,
        )
      }

      is AuthSession.WorkerSession -> {
        val passbook = workerPassbookState
        if (passbook == null) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        } else {
          WorkerPassbookScreen(
            state = passbook,
            nowMillis = nowMillis,
            onUpdateOwnPhoto = viewModel::updateOwnWorkerPhoto,
            onLogout = viewModel::logout,
          )
        }
      }

      is AuthSession.ControllerSession -> {
        val adminState = adminDashboardState
        if (adminState == null) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        } else {
          AdminDashboardScreen(
            state = adminState,
            nowMillis = nowMillis,
            snackbarHostState = snackbarHostState,
            onSelectTab = viewModel::selectAdminTab,
            onWorkerSearchChanged = viewModel::setWorkerSearch,
            onWorkerStatusFilterChanged = viewModel::setWorkerStatusFilter,
            onWorkLogSearchChanged = viewModel::setWorkLogSearch,
            onPaymentSearchChanged = viewModel::setPaymentSearch,
            onAddWorker = viewModel::addWorker,
            onUpdateWorker = viewModel::updateWorker,
            onDeleteWorker = viewModel::deleteWorker,
            onCheckInWorker = viewModel::checkInWorker,
            onCheckOutWorker = viewModel::checkOutWorker,
            onRecordPayment = viewModel::recordPayment,
            onAddController = viewModel::addController,
            onUpdateController = viewModel::updateController,
            onRemoveController = viewModel::removeController,
            onRestoreSampleData = viewModel::restoreSampleData,
            onClearAllData = viewModel::clearAllData,
            onBuildWorkLogsCsv = viewModel::buildWorkLogsCsv,
            onBuildPaymentsCsv = viewModel::buildPaymentsCsv,
            onNotify = viewModel::notifyMessage,
            onLogout = viewModel::logout,
            onViewPublicBoard = viewModel::viewPublicBoard,
            onUpgradeToOtpSync = viewModel::switchToControllerOtpUpgrade,
            onUpdateRemoteSiteConfig = viewModel::updateRemoteSiteConfig,
          )
        }
      }
    }
  }
}
