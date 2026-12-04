package com.aarush.monospend.parser

import kotlin.math.roundToLong

/**
 * Strips balance, limit, cashback, and minimum-due clauses before extracting
 * the leftmost transaction amount in deterministic integer minor units (paise/cents).
 */
object ClauseSemanticScoper {

    private val NON_TXN_CLAUSE_REGEX = Regex(
        """(?i)(?:avl\.?\s*bal(?:ance)?|available\s+bal(?:ance)?|avail\.?\s*limit|total\s+bal(?:ance)?|closing\s+bal(?:ance)?|bal(?:ance)?\s*[:\-]|min(?:imum)?\s+due|total\s+due|credit\s+limit|cashback\s+up\s*to|win\s+up\s*to|get\s+up\s*to)[^.;\n]*"""
    )

    private val CURRENCY_AMOUNT_REGEX = Regex(
        """(?i)(₹|rs\.?|inr|\$|usd|€|eur|£|gbp)\s*([0-9]{1,3}(?:,[0-9]{2,3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)"""
    )

    private val TRAILING_CURRENCY_REGEX = Regex(
        """(?i)([0-9]{1,3}(?:,[0-9]{2,3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)\s*(inr|rs\.?|usd|eur|gbp)"""
    )

    data class ScopedAmount(
        val amountPaise: Long,
        val currency: String
    )

    fun extractPrimaryAmount(rawBody: String): ScopedAmount? {
        val scrubbed = NON_TXN_CLAUSE_REGEX.replace(rawBody, " ")
        val match = CURRENCY_AMOUNT_REGEX.find(scrubbed)
        if (match != null) {
            val currency = normalizeCurrency(match.groupValues[1])
            val paise = parseToMinorUnits(match.groupValues[2]) ?: return null
            if (paise > 0L) return ScopedAmount(paise, currency)
        }
        val trailing = TRAILING_CURRENCY_REGEX.find(scrubbed)
        if (trailing != null) {
            val paise = parseToMinorUnits(trailing.groupValues[1]) ?: return null
            val currency = normalizeCurrency(trailing.groupValues[2])
            if (paise > 0L) return ScopedAmount(paise, currency)
        }
        return null
    }

    fun parseToMinorUnits(rawNumber: String): Long? {
        val clean = rawNumber.replace(",", "").trim()
        val parts = clean.split(".")
        return when (parts.size) {
            1 -> parts[0].toLongOrNull()?.times(100L)
            2 -> {
                val major = parts[0].toLongOrNull() ?: return null
                val minorStr = parts[1].padEnd(2, '0').take(2)
                val minor = minorStr.toLongOrNull() ?: return null
                major * 100L + minor
            }
            else -> clean.toDoubleOrNull()?.times(100.0)?.roundToLong()
        }
    }

    private fun normalizeCurrency(symbol: String): String = when (symbol.lowercase().trimEnd('.')) {
        "₹", "rs", "inr" -> "INR"
        "$", "usd" -> "USD"
        "€", "eur" -> "EUR"
        "£", "gbp" -> "GBP"
        else -> "INR"
    }
}
