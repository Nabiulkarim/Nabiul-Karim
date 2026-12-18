package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object ControllerRole {
  const val PRIMARY_ADMIN = "PRIMARY_ADMIN"
  const val SITE_CONTROLLER = "SITE_CONTROLLER"
  const val VIEWER_AUDITOR = "VIEWER_AUDITOR"

  const val MAX_AUTHORIZED_CONTROLLERS = 5

  fun normalize(raw: String?): String {
    return when (raw?.trim()?.uppercase()) {
      PRIMARY_ADMIN -> PRIMARY_ADMIN
      VIEWER_AUDITOR -> VIEWER_AUDITOR
      else -> SITE_CONTROLLER
    }
  }

  fun displayLabel(role: String): String {
    return when (normalize(role)) {
      PRIMARY_ADMIN -> "Primary Admin • প্রধান অ্যাডমিন"
      VIEWER_AUDITOR -> "Auditor (View Only) • অডিটর"
      else -> "Site Controller • সাইট কন্ট্রোলার"
    }
  }

  fun shortBadge(role: String): String {
    return when (normalize(role)) {
      PRIMARY_ADMIN -> "Primary Admin"
      VIEWER_AUDITOR -> "Auditor"
      else -> "Site Controller"
    }
  }

  fun canWriteLedger(role: String): Boolean {
    val norm = normalize(role)
    return norm == PRIMARY_ADMIN || norm == SITE_CONTROLLER
  }

  fun canManageControllers(role: String): Boolean {
    return normalize(role) == PRIMARY_ADMIN
  }
}

@Entity(
  tableName = "controllers",
  indices = [Index(value = ["mobile"], unique = true)],
)
data class ControllerEntity(
  @PrimaryKey val id: String,
  val name: String,
  val mobile: String,
  val pin: String,
  val employeeId: String = "",
  val role: String = ControllerRole.SITE_CONTROLLER,
  val photoUri: String? = null,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "workers",
  indices = [Index(value = ["mobile"], unique = true)],
)
data class WorkerEntity(
  @PrimaryKey val id: String,
  val name: String,
  val role: String,
  val mobile: String,
  val hourlyRate: Double,
  val isCheckedIn: Boolean = false,
  val activeStartTime: Long? = null,
  val activeRateApplied: Double? = null,
  val activeRecordedById: String? = null,
  val activeRecordedByName: String? = null,
  val activeCheckInLocation: String = "",
  val lastUpdatedBy: String = "",
  val employeeId: String = "",
  val photoUri: String? = null,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "work_logs",
  indices = [Index(value = ["workerId"])],
)
data class WorkLogEntity(
  @PrimaryKey val id: String,
  val workerId: String,
  val workerName: String,
  val startTime: Long,
  val endTime: Long,
  val durationMillis: Long,
  val rateApplied: Double,
  val earnedAmount: Double,
  val recordedById: String,
  val recordedByName: String,
  val checkInLocation: String = "",
  val checkOutLocation: String = "",
  val note: String = "",
)

@Entity(
  tableName = "payments",
  indices = [Index(value = ["workerId"])],
)
data class PaymentEntity(
  @PrimaryKey val id: String,
  val workerId: String,
  val workerName: String,
  val amount: Double,
  val mode: String, // "Cash", "UPI", "Bank Transfer"
  val paymentDate: Long,
  val note: String = "",
  val recordedById: String,
  val recordedByName: String,
)

@Entity(
  tableName = "rate_changes",
  indices = [Index(value = ["workerId"])],
)
data class RateChangeEntity(
  @PrimaryKey val id: String,
  val workerId: String,
  val workerName: String,
  val oldRate: Double,
  val newRate: Double,
  val recordedById: String,
  val recordedByName: String,
  val changedAt: Long = System.currentTimeMillis(),
)
