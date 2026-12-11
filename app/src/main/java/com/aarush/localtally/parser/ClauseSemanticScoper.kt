package com.aarush.localtally.parser

import com.aarush.localtally.data.AppCurrency
import kotlin.math.roundToLong

/**
 * Strips balance, limit, cashback, and minimum-due clauses before extracting
 * the leftmost transaction amount in deterministic integer minor units (hundredths: cents, pence, paise…).
 */
object ClauseSemanticScoper {

    private val NON_TXN_CLAUSE_REGEX = Regex(
        """(?i)(?:avl\.?\s*bal(?:ance)?|available\s+bal(?:ance)?|avail\.?\s*limit|total\s+bal(?:ance)?|closing\s+bal(?:ance)?|bal(?:ance)?\s*[:\-]|min(?:imum)?\s+due|total\s+due|credit\s+limit|cashback\s+up\s*to|win\s+up\s*to|get\s+up\s*to)[^.;\n]*"""
    )

    /** Every currency code LocalTally recognises when written as letters (USD, eur, Rs…). */
    private const val CODES = "inr|usd|eur|gbp|jpy|cny|rmb|cad|aud|nzd|sgd|hkd|chf|sek|nok|dkk|pln|czk|huf|try|rub|ils|aed|sar|egp|zar|ngn|kes|brl|mxn|ars|krw|idr|myr|thb|php|vnd|pkr|bdt|lkr|npr"

    /** Symbol or code before the number: "$12.50", "Rs.245", "EUR 9,99"… */
    val CURRENCY_AMOUNT_REGEX = Regex(
        """(?i)(?<![a-z])(us\$|hk\$|nz\$|s\$|a\$|c\$|r\$|\$|₹|€|£|¥|₩|₽|₺|₦|₱|฿|₫|₪|৳|zł|rs\.?|rp\.?|rm|kr\.?|ksh\.?|chf|$CODES)\s*([0-9]{1,3}(?:\.[0-9]{3})+,[0-9]{1,2}(?![0-9])|[0-9]+,[0-9]{1,2}(?![0-9,])|[0-9]{1,3}(?:,[0-9]{2,3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)"""
    )

    /** Code or symbol after the number: "245.50 INR", "120 kr", "50 €"… */
    private val TRAILING_CURRENCY_REGEX = Regex(
        """(?i)([0-9]{1,3}(?:\.[0-9]{3})+,[0-9]{1,2}(?![0-9])|[0-9]+,[0-9]{1,2}(?![0-9,])|[0-9]{1,3}(?:,[0-9]{2,3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)\s*(€|£|¥|₩|₽|₺|₦|₱|฿|₫|₪|৳|zł|kr\.?|rs\.?|$CODES)(?![a-z])"""
    )

    private val DECIMAL_COMMA_REGEX = Regex("""^[0-9.]*,[0-9]{1,2}$""")

    data class ScopedAmount(
        val amountMinor: Long,
        val currency: String
    )

    fun extractPrimaryAmount(rawBody: String): ScopedAmount? {
        val scrubbed = NON_TXN_CLAUSE_REGEX.replace(rawBody, " ")
        val match = CURRENCY_AMOUNT_REGEX.find(scrubbed)
        if (match != null) {
            val currency = normalizeCurrency(match.groupValues[1])
            val minor = parseToMinorUnits(match.groupValues[2]) ?: return null
            if (minor > 0L) return ScopedAmount(minor, currency)
        }
        val trailing = TRAILING_CURRENCY_REGEX.find(scrubbed)
        if (trailing != null) {
            val minor = parseToMinorUnits(trailing.groupValues[1]) ?: return null
            val currency = normalizeCurrency(trailing.groupValues[2])
            if (minor > 0L) return ScopedAmount(minor, currency)
        }
        return null
    }

    fun parseToMinorUnits(rawNumber: String): Long? {
        val trimmed = rawNumber.trim()
        // "9,99" or "1.234,56" use a decimal comma; "1,234.50" and "1,50,000" use grouping commas.
        val clean = if (DECIMAL_COMMA_REGEX.matches(trimmed)) {
            trimmed.replace(".", "").replace(",", ".")
        } else {
            trimmed.replace(",", "")
        }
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

    /**
     * Maps a symbol or code to an ISO currency. Shared symbols ($, ¥, kr, Rs) follow
     * the user's main currency when it uses that symbol; unknown ones fall back to it.
     */
    private fun normalizeCurrency(symbol: String): String {
        val main = AppCurrency.code
        return when (val s = symbol.lowercase().trimEnd('.')) {
            "$" -> if (main in DOLLAR_CURRENCIES) main else "USD"
            "us$" -> "USD"
            "hk$" -> "HKD"
            "nz$" -> "NZD"
            "s$" -> "SGD"
            "a$" -> "AUD"
            "c$" -> "CAD"
            "r$" -> "BRL"
            "₹" -> "INR"
            "rs" -> if (main in RUPEE_CURRENCIES) main else "INR"
            "€" -> "EUR"
            "£" -> if (main == "EGP") "EGP" else "GBP"
            "¥" -> if (main == "CNY") "CNY" else "JPY"
            "rmb" -> "CNY"
            "₩" -> "KRW"
            "₽" -> "RUB"
            "₺" -> "TRY"
            "₦" -> "NGN"
            "₱" -> "PHP"
            "฿" -> "THB"
            "₫" -> "VND"
            "₪" -> "ILS"
            "৳" -> "BDT"
            "zł" -> "PLN"
            "rp" -> "IDR"
            "rm" -> "MYR"
            "ksh" -> "KES"
            "kr" -> if (main in KRONA_CURRENCIES) main else "SEK"
            else -> s.uppercase().takeIf { AppCurrency.isSupported(it) } ?: main
        }
    }

    private val DOLLAR_CURRENCIES = setOf("USD", "CAD", "AUD", "NZD", "SGD", "HKD", "MXN", "ARS")
    private val RUPEE_CURRENCIES = setOf("INR", "PKR", "LKR", "NPR")
    private val KRONA_CURRENCIES = setOf("SEK", "NOK", "DKK")
}
