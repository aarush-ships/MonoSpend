package com.aarush.localtally.listener

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.res.Resources
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.aarush.localtally.LocalTallyApp
import com.aarush.localtally.data.AlertLogEntity
import com.aarush.localtally.data.OtpVaultStore
import com.aarush.localtally.parser.NotificationParserEngine
import com.aarush.localtally.parser.ParseOutcome
import com.aarush.localtally.parser.TraiHeaderGate
import com.aarush.localtally.widget.SpendSummaryWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class SpendNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val parser = NotificationParserEngine()

    @Volatile
    private var isConnected = false

    private val systemRedactedMessage: String? by lazy {
        try {
            val id = Resources.getSystem().getIdentifier("redacted_notification_message", "string", "android")
            if (id != 0) Resources.getSystem().getString(id) else null
        } catch (_: Exception) {
            null
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        isConnected = true
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        isConnected = false
        requestRebind(ComponentName(this, SpendNotificationListenerService::class.java))
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        val notification = sbn.notification ?: return
        if (sbn.isOngoing || (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        // Copy immutable primitives immediately; never leak StatusBarNotification across coroutines
        val pkg = sbn.packageName
        val key = sbn.key
        val postTime = sbn.postTime
        val isClearable = sbn.isClearable
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()

        val fullBody = listOf(bigText, text, subText)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString("\n")

        if (title.isBlank() && fullBody.isBlank()) return

        val app = application as? LocalTallyApp ?: return
        val repo = app.repository
        val settings = app.settingsStore.settings.value

        serviceScope.launch {
            try {
            val userRules = repo.getUserMerchantRuleMap()
            val ownLast4s = repo.getOwnAccountLast4s()
            val muteRules = repo.getMuteRulesSnapshot()

            // Check explicit user mute rules first
            val matchedMuteRule = muteRules.firstOrNull { rule ->
                val pkgMatch = rule.packageName == "*" || rule.packageName == pkg
                val kwMatch = rule.keyword.isBlank() ||
                    "$title $fullBody".contains(rule.keyword, ignoreCase = true)
                pkgMatch && kwMatch
            }
            if (matchedMuteRule != null) {
                if (matchedMuteRule.autoDismiss && isConnected && isClearable) {
                    cancelNotification(key)
                }
                repo.incrementMuteHit(matchedMuteRule.id)
                repo.logAlert(
                    AlertLogEntity(
                        packageName = pkg,
                        appLabel = TraiHeaderGate.appLabelForPackage(pkg),
                        title = title,
                        body = fullBody.take(280),
                        classification = "PROMO_MUTED",
                        wasAutoDismissed = matchedMuteRule.autoDismiss,
                        timestampMs = postTime
                    )
                )
                return@launch
            }

            val outcome = parser.parse(
                packageName = pkg,
                title = title,
                body = fullBody,
                timestampMs = postTime,
                systemRedactedString = systemRedactedMessage,
                userMerchantRules = userRules,
                ownAccountLast4s = ownLast4s
            )

            when (outcome) {
                is ParseOutcome.Transaction -> {
                    repo.ingestParsedTransaction(outcome.txn)
                    repo.logAlert(
                        AlertLogEntity(
                            packageName = pkg,
                            appLabel = outcome.txn.bankOrIssuer,
                            title = title,
                            body = fullBody.take(280),
                            classification = "TRANSACTION",
                            timestampMs = postTime
                        )
                    )
                    SpendSummaryWidgetProvider.refreshAll(applicationContext)
                }

                is ParseOutcome.Otp -> {
                    // Strictly in-memory ONLY: never persisted to Room SQLite
                    OtpVaultStore.pushOtp(outcome.otp)
                    if (settings.autoCopyOtp) {
                        OtpClipboardHelper.copyOtpSecurely(
                            applicationContext,
                            outcome.otp.code,
                            outcome.otp.validitySeconds * 1000L
                        )
                    }
                }

                is ParseOutcome.RedactedByOs -> {
                    OtpVaultStore.recordOsRedaction()
                    repo.logAlert(
                        AlertLogEntity(
                            packageName = pkg,
                            appLabel = TraiHeaderGate.appLabelForPackage(pkg),
                            title = title.ifBlank { "Sensitive Alert" },
                            body = "Redacted by Android 15+ system OTP protection",
                            classification = "REDACTED_OS",
                            timestampMs = postTime
                        )
                    )
                }

                is ParseOutcome.Promo -> {
                    val dismissed = settings.autoDismissPromos && isConnected && isClearable
                    if (dismissed) {
                        cancelNotification(key)
                    }
                    repo.logAlert(
                        AlertLogEntity(
                            packageName = pkg,
                            appLabel = TraiHeaderGate.appLabelForPackage(pkg),
                            title = title,
                            body = fullBody.take(280),
                            classification = "PROMO_MUTED",
                            wasAutoDismissed = dismissed,
                            timestampMs = postTime
                        )
                    )
                }

                ParseOutcome.Ignored -> {
                    // Log general non-sensitive notifications to searchable history
                    repo.logAlert(
                        AlertLogEntity(
                            packageName = pkg,
                            appLabel = TraiHeaderGate.appLabelForPackage(pkg),
                            title = title,
                            body = fullBody.take(280),
                            classification = "GENERAL",
                            timestampMs = postTime
                        )
                    )
                }
            }
            } catch (_: Exception) {
                // Guard against mid-flight unbind or SecurityException on cancelNotification
            }
        }
    }

    override fun onDestroy() {
        isConnected = false
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        fun isAccessGranted(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ).orEmpty()
            return enabled.contains(context.packageName)
        }

        fun requestRebindIfPermitted(context: Context) {
            if (isAccessGranted(context)) {
                try {
                    requestRebind(ComponentName(context, SpendNotificationListenerService::class.java))
                } catch (_: Exception) {
                    // Ignore on unsupported form factors
                }
            }
        }
    }
}
