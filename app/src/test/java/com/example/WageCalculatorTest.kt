package com.example

import com.example.data.local.PaymentEntity
import com.example.data.local.WorkLogEntity
import com.example.data.local.WorkerEntity
import com.example.domain.BalanceStatus
import com.example.domain.WageCalculator
import com.example.util.CsvExporter
import com.example.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WageCalculatorTest {
  @Test
  fun cumulativeEarningsAcrossRateChangesPreservesHistoricalRates() {
    val worker =
      WorkerEntity(
        id = "w1",
        name = "Ramesh Mondal",
        role = "Carpenter",
        mobile = "9874100101",
        hourlyRate = 15.0,
      )
    val logs =
      listOf(
        WorkLogEntity(
          id = "l1",
          workerId = "w1",
          workerName = "Ramesh Mondal",
          startTime = 0L,
          endTime = 10L * 3600_000L,
          durationMillis = 10L * 3600_000L,
          rateApplied = 12.0,
          earnedAmount = 120.0,
          recordedById = "c1",
          recordedByName = "Suman",
        ),
        WorkLogEntity(
          id = "l2",
          workerId = "w1",
          workerName = "Ramesh Mondal",
          startTime = 20L * 3600_000L,
          endTime = 28L * 3600_000L,
          durationMillis = 8L * 3600_000L,
          rateApplied = 15.0,
          earnedAmount = 120.0,
          recordedById = "c2",
          recordedByName = "Anirban",
        ),
      )
    val payments =
      listOf(
        PaymentEntity(
          id = "p1",
          workerId = "w1",
          workerName = "Ramesh Mondal",
          amount = 150.0,
          mode = "Cash",
          paymentDate = 30L * 3600_000L,
          recordedById = "c1",
          recordedByName = "Suman",
        )
      )

    val summary = WageCalculator.calculateWorkerSummary(worker, logs, payments)
    assertEquals(2, summary.rateTiers.size)
    assertEquals(240.0, summary.totalEarnedCompleted, 0.01)
    assertEquals(150.0, summary.totalPaid, 0.01)
    assertEquals(90.0, summary.netBalance, 0.01)
    assertEquals(BalanceStatus.DUE_TO_WORKER, summary.balanceStatus)
    assertTrue(summary.breakdownSummaryText.contains("10 hrs @ ₹12/hr = ₹120"))
    assertTrue(summary.breakdownSummaryText.contains("8 hrs @ ₹15/hr = ₹120"))
    assertTrue(summary.breakdownSummaryText.contains("Total ₹240"))
  }

  @Test
  fun advanceBalanceAndIndianRupeeFormattingWorkProperly() {
    val worker =
      WorkerEntity(
        id = "w2",
        name = "Bikash",
        role = "Mason",
        mobile = "9874100303",
        hourlyRate = 95.0,
      )
    val logs =
      listOf(
        WorkLogEntity(
          id = "l1",
          workerId = "w2",
          workerName = "Bikash",
          startTime = 0L,
          endTime = 10L * 3600_000L,
          durationMillis = 10L * 3600_000L,
          rateApplied = 95.0,
          earnedAmount = 950.0,
          recordedById = "c1",
          recordedByName = "Suman",
        )
      )
    val payments =
      listOf(
        PaymentEntity(
          id = "p1",
          workerId = "w2",
          workerName = "Bikash",
          amount = 12500.0,
          mode = "UPI",
          paymentDate = 1000L,
          recordedById = "c1",
          recordedByName = "Suman",
        )
      )

    val summary = WageCalculator.calculateWorkerSummary(worker, logs, payments)
    assertEquals(BalanceStatus.PAID_IN_ADVANCE, summary.balanceStatus)
    assertEquals("₹12,500", Formatters.formatRupees(12500.0))
    assertEquals("02:14:25", Formatters.formatStopwatch((2 * 3600 + 14 * 60 + 25) * 1000L))
    val csv = CsvExporter.buildWorkLogsCsv(logs, mapOf("w2" to "KH-W003"))
    assertTrue(csv.contains("Employee ID"))
    assertTrue(csv.contains("KH-W003"))
    assertTrue(csv.contains("Suman"))
    assertTrue(csv.contains("950.00"))
    val paymentsCsv = CsvExporter.buildPaymentsCsv(payments, mapOf("w2" to "KH-W003"))
    assertTrue(paymentsCsv.contains("Employee ID"))
    assertTrue(paymentsCsv.contains("KH-W003"))
  }
}
