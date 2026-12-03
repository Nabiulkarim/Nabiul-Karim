package com.example.domain

import com.example.data.local.PaymentEntity
import com.example.data.local.WorkLogEntity
import com.example.data.local.WorkerEntity
import com.example.util.Formatters
import kotlin.math.abs

data class RateTierBreakdown(
  val ratePerHour: Double,
  val totalDurationMillis: Long,
  val totalEarned: Double,
  val sessionCount: Int,
)

enum class BalanceStatus {
  DUE_TO_WORKER,
  SETTLED,
  PAID_IN_ADVANCE,
}

data class WorkerLedgerSummary(
  val worker: WorkerEntity,
  val rateTiers: List<RateTierBreakdown>,
  val totalHoursMillis: Long,
  val totalEarnedCompleted: Double,
  val totalPaid: Double,
  val netBalance: Double, // positive = Due to Worker, negative = Paid in Advance
  val balanceStatus: BalanceStatus,
  val breakdownSummaryText: String,
)

object WageCalculator {
  fun calculateWorkerSummary(
    worker: WorkerEntity,
    allLogs: List<WorkLogEntity>,
    allPayments: List<PaymentEntity>,
  ): WorkerLedgerSummary {
    val workerLogs = allLogs.filter { it.workerId == worker.id }
    val workerPayments = allPayments.filter { it.workerId == worker.id }

    val tiers =
      workerLogs
        .groupBy { it.rateApplied }
        .toSortedMap()
        .map { (rate, logs) ->
          RateTierBreakdown(
            ratePerHour = rate,
            totalDurationMillis = logs.sumOf { it.durationMillis },
            totalEarned = logs.sumOf { it.earnedAmount },
            sessionCount = logs.size,
          )
        }

    val totalHoursMillis = workerLogs.sumOf { it.durationMillis }
    val totalEarned = workerLogs.sumOf { it.earnedAmount }
    val totalPaid = workerPayments.sumOf { it.amount }
    val netBalance = totalEarned - totalPaid

    val status =
      when {
        netBalance > 0.49 -> BalanceStatus.DUE_TO_WORKER
        netBalance < -0.49 -> BalanceStatus.PAID_IN_ADVANCE
        else -> BalanceStatus.SETTLED
      }

    val breakdownText =
      if (tiers.isEmpty()) {
        "No completed shifts yet • এখনো কোনো কাজ সম্পূর্ণ হয়নি"
      } else {
        val parts =
          tiers.joinToString(" + ") { tier ->
            "${Formatters.formatHoursShort(tier.totalDurationMillis)} @ ${Formatters.formatRate(tier.ratePerHour)} = ${Formatters.formatRupees(tier.totalEarned)}"
          }
        "$parts → Total ${Formatters.formatRupees(totalEarned)}"
      }

    return WorkerLedgerSummary(
      worker = worker,
      rateTiers = tiers,
      totalHoursMillis = totalHoursMillis,
      totalEarnedCompleted = totalEarned,
      totalPaid = totalPaid,
      netBalance = netBalance,
      balanceStatus = status,
      breakdownSummaryText = breakdownText,
    )
  }

  fun liveAccruedAmount(worker: WorkerEntity, nowMillis: Long): Double {
    if (!worker.isCheckedIn || worker.activeStartTime == null) return 0.0
    val elapsed = (nowMillis - worker.activeStartTime).coerceAtLeast(0L)
    val rate = worker.activeRateApplied ?: worker.hourlyRate
    return (elapsed.toDouble() / 3_600_000.0) * rate
  }

  fun absRupees(amount: Double): String = Formatters.formatRupees(abs(amount))
}
