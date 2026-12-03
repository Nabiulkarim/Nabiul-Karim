package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    ControllerEntity::class,
    WorkerEntity::class,
    WorkLogEntity::class,
    PaymentEntity::class,
    RateChangeEntity::class,
  ],
  version = 3,
  exportSchema = false,
)
abstract class KajHisabDatabase : RoomDatabase() {
  abstract fun controllerDao(): ControllerDao
  abstract fun workerDao(): WorkerDao
  abstract fun workLogDao(): WorkLogDao
  abstract fun paymentDao(): PaymentDao
  abstract fun rateChangeDao(): RateChangeDao

  companion object {
    @Volatile private var INSTANCE: KajHisabDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE controllers ADD COLUMN photoUri TEXT")
          db.execSQL("ALTER TABLE workers ADD COLUMN photoUri TEXT")
        }
      }

    private val MIGRATION_2_3 =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE controllers ADD COLUMN employeeId TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE workers ADD COLUMN employeeId TEXT NOT NULL DEFAULT ''")
        }
      }

    fun getInstance(context: Context): KajHisabDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                KajHisabDatabase::class.java,
                "kajhisab_ledger.db",
              )
              .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
