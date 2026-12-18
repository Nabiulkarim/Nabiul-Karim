package com.example.util

import com.example.data.local.PaymentEntity
import com.example.data.local.WorkLogEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {
  private val isoDateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

  fun buildWorkLogsCsv(
    logs: List<WorkLogEntity>,
    workerEmployeeIds: Map<String, String> = emptyMap(),
  ): String {
    val sb = StringBuilder()
    sb.appendLine("Log ID,Employee ID,Worker Name,Start Time,End Time,Duration (Hours),Rate Applied (INR/hr),Earned (INR),Recorded By,Check-In Location,Check-Out Location,Note")
    logs.forEach { log ->
      val hours = String.format(Locale.US, "%.2f", log.durationMillis / 3_600_000.0)
      val earned = String.format(Locale.US, "%.2f", log.earnedAmount)
      val rate = String.format(Locale.US, "%.2f", log.rateApplied)
      val empId = workerEmployeeIds[log.workerId] ?: ""
      sb.appendLine(
        listOf(
          log.id,
          empId,
          log.workerName,
          isoDateFmt.format(Date(log.startTime)),
          isoDateFmt.format(Date(log.endTime)),
          hours,
          rate,
          earned,
          log.recordedByName,
          log.checkInLocation,
          log.checkOutLocation,
          log.note,
        ).joinToString(",") { escapeCsv(it) }
      )
    }
    return sb.toString()
  }

  fun buildPaymentsCsv(
    payments: List<PaymentEntity>,
    workerEmployeeIds: Map<String, String> = emptyMap(),
  ): String {
    val sb = StringBuilder()
    sb.appendLine("Payment ID,Employee ID,Worker Name,Amount (INR),Mode,Date,Recorded By,Note")
    payments.forEach { p ->
      val amount = String.format(Locale.US, "%.2f", p.amount)
      val empId = workerEmployeeIds[p.workerId] ?: ""
      sb.appendLine(
        listOf(
          p.id,
          empId,
          p.workerName,
          amount,
          p.mode,
          isoDateFmt.format(Date(p.paymentDate)),
          p.recordedByName,
          p.note,
        ).joinToString(",") { escapeCsv(it) }
      )
    }
    return sb.toString()
  }

  private fun escapeCsv(value: String): String {
    val clean = value.replace("\"", "\"\"")
    return if (clean.contains(",") || clean.contains("\"") || clean.contains("\n")) {
      "\"$clean\""
    } else {
      clean
    }
  }
}
