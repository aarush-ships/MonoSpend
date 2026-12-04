package com.aarush.monospend.data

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
abstract class MonoSpendDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun merchantRuleDao(): MerchantRuleDao
    abstract fun alertLogDao(): AlertLogDao
    abstract fun muteRuleDao(): MuteRuleDao
    abstract fun ownAccountDao(): OwnAccountDao

    companion object {
        @Volatile
        private var INSTANCE: MonoSpendDatabase? = null

        fun getInstance(context: Context): MonoSpendDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MonoSpendDatabase::class.java,
                    "monospend.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
