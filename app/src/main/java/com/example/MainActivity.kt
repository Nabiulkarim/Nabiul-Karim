package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AuthSession
import com.example.ui.KajHisabViewModel
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.LoginPortalScreen
import com.example.ui.screens.WorkerPassbookScreen
import com.example.ui.theme.KajHisabTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      KajHisabTheme {
        KajHisabApp()
      }
    }
  }
}

@Composable
fun KajHisabApp(viewModel: KajHisabViewModel = viewModel()) {
  val session by viewModel.session.collectAsStateWithLifecycle()
  val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
  val loginState by viewModel.loginState.collectAsStateWithLifecycle()
  val controllers by viewModel.availableControllers.collectAsStateWithLifecycle()
  val demoWorkers by viewModel.availableWorkersForDemo.collectAsStateWithLifecycle()
  val workerPassbookState by viewModel.workerPassbookState.collectAsStateWithLifecycle()
  val adminDashboardState by viewModel.adminDashboardState.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(viewModel) {
    viewModel.snackbarEvents.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  Crossfade(targetState = session, label = "root_portal_crossfade") { activeSession ->
    when (activeSession) {
      AuthSession.LoggedOut -> {
        LoginPortalScreen(
          state = loginState,
          controllers = controllers,
          demoWorkers = demoWorkers,
          onSelectPortal = viewModel::selectLoginPortal,
          onWorkerMobileChanged = viewModel::onWorkerMobileChanged,
          onSendOtp = viewModel::sendWorkerOtp,
          onResendOtp = viewModel::resendWorkerOtp,
          onAutofillOtp = viewModel::autofillWorkerOtp,
          onWorkerOtpChanged = viewModel::onWorkerOtpChanged,
          onVerifyOtpLogin = viewModel::verifyWorkerOtpAndLogin,
          onPrefillDemoWorkerMobile = viewModel::prefillDemoWorkerMobile,
          onControllerMobileChanged = viewModel::onControllerMobileChanged,
          onControllerPinChanged = viewModel::onControllerPinChanged,
          onLoginController = viewModel::loginController,
          onDemoLoginController = viewModel::demoLoginController,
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
          )
        }
      }
    }
  }
}
