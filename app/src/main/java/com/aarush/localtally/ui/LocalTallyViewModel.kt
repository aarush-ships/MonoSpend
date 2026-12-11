package com.aarush.localtally.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aarush.localtally.LocalTallyApp
import com.aarush.localtally.data.AlertLogEntity
import com.aarush.localtally.data.AppSettings
import com.aarush.localtally.data.AppearanceMode
import com.aarush.localtally.data.MuteRuleEntity
import com.aarush.localtally.data.OtpVaultStore
import com.aarush.localtally.data.InvalidBackupPassphraseException
import com.aarush.localtally.data.OwnAccountEntity
import com.aarush.localtally.data.RestoreSummary
import com.aarush.localtally.data.TransactionEntity
import com.aarush.localtally.listener.OtpClipboardHelper
import com.aarush.localtally.listener.SpendNotificationListenerService
import com.aarush.localtally.parser.OtpPayload
import com.aarush.localtally.widget.SpendSummaryWidgetProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class LocalTallyViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as LocalTallyApp
    private val repo = app.repository
    private val settingsStore = app.settingsStore

    val settings: StateFlow<AppSettings> = settingsStore.settings
    val transactions: StateFlow<List<TransactionEntity>> = repo.observeTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val unreviewed: StateFlow<List<TransactionEntity>> = repo.observeUnreviewed()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val muteRules: StateFlow<List<MuteRuleEntity>> = repo.observeMuteRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val ownAccounts: StateFlow<List<OwnAccountEntity>> = repo.observeOwnAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeOtps: StateFlow<List<OtpPayload>> = OtpVaultStore.activeOtps
    val osRedactedCount: StateFlow<Int> = OtpVaultStore.redactedCount

    private val _alertQuery = MutableStateFlow("")
    val alertQuery: StateFlow<String> = _alertQuery.asStateFlow()

    val alerts: StateFlow<List<AlertLogEntity>> = _alertQuery
        .flatMapLatest { q -> repo.searchAlerts(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _nowMs = MutableStateFlow(System.currentTimeMillis())
    val nowMs: StateFlow<Long> = _nowMs.asStateFlow()

    private val _listenerGranted = MutableStateFlow(SpendNotificationListenerService.isAccessGranted(application))
    val listenerGranted: StateFlow<Boolean> = _listenerGranted.asStateFlow()

    init {
        // 1-second ticker for smooth OTP radial countdown & automatic expiry eviction
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                _nowMs.value = now
                OtpVaultStore.pruneExpired(now)
                delay(1000L)
            }
        }
    }

    fun refreshListenerStatus() {
        val granted = SpendNotificationListenerService.isAccessGranted(app)
        _listenerGranted.value = granted
        if (granted) {
            SpendNotificationListenerService.requestRebindIfPermitted(app)
        }
    }

    fun setAlertSearchQuery(query: String) {
        _alertQuery.value = query
    }

    fun copyOtp(otp: OtpPayload) {
        val remaining = (otp.expiresAtMs - System.currentTimeMillis()).coerceAtLeast(15_000L)
        OtpClipboardHelper.copyOtpSecurely(app, otp.code, remaining)
    }

    fun confirmTransaction(txn: TransactionEntity) = viewModelScope.launch {
        repo.updateTransaction(txn.copy(isReviewed = true))
    }

    fun toggleExcludeTransaction(txn: TransactionEntity) = viewModelScope.launch {
        repo.updateTransaction(txn.copy(isExcluded = !txn.isExcluded, isReviewed = true))
        SpendSummaryWidgetProvider.refreshAll(app)
    }

    fun updateTransactionDetails(
        txn: TransactionEntity,
        newMerchant: String,
        newCategory: String,
        applyRuleToAll: Boolean
    ) = viewModelScope.launch {
        repo.updateTransaction(
            txn.copy(
                merchantDisplay = newMerchant.trim().ifBlank { txn.merchantDisplay },
                category = newCategory,
                isReviewed = true
            )
        )
        if (applyRuleToAll) {
            repo.saveMerchantRuleAndApply(txn.merchantRaw.ifBlank { txn.merchantDisplay }, newMerchant, newCategory)
        }
        SpendSummaryWidgetProvider.refreshAll(app)
    }

    fun markAllReviewed() = viewModelScope.launch {
        repo.markAllReviewed()
    }

    fun addManualTransaction(amountMinor: Long, merchant: String, category: String, kind: String, mode: String) =
        viewModelScope.launch {
            repo.addManualTransaction(amountMinor, merchant, category, kind, mode)
            SpendSummaryWidgetProvider.refreshAll(app)
        }

    fun deleteTransaction(id: Long) = viewModelScope.launch {
        repo.deleteTransaction(id)
        SpendSummaryWidgetProvider.refreshAll(app)
    }

    fun addMuteRule(packageName: String, appLabel: String, keyword: String) = viewModelScope.launch {
        repo.addMuteRuleAndSweep(packageName, appLabel, keyword)
    }

    fun deleteMuteRule(id: Long) = viewModelScope.launch {
        repo.deleteMuteRule(id)
    }

    fun toggleStarAlert(alert: AlertLogEntity) = viewModelScope.launch {
        repo.toggleStarAlert(alert.id, !alert.isStarred)
    }

    fun addOwnAccount(bankName: String, last4: String) = viewModelScope.launch {
        repo.addOwnAccount(bankName, last4)
    }

    fun removeOwnAccount(id: Long) = viewModelScope.launch {
        repo.removeOwnAccount(id)
    }

    fun setAppearance(mode: AppearanceMode) = settingsStore.setAppearance(mode)
    fun setCurrency(code: String) = settingsStore.setCurrency(code)
    fun setMonthlyBudgetMinor(minor: Long) = settingsStore.setMonthlyBudgetMinor(minor)
    fun setAutoDismissPromos(enabled: Boolean) = settingsStore.setAutoDismissPromos(enabled)
    fun setAutoCopyOtp(enabled: Boolean) = settingsStore.setAutoCopyOtp(enabled)
    fun acceptDisclosure() = settingsStore.setDisclosureAccepted(true)

    fun exportCsv(onReady: (String) -> Unit) = viewModelScope.launch {
        onReady(repo.exportCsv())
    }

    fun exportEncryptedBackup(
        passphrase: String,
        onReady: (String) -> Unit,
        onError: (String) -> Unit
    ) = viewModelScope.launch {
        try {
            val encrypted = repo.exportEncryptedBackup(passphrase)
            onReady(encrypted)
        } catch (e: Exception) {
            onError(e.message ?: "Failed to encrypt backup.")
        }
    }

    fun importEncryptedBackup(
        encryptedEnvelope: String,
        passphrase: String,
        onSuccess: (RestoreSummary) -> Unit,
        onError: (String) -> Unit
    ) = viewModelScope.launch {
        try {
            val summary = repo.importEncryptedBackup(encryptedEnvelope, passphrase)
            SpendSummaryWidgetProvider.refreshAll(app)
            onSuccess(summary)
        } catch (e: InvalidBackupPassphraseException) {
            onError(e.message ?: "Wrong passphrase or corrupted backup.")
        } catch (e: Exception) {
            onError(e.message ?: "Failed to restore backup.")
        }
    }
}
