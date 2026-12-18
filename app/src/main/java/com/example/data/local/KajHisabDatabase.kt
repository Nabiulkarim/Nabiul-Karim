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
  version = 5,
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

    private val MIGRATION_3_4 =
      object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE workers ADD COLUMN activeCheckInLocation TEXT NOT NULL DEFAULT ''"
          )
          db.execSQL(
            "ALTER TABLE work_logs ADD COLUMN checkInLocation TEXT NOT NULL DEFAULT ''"
          )
          db.execSQL(
            "ALTER TABLE work_logs ADD COLUMN checkOutLocation TEXT NOT NULL DEFAULT ''"
          )
        }
      }

    private val MIGRATION_4_5 =
      object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE controllers ADD COLUMN role TEXT NOT NULL DEFAULT 'SITE_CONTROLLER'"
          )
          db.execSQL(
            "UPDATE controllers SET role = 'PRIMARY_ADMIN' WHERE id = 'ctrl-suman'"
          )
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
              .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
