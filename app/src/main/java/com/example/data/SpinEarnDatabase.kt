package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        ActivityLogEntity::class,
        WithdrawalEntity::class,
        SupportTicketEntity::class,
        AppConfigEntity::class,
        GameConfigEntity::class,
        EconomySettingsEntity::class,
        TopUpRequestEntity::class,
        CustomAdEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class SpinEarnDatabase : RoomDatabase() {
    abstract fun dao(): SpinEarnDao

    companion object {
        @Volatile
        private var INSTANCE: SpinEarnDatabase? = null

        fun getInstance(context: Context): SpinEarnDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SpinEarnDatabase::class.java,
                    "spin_earn.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
