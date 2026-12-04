package com.aarush.monospend.data

import com.aarush.monospend.parser.ParsedTransaction
import com.aarush.monospend.parser.TransactionKind
import java.security.MessageDigest

/**
 * Triple-signal deduplication engine:
 * 1. Exact 12-digit UPI UTR / Bank Reference match
 * 2. Exact integer paise + direction within +-10 minute window (Bank SMS + UPI push merge -> 2x badge)
 * 3. Opposing DEBIT/CREDIT pair of identical paise within +-10 minutes -> SELF_TRANSFER
 * 4. Content SHA-256 hash uniqueness fallback
 */
object DeduplicationEngine {

    private const val MERGE_WINDOW_MS = 10L * 60L * 1000L // 10 minutes

    sealed class Resolution {
        data class InsertNew(val entity: TransactionEntity) : Resolution()
        data class MergeIntoExisting(val updated: TransactionEntity) : Resolution()
        data class LinkSelfTransfer(val existingUpdated: TransactionEntity, val newEntity: TransactionEntity) : Resolution()
    }

    suspend fun resolve(
        parsed: ParsedTransaction,
        dao: TransactionDao
    ): Resolution {
        // Signal 1: Exact UTR / Reference match
        if (!parsed.utrRef.isNullOrBlank()) {
            val existing = dao.findByUtr(parsed.utrRef)
            if (existing != null) {
                return Resolution.MergeIntoExisting(mergeEntities(existing, parsed))
            }
        }

        // Signal 2 & 3: Same exact paise within +-10 minute window
        val windowStart = parsed.timestampMs - MERGE_WINDOW_MS
        val windowEnd = parsed.timestampMs + MERGE_WINDOW_MS
        val nearby = dao.findRecentByAmount(parsed.amountPaise, windowStart, windowEnd)

        for (candidate in nearby) {
            // Same direction from a different channel (e.g., GPay push + HDFC alert) -> merge into 2x
            if (candidate.kind == parsed.kind.name && candidate.sourcePackage != parsed.sourcePackage) {
                return Resolution.MergeIntoExisting(mergeEntities(candidate, parsed))
            }
            // Opposing DEBIT <-> CREDIT of identical paise within 10 mins -> Self Transfer
            val isOpposingPair =
                (candidate.kind == TransactionKind.DEBIT.name && parsed.kind == TransactionKind.CREDIT) ||
                (candidate.kind == TransactionKind.CREDIT.name && parsed.kind == TransactionKind.DEBIT)
            if (isOpposingPair && candidate.bankOrIssuer != parsed.bankOrIssuer) {
                val updatedCandidate = candidate.copy(
                    kind = TransactionKind.SELF_TRANSFER.name,
                    category = "Transfer",
                    isExcluded = true
                )
                val newEntity = toEntity(parsed).copy(
                    kind = TransactionKind.SELF_TRANSFER.name,
                    category = "Transfer",
                    isExcluded = true
                )
                return Resolution.LinkSelfTransfer(updatedCandidate, newEntity)
            }
        }

        return Resolution.InsertNew(toEntity(parsed))
    }

    private fun mergeEntities(existing: TransactionEntity, incoming: ParsedTransaction): TransactionEntity {
        // Prefer richer merchant name (UPI apps usually have cleaner merchant names than raw bank SMS)
        val betterMerchant = when {
            existing.merchantDisplay == "Unknown Merchant" && incoming.merchantDisplay != "Unknown Merchant" -> incoming.merchantDisplay
            incoming.merchantDisplay.length > existing.merchantDisplay.length && existing.category == "Uncategorized" -> incoming.merchantDisplay
            else -> existing.merchantDisplay
        }
        val betterCategory = if (existing.category == "Uncategorized" && incoming.category != "Uncategorized") {
            incoming.category
        } else {
            existing.category
        }
        val sources = (existing.mergedSources.split("|").filter { it.isNotBlank() } + incoming.bankOrIssuer)
            .distinct()
            .joinToString("|")

        return existing.copy(
            merchantDisplay = betterMerchant,
            category = betterCategory,
            utrRef = existing.utrRef ?: incoming.utrRef,
            accountLast4 = existing.accountLast4 ?: incoming.accountLast4,
            sourceCount = existing.sourceCount + 1,
            mergedSources = sources,
            confidence = maxOf(existing.confidence, incoming.confidence)
        )
    }

    fun toEntity(parsed: ParsedTransaction): TransactionEntity {
        val autoExcluded = parsed.kind in setOf(
            TransactionKind.CARD_BILL,
            TransactionKind.UPCOMING,
            TransactionKind.SELF_TRANSFER
        )
        return TransactionEntity(
            amountPaise = parsed.amountPaise,
            currency = parsed.currency,
            kind = parsed.kind.name,
            paymentMode = parsed.paymentMode.name,
            merchantDisplay = parsed.merchantDisplay,
            merchantRaw = parsed.merchantRaw,
            category = parsed.category,
            bankOrIssuer = parsed.bankOrIssuer,
            accountLast4 = parsed.accountLast4,
            utrRef = parsed.utrRef,
            confidence = parsed.confidence,
            isReviewed = parsed.confidence >= 90,
            isExcluded = autoExcluded,
            sourceCount = 1,
            mergedSources = parsed.bankOrIssuer,
            sourcePackage = parsed.sourcePackage,
            timestampMs = parsed.timestampMs,
            rawSnippet = parsed.rawSnippet,
            contentHash = sha256("${parsed.sourcePackage}|${parsed.amountPaise}|${parsed.timestampMs / 60000}|${parsed.rawSnippet.take(64)}")
        )
    }

    fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
