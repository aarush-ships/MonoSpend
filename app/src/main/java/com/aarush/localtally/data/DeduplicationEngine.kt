package com.aarush.localtally.data

import com.aarush.localtally.parser.ParsedTransaction
import com.aarush.localtally.parser.TransactionKind
import java.security.MessageDigest

/**
 * Decides whether a parsed notification is new, a duplicate, or half of a self-transfer.
 *
 * Checks, in order:
 * 1. Same UTR / bank reference as a stored transaction -> merge.
 * 2. Same amount and direction from a different app within 10 minutes -> merge (bank SMS + UPI push).
 * 3. Opposite direction, same amount, different bank within 10 minutes -> link as a self-transfer.
 *
 * Anything else is inserted. Exact re-deliveries of the same notification are dropped at insert
 * time: [toEntity] sets a content hash, and the transactions table has a unique index on it with
 * OnConflictStrategy.IGNORE.
 */
object DeduplicationEngine {

    private const val MERGE_WINDOW_MS = 10L * 60L * 1000L

    sealed class Resolution {
        data class InsertNew(val entity: TransactionEntity) : Resolution()
        data class MergeIntoExisting(val updated: TransactionEntity) : Resolution()
        data class LinkSelfTransfer(val existingUpdated: TransactionEntity, val newEntity: TransactionEntity) : Resolution()
    }

    suspend fun resolve(
        parsed: ParsedTransaction,
        dao: TransactionDao
    ): Resolution {
        if (!parsed.utrRef.isNullOrBlank()) {
            val existing = dao.findByUtr(parsed.utrRef)
            if (existing != null) {
                return Resolution.MergeIntoExisting(mergeEntities(existing, parsed))
            }
        }

        val windowStart = parsed.timestampMs - MERGE_WINDOW_MS
        val windowEnd = parsed.timestampMs + MERGE_WINDOW_MS
        val nearby = dao.findRecentByAmount(parsed.amountMinor, windowStart, windowEnd)

        for (candidate in nearby) {
            if (candidate.kind == parsed.kind.name && candidate.sourcePackage != parsed.sourcePackage) {
                return Resolution.MergeIntoExisting(mergeEntities(candidate, parsed))
            }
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
        // UPI apps usually carry a cleaner merchant name than the raw bank SMS.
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
            amountMinor = parsed.amountMinor,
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
            contentHash = sha256("${parsed.sourcePackage}|${parsed.amountMinor}|${parsed.timestampMs / 60000}|${parsed.rawSnippet.take(64)}")
        )
    }

    fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
