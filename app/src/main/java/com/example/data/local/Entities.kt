package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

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
