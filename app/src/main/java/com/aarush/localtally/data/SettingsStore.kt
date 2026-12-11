package com.aarush.localtally.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppearanceMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val appearance: AppearanceMode = AppearanceMode.SYSTEM,
    val currencyCode: String = AppCurrency.code,
    val monthlyBudgetMinor: Long = AppCurrency.defaultMonthlyBudgetMinor(AppCurrency.code),
    val autoDismissPromos: Boolean = true,
    val autoCopyOtp: Boolean = true,
    val disclosureAccepted: Boolean = false,
    val retentionDays: Int = 14
)

class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("localtally_prefs", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings {
        val currency = prefs.getString("currency_code", null)
            ?.takeIf { AppCurrency.isSupported(it) }
            ?: AppCurrency.deviceDefault()
        AppCurrency.code = currency
        return AppSettings(
        currencyCode = currency,
        appearance = AppearanceMode.entries.getOrElse(prefs.getInt("appearance", 0)) { AppearanceMode.SYSTEM },
        monthlyBudgetMinor = prefs.getLong("monthly_budget_minor", AppCurrency.defaultMonthlyBudgetMinor(currency)),
        autoDismissPromos = prefs.getBoolean("auto_dismiss_promos", true),
        autoCopyOtp = prefs.getBoolean("auto_copy_otp", true),
        disclosureAccepted = prefs.getBoolean("disclosure_accepted", false),
        retentionDays = prefs.getInt("retention_days", 14)
        )
    }

    /** Changes the main currency. A target the user never set follows the new currency's default. */
    fun setCurrency(code: String) = update {
        if (!AppCurrency.isSupported(code)) return@update it
        AppCurrency.code = code
        val edit = prefs.edit().putString("currency_code", code)
        val budget = if (prefs.contains("monthly_budget_minor")) it.monthlyBudgetMinor
        else AppCurrency.defaultMonthlyBudgetMinor(code)
        edit.apply()
        it.copy(currencyCode = code, monthlyBudgetMinor = budget)
    }

    fun setAppearance(mode: AppearanceMode) = update {
        prefs.edit().putInt("appearance", mode.ordinal).apply()
        it.copy(appearance = mode)
    }

    fun setMonthlyBudgetMinor(minor: Long) = update {
        prefs.edit().putLong("monthly_budget_minor", minor.coerceAtLeast(100_00L)).apply()
        it.copy(monthlyBudgetMinor = minor.coerceAtLeast(100_00L))
    }

    fun setAutoDismissPromos(enabled: Boolean) = update {
        prefs.edit().putBoolean("auto_dismiss_promos", enabled).apply()
        it.copy(autoDismissPromos = enabled)
    }

    fun setAutoCopyOtp(enabled: Boolean) = update {
        prefs.edit().putBoolean("auto_copy_otp", enabled).apply()
        it.copy(autoCopyOtp = enabled)
    }

    fun setDisclosureAccepted(accepted: Boolean) = update {
        prefs.edit().putBoolean("disclosure_accepted", accepted).apply()
        it.copy(disclosureAccepted = accepted)
    }

    private inline fun update(transform: (AppSettings) -> AppSettings) {
        _settings.value = transform(_settings.value)
    }
}
