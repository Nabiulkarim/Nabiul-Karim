package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ControllerDao {
  @Query("SELECT * FROM controllers ORDER BY createdAt ASC")
  fun observeAll(): Flow<List<ControllerEntity>>

  @Query("SELECT * FROM controllers ORDER BY createdAt ASC")
  suspend fun getAllOnce(): List<ControllerEntity>

  @Query("SELECT * FROM controllers WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): ControllerEntity?

  @Query("SELECT * FROM controllers WHERE mobile = :mobile LIMIT 1")
  suspend fun getByMobile(mobile: String): ControllerEntity?

  @Query("SELECT * FROM controllers WHERE UPPER(employeeId) = UPPER(:employeeId) LIMIT 1")
  suspend fun getByEmployeeId(employeeId: String): ControllerEntity?

  @Query("SELECT COUNT(*) FROM controllers")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(controller: ControllerEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(controllers: List<ControllerEntity>)

  @Update
  suspend fun update(controller: ControllerEntity)

  @Query("DELETE FROM controllers WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("DELETE FROM controllers")
  suspend fun clearAll()
}

@Dao
interface WorkerDao {
  @Query("SELECT * FROM workers ORDER BY isCheckedIn DESC, name ASC")
  fun observeAll(): Flow<List<WorkerEntity>>

  @Query("SELECT * FROM workers WHERE id = :workerId LIMIT 1")
  fun observeById(workerId: String): Flow<WorkerEntity?>

  @Query("SELECT * FROM workers WHERE id = :workerId LIMIT 1")
  suspend fun getById(workerId: String): WorkerEntity?

  @Query("SELECT * FROM workers ORDER BY isCheckedIn DESC, name ASC")
  suspend fun getAllOnce(): List<WorkerEntity>

  @Query("SELECT * FROM workers WHERE mobile = :mobile LIMIT 1")
  suspend fun getByMobile(mobile: String): WorkerEntity?

  @Query("SELECT * FROM workers WHERE UPPER(employeeId) = UPPER(:employeeId) LIMIT 1")
  suspend fun getByEmployeeId(employeeId: String): WorkerEntity?

  @Query("SELECT COUNT(*) FROM workers")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(worker: WorkerEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(workers: List<WorkerEntity>)

  @Update
  suspend fun update(worker: WorkerEntity)

  @Query("DELETE FROM workers WHERE id = :id")
  suspend fun deleteById(id: String)

  @Query("DELETE FROM workers")
  suspend fun clearAll()
}

@Dao
interface WorkLogDao {
  @Query("SELECT * FROM work_logs ORDER BY endTime DESC")
  fun observeAll(): Flow<List<WorkLogEntity>>

  @Query("SELECT * FROM work_logs ORDER BY endTime DESC")
  suspend fun getAllOnce(): List<WorkLogEntity>

  @Query("SELECT * FROM work_logs WHERE workerId = :workerId ORDER BY endTime DESC")
  fun observeByWorker(workerId: String): Flow<List<WorkLogEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(log: WorkLogEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(logs: List<WorkLogEntity>)

  @Query("DELETE FROM work_logs WHERE workerId = :workerId")
  suspend fun deleteByWorker(workerId: String)

  @Query("DELETE FROM work_logs")
  suspend fun clearAll()
}

@Dao
interface PaymentDao {
  @Query("SELECT * FROM payments ORDER BY paymentDate DESC")
  fun observeAll(): Flow<List<PaymentEntity>>

  @Query("SELECT * FROM payments ORDER BY paymentDate DESC")
  suspend fun getAllOnce(): List<PaymentEntity>

  @Query("SELECT * FROM payments WHERE workerId = :workerId ORDER BY paymentDate DESC")
  fun observeByWorker(workerId: String): Flow<List<PaymentEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(payment: PaymentEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(payments: List<PaymentEntity>)

  @Query("DELETE FROM payments WHERE workerId = :workerId")
  suspend fun deleteByWorker(workerId: String)

  @Query("DELETE FROM payments")
  suspend fun clearAll()
}

@Dao
interface RateChangeDao {
  @Query("SELECT * FROM rate_changes ORDER BY changedAt DESC")
  fun observeAll(): Flow<List<RateChangeEntity>>

  @Query("SELECT * FROM rate_changes ORDER BY changedAt DESC")
  suspend fun getAllOnce(): List<RateChangeEntity>

  @Query("SELECT * FROM rate_changes WHERE workerId = :workerId ORDER BY changedAt DESC")
  fun observeByWorker(workerId: String): Flow<List<RateChangeEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(change: RateChangeEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(changes: List<RateChangeEntity>)

  @Query("DELETE FROM rate_changes WHERE workerId = :workerId")
  suspend fun deleteByWorker(workerId: String)

  @Query("DELETE FROM rate_changes")
  suspend fun clearAll()
}
