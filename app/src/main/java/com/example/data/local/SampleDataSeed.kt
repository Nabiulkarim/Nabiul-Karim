package com.example.data.local

object SampleDataSeed {
  const val CONTROLLER_1_ID = "ctrl-suman"
  const val CONTROLLER_2_ID = "ctrl-anirban"

  const val WORKER_RAMESH_ID = "wrk-ramesh"
  const val WORKER_KARIM_ID = "wrk-karim"
  const val WORKER_BIKASH_ID = "wrk-bikash"
  const val WORKER_LAKSHMI_ID = "wrk-lakshmi"

  const val PRESET_ARTISAN_1 = "preset:artisan_1"
  const val PRESET_ARTISAN_2 = "preset:artisan_2"
  const val PRESET_ELECTRICIAN = "preset:electrician"
  const val PRESET_MASON = "preset:mason"
  const val PRESET_SUPERVISOR_1 = "preset:supervisor_1"
  const val PRESET_SUPERVISOR_2 = "preset:supervisor_2"

  fun controllers(now: Long = System.currentTimeMillis()): List<ControllerEntity> =
    listOf(
      ControllerEntity(
        id = CONTROLLER_1_ID,
        name = "Suman Chatterjee (সুমন)",
        mobile = "9830011223",
        pin = "1234",
        employeeId = "KH-C001",
        role = ControllerRole.PRIMARY_ADMIN,
        photoUri = PRESET_SUPERVISOR_1,
        createdAt = now - 30L * 24 * 3600_000,
      ),
      ControllerEntity(
        id = CONTROLLER_2_ID,
        name = "Anirban Das (অনির্বাণ)",
        mobile = "9830044556",
        pin = "5678",
        employeeId = "KH-C002",
        role = ControllerRole.SITE_CONTROLLER,
        photoUri = PRESET_SUPERVISOR_2,
        createdAt = now - 20L * 24 * 3600_000,
      ),
    )

  fun workers(now: Long = System.currentTimeMillis()): List<WorkerEntity> {
    val activeShiftStart = now - (2L * 3600_000L + 14L * 60_000L + 25_000L)
    return listOf(
      WorkerEntity(
        id = WORKER_RAMESH_ID,
        name = "Ramesh Mondal (রমেশ মণ্ডল)",
        role = "Carpenter • কাঠমিস্ত্রি",
        mobile = "9874100101",
        hourlyRate = 15.0,
        isCheckedIn = false,
        lastUpdatedBy = "Suman Chatterjee (সুমন)",
        employeeId = "KH-W001",
        photoUri = PRESET_ARTISAN_1,
        createdAt = now - 15L * 24 * 3600_000,
      ),
      WorkerEntity(
        id = WORKER_KARIM_ID,
        name = "Karim Sheikh (করিম শেখ)",
        role = "Electrician • ইলেকট্রিশিয়ান",
        mobile = "9874100202",
        hourlyRate = 120.0,
        isCheckedIn = true,
        activeStartTime = activeShiftStart,
        activeRateApplied = 120.0,
        activeRecordedById = CONTROLLER_1_ID,
        activeRecordedByName = "Suman Chatterjee (সুমন)",
        lastUpdatedBy = "Suman Chatterjee (সুমন)",
        employeeId = "KH-W002",
        photoUri = PRESET_ELECTRICIAN,
        createdAt = now - 12L * 24 * 3600_000,
      ),
      WorkerEntity(
        id = WORKER_BIKASH_ID,
        name = "Bikash Mahato (বিকাশ মাহাতো)",
        role = "Mason • রাজমিস্ত্রি",
        mobile = "9874100303",
        hourlyRate = 95.0,
        isCheckedIn = false,
        lastUpdatedBy = "Anirban Das (অনির্বাণ)",
        employeeId = "KH-W003",
        photoUri = PRESET_MASON,
        createdAt = now - 10L * 24 * 3600_000,
      ),
      WorkerEntity(
        id = WORKER_LAKSHMI_ID,
        name = "Lakshmi Roy (লক্ষ্মী রায়)",
        role = "Painter • রঙমিস্ত্রি",
        mobile = "9874100404",
        hourlyRate = 85.0,
        isCheckedIn = false,
        lastUpdatedBy = "Anirban Das (অনির্বাণ)",
        employeeId = "KH-W004",
        photoUri = PRESET_ARTISAN_2,
        createdAt = now - 7L * 24 * 3600_000,
      ),
    )
  }

  fun workLogs(now: Long = System.currentTimeMillis()): List<WorkLogEntity> {
    val dayMs = 24L * 3600_000L
    return listOf(
      // Ramesh Mondal: 10 hrs @ ₹12/hr = ₹120 + 8 hrs @ ₹15/hr = ₹120 -> Total ₹240
      WorkLogEntity(
        id = "log-ramesh-1",
        workerId = WORKER_RAMESH_ID,
        workerName = "Ramesh Mondal (রমেশ মণ্ডল)",
        startTime = now - 5L * dayMs - 10L * 3600_000L,
        endTime = now - 5L * dayMs,
        durationMillis = 10L * 3600_000L,
        rateApplied = 12.0,
        earnedAmount = 120.0,
        recordedById = CONTROLLER_1_ID,
        recordedByName = "Suman Chatterjee (সুমন)",
        note = "Door frame fitting (দরজার ফ্রেম)",
      ),
      WorkLogEntity(
        id = "log-ramesh-2",
        workerId = WORKER_RAMESH_ID,
        workerName = "Ramesh Mondal (রমেশ মণ্ডল)",
        startTime = now - 2L * dayMs - 8L * 3600_000L,
        endTime = now - 2L * dayMs,
        durationMillis = 8L * 3600_000L,
        rateApplied = 15.0,
        earnedAmount = 120.0,
        recordedById = CONTROLLER_2_ID,
        recordedByName = "Anirban Das (অনির্বাণ)",
        note = "Cabinet polishing (ক্যাবিনেট কাজ)",
      ),
      // Karim Sheikh: 14 hrs @ ₹120/hr = ₹1,680
      WorkLogEntity(
        id = "log-karim-1",
        workerId = WORKER_KARIM_ID,
        workerName = "Karim Sheikh (করিম শেখ)",
        startTime = now - 4L * dayMs - 8L * 3600_000L,
        endTime = now - 4L * dayMs,
        durationMillis = 8L * 3600_000L,
        rateApplied = 120.0,
        earnedAmount = 960.0,
        recordedById = CONTROLLER_1_ID,
        recordedByName = "Suman Chatterjee (সুমন)",
        note = "Main DB panel wiring",
      ),
      WorkLogEntity(
        id = "log-karim-2",
        workerId = WORKER_KARIM_ID,
        workerName = "Karim Sheikh (করিম শেখ)",
        startTime = now - 1L * dayMs - 6L * 3600_000L,
        endTime = now - 1L * dayMs,
        durationMillis = 6L * 3600_000L,
        rateApplied = 120.0,
        earnedAmount = 720.0,
        recordedById = CONTROLLER_1_ID,
        recordedByName = "Suman Chatterjee (সুমন)",
        note = "2nd floor lighting points",
      ),
      // Bikash Mahato: 12 hrs @ ₹80/hr = ₹960 + 10 hrs @ ₹95/hr = ₹950 -> Total ₹1,910
      WorkLogEntity(
        id = "log-bikash-1",
        workerId = WORKER_BIKASH_ID,
        workerName = "Bikash Mahato (বিকাশ মাহাতো)",
        startTime = now - 6L * dayMs - 12L * 3600_000L,
        endTime = now - 6L * dayMs,
        durationMillis = 12L * 3600_000L,
        rateApplied = 80.0,
        earnedAmount = 960.0,
        recordedById = CONTROLLER_1_ID,
        recordedByName = "Suman Chatterjee (সুমন)",
        note = "Brick boundary wall",
      ),
      WorkLogEntity(
        id = "log-bikash-2",
        workerId = WORKER_BIKASH_ID,
        workerName = "Bikash Mahato (বিকাশ মাহাতো)",
        startTime = now - 2L * dayMs - 10L * 3600_000L,
        endTime = now - 2L * dayMs,
        durationMillis = 10L * 3600_000L,
        rateApplied = 95.0,
        earnedAmount = 950.0,
        recordedById = CONTROLLER_2_ID,
        recordedByName = "Anirban Das (অনির্বাণ)",
        note = "Plaster & waterproofing",
      ),
      // Lakshmi Roy: 6 hrs @ ₹85/hr = ₹510
      WorkLogEntity(
        id = "log-lakshmi-1",
        workerId = WORKER_LAKSHMI_ID,
        workerName = "Lakshmi Roy (লক্ষ্মী রায়)",
        startTime = now - 3L * dayMs - 6L * 3600_000L,
        endTime = now - 3L * dayMs,
        durationMillis = 6L * 3600_000L,
        rateApplied = 85.0,
        earnedAmount = 510.0,
        recordedById = CONTROLLER_2_ID,
        recordedByName = "Anirban Das (অনির্বাণ)",
        note = "Primer coat exterior wall",
      ),
    )
  }

  fun payments(now: Long = System.currentTimeMillis()): List<PaymentEntity> {
    val dayMs = 24L * 3600_000L
    return listOf(
      PaymentEntity(
        id = "pay-ramesh-1",
        workerId = WORKER_RAMESH_ID,
        workerName = "Ramesh Mondal (রমেশ মণ্ডল)",
        amount = 150.0,
        mode = "Cash",
        paymentDate = now - 3L * dayMs,
        note = "Weekly advance • সাপ্তাহিক অগ্রিম",
        recordedById = CONTROLLER_1_ID,
        recordedByName = "Suman Chatterjee (সুমন)",
      ),
      PaymentEntity(
        id = "pay-karim-1",
        workerId = WORKER_KARIM_ID,
        workerName = "Karim Sheikh (করিম শেখ)",
        amount = 1200.0,
        mode = "UPI",
        paymentDate = now - 1L * dayMs,
        note = "UPI settlement • ইউপিআই পেমেন্ট",
        recordedById = CONTROLLER_2_ID,
        recordedByName = "Anirban Das (অনির্বাণ)",
      ),
      PaymentEntity(
        id = "pay-bikash-1",
        workerId = WORKER_BIKASH_ID,
        workerName = "Bikash Mahato (বিকাশ মাহাতো)",
        amount = 2200.0,
        mode = "Bank Transfer",
        paymentDate = now - 1L * dayMs,
        note = "Festival advance • উৎসব অগ্রিম",
        recordedById = CONTROLLER_2_ID,
        recordedByName = "Anirban Das (অনির্বাণ)",
      ),
    )
  }

  fun rateChanges(now: Long = System.currentTimeMillis()): List<RateChangeEntity> {
    val dayMs = 24L * 3600_000L
    return listOf(
      RateChangeEntity(
        id = "rc-ramesh-1",
        workerId = WORKER_RAMESH_ID,
        workerName = "Ramesh Mondal (রমেশ মণ্ডল)",
        oldRate = 12.0,
        newRate = 15.0,
        recordedById = CONTROLLER_1_ID,
        recordedByName = "Suman Chatterjee (সুমন)",
        changedAt = now - 3L * dayMs,
      ),
      RateChangeEntity(
        id = "rc-bikash-1",
        workerId = WORKER_BIKASH_ID,
        workerName = "Bikash Mahato (বিকাশ মাহাতো)",
        oldRate = 80.0,
        newRate = 95.0,
        recordedById = CONTROLLER_2_ID,
        recordedByName = "Anirban Das (অনির্বাণ)",
        changedAt = now - 4L * dayMs,
      ),
    )
  }
}
