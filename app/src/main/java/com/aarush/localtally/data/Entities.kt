package com.aarush.localtally.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["timestampMs"]),
        Index(value = ["utrRef"]),
        Index(value = ["contentHash"], unique = true)
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val amountMinor: Long,
    val currency: String = AppCurrency.code,
    val kind: String,             // DEBIT, CREDIT, CARD_BILL, REVERSAL, UPCOMING, SELF_TRANSFER, ATM_WITHDRAWAL
    val paymentMode: String,      // UPI, CARD, NETBANKING, WALLET, ATM, UNKNOWN
    val merchantDisplay: String,
    val merchantRaw: String,
    val category: String,
    val bankOrIssuer: String,
    val accountLast4: String? = null,
    val utrRef: String? = null,
    val confidence: Int = 100,
    val isReviewed: Boolean = false,
    val isExcluded: Boolean = false,
    val sourceCount: Int = 1,     // 2+ when Bank + UPI notifications merged (2x badge)
    val mergedSources: String = "",
    val sourcePackage: String = "manual",
    val timestampMs: Long,
    val rawSnippet: String = "",
    val contentHash: String
)

@Entity(
    tableName = "merchant_rules",
    indices = [Index(value = ["matchPattern"], unique = true)]
)
data class MerchantRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val matchPattern: String,     // normalized lowercase pattern
    val displayName: String,
    val category: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "alert_logs",
    indices = [Index(value = ["timestampMs"]), Index(value = ["packageName"])]
)
data class AlertLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val body: String,             // Never stores raw OTP codes (pre-insert privacy filter)
    val classification: String,   // TRANSACTION, PROMO_MUTED, REDACTED_OS, GENERAL
    val wasAutoDismissed: Boolean = false,
    val isStarred: Boolean = false,
    val timestampMs: Long
)

@Fts4(contentEntity = AlertLogEntity::class)
@Entity(tableName = "alert_logs_fts")
data class AlertLogFts(
    @ColumnInfo(name = "appLabel") val appLabel: String,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "body") val body: String
)

@Entity(
    tableName = "mute_rules",
    indices = [Index(value = ["packageName", "keyword"], unique = true)]
)
data class MuteRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val packageName: String,      // "*" for any app
    val appLabel: String,
    val keyword: String,          // "" for entire app mute
    val autoDismiss: Boolean = true,
    val dismissedCount: Int = 0,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "own_accounts",
    indices = [Index(value = ["last4"], unique = true)]
)
data class OwnAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val bankName: String,
    val last4: String
)
