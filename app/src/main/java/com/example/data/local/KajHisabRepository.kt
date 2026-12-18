package com.example.data.local

import androidx.room.withTransaction
import com.example.data.remote.FirestoreSyncManager
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow

class KajHisabRepository(
  private val db: KajHisabDatabase,
  private val syncManager: FirestoreSyncManager? = null,
) {
  private val controllerDao = db.controllerDao()
  private val workerDao = db.workerDao()
  private val workLogDao = db.workLogDao()
  private val paymentDao = db.paymentDao()
  private val rateChangeDao = db.rateChangeDao()

  val controllers: Flow<List<ControllerEntity>> = controllerDao.observeAll()
  val workers: Flow<List<WorkerEntity>> = workerDao.observeAll()
  val workLogs: Flow<List<WorkLogEntity>> = workLogDao.observeAll()
  val payments: Flow<List<PaymentEntity>> = paymentDao.observeAll()
  val rateChanges: Flow<List<RateChangeEntity>> = rateChangeDao.observeAll()

  fun observeWorker(workerId: String): Flow<WorkerEntity?> = workerDao.observeById(workerId)

  fun observeWorkerLogs(workerId: String): Flow<List<WorkLogEntity>> =
    workLogDao.observeByWorker(workerId)

  fun observeWorkerPayments(workerId: String): Flow<List<PaymentEntity>> =
    paymentDao.observeByWorker(workerId)

  fun observeWorkerRateChanges(workerId: String): Flow<List<RateChangeEntity>> =
    rateChangeDao.observeByWorker(workerId)

  suspend fun seedIfEmpty() {
    db.withTransaction {
      if (controllerDao.count() == 0 && workerDao.count() == 0) {
        val now = System.currentTimeMillis()
        controllerDao.insertAll(SampleDataSeed.controllers(now))
        workerDao.insertAll(SampleDataSeed.workers(now))
        workLogDao.insertAll(SampleDataSeed.workLogs(now))
        paymentDao.insertAll(SampleDataSeed.payments(now))
        rateChangeDao.insertAll(SampleDataSeed.rateChanges(now))
      } else {
        if (controllerDao.count() == 0) {
          controllerDao.insertAll(SampleDataSeed.controllers())
        }
        val defaultControllerPhotos =
          mapOf(
            SampleDataSeed.CONTROLLER_1_ID to SampleDataSeed.PRESET_SUPERVISOR_1,
            SampleDataSeed.CONTROLLER_2_ID to SampleDataSeed.PRESET_SUPERVISOR_2,
          )
        val defaultControllerEmpIds =
          mapOf(
            SampleDataSeed.CONTROLLER_1_ID to "KH-C001",
            SampleDataSeed.CONTROLLER_2_ID to "KH-C002",
          )
        val defaultControllerRoles =
          mapOf(
            SampleDataSeed.CONTROLLER_1_ID to ControllerRole.PRIMARY_ADMIN,
            SampleDataSeed.CONTROLLER_2_ID to ControllerRole.SITE_CONTROLLER,
          )
        var nextCtrlNum = 3
        controllerDao.getAllOnce().forEach { ctrl ->
          val newPhoto =
            if (ctrl.photoUri.isNullOrBlank()) {
              defaultControllerPhotos[ctrl.id] ?: SampleDataSeed.PRESET_SUPERVISOR_1
            } else {
              ctrl.photoUri
            }
          val newEmpId =
            if (ctrl.employeeId.isBlank()) {
              defaultControllerEmpIds[ctrl.id]
                ?: String.format("KH-C%03d", nextCtrlNum++)
            } else {
              ctrl.employeeId
            }
          val normalizedRole =
            if (ctrl.role.isBlank()) {
              defaultControllerRoles[ctrl.id] ?: ControllerRole.SITE_CONTROLLER
            } else {
              ControllerRole.normalize(ctrl.role)
            }
          if (newPhoto != ctrl.photoUri || newEmpId != ctrl.employeeId || normalizedRole != ctrl.role) {
            controllerDao.update(
              ctrl.copy(photoUri = newPhoto, employeeId = newEmpId, role = normalizedRole)
            )
          }
        }
        val defaultWorkerPhotos =
          mapOf(
            SampleDataSeed.WORKER_RAMESH_ID to SampleDataSeed.PRESET_ARTISAN_1,
            SampleDataSeed.WORKER_KARIM_ID to SampleDataSeed.PRESET_ELECTRICIAN,
            SampleDataSeed.WORKER_BIKASH_ID to SampleDataSeed.PRESET_MASON,
            SampleDataSeed.WORKER_LAKSHMI_ID to SampleDataSeed.PRESET_ARTISAN_2,
          )
        val defaultWorkerEmpIds =
          mapOf(
            SampleDataSeed.WORKER_RAMESH_ID to "KH-W001",
            SampleDataSeed.WORKER_KARIM_ID to "KH-W002",
            SampleDataSeed.WORKER_BIKASH_ID to "KH-W003",
            SampleDataSeed.WORKER_LAKSHMI_ID to "KH-W004",
          )
        var nextWrkNum = 5
        workerDao.getAllOnce().forEach { worker ->
          val newPhoto =
            if (worker.photoUri.isNullOrBlank()) {
              defaultWorkerPhotos[worker.id] ?: SampleDataSeed.PRESET_ARTISAN_1
            } else {
              worker.photoUri
            }
          val newEmpId =
            if (worker.employeeId.isBlank()) {
              defaultWorkerEmpIds[worker.id] ?: String.format("KH-W%03d", nextWrkNum++)
            } else {
              worker.employeeId
            }
          if (newPhoto != worker.photoUri || newEmpId != worker.employeeId) {
            workerDao.update(worker.copy(photoUri = newPhoto, employeeId = newEmpId))
          }
        }
      }
    }
  }

  suspend fun restoreSampleData(): Result<Unit> {
    return runCatching {
      val now = System.currentTimeMillis()
      val ctrls = SampleDataSeed.controllers(now)
      val wrks = SampleDataSeed.workers(now)
      val logs = SampleDataSeed.workLogs(now)
      val pays = SampleDataSeed.payments(now)
      val rates = SampleDataSeed.rateChanges(now)

      db.withTransaction {
        workLogDao.clearAll()
        paymentDao.clearAll()
        rateChangeDao.clearAll()
        workerDao.clearAll()
        controllerDao.clearAll()
        controllerDao.insertAll(ctrls)
        workerDao.insertAll(wrks)
        workLogDao.insertAll(logs)
        paymentDao.insertAll(pays)
        rateChangeDao.insertAll(rates)
      }
      syncManager?.syncRestoreSampleData(ctrls, wrks, logs, pays, rates)?.getOrThrow()
      Unit
    }
  }

  suspend fun clearAllTransactionalData(): Result<Unit> {
    return runCatching {
      db.withTransaction {
        workLogDao.clearAll()
        paymentDao.clearAll()
        rateChangeDao.clearAll()
        workerDao.clearAll()
      }
      syncManager?.syncClearAllTransactionalData()?.getOrThrow()
      Unit
    }
  }

  suspend fun authenticateController(mobile: String, pin: String): ControllerEntity? {
    val controller = controllerDao.getByMobile(mobile.trim()) ?: return null
    return if (controller.pin == pin.trim()) controller else null
  }

  suspend fun findWorkerByMobile(mobile: String): WorkerEntity? {
    return workerDao.getByMobile(mobile.trim())
  }

  private suspend fun nextControllerEmployeeId(): String {
    val count = controllerDao.count() + 1
    var candidate = String.format("KH-C%03d", count)
    var num = count
    while (controllerDao.getByEmployeeId(candidate) != null) {
      num++
      candidate = String.format("KH-C%03d", num)
    }
    return candidate
  }

  private suspend fun nextWorkerEmployeeId(): String {
    val count = workerDao.count() + 1
    var candidate = String.format("KH-W%03d", count)
    var num = count
    while (workerDao.getByEmployeeId(candidate) != null) {
      num++
      candidate = String.format("KH-W%03d", num)
    }
    return candidate
  }

  suspend fun addController(
    name: String,
    mobile: String,
    pin: String,
    employeeId: String = "",
    role: String = ControllerRole.SITE_CONTROLLER,
    photoUri: String? = null,
    actingController: ControllerEntity? = null,
  ): Result<Unit> {
    return runCatching {
      if (actingController != null && !ControllerRole.canManageControllers(actingController.role)) {
        error("Only Primary Admin can add authorized controllers")
      }
      val totalCount = controllerDao.count()
      if (totalCount >= ControllerRole.MAX_AUTHORIZED_CONTROLLERS) {
        error(
          "Maximum ${ControllerRole.MAX_AUTHORIZED_CONTROLLERS} authorized controllers allowed • সর্বোচ্চ ৫ জন কন্ট্রোলার অনুমোদিত"
        )
      }
      val cleanMobile = mobile.trim()
      require(name.isNotBlank()) { "Controller name is required" }
      require(cleanMobile.length == 10 && cleanMobile.all { it.isDigit() }) {
        "Mobile must be 10 digits"
      }
      require(pin.length == 4 && pin.all { it.isDigit() }) { "PIN must be 4 digits" }
      if (controllerDao.getByMobile(cleanMobile) != null) {
        error("A controller with this mobile number already exists")
      }
      val resolvedEmpId =
        employeeId.trim().uppercase().ifBlank { nextControllerEmployeeId() }
      if (controllerDao.getByEmployeeId(resolvedEmpId) != null) {
        error("Employee ID $resolvedEmpId is already assigned to another controller")
      }
      val newController =
        ControllerEntity(
          id = UUID.randomUUID().toString(),
          name = name.trim(),
          mobile = cleanMobile,
          pin = pin.trim(),
          employeeId = resolvedEmpId,
          role = ControllerRole.normalize(role),
          photoUri = photoUri ?: SampleDataSeed.PRESET_SUPERVISOR_1,
        )
      controllerDao.insert(newController)
      syncManager?.syncUpsertController(newController)?.getOrThrow()
      Unit
    }
  }

  suspend fun updateController(
    id: String,
    name: String,
    mobile: String,
    pin: String,
    employeeId: String = "",
    role: String = ControllerRole.SITE_CONTROLLER,
    photoUri: String? = null,
    actingController: ControllerEntity? = null,
  ): Result<Unit> {
    return runCatching {
      if (actingController != null && !ControllerRole.canManageControllers(actingController.role)) {
        error("Only Primary Admin can update controllers or roles")
      }
      val cleanMobile = mobile.trim()
      require(name.isNotBlank()) { "Controller name is required" }
      require(cleanMobile.length == 10 && cleanMobile.all { it.isDigit() }) {
        "Mobile must be 10 digits"
      }
      require(pin.length == 4 && pin.all { it.isDigit() }) { "PIN must be 4 digits" }
      val conflict = controllerDao.getByMobile(cleanMobile)
      if (conflict != null && conflict.id != id) {
        error("Another controller already uses this mobile number")
      }
      val allControllers = controllerDao.getAllOnce()
      val existing = allControllers.firstOrNull { it.id == id } ?: error("Controller not found")
      val nextRole = ControllerRole.normalize(role)
      if (
        existing.role == ControllerRole.PRIMARY_ADMIN &&
          nextRole != ControllerRole.PRIMARY_ADMIN &&
          allControllers.count { it.role == ControllerRole.PRIMARY_ADMIN } <= 1
      ) {
        error("At least one Primary Admin must remain")
      }
      val resolvedEmpId =
        employeeId.trim().uppercase().ifBlank {
          existing.employeeId.ifBlank { nextControllerEmployeeId() }
        }
      val empConflict = controllerDao.getByEmployeeId(resolvedEmpId)
      if (empConflict != null && empConflict.id != id) {
        error("Employee ID $resolvedEmpId is already assigned to another controller")
      }
      val updated =
        existing.copy(
          name = name.trim(),
          mobile = cleanMobile,
          pin = pin.trim(),
          employeeId = resolvedEmpId,
          role = nextRole,
          photoUri = photoUri ?: existing.photoUri ?: SampleDataSeed.PRESET_SUPERVISOR_1,
        )
      controllerDao.update(updated)
      syncManager?.syncUpsertController(updated, previousMobile = existing.mobile)?.getOrThrow()
      Unit
    }
  }

  suspend fun removeController(
    id: String,
    actingController: ControllerEntity? = null,
  ): Result<Unit> {
    return runCatching {
      if (actingController != null && !ControllerRole.canManageControllers(actingController.role)) {
        error("Only Primary Admin can remove controllers")
      }
      val all = controllerDao.getAllOnce()
      if (all.size <= 1) {
        error("At least one controller must remain in the system")
      }
      val target = all.firstOrNull { it.id == id } ?: error("Controller not found")
      if (
        target.role == ControllerRole.PRIMARY_ADMIN &&
          all.count { it.role == ControllerRole.PRIMARY_ADMIN } <= 1
      ) {
        error("Cannot remove the only Primary Admin")
      }
      controllerDao.deleteById(id)
      syncManager?.syncDeleteController(target)?.getOrThrow()
      Unit
    }
  }

  suspend fun addWorker(
    name: String,
    role: String,
    mobile: String,
    hourlyRate: Double,
    employeeId: String = "",
    photoUri: String?,
    recordedBy: ControllerEntity,
  ): Result<Unit> {
    return runCatching {
      if (!ControllerRole.canWriteLedger(recordedBy.role)) {
        error("Auditor role is read-only • আপনার রোল শুধুমাত্র দেখার জন্য")
      }
      val cleanMobile = mobile.trim()
      require(name.isNotBlank()) { "Worker name is required" }
      require(role.isNotBlank()) { "Role / Trade is required" }
      require(cleanMobile.length == 10 && cleanMobile.all { it.isDigit() }) {
        "Mobile must be 10 digits"
      }
      require(hourlyRate > 0.0) { "Hourly rate must be greater than ₹0" }
      if (workerDao.getByMobile(cleanMobile) != null) {
        error("A worker with this mobile number already exists")
      }
      val resolvedEmpId = employeeId.trim().uppercase().ifBlank { nextWorkerEmployeeId() }
      if (workerDao.getByEmployeeId(resolvedEmpId) != null) {
        error("Employee ID $resolvedEmpId is already assigned to another worker")
      }
      val newWorker =
        WorkerEntity(
          id = UUID.randomUUID().toString(),
          name = name.trim(),
          role = role.trim(),
          mobile = cleanMobile,
          hourlyRate = hourlyRate,
          lastUpdatedBy = recordedBy.name,
          employeeId = resolvedEmpId,
          photoUri = photoUri ?: SampleDataSeed.PRESET_ARTISAN_1,
        )
      workerDao.insert(newWorker)
      syncManager?.syncUpsertWorker(newWorker)?.getOrThrow()
      Unit
    }
  }

  suspend fun updateWorker(
    workerId: String,
    name: String,
    role: String,
    mobile: String,
    newHourlyRate: Double,
    employeeId: String = "",
    photoUri: String?,
    recordedBy: ControllerEntity,
  ): Result<Unit> {
    return runCatching {
      if (!ControllerRole.canWriteLedger(recordedBy.role)) {
        error("Auditor role is read-only • আপনার রোল শুধুমাত্র দেখার জন্য")
      }
      val cleanMobile = mobile.trim()
      require(name.isNotBlank()) { "Worker name is required" }
      require(role.isNotBlank()) { "Role / Trade is required" }
      require(cleanMobile.length == 10 && cleanMobile.all { it.isDigit() }) {
        "Mobile must be 10 digits"
      }
      require(newHourlyRate > 0.0) { "Hourly rate must be greater than ₹0" }

      var previousMobile: String? = null
      var updatedWorker: WorkerEntity? = null
      var createdRateChange: RateChangeEntity? = null

      db.withTransaction {
        val existing = workerDao.getById(workerId) ?: error("Worker not found")
        previousMobile = existing.mobile
        val conflict = workerDao.getByMobile(cleanMobile)
        if (conflict != null && conflict.id != workerId) {
          error("Another worker already uses this mobile number")
        }
        val resolvedEmpId =
          employeeId.trim().uppercase().ifBlank {
            existing.employeeId.ifBlank { nextWorkerEmployeeId() }
          }
        val empConflict = workerDao.getByEmployeeId(resolvedEmpId)
        if (empConflict != null && empConflict.id != workerId) {
          error("Employee ID $resolvedEmpId is already assigned to another worker")
        }
        val oldRate = existing.hourlyRate
        val updated =
          existing.copy(
            name = name.trim(),
            role = role.trim(),
            mobile = cleanMobile,
            hourlyRate = newHourlyRate,
            lastUpdatedBy = recordedBy.name,
            employeeId = resolvedEmpId,
            photoUri = photoUri ?: existing.photoUri ?: SampleDataSeed.PRESET_ARTISAN_1,
          )
        workerDao.update(updated)
        updatedWorker = updated
        if (oldRate != newHourlyRate) {
          val rc =
            RateChangeEntity(
              id = UUID.randomUUID().toString(),
              workerId = workerId,
              workerName = name.trim(),
              oldRate = oldRate,
              newRate = newHourlyRate,
              recordedById = recordedBy.id,
              recordedByName = recordedBy.name,
            )
          rateChangeDao.insert(rc)
          createdRateChange = rc
        }
      }
      updatedWorker?.let { syncManager?.syncUpsertWorker(it, previousMobile = previousMobile)?.getOrThrow() }
      createdRateChange?.let { syncManager?.syncUpsertRateChange(it)?.getOrThrow() }
      Unit
    }
  }

  suspend fun updateWorkerSelfPhoto(workerId: String, photoUri: String): Result<Unit> {
    return runCatching {
      val existing = workerDao.getById(workerId) ?: error("Worker not found")
      workerDao.update(existing.copy(photoUri = photoUri))
      syncManager?.syncWorkerSelfPhoto(workerId, photoUri)?.getOrThrow()
      Unit
    }
  }

  suspend fun deleteWorker(
    workerId: String,
    recordedBy: ControllerEntity? = null,
  ): Result<Unit> {
    return runCatching {
      if (recordedBy != null && !ControllerRole.canWriteLedger(recordedBy.role)) {
        error("Auditor role is read-only • আপনার রোল শুধুমাত্র দেখার জন্য")
      }
      var removedWorker: WorkerEntity? = null
      db.withTransaction {
        removedWorker = workerDao.getById(workerId)
        workLogDao.deleteByWorker(workerId)
        paymentDao.deleteByWorker(workerId)
        rateChangeDao.deleteByWorker(workerId)
        workerDao.deleteById(workerId)
      }
      removedWorker?.let { syncManager?.syncDeleteWorker(it)?.getOrThrow() }
      Unit
    }
  }

  suspend fun checkInWorker(
    workerId: String,
    recordedBy: ControllerEntity,
    locationLabel: String = "",
  ): Result<Unit> {
    return runCatching {
      if (!ControllerRole.canWriteLedger(recordedBy.role)) {
        error("Auditor role is read-only • আপনার রোল শুধুমাত্র দেখার জন্য")
      }
      var updatedWorker: WorkerEntity? = null
      db.withTransaction {
        val worker = workerDao.getById(workerId) ?: error("Worker not found")
        if (worker.isCheckedIn) error("Worker is already checked in")
        val updated =
          worker.copy(
            isCheckedIn = true,
            activeStartTime = System.currentTimeMillis(),
            activeRateApplied = worker.hourlyRate,
            activeRecordedById = recordedBy.id,
            activeRecordedByName = recordedBy.name,
            activeCheckInLocation = locationLabel.trim(),
            lastUpdatedBy = recordedBy.name,
          )
        workerDao.update(updated)
        updatedWorker = updated
      }
      updatedWorker?.let { syncManager?.syncUpsertWorker(it)?.getOrThrow() }
      Unit
    }
  }

  suspend fun checkOutWorker(
    workerId: String,
    recordedBy: ControllerEntity,
    note: String = "",
    locationLabel: String = "",
  ): Result<WorkLogEntity> {
    return runCatching {
      if (!ControllerRole.canWriteLedger(recordedBy.role)) {
        error("Auditor role is read-only • আপনার রোল শুধুমাত্র দেখার জন্য")
      }
      var createdLog: WorkLogEntity? = null
      var updatedWorker: WorkerEntity? = null
      db.withTransaction {
        val worker = workerDao.getById(workerId) ?: error("Worker not found")
        if (!worker.isCheckedIn || worker.activeStartTime == null) {
          error("Worker is not currently checked in")
        }
        val startTime = worker.activeStartTime
        val endTime = System.currentTimeMillis().coerceAtLeast(startTime + 1000L)
        val durationMillis = endTime - startTime
        val rateApplied = worker.activeRateApplied ?: worker.hourlyRate
        val rawEarned = (durationMillis.toDouble() / 3_600_000.0) * rateApplied
        val earnedAmount = (rawEarned * 100.0).roundToInt() / 100.0

        val log =
          WorkLogEntity(
            id = UUID.randomUUID().toString(),
            workerId = worker.id,
            workerName = worker.name,
            startTime = startTime,
            endTime = endTime,
            durationMillis = durationMillis,
            rateApplied = rateApplied,
            earnedAmount = earnedAmount,
            recordedById = recordedBy.id,
            recordedByName = recordedBy.name,
            checkInLocation = worker.activeCheckInLocation,
            checkOutLocation = locationLabel.trim(),
            note = note.trim(),
          )
        workLogDao.insert(log)
        val updated =
          worker.copy(
            isCheckedIn = false,
            activeStartTime = null,
            activeRateApplied = null,
            activeRecordedById = null,
            activeRecordedByName = null,
            activeCheckInLocation = "",
            lastUpdatedBy = recordedBy.name,
          )
        workerDao.update(updated)
        updatedWorker = updated
        createdLog = log
      }
      createdLog?.let { syncManager?.syncUpsertWorkLog(it)?.getOrThrow() }
      updatedWorker?.let { syncManager?.syncUpsertWorker(it)?.getOrThrow() }
      createdLog!!
    }
  }

  suspend fun recordPayment(
    workerId: String,
    amount: Double,
    mode: String,
    paymentDate: Long,
    note: String,
    recordedBy: ControllerEntity,
  ): Result<Unit> {
    return runCatching {
      if (!ControllerRole.canWriteLedger(recordedBy.role)) {
        error("Auditor role is read-only • আপনার রোল শুধুমাত্র দেখার জন্য")
      }
      require(amount > 0.0) { "Payment amount must be greater than ₹0" }
      var createdPayment: PaymentEntity? = null
      var updatedWorker: WorkerEntity? = null
      db.withTransaction {
        val worker = workerDao.getById(workerId) ?: error("Worker not found")
        val payment =
          PaymentEntity(
            id = UUID.randomUUID().toString(),
            workerId = worker.id,
            workerName = worker.name,
            amount = (amount * 100.0).roundToInt() / 100.0,
            mode = mode,
            paymentDate = paymentDate,
            note = note.trim(),
            recordedById = recordedBy.id,
            recordedByName = recordedBy.name,
          )
        paymentDao.insert(payment)
        val updated = worker.copy(lastUpdatedBy = recordedBy.name)
        workerDao.update(updated)
        createdPayment = payment
        updatedWorker = updated
      }
      createdPayment?.let { syncManager?.syncUpsertPayment(it)?.getOrThrow() }
      updatedWorker?.let { syncManager?.syncUpsertWorker(it)?.getOrThrow() }
      Unit
    }
  }
}
