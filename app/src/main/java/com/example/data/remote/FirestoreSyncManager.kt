package com.example.data.remote

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.example.data.local.ControllerEntity
import com.example.data.local.ControllerRole
import com.example.data.local.KajHisabDatabase
import com.example.data.local.PaymentEntity
import com.example.data.local.RateChangeEntity
import com.example.data.local.SampleDataSeed
import com.example.data.local.WorkLogEntity
import com.example.data.local.WorkerEntity
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FirestoreSyncManager(
  private val appContext: Context,
  private val roomDb: KajHisabDatabase,
) {
  private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val activeListeners = mutableListOf<ListenerRegistration>()
  private var remoteConfigListener: ListenerRegistration? = null

  @Volatile private var syncActiveMode: String? = null // "CONTROLLER" or "WORKER"

  private fun firestoreOrNull(): FirebaseFirestore? = FirebaseClient.firestore(appContext)

  fun isFirebaseReady(): Boolean = FirebaseClient.isConfigured(appContext)

  fun isSignedIn(): Boolean = FirebaseClient.auth(appContext)?.currentUser != null

  fun currentVerifiedPhoneE164(): String? =
    FirebaseClient.auth(appContext)?.currentUser?.phoneNumber

  fun stopSync() {
    synchronized(activeListeners) {
      activeListeners.forEach { it.remove() }
      activeListeners.clear()
      syncActiveMode = null
    }
  }

  fun stopRemoteConfigSync() {
    remoteConfigListener?.remove()
    remoteConfigListener = null
  }

  fun startRemoteConfigSync(onConfigUpdated: (RemoteSiteConfig) -> Unit) {
    val db = firestoreOrNull() ?: return
    stopRemoteConfigSync()
    remoteConfigListener =
      db.collection("public_config").document("site").addSnapshotListener { snapshot, error ->
        if (error != null) {
          Log.w("FirestoreSync", "Remote config listener skipped: ${error.message}")
          return@addSnapshotListener
        }
        if (snapshot != null && snapshot.exists()) {
          val cfg =
            RemoteSiteConfig(
              siteTitle = snapshot.getString("siteTitle")?.trim().orEmpty(),
              siteSubtitle = snapshot.getString("siteSubtitle")?.trim().orEmpty(),
              noticeText = snapshot.getString("noticeText")?.trim().orEmpty(),
              latestVersionCode = (snapshot.getLong("latestVersionCode") ?: 1L).toInt().coerceAtLeast(1),
              updateUrl = snapshot.getString("updateUrl")?.trim().orEmpty(),
              updateMessage = snapshot.getString("updateMessage")?.trim().orEmpty(),
            )
          onConfigUpdated(cfg)
        } else if (snapshot != null && !snapshot.metadata.isFromCache) {
          onConfigUpdated(RemoteSiteConfig())
        }
      }
  }

  suspend fun syncUpdateRemoteSiteConfig(config: RemoteSiteConfig): Result<Unit> {
    val db =
      firestoreOrNull()
        ?: return Result.failure(IllegalStateException("Firebase not configured"))
    if (FirebaseClient.auth(appContext)?.currentUser == null) {
      return Result.failure(IllegalStateException("Sign in via Admin Phone OTP to publish cloud updates"))
    }
    val safeUrl = config.updateUrl.trim()
    if (safeUrl.isNotEmpty() && !safeUrl.startsWith("https://")) {
      return Result.failure(IllegalArgumentException("Update download link must start with https://"))
    }
    return try {
      val payload =
        mapOf(
          "siteTitle" to config.siteTitle.trim().take(80),
          "siteSubtitle" to config.siteSubtitle.trim().take(120),
          "noticeText" to config.noticeText.trim().take(300),
          "latestVersionCode" to config.latestVersionCode.coerceIn(1, 999999),
          "updateUrl" to safeUrl.take(500),
          "updateMessage" to config.updateMessage.trim().take(200),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      db.collection("public_config").document("site").set(payload).awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "public_config/site")
      Result.failure(Exception(friendlyFirestoreMessage(e), e))
    }
  }

  /**
   * Resolves a verified Firebase Phone user into an authorized Controller (max 5 controllers).
   * If Cloud Firestore /meta/workspace does not exist yet, atomically bootstraps the workspace
   * and grants the first signed-in phone PRIMARY_ADMIN access so a brand-new Firebase project
   * works out-of-the-box without lockouts.
   */
  suspend fun resolveOrBootstrapController(
    phoneE164: String,
    fallbackSeedName: String = "Primary Admin",
  ): Result<ControllerEntity> {
    val db =
      firestoreOrNull()
        ?: return Result.failure(IllegalStateException("Firebase not configured"))
    return try {
      val metaRef = db.collection("meta").document("workspace")
      val metaSnap = metaRef.get().awaitTask()

      if (!metaSnap.exists()) {
        bootstrapWorkspaceWithController(db, phoneE164, fallbackSeedName)
      }

      val authCtrlDoc = db.collection("authorized_controllers").document(phoneE164).get().awaitTask()
      if (!authCtrlDoc.exists()) {
        return Result.failure(
          IllegalStateException(
            "Phone $phoneE164 is not in the 5 authorized controllers list • এই নম্বরটি অনুমোদিত কন্ট্রোলার নয়"
          )
        )
      }

      val ctrlId = authCtrlDoc.getString("controllerId") ?: ""
      val role = ControllerRole.normalize(authCtrlDoc.getString("role"))
      val mobile = authCtrlDoc.getString("mobile") ?: FirebaseClient.toTenDigitMobile(phoneE164)
      val name = authCtrlDoc.getString("name") ?: fallbackSeedName
      val empId = authCtrlDoc.getString("employeeId") ?: "KH-C001"

      val ctrlSnap =
        if (ctrlId.isNotBlank()) db.collection("controllers").document(ctrlId).get().awaitTask()
        else null

      val existingPin =
        roomDb.controllerDao().getById(ctrlId)?.pin
          ?: roomDb.controllerDao().getByMobile(mobile)?.pin
          ?: "0000"

      val controller =
        if (ctrlSnap != null && ctrlSnap.exists()) {
          docToController(ctrlSnap, existingPin).copy(role = role)
        } else {
          ControllerEntity(
            id = ctrlId.ifBlank { UUID.randomUUID().toString() },
            name = name,
            mobile = mobile,
            pin = existingPin,
            employeeId = empId,
            role = role,
            photoUri = SampleDataSeed.PRESET_SUPERVISOR_1,
          )
        }

      roomDb.controllerDao().insertAll(listOf(controller))
      Result.success(controller)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, "authorized_controllers/$phoneE164")
      Result.failure(Exception(friendlyFirestoreMessage(e), e))
    }
  }

  private suspend fun bootstrapWorkspaceWithController(
    db: FirebaseFirestore,
    signedInPhoneE164: String,
    fallbackName: String,
  ) {
    val now = System.currentTimeMillis()
    val localControllers =
      roomDb.controllerDao().getAllOnce().ifEmpty { SampleDataSeed.controllers(now) }
    val localWorkers = roomDb.workerDao().getAllOnce().ifEmpty { SampleDataSeed.workers(now) }
    val localLogs = roomDb.workLogDao().getAllOnce()
    val localPayments = roomDb.paymentDao().getAllOnce()
    val localRates = roomDb.rateChangeDao().getAllOnce()

    val signedInTenDigit = FirebaseClient.toTenDigitMobile(signedInPhoneE164)
    val updatedControllers =
      localControllers.toMutableList().let { list ->
        val matchIdx =
          list.indexOfFirst { FirebaseClient.toPhoneE164(it.mobile) == signedInPhoneE164 }
        if (matchIdx >= 0) {
          list[matchIdx] = list[matchIdx].copy(role = ControllerRole.PRIMARY_ADMIN)
          list
        } else {
          val replacedFirst =
            ControllerEntity(
              id = "ctrl-primary-1",
              name = "$fallbackName (Primary Admin)",
              mobile = signedInTenDigit,
              pin = "1234",
              employeeId = "KH-C001",
              role = ControllerRole.PRIMARY_ADMIN,
              photoUri = SampleDataSeed.PRESET_SUPERVISOR_1,
              createdAt = now,
            )
          val remaining =
            list.take(ControllerRole.MAX_AUTHORIZED_CONTROLLERS - 1).mapIndexed { idx, ctrl ->
              val nextRole =
                if (ctrl.role == ControllerRole.PRIMARY_ADMIN) ControllerRole.SITE_CONTROLLER
                else ctrl.role
              ctrl.copy(
                role = nextRole,
                employeeId = String.format("KH-C%03d", idx + 2),
              )
            }
          listOf(replacedFirst) + remaining
        }
      }

    val batch = db.batch()
    batch.set(
      db.collection("meta").document("workspace"),
      mapOf(
        "initialized" to true,
        "primaryAdminPhone" to signedInPhoneE164,
        "updatedAt" to FieldValue.serverTimestamp(),
      ),
    )

    updatedControllers.take(ControllerRole.MAX_AUTHORIZED_CONTROLLERS).forEach { ctrl ->
      val e164 = FirebaseClient.toPhoneE164(ctrl.mobile)
      batch.set(db.collection("controllers").document(ctrl.id), controllerToMap(ctrl))
      batch.set(
        db.collection("authorized_controllers").document(e164),
        authorizedControllerToMap(ctrl, e164),
      )
    }

    localWorkers.forEach { w ->
      val e164 = FirebaseClient.toPhoneE164(w.mobile)
      batch.set(db.collection("workers").document(w.id), workerToMap(w))
      batch.set(db.collection("worker_phones").document(e164), workerPhoneToMap(w, e164))
    }

    localLogs.forEach { log ->
      batch.set(db.collection("work_logs").document(log.id), workLogToMap(log))
    }
    localPayments.forEach { pay ->
      batch.set(db.collection("payments").document(pay.id), paymentToMap(pay))
    }
    localRates.forEach { rc ->
      batch.set(db.collection("rate_changes").document(rc.id), rateChangeToMap(rc))
    }

    batch.commit().awaitTask()

    roomDb.withTransaction {
      roomDb.controllerDao().clearAll()
      roomDb.controllerDao().insertAll(updatedControllers)
    }
  }

  suspend fun resolveWorkerByPhone(phoneE164: String): Result<WorkerEntity> {
    val db =
      firestoreOrNull()
        ?: return Result.failure(IllegalStateException("Firebase not configured"))
    return try {
      val phoneSnap = db.collection("worker_phones").document(phoneE164).get().awaitTask()
      if (!phoneSnap.exists()) {
        return Result.failure(
          IllegalStateException(
            "Mobile number not registered by any Controller • নম্বরটি নিবন্ধিত নয়"
          )
        )
      }
      val workerId =
        phoneSnap.getString("workerId")
          ?: return Result.failure(IllegalStateException("Worker mapping missing"))
      val workerSnap = db.collection("workers").document(workerId).get().awaitTask()
      if (!workerSnap.exists()) {
        return Result.failure(IllegalStateException("Worker profile not found"))
      }
      val worker = docToWorker(workerSnap)
      roomDb.workerDao().insertAll(listOf(worker))
      Result.success(worker)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, "worker_phones/$phoneE164")
      Result.failure(Exception(friendlyFirestoreMessage(e), e))
    }
  }

  @Volatile private var cloudHasWorkspaceData = false

  /**
   * Starts real-time Firestore snapshot listeners on public ledger collections (workers, work_logs,
   * payments, rate_changes) so anyone opening the app immediately sees live updates added by
   * authorized controllers without needing to log in first.
   */
  fun startPublicSync(
    onCloudConnected: (Boolean) -> Unit = {},
    onSyncError: (String) -> Unit = {},
  ) {
    val db = firestoreOrNull() ?: return
    stopSync()

    synchronized(activeListeners) {
      syncActiveMode = "PUBLIC"

      activeListeners +=
        db.collection("workers").addSnapshotListener { snapshot, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, "workers")
            onSyncError(friendlyFirestoreMessage(error))
            return@addSnapshotListener
          }
          if (snapshot != null) {
            onCloudConnected(true)
            syncScope.launch {
              val mapped =
                snapshot.documents.mapNotNull { doc ->
                  runCatching { docToWorker(doc) }.getOrNull()
                }
              if (mapped.isNotEmpty()) {
                cloudHasWorkspaceData = true
                roomDb.withTransaction {
                  roomDb.workerDao().clearAll()
                  roomDb.workerDao().insertAll(mapped)
                }
              } else if (!snapshot.metadata.isFromCache && cloudHasWorkspaceData) {
                roomDb.withTransaction {
                  roomDb.workerDao().clearAll()
                }
              }
            }
          }
        }

      activeListeners +=
        db.collection("work_logs").addSnapshotListener { snapshot, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, "work_logs")
            onSyncError(friendlyFirestoreMessage(error))
            return@addSnapshotListener
          }
          if (snapshot != null) {
            syncScope.launch {
              val mapped =
                snapshot.documents.mapNotNull { doc ->
                  runCatching { docToWorkLog(doc) }.getOrNull()
                }
              if (mapped.isNotEmpty() || (!snapshot.metadata.isFromCache && cloudHasWorkspaceData)) {
                roomDb.withTransaction {
                  roomDb.workLogDao().clearAll()
                  if (mapped.isNotEmpty()) roomDb.workLogDao().insertAll(mapped)
                }
              }
            }
          }
        }

      activeListeners +=
        db.collection("payments").addSnapshotListener { snapshot, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, "payments")
            onSyncError(friendlyFirestoreMessage(error))
            return@addSnapshotListener
          }
          if (snapshot != null) {
            syncScope.launch {
              val mapped =
                snapshot.documents.mapNotNull { doc ->
                  runCatching { docToPayment(doc) }.getOrNull()
                }
              if (mapped.isNotEmpty() || (!snapshot.metadata.isFromCache && cloudHasWorkspaceData)) {
                roomDb.withTransaction {
                  roomDb.paymentDao().clearAll()
                  if (mapped.isNotEmpty()) roomDb.paymentDao().insertAll(mapped)
                }
              }
            }
          }
        }

      activeListeners +=
        db.collection("rate_changes").addSnapshotListener { snapshot, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, "rate_changes")
            onSyncError(friendlyFirestoreMessage(error))
            return@addSnapshotListener
          }
          if (snapshot != null) {
            syncScope.launch {
              val mapped =
                snapshot.documents.mapNotNull { doc ->
                  runCatching { docToRateChange(doc) }.getOrNull()
                }
              if (mapped.isNotEmpty() || (!snapshot.metadata.isFromCache && cloudHasWorkspaceData)) {
                roomDb.withTransaction {
                  roomDb.rateChangeDao().clearAll()
                  if (mapped.isNotEmpty()) roomDb.rateChangeDao().insertAll(mapped)
                }
              }
            }
          }
        }
    }
  }

  /**
   * Starts real-time Firestore snapshot listeners for all 5 collections so any updates made by
   * any of the 5 authorized controllers propagate live across all devices.
   */
  fun startControllerSync(onSyncError: (String) -> Unit = {}) {
    val db = firestoreOrNull() ?: return
    if (FirebaseClient.auth(appContext)?.currentUser == null) return
    stopSync()

    synchronized(activeListeners) {
      syncActiveMode = "CONTROLLER"

      activeListeners +=
        db.collection("controllers").addSnapshotListener { snapshot, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, "controllers")
            onSyncError(friendlyFirestoreMessage(error))
            return@addSnapshotListener
          }
          if (snapshot != null) {
            syncScope.launch {
              val existingPins =
                roomDb.controllerDao().getAllOnce().associate { it.id to it.pin }
              val mapped =
                snapshot.documents.mapNotNull { doc ->
                  runCatching {
                      docToController(doc, existingPins[doc.id] ?: "0000")
                    }
                    .getOrNull()
                }
              if (mapped.isNotEmpty() || !snapshot.metadata.isFromCache) {
                roomDb.withTransaction {
                  roomDb.controllerDao().clearAll()
                  if (mapped.isNotEmpty()) roomDb.controllerDao().insertAll(mapped)
                }
              }
            }
          }
        }

      activeListeners +=
        db.collection("workers").addSnapshotListener { snapshot, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, "workers")
            onSyncError(friendlyFirestoreMessage(error))
            return@addSnapshotListener
          }
          if (snapshot != null) {
            syncScope.launch {
              val mapped =
                snapshot.documents.mapNotNull { doc ->
                  runCatching { docToWorker(doc) }.getOrNull()
                }
              if (mapped.isNotEmpty() || !snapshot.metadata.isFromCache) {
                roomDb.withTransaction {
                  roomDb.workerDao().clearAll()
                  if (mapped.isNotEmpty()) roomDb.workerDao().insertAll(mapped)
                }
              }
            }
          }
        }

      activeListeners +=
        db.collection("work_logs").addSnapshotListener { snapshot, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, "work_logs")
            onSyncError(friendlyFirestoreMessage(error))
            return@addSnapshotListener
          }
          if (snapshot != null) {
            syncScope.launch {
              val mapped =
                snapshot.documents.mapNotNull { doc ->
                  runCatching { docToWorkLog(doc) }.getOrNull()
                }
              if (mapped.isNotEmpty() || !snapshot.metadata.isFromCache) {
                roomDb.withTransaction {
                  roomDb.workLogDao().clearAll()
                  if (mapped.isNotEmpty()) roomDb.workLogDao().insertAll(mapped)
                }
              }
            }
          }
        }

      activeListeners +=
        db.collection("payments").addSnapshotListener { snapshot, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, "payments")
            onSyncError(friendlyFirestoreMessage(error))
            return@addSnapshotListener
          }
          if (snapshot != null) {
            syncScope.launch {
              val mapped =
                snapshot.documents.mapNotNull { doc ->
                  runCatching { docToPayment(doc) }.getOrNull()
                }
              if (mapped.isNotEmpty() || !snapshot.metadata.isFromCache) {
                roomDb.withTransaction {
                  roomDb.paymentDao().clearAll()
                  if (mapped.isNotEmpty()) roomDb.paymentDao().insertAll(mapped)
                }
              }
            }
          }
        }

      activeListeners +=
        db.collection("rate_changes").addSnapshotListener { snapshot, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, "rate_changes")
            onSyncError(friendlyFirestoreMessage(error))
            return@addSnapshotListener
          }
          if (snapshot != null) {
            syncScope.launch {
              val mapped =
                snapshot.documents.mapNotNull { doc ->
                  runCatching { docToRateChange(doc) }.getOrNull()
                }
              if (mapped.isNotEmpty() || !snapshot.metadata.isFromCache) {
                roomDb.withTransaction {
                  roomDb.rateChangeDao().clearAll()
                  if (mapped.isNotEmpty()) roomDb.rateChangeDao().insertAll(mapped)
                }
              }
            }
          }
        }
    }
  }

  /**
   * Starts real-time Firestore snapshot listeners strictly scoped to the signed-in worker's ID
   * so passbook updates (attendance, rates, wages, payments) appear live while staying isolated.
   */
  fun startWorkerSync(workerId: String, onSyncError: (String) -> Unit = {}) {
    val db = firestoreOrNull() ?: return
    if (FirebaseClient.auth(appContext)?.currentUser == null || workerId.isBlank()) return
    stopSync()

    synchronized(activeListeners) {
      syncActiveMode = "WORKER"

      activeListeners +=
        db.collection("workers").document(workerId).addSnapshotListener { snapshot, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.GET, "workers/$workerId")
            onSyncError(friendlyFirestoreMessage(error))
            return@addSnapshotListener
          }
          if (snapshot != null && snapshot.exists()) {
            syncScope.launch {
              runCatching { docToWorker(snapshot) }.getOrNull()?.let { w ->
                roomDb.workerDao().insertAll(listOf(w))
              }
            }
          }
        }

      activeListeners +=
        db.collection("work_logs").whereEqualTo("workerId", workerId).addSnapshotListener {
          snapshot,
          error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, "work_logs")
            onSyncError(friendlyFirestoreMessage(error))
            return@addSnapshotListener
          }
          if (snapshot != null) {
            syncScope.launch {
              val mapped =
                snapshot.documents.mapNotNull { doc ->
                  runCatching { docToWorkLog(doc) }.getOrNull()
                }
              roomDb.withTransaction {
                roomDb.workLogDao().deleteByWorker(workerId)
                if (mapped.isNotEmpty()) roomDb.workLogDao().insertAll(mapped)
              }
            }
          }
        }

      activeListeners +=
        db.collection("payments").whereEqualTo("workerId", workerId).addSnapshotListener {
          snapshot,
          error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, "payments")
            onSyncError(friendlyFirestoreMessage(error))
            return@addSnapshotListener
          }
          if (snapshot != null) {
            syncScope.launch {
              val mapped =
                snapshot.documents.mapNotNull { doc ->
                  runCatching { docToPayment(doc) }.getOrNull()
                }
              roomDb.withTransaction {
                roomDb.paymentDao().deleteByWorker(workerId)
                if (mapped.isNotEmpty()) roomDb.paymentDao().insertAll(mapped)
              }
            }
          }
        }

      activeListeners +=
        db.collection("rate_changes").whereEqualTo("workerId", workerId).addSnapshotListener {
          snapshot,
          error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, "rate_changes")
            onSyncError(friendlyFirestoreMessage(error))
            return@addSnapshotListener
          }
          if (snapshot != null) {
            syncScope.launch {
              val mapped =
                snapshot.documents.mapNotNull { doc ->
                  runCatching { docToRateChange(doc) }.getOrNull()
                }
              roomDb.withTransaction {
                roomDb.rateChangeDao().deleteByWorker(workerId)
                if (mapped.isNotEmpty()) roomDb.rateChangeDao().insertAll(mapped)
              }
            }
          }
        }
    }
  }

  // ---- Write Sync Operations (safe no-op if not cloud-authenticated) ----

  suspend fun syncUpsertController(
    controller: ControllerEntity,
    previousMobile: String? = null,
  ): Result<Unit> {
    val db = firestoreOrNull() ?: return Result.success(Unit)
    if (FirebaseClient.auth(appContext)?.currentUser == null) return Result.success(Unit)
    val path = "controllers/${controller.id}"
    return try {
      val batch = db.batch()
      batch.set(db.collection("controllers").document(controller.id), controllerToMap(controller))
      val newE164 = FirebaseClient.toPhoneE164(controller.mobile)
      if (!previousMobile.isNullOrBlank()) {
        val oldE164 = FirebaseClient.toPhoneE164(previousMobile)
        if (oldE164 != newE164) {
          batch.delete(db.collection("authorized_controllers").document(oldE164))
        }
      }
      batch.set(
        db.collection("authorized_controllers").document(newE164),
        authorizedControllerToMap(controller, newE164),
      )
      batch.commit().awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(Exception(friendlyFirestoreMessage(e), e))
    }
  }

  suspend fun syncDeleteController(controller: ControllerEntity): Result<Unit> {
    val db = firestoreOrNull() ?: return Result.success(Unit)
    if (FirebaseClient.auth(appContext)?.currentUser == null) return Result.success(Unit)
    val path = "controllers/${controller.id}"
    return try {
      val batch = db.batch()
      batch.delete(db.collection("controllers").document(controller.id))
      batch.delete(
        db.collection("authorized_controllers").document(FirebaseClient.toPhoneE164(controller.mobile))
      )
      batch.commit().awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(Exception(friendlyFirestoreMessage(e), e))
    }
  }

  suspend fun syncUpsertWorker(
    worker: WorkerEntity,
    previousMobile: String? = null,
  ): Result<Unit> {
    val db = firestoreOrNull() ?: return Result.success(Unit)
    if (FirebaseClient.auth(appContext)?.currentUser == null) return Result.success(Unit)
    val path = "workers/${worker.id}"
    return try {
      val batch = db.batch()
      batch.set(db.collection("workers").document(worker.id), workerToMap(worker))
      val newE164 = FirebaseClient.toPhoneE164(worker.mobile)
      if (!previousMobile.isNullOrBlank()) {
        val oldE164 = FirebaseClient.toPhoneE164(previousMobile)
        if (oldE164 != newE164) {
          batch.delete(db.collection("worker_phones").document(oldE164))
        }
      }
      batch.set(db.collection("worker_phones").document(newE164), workerPhoneToMap(worker, newE164))
      batch.commit().awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(Exception(friendlyFirestoreMessage(e), e))
    }
  }

  suspend fun syncWorkerSelfPhoto(workerId: String, photoUri: String): Result<Unit> {
    val db = firestoreOrNull() ?: return Result.success(Unit)
    if (FirebaseClient.auth(appContext)?.currentUser == null) return Result.success(Unit)
    val path = "workers/$workerId"
    return try {
      db.collection("workers")
        .document(workerId)
        .update(
          mapOf(
            "photoUri" to photoUri,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(Exception(friendlyFirestoreMessage(e), e))
    }
  }

  suspend fun syncDeleteWorker(worker: WorkerEntity): Result<Unit> {
    val db = firestoreOrNull() ?: return Result.success(Unit)
    if (FirebaseClient.auth(appContext)?.currentUser == null) return Result.success(Unit)
    val path = "workers/${worker.id}"
    return try {
      val batch = db.batch()
      batch.delete(db.collection("workers").document(worker.id))
      batch.delete(db.collection("worker_phones").document(FirebaseClient.toPhoneE164(worker.mobile)))

      db.collection("work_logs").whereEqualTo("workerId", worker.id).get().awaitTask().documents.forEach {
        batch.delete(it.reference)
      }
      db.collection("payments").whereEqualTo("workerId", worker.id).get().awaitTask().documents.forEach {
        batch.delete(it.reference)
      }
      db.collection("rate_changes").whereEqualTo("workerId", worker.id).get().awaitTask().documents.forEach {
        batch.delete(it.reference)
      }

      batch.commit().awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(Exception(friendlyFirestoreMessage(e), e))
    }
  }

  suspend fun syncUpsertWorkLog(log: WorkLogEntity): Result<Unit> {
    val db = firestoreOrNull() ?: return Result.success(Unit)
    if (FirebaseClient.auth(appContext)?.currentUser == null) return Result.success(Unit)
    val path = "work_logs/${log.id}"
    return try {
      db.collection("work_logs").document(log.id).set(workLogToMap(log), SetOptions.merge()).awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(Exception(friendlyFirestoreMessage(e), e))
    }
  }

  suspend fun syncUpsertPayment(payment: PaymentEntity): Result<Unit> {
    val db = firestoreOrNull() ?: return Result.success(Unit)
    if (FirebaseClient.auth(appContext)?.currentUser == null) return Result.success(Unit)
    val path = "payments/${payment.id}"
    return try {
      db.collection("payments").document(payment.id).set(paymentToMap(payment), SetOptions.merge()).awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(Exception(friendlyFirestoreMessage(e), e))
    }
  }

  suspend fun syncUpsertRateChange(rc: RateChangeEntity): Result<Unit> {
    val db = firestoreOrNull() ?: return Result.success(Unit)
    if (FirebaseClient.auth(appContext)?.currentUser == null) return Result.success(Unit)
    val path = "rate_changes/${rc.id}"
    return try {
      db.collection("rate_changes").document(rc.id).set(rateChangeToMap(rc), SetOptions.merge()).awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(Exception(friendlyFirestoreMessage(e), e))
    }
  }

  suspend fun syncClearAllTransactionalData(): Result<Unit> {
    val db = firestoreOrNull() ?: return Result.success(Unit)
    if (FirebaseClient.auth(appContext)?.currentUser == null) return Result.success(Unit)
    return try {
      val batch = db.batch()
      listOf("work_logs", "payments", "rate_changes", "workers", "worker_phones").forEach { col ->
        db.collection(col).get().awaitTask().documents.forEach { doc -> batch.delete(doc.reference) }
      }
      batch.commit().awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "workers")
      Result.failure(Exception(friendlyFirestoreMessage(e), e))
    }
  }

  suspend fun syncRestoreSampleData(
    controllers: List<ControllerEntity>,
    workers: List<WorkerEntity>,
    logs: List<WorkLogEntity>,
    payments: List<PaymentEntity>,
    rateChanges: List<RateChangeEntity>,
  ): Result<Unit> {
    val db = firestoreOrNull() ?: return Result.success(Unit)
    val currentPhone = currentVerifiedPhoneE164() ?: return Result.success(Unit)
    return try {
      val batch = db.batch()
      listOf("work_logs", "payments", "rate_changes", "workers", "worker_phones").forEach { col ->
        db.collection(col).get().awaitTask().documents.forEach { doc -> batch.delete(doc.reference) }
      }
      workers.forEach { w ->
        val e164 = FirebaseClient.toPhoneE164(w.mobile)
        batch.set(db.collection("workers").document(w.id), workerToMap(w))
        batch.set(db.collection("worker_phones").document(e164), workerPhoneToMap(w, e164))
      }
      logs.forEach { l -> batch.set(db.collection("work_logs").document(l.id), workLogToMap(l)) }
      payments.forEach { p -> batch.set(db.collection("payments").document(p.id), paymentToMap(p)) }
      rateChanges.forEach { r ->
        batch.set(db.collection("rate_changes").document(r.id), rateChangeToMap(r))
      }
      controllers.take(ControllerRole.MAX_AUTHORIZED_CONTROLLERS).forEach { c ->
        val e164 = FirebaseClient.toPhoneE164(c.mobile)
        val enforcedRole = if (e164 == currentPhone) ControllerRole.PRIMARY_ADMIN else c.role
        val finalCtrl = c.copy(role = enforcedRole)
        batch.set(db.collection("controllers").document(finalCtrl.id), controllerToMap(finalCtrl))
        batch.set(
          db.collection("authorized_controllers").document(e164),
          authorizedControllerToMap(finalCtrl, e164),
        )
      }
      batch.commit().awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("FirestoreSync", "Sample restore failed: ${e.message}", e)
      handleFirestoreError(e, OperationType.WRITE, "workers")
      Result.failure(Exception(friendlyFirestoreMessage(e), e))
    }
  }

  // ---- Firestore Mapping Helpers (1:1 parity with firestore.rules) ----

  private fun authorizedControllerToMap(c: ControllerEntity, phoneE164: String): Map<String, Any> =
    mapOf(
      "controllerId" to c.id,
      "name" to c.name.take(120),
      "mobile" to c.mobile.take(15),
      "phoneE164" to phoneE164,
      "role" to ControllerRole.normalize(c.role),
      "employeeId" to c.employeeId.take(24),
      "updatedAt" to FieldValue.serverTimestamp(),
    )

  private fun controllerToMap(c: ControllerEntity): Map<String, Any> =
    mapOf(
      "name" to c.name.take(120),
      "mobile" to c.mobile.take(15),
      "employeeId" to c.employeeId.take(24),
      "role" to ControllerRole.normalize(c.role),
      "photoUri" to c.photoUri?.take(2048),
      "createdAt" to c.createdAt.coerceAtLeast(0L),
      "updatedAt" to FieldValue.serverTimestamp(),
    ).filterValues { it != null }.let { raw ->
      @Suppress("UNCHECKED_CAST")
      raw as Map<String, Any>
    }

  private fun workerPhoneToMap(w: WorkerEntity, phoneE164: String): Map<String, Any> =
    mapOf(
      "workerId" to w.id,
      "mobile" to w.mobile.take(15),
      "phoneE164" to phoneE164,
      "updatedAt" to FieldValue.serverTimestamp(),
    )

  private fun workerToMap(w: WorkerEntity): Map<String, Any> =
    mapOf(
      "name" to w.name.take(120),
      "role" to w.role.take(80),
      "mobile" to w.mobile.take(15),
      "hourlyRate" to w.hourlyRate,
      "isCheckedIn" to w.isCheckedIn,
      "activeStartTime" to w.activeStartTime?.coerceAtLeast(0L),
      "activeRateApplied" to w.activeRateApplied,
      "activeRecordedById" to w.activeRecordedById?.take(128),
      "activeRecordedByName" to w.activeRecordedByName?.take(120),
      "activeCheckInLocation" to w.activeCheckInLocation.take(160),
      "lastUpdatedBy" to w.lastUpdatedBy.take(120),
      "employeeId" to w.employeeId.take(24),
      "photoUri" to w.photoUri?.take(2048),
      "createdAt" to w.createdAt.coerceAtLeast(0L),
      "updatedAt" to FieldValue.serverTimestamp(),
    ).filterValues { it != null }.let { raw ->
      @Suppress("UNCHECKED_CAST")
      raw as Map<String, Any>
    }

  private fun workLogToMap(l: WorkLogEntity): Map<String, Any> =
    mapOf(
      "workerId" to l.workerId,
      "workerName" to l.workerName.take(120),
      "startTime" to l.startTime.coerceAtLeast(0L),
      "endTime" to l.endTime.coerceAtLeast(l.startTime.coerceAtLeast(0L)),
      "durationMillis" to l.durationMillis.coerceAtLeast(0L),
      "rateApplied" to l.rateApplied,
      "earnedAmount" to l.earnedAmount.coerceAtLeast(0.0),
      "recordedById" to l.recordedById,
      "recordedByName" to l.recordedByName.take(120),
      "checkInLocation" to l.checkInLocation.take(160),
      "checkOutLocation" to l.checkOutLocation.take(160),
      "note" to l.note.take(500),
      "updatedAt" to FieldValue.serverTimestamp(),
    )

  private fun paymentToMap(p: PaymentEntity): Map<String, Any> =
    mapOf(
      "workerId" to p.workerId,
      "workerName" to p.workerName.take(120),
      "amount" to p.amount,
      "mode" to p.mode,
      "paymentDate" to p.paymentDate.coerceAtLeast(0L),
      "note" to p.note.take(500),
      "recordedById" to p.recordedById,
      "recordedByName" to p.recordedByName.take(120),
      "updatedAt" to FieldValue.serverTimestamp(),
    )

  private fun rateChangeToMap(r: RateChangeEntity): Map<String, Any> =
    mapOf(
      "workerId" to r.workerId,
      "workerName" to r.workerName.take(120),
      "oldRate" to r.oldRate,
      "newRate" to r.newRate,
      "recordedById" to r.recordedById,
      "recordedByName" to r.recordedByName.take(120),
      "changedAt" to r.changedAt.coerceAtLeast(0L),
      "updatedAt" to FieldValue.serverTimestamp(),
    )

  private fun docToController(doc: DocumentSnapshot, fallbackPin: String): ControllerEntity =
    ControllerEntity(
      id = doc.id,
      name = doc.getString("name") ?: "",
      mobile = doc.getString("mobile") ?: "",
      pin = fallbackPin,
      employeeId = doc.getString("employeeId") ?: "",
      role = ControllerRole.normalize(doc.getString("role")),
      photoUri = doc.getString("photoUri"),
      createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
    )

  private fun docToWorker(doc: DocumentSnapshot): WorkerEntity =
    WorkerEntity(
      id = doc.id,
      name = doc.getString("name") ?: "",
      role = doc.getString("role") ?: "",
      mobile = doc.getString("mobile") ?: "",
      hourlyRate = doc.getDouble("hourlyRate") ?: 0.0,
      isCheckedIn = doc.getBoolean("isCheckedIn") ?: false,
      activeStartTime = doc.getLong("activeStartTime"),
      activeRateApplied = doc.getDouble("activeRateApplied"),
      activeRecordedById = doc.getString("activeRecordedById"),
      activeRecordedByName = doc.getString("activeRecordedByName"),
      activeCheckInLocation = doc.getString("activeCheckInLocation") ?: "",
      lastUpdatedBy = doc.getString("lastUpdatedBy") ?: "",
      employeeId = doc.getString("employeeId") ?: "",
      photoUri = doc.getString("photoUri"),
      createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
    )

  private fun docToWorkLog(doc: DocumentSnapshot): WorkLogEntity =
    WorkLogEntity(
      id = doc.id,
      workerId = doc.getString("workerId") ?: "",
      workerName = doc.getString("workerName") ?: "",
      startTime = doc.getLong("startTime") ?: 0L,
      endTime = doc.getLong("endTime") ?: 0L,
      durationMillis = doc.getLong("durationMillis") ?: 0L,
      rateApplied = doc.getDouble("rateApplied") ?: 0.0,
      earnedAmount = doc.getDouble("earnedAmount") ?: 0.0,
      recordedById = doc.getString("recordedById") ?: "",
      recordedByName = doc.getString("recordedByName") ?: "",
      checkInLocation = doc.getString("checkInLocation") ?: "",
      checkOutLocation = doc.getString("checkOutLocation") ?: "",
      note = doc.getString("note") ?: "",
    )

  private fun docToPayment(doc: DocumentSnapshot): PaymentEntity =
    PaymentEntity(
      id = doc.id,
      workerId = doc.getString("workerId") ?: "",
      workerName = doc.getString("workerName") ?: "",
      amount = doc.getDouble("amount") ?: 0.0,
      mode = doc.getString("mode") ?: "Cash",
      paymentDate = doc.getLong("paymentDate") ?: 0L,
      note = doc.getString("note") ?: "",
      recordedById = doc.getString("recordedById") ?: "",
      recordedByName = doc.getString("recordedByName") ?: "",
    )

  private fun docToRateChange(doc: DocumentSnapshot): RateChangeEntity =
    RateChangeEntity(
      id = doc.id,
      workerId = doc.getString("workerId") ?: "",
      workerName = doc.getString("workerName") ?: "",
      oldRate = doc.getDouble("oldRate") ?: 0.0,
      newRate = doc.getDouble("newRate") ?: 0.0,
      recordedById = doc.getString("recordedById") ?: "",
      recordedByName = doc.getString("recordedByName") ?: "",
      changedAt = doc.getLong("changedAt") ?: 0L,
    )
}
