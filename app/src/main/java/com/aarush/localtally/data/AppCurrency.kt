package com.aarush.localtally.data

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/** One currency the user can pick as their main currency. */
data class CurrencyOption(val code: String, val name: String) {
    val symbol: String get() = AppCurrency.symbolFor(code)
}

/**
 * The user's main currency, shared by the parser, the UI and the widget.
 *
 * Amounts are always stored as hundredths of the major unit (cents, pence, paise…),
 * so switching currency never rewrites stored data.
 */
object AppCurrency {

    /** Current main currency (ISO 4217 code). Updated by [SettingsStore]. */
    @Volatile
    var code: String = deviceDefault()

    val SUPPORTED: List<CurrencyOption> = listOf(
        CurrencyOption("USD", "US Dollar"),
        CurrencyOption("EUR", "Euro"),
        CurrencyOption("GBP", "British Pound"),
        CurrencyOption("INR", "Indian Rupee"),
        CurrencyOption("JPY", "Japanese Yen"),
        CurrencyOption("CNY", "Chinese Yuan"),
        CurrencyOption("CAD", "Canadian Dollar"),
        CurrencyOption("AUD", "Australian Dollar"),
        CurrencyOption("NZD", "New Zealand Dollar"),
        CurrencyOption("SGD", "Singapore Dollar"),
        CurrencyOption("HKD", "Hong Kong Dollar"),
        CurrencyOption("CHF", "Swiss Franc"),
        CurrencyOption("SEK", "Swedish Krona"),
        CurrencyOption("NOK", "Norwegian Krone"),
        CurrencyOption("DKK", "Danish Krone"),
        CurrencyOption("PLN", "Polish Złoty"),
        CurrencyOption("CZK", "Czech Koruna"),
        CurrencyOption("HUF", "Hungarian Forint"),
        CurrencyOption("TRY", "Turkish Lira"),
        CurrencyOption("RUB", "Russian Ruble"),
        CurrencyOption("ILS", "Israeli Shekel"),
        CurrencyOption("AED", "UAE Dirham"),
        CurrencyOption("SAR", "Saudi Riyal"),
        CurrencyOption("EGP", "Egyptian Pound"),
        CurrencyOption("ZAR", "South African Rand"),
        CurrencyOption("NGN", "Nigerian Naira"),
        CurrencyOption("KES", "Kenyan Shilling"),
        CurrencyOption("BRL", "Brazilian Real"),
        CurrencyOption("MXN", "Mexican Peso"),
        CurrencyOption("ARS", "Argentine Peso"),
        CurrencyOption("KRW", "South Korean Won"),
        CurrencyOption("IDR", "Indonesian Rupiah"),
        CurrencyOption("MYR", "Malaysian Ringgit"),
        CurrencyOption("THB", "Thai Baht"),
        CurrencyOption("PHP", "Philippine Peso"),
        CurrencyOption("VND", "Vietnamese Dong"),
        CurrencyOption("PKR", "Pakistani Rupee"),
        CurrencyOption("BDT", "Bangladeshi Taka"),
        CurrencyOption("LKR", "Sri Lankan Rupee"),
        CurrencyOption("NPR", "Nepalese Rupee")
    )

    private val SUPPORTED_CODES = SUPPORTED.map { it.code }.toSet()

    /** The currency of the phone's region, if LocalTally supports it; otherwise USD. */
    fun deviceDefault(): String = try {
        val c = Currency.getInstance(Locale.getDefault()).currencyCode
        if (c in SUPPORTED_CODES) c else "USD"
    } catch (_: Exception) {
        "USD"
    }

    fun isSupported(code: String): Boolean = code in SUPPORTED_CODES

    fun symbolFor(code: String): String = try {
        Currency.getInstance(code).getSymbol(Locale.getDefault())
    } catch (_: Exception) {
        code
    }

    /** Sensible starting monthly target in the given currency, in hundredths. */
    fun defaultMonthlyBudgetMinor(code: String): Long = when (code) {
        "INR", "PKR", "LKR", "NPR", "BDT", "RUB", "PHP", "THB", "KES", "EGP", "TRY", "CZK", "ARS" -> 25_000_00L
        "JPY", "HUF", "NGN" -> 200_000_00L
        "KRW" -> 2_000_000_00L
        "IDR", "VND" -> 10_000_000_00L
        "SEK", "NOK", "DKK", "MXN", "ZAR", "CNY", "HKD", "MYR", "BRL", "PLN", "ILS", "AED", "SAR" -> 10_000_00L
        else -> 2_000_00L
    }

    /**
     * Formats hundredths of [currency] for display, in the phone's number style.
     * Currencies without minor units (JPY, KRW…) never show decimals.
     */
    fun format(minor: Long, currency: String = code, showDecimals: Boolean = false): String {
        val cur = try {
            Currency.getInstance(currency)
        } catch (_: Exception) {
            Currency.getInstance("USD")
        }
        val maxDigits = cur.defaultFractionDigits.coerceIn(0, 2)
        val fmt = NumberFormat.getCurrencyInstance(Locale.getDefault()).apply {
            this.currency = cur
            val hasFraction = minor % 100L != 0L
            maximumFractionDigits = if (showDecimals || hasFraction) maxDigits else 0
            minimumFractionDigits = if (showDecimals) maxDigits else 0
        }
        return fmt.format(minor / 100.0)
    }
}
