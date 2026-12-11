package com.aarush.localtally.parser

import com.aarush.localtally.data.AppCurrency

enum class TransactionKind {
    DEBIT,
    CREDIT,
    CARD_BILL,
    REVERSAL,
    UPCOMING,
    SELF_TRANSFER,
    ATM_WITHDRAWAL
}

enum class PaymentMode {
    UPI,
    CARD,
    NETBANKING,
    WALLET,
    ATM,
    UNKNOWN
}

enum class ConfidenceBand {
    AUTO_CONFIRMED, // >= 90
    NEEDS_REVIEW,   // 60..89
    LOW             // < 60
}

data class ParsedTransaction(
    val amountMinor: Long,
    val currency: String = AppCurrency.code,
    val kind: TransactionKind,
    val paymentMode: PaymentMode,
    val merchantDisplay: String,
    val merchantRaw: String,
    val category: String,
    val bankOrIssuer: String,
    val accountLast4: String?,
    val utrRef: String?,
    val confidence: Int,
    val sourcePackage: String,
    val sourceTitle: String,
    val timestampMs: Long,
    val rawSnippet: String
) {
    val confidenceBand: ConfidenceBand
        get() = when {
            confidence >= 90 -> ConfidenceBand.AUTO_CONFIRMED
            confidence >= 60 -> ConfidenceBand.NEEDS_REVIEW
            else -> ConfidenceBand.LOW
        }
}

data class OtpPayload(
    val code: String,
    val issuer: String,
    val sourcePackage: String,
    val receivedAtMs: Long,
    val validitySeconds: Int = 120
) {
    val expiresAtMs: Long get() = receivedAtMs + (validitySeconds * 1000L)
}

sealed class ParseOutcome {
    data class Transaction(val txn: ParsedTransaction) : ParseOutcome()
    data class Otp(val otp: OtpPayload) : ParseOutcome()
    data class RedactedByOs(val sourcePackage: String, val sourceTitle: String, val timestampMs: Long) : ParseOutcome()
    data class Promo(val reason: String, val sourcePackage: String, val sourceTitle: String) : ParseOutcome()
    data object Ignored : ParseOutcome()
}
