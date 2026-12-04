package com.aarush.monospend.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppearanceMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val appearance: AppearanceMode = AppearanceMode.SYSTEM,
    val monthlyBudgetPaise: Long = 25000_00L, // ₹25,000 default
    val autoDismissPromos: Boolean = true,
    val autoCopyOtp: Boolean = true,
    val disclosureAccepted: Boolean = false,
    val retentionDays: Int = 14
)

class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("monospend_prefs", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings = AppSettings(
        appearance = AppearanceMode.entries.getOrElse(prefs.getInt("appearance", 0)) { AppearanceMode.SYSTEM },
        monthlyBudgetPaise = prefs.getLong("monthly_budget_paise", 25000_00L),
        autoDismissPromos = prefs.getBoolean("auto_dismiss_promos", true),
        autoCopyOtp = prefs.getBoolean("auto_copy_otp", true),
        disclosureAccepted = prefs.getBoolean("disclosure_accepted", false),
        retentionDays = prefs.getInt("retention_days", 14)
    )

    fun setAppearance(mode: AppearanceMode) = update {
        prefs.edit().putInt("appearance", mode.ordinal).apply()
        it.copy(appearance = mode)
    }

    fun setMonthlyBudgetPaise(paise: Long) = update {
        prefs.edit().putLong("monthly_budget_paise", paise.coerceAtLeast(100_00L)).apply()
        it.copy(monthlyBudgetPaise = paise.coerceAtLeast(100_00L))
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
