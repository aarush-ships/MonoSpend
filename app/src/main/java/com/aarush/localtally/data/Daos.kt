package com.aarush.localtally.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE timestampMs BETWEEN :startMs AND :endMs ORDER BY timestampMs DESC")
    fun observeRange(startMs: Long, endMs: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE isReviewed = 0 AND isExcluded = 0 ORDER BY timestampMs DESC LIMIT 30")
    fun observeUnreviewed(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE utrRef = :utr LIMIT 1")
    suspend fun findByUtr(utr: String): TransactionEntity?

    @Query(
        """
        SELECT * FROM transactions
        WHERE amountMinor = :amountMinor
          AND timestampMs BETWEEN :windowStart AND :windowEnd
        ORDER BY timestampMs DESC
        """
    )
    suspend fun findRecentByAmount(amountMinor: Long, windowStart: Long, windowEnd: Long): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: TransactionEntity): Long

    @Update
    suspend fun update(entity: TransactionEntity)

    @Query("UPDATE transactions SET isReviewed = 1 WHERE isReviewed = 0")
    suspend fun markAllReviewed()

    @Query("UPDATE transactions SET merchantDisplay = :display, category = :category, isReviewed = 1 WHERE LOWER(merchantRaw) LIKE '%' || :pattern || '%' OR LOWER(merchantDisplay) LIKE '%' || :pattern || '%'")
    suspend fun applyMerchantRuleRetroactively(pattern: String, display: String, category: String): Int

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM transactions ORDER BY timestampMs DESC")
    suspend fun getAllSnapshot(): List<TransactionEntity>

    @Query(
        """
        SELECT COALESCE(SUM(amountMinor), 0) FROM transactions
        WHERE kind IN ('DEBIT', 'ATM_WITHDRAWAL')
          AND isExcluded = 0
          AND timestampMs BETWEEN :startMs AND :endMs
        """
    )
    suspend fun sumSpendInRange(startMs: Long, endMs: Long): Long
}

@Dao
interface MerchantRuleDao {
    @Query("SELECT * FROM merchant_rules ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<MerchantRuleEntity>>

    @Query("SELECT * FROM merchant_rules")
    suspend fun getAllSnapshot(): List<MerchantRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: MerchantRuleEntity)
}

@Dao
interface AlertLogDao {
    @Query("SELECT * FROM alert_logs ORDER BY timestampMs DESC LIMIT 300")
    fun observeRecent(): Flow<List<AlertLogEntity>>

    @Query(
        """
        SELECT alert_logs.* FROM alert_logs
        JOIN alert_logs_fts ON alert_logs.id = alert_logs_fts.docid
        WHERE alert_logs_fts MATCH :ftsQuery
        ORDER BY alert_logs.timestampMs DESC
        LIMIT 200
        """
    )
    fun searchFts(ftsQuery: String): Flow<List<AlertLogEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: AlertLogEntity): Long

    @Query("UPDATE alert_logs SET isStarred = :starred WHERE id = :id")
    suspend fun setStarred(id: Long, starred: Boolean)

    @Query("DELETE FROM alert_logs WHERE isStarred = 0 AND timestampMs < :cutoffMs")
    suspend fun purgeOlderThan(cutoffMs: Long): Int

    @Query("DELETE FROM alert_logs WHERE packageName = :pkg AND (:keyword = '' OR LOWER(title || ' ' || body) LIKE '%' || LOWER(:keyword) || '%')")
    suspend fun sweepMatching(pkg: String, keyword: String): Int
}

@Dao
interface MuteRuleDao {
    @Query("SELECT * FROM mute_rules ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<MuteRuleEntity>>

    @Query("SELECT * FROM mute_rules")
    suspend fun getAllSnapshot(): List<MuteRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: MuteRuleEntity)

    @Query("UPDATE mute_rules SET dismissedCount = dismissedCount + 1 WHERE id = :id")
    suspend fun incrementDismissed(id: Long)

    @Query("DELETE FROM mute_rules WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface OwnAccountDao {
    @Query("SELECT * FROM own_accounts ORDER BY bankName ASC")
    fun observeAll(): Flow<List<OwnAccountEntity>>

    @Query("SELECT * FROM own_accounts")
    suspend fun getAllSnapshot(): List<OwnAccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: OwnAccountEntity)

    @Query("DELETE FROM own_accounts WHERE id = :id")
    suspend fun deleteById(id: Long)
}
