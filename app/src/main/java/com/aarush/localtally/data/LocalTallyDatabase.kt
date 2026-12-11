package com.aarush.localtally.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TransactionEntity::class,
        MerchantRuleEntity::class,
        AlertLogEntity::class,
        AlertLogFts::class,
        MuteRuleEntity::class,
        OwnAccountEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LocalTallyDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun merchantRuleDao(): MerchantRuleDao
    abstract fun alertLogDao(): AlertLogDao
    abstract fun muteRuleDao(): MuteRuleDao
    abstract fun ownAccountDao(): OwnAccountDao

    companion object {
        @Volatile
        private var INSTANCE: LocalTallyDatabase? = null

        fun getInstance(context: Context): LocalTallyDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LocalTallyDatabase::class.java,
                    "localtally.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
