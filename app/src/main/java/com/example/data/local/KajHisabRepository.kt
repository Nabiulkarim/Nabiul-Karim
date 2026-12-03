package com.example.data.local

import androidx.room.withTransaction
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow

class KajHisabRepository(private val db: KajHisabDatabase) {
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
        // Backfill default avatar photos & employee IDs for migrated rows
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
          if (newPhoto != ctrl.photoUri || newEmpId != ctrl.employeeId) {
            controllerDao.update(ctrl.copy(photoUri = newPhoto, employeeId = newEmpId))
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

  suspend fun restoreSampleData() {
    db.withTransaction {
      workLogDao.clearAll()
      paymentDao.clearAll()
      rateChangeDao.clearAll()
      workerDao.clearAll()
      controllerDao.clearAll()
      val now = System.currentTimeMillis()
      controllerDao.insertAll(SampleDataSeed.controllers(now))
      workerDao.insertAll(SampleDataSeed.workers(now))
      workLogDao.insertAll(SampleDataSeed.workLogs(now))
      paymentDao.insertAll(SampleDataSeed.payments(now))
      rateChangeDao.insertAll(SampleDataSeed.rateChanges(now))
    }
  }

  suspend fun clearAllTransactionalData() {
    db.withTransaction {
      workLogDao.clearAll()
      paymentDao.clearAll()
      rateChangeDao.clearAll()
      workerDao.clearAll()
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
    photoUri: String? = null,
  ): Result<Unit> {
    return runCatching {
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
      controllerDao.insert(
        ControllerEntity(
          id = UUID.randomUUID().toString(),
          name = name.trim(),
          mobile = cleanMobile,
          pin = pin.trim(),
          employeeId = resolvedEmpId,
          photoUri = photoUri ?: SampleDataSeed.PRESET_SUPERVISOR_1,
        )
      )
    }
  }

  suspend fun updateController(
    id: String,
    name: String,
    mobile: String,
    pin: String,
    employeeId: String = "",
    photoUri: String? = null,
  ): Result<Unit> {
    return runCatching {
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
      val existing =
        controllerDao.getAllOnce().firstOrNull { it.id == id } ?: error("Controller not found")
      val resolvedEmpId =
        employeeId.trim().uppercase().ifBlank {
          existing.employeeId.ifBlank { nextControllerEmployeeId() }
        }
      val empConflict = controllerDao.getByEmployeeId(resolvedEmpId)
      if (empConflict != null && empConflict.id != id) {
        error("Employee ID $resolvedEmpId is already assigned to another controller")
      }
      controllerDao.update(
        existing.copy(
          name = name.trim(),
          mobile = cleanMobile,
          pin = pin.trim(),
          employeeId = resolvedEmpId,
          photoUri = photoUri ?: existing.photoUri ?: SampleDataSeed.PRESET_SUPERVISOR_1,
        )
      )
    }
  }

  suspend fun removeController(id: String): Result<Unit> {
    return runCatching {
      val total = controllerDao.count()
      if (total <= 1) {
        error("At least one controller must remain in the system")
      }
      controllerDao.deleteById(id)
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
      workerDao.insert(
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
      )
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
      val cleanMobile = mobile.trim()
      require(name.isNotBlank()) { "Worker name is required" }
      require(role.isNotBlank()) { "Role / Trade is required" }
      require(cleanMobile.length == 10 && cleanMobile.all { it.isDigit() }) {
        "Mobile must be 10 digits"
      }
      require(newHourlyRate > 0.0) { "Hourly rate must be greater than ₹0" }

      db.withTransaction {
        val existing = workerDao.getById(workerId) ?: error("Worker not found")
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
        workerDao.update(
          existing.copy(
            name = name.trim(),
            role = role.trim(),
            mobile = cleanMobile,
            hourlyRate = newHourlyRate,
            lastUpdatedBy = recordedBy.name,
            employeeId = resolvedEmpId,
            photoUri = photoUri ?: existing.photoUri ?: SampleDataSeed.PRESET_ARTISAN_1,
          )
        )
        if (oldRate != newHourlyRate) {
          rateChangeDao.insert(
            RateChangeEntity(
              id = UUID.randomUUID().toString(),
              workerId = workerId,
              workerName = name.trim(),
              oldRate = oldRate,
              newRate = newHourlyRate,
              recordedById = recordedBy.id,
              recordedByName = recordedBy.name,
            )
          )
        }
      }
    }
  }

  suspend fun updateWorkerSelfPhoto(workerId: String, photoUri: String): Result<Unit> {
    return runCatching {
      val existing = workerDao.getById(workerId) ?: error("Worker not found")
      workerDao.update(existing.copy(photoUri = photoUri))
    }
  }

  suspend fun deleteWorker(workerId: String): Result<Unit> {
    return runCatching {
      db.withTransaction {
        workLogDao.deleteByWorker(workerId)
        paymentDao.deleteByWorker(workerId)
        rateChangeDao.deleteByWorker(workerId)
        workerDao.deleteById(workerId)
      }
    }
  }

  suspend fun checkInWorker(workerId: String, recordedBy: ControllerEntity): Result<Unit> {
    return runCatching {
      db.withTransaction {
        val worker = workerDao.getById(workerId) ?: error("Worker not found")
        if (worker.isCheckedIn) error("Worker is already checked in")
        workerDao.update(
          worker.copy(
            isCheckedIn = true,
            activeStartTime = System.currentTimeMillis(),
            activeRateApplied = worker.hourlyRate,
            activeRecordedById = recordedBy.id,
            activeRecordedByName = recordedBy.name,
            lastUpdatedBy = recordedBy.name,
          )
        )
      }
    }
  }

  suspend fun checkOutWorker(
    workerId: String,
    recordedBy: ControllerEntity,
    note: String = "",
  ): Result<WorkLogEntity> {
    return runCatching {
      var createdLog: WorkLogEntity? = null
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
            note = note.trim(),
          )
        workLogDao.insert(log)
        workerDao.update(
          worker.copy(
            isCheckedIn = false,
            activeStartTime = null,
            activeRateApplied = null,
            activeRecordedById = null,
            activeRecordedByName = null,
            lastUpdatedBy = recordedBy.name,
          )
        )
        createdLog = log
      }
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
      require(amount > 0.0) { "Payment amount must be greater than ₹0" }
      db.withTransaction {
        val worker = workerDao.getById(workerId) ?: error("Worker not found")
        paymentDao.insert(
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
        )
        workerDao.update(worker.copy(lastUpdatedBy = recordedBy.name))
      }
    }
  }
}
