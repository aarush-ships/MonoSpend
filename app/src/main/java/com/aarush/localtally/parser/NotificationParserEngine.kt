package com.aarush.localtally.parser

/**
 * Deterministic two-tier offline notification parser for Indian & international
 * banking/UPI alerts, OTP extraction, and promotional spam suppression.
 */
class NotificationParserEngine {

    companion object {
        // Android 15+ OS OTP redaction fallback strings (paired with runtime system resource lookup)
        private val REDACTED_PATTERNS = listOf(
            "sensitive notification content hidden",
            "notification content hidden"
        )

        private val OTP_KEYWORD_REGEX = Regex(
            """(?i)\b(?:otp|one[\s-]*time\s*password|verification\s*code|security\s*code|login\s*code|2fa|passcode|auth(?:entication)?\s*code)\b"""
        )
        private val OTP_CODE_REGEX = Regex("""(?<!\d)(\d{4,8})(?!\d)""")
        private val OTP_VALIDITY_MIN_REGEX = Regex("""(?i)valid\s*(?:for|till)?\s*(\d{1,2})\s*min""")

        private val PROMO_VETO_REGEX = Regex(
            """(?i)\b(?:pre[\s-]*approved|loan\s+offer|instant\s+loan|apply\s+now|win\s+up\s*to|flat\s+\d+%\s*off|use\s+code|coupon|exclusive\s+offer|hurry|limited\s+period|congratulations|jackpot|spin\s+and\s+win|get\s+cashback|shop\s+now|sale\s+is\s+live|upgrade\s+now)\b"""
        )

        private val FAILED_VETO_REGEX = Regex(
            """(?i)\b(?:failed|declined|unsuccessful|could\s+not\s+be\s+processed|rejected|insufficient\s+funds|expired\s+request|collect\s+request)\b"""
        )

        private val UPCOMING_REGEX = Regex(
            """(?i)\b(?:will\s+be\s+debited|scheduled\s+for|upcoming\s+auto[\s-]*pay|due\s+on|e[\s-]*mandate\s+execution|reminder\s*:\s*emi)\b"""
        )

        private val CARD_BILL_REGEX = Regex(
            """(?i)\b(?:credit\s+card\s+bill|card\s+payment\s+received|bill\s+payment\s+for\s+.*card|towards\s+your\s+.*credit\s+card)\b"""
        )

        private val REVERSAL_REGEX = Regex(
            """(?i)\b(?:reversed|reversal|refund(?:ed)?|credited\s+back|chargeback)\b"""
        )

        private val ATM_REGEX = Regex("""(?i)\b(?:atm\s+withdrawal|cash\s+withdrawn|withdrawn\s+at\s+atm)\b""")

        private val DEBIT_REGEX = Regex(
            """(?i)\b(?:debited|spent|paid|sent|deducted|charged|withdrawn|purchase\s+of|txn\s+of|transferred\s+to|payment\s+of)\b"""
        )

        private val CREDIT_REGEX = Regex(
            """(?i)\b(?:credited|received|deposited|added\s+to\s+your)\b"""
        )

        private val UTR_REGEX = Regex(
            """(?i)(?:utr|ref(?:erence)?(?:\s*no\.?|\s*id)?|upi\s*ref|rrn)\s*[:#\-]?\s*([A-Z0-9]{10,18})"""
        )

        private val ACCOUNT_LAST4_REGEX = Regex(
            """(?i)(?:a/c|acct|account|card|ending\s+in|xx+|x{2,})\s*[:\-]?\s*[x*]*(\d{4})\b"""
        )

        private val MERCHANT_EXTRACT_REGEXES = listOf(
            Regex("""(?i)(?:paid\s+to|sent\s+to|transferred\s+to|towards|trf\s+to)\s+([A-Za-z0-9@._&\-\s]{2,36}?)(?:\s+(?:on|via|ref|utr|from|using|avl|bal|\.|,|;|$))"""),
            Regex("""(?i)\bat\s+([A-Za-z0-9@._&\-\s]{2,36}?)(?:\s+(?:on|via|ref|utr|using|avl|bal|\.|,|;|$))"""),
            Regex("""(?i)info\s*:\s*(?:upi/)?([A-Za-z0-9@._&\-\s]{2,36}?)(?:/|\s+avl|\s+bal|\.|$)"""),
            Regex("""(?i)vpa\s+([A-Za-z0-9._-]+@[A-Za-z0-9.-]+)"""),
            Regex("""(?i)to\s+([A-Za-z0-9._-]+@[A-Za-z0-9.-]+)""")
        )
    }

    fun parse(
        packageName: String,
        title: String,
        body: String,
        timestampMs: Long,
        systemRedactedString: String? = null,
        userMerchantRules: Map<String, Pair<String, String>> = emptyMap(),
        ownAccountLast4s: Set<String> = emptySet(),
        customMuteKeywords: List<String> = emptyList()
    ): ParseOutcome {
        val combined = "$title\n$body".trim()
        if (combined.isBlank()) return ParseOutcome.Ignored

        // Gate 0: Android 15+ OS OTP Redaction Detection
        val lowerCombined = combined.lowercase()
        val isRedacted = (systemRedactedString != null && lowerCombined.contains(systemRedactedString.lowercase())) ||
            REDACTED_PATTERNS.any { lowerCombined.contains(it) }
        if (isRedacted) {
            return ParseOutcome.RedactedByOs(packageName, title, timestampMs)
        }

        // Gate 1: User-configured custom mute keywords
        for (kw in customMuteKeywords) {
            if (kw.isNotBlank() && lowerCombined.contains(kw.lowercase())) {
                return ParseOutcome.Promo("Matched mute rule: $kw", packageName, title)
            }
        }

        // Gate 2: TRAI DLT Header / Trusted App Classification
        val (senderClass, bankLabel) = TraiHeaderGate.classify(packageName, title)
        if (senderClass == TraiHeaderGate.SenderClass.HARD_REJECT_PROMO) {
            return ParseOutcome.Promo("Promotional DLT (-P) or unknown sender", packageName, title)
        }

        // Gate 3: OTP Extraction (strictly before financial booking so purchase-amount OTPs never book spend)
        if (OTP_KEYWORD_REGEX.containsMatchIn(combined) && !DEBIT_REGEX.containsMatchIn(lowerCombined)) {
            val code = extractOtpCode(body.ifBlank { title })
            if (code != null) {
                val validityMin = OTP_VALIDITY_MIN_REGEX.find(combined)?.groupValues?.get(1)?.toIntOrNull()
                val validitySec = ((validityMin ?: 2).coerceIn(1, 15)) * 60
                return ParseOutcome.Otp(
                    OtpPayload(
                        code = code,
                        issuer = bankLabel ?: title.ifBlank { TraiHeaderGate.appLabelForPackage(packageName) },
                        sourcePackage = packageName,
                        receivedAtMs = timestampMs,
                        validitySeconds = validitySec
                    )
                )
            }
        }
        // Even if an OTP message mentions "for transaction of Rs 1,200", veto it from spend booking
        if (OTP_KEYWORD_REGEX.containsMatchIn(combined) && lowerCombined.contains("do not share")) {
            val code = extractOtpCode(body.ifBlank { title })
            if (code != null) {
                return ParseOutcome.Otp(
                    OtpPayload(
                        code = code,
                        issuer = bankLabel ?: title.ifBlank { TraiHeaderGate.appLabelForPackage(packageName) },
                        sourcePackage = packageName,
                        receivedAtMs = timestampMs
                    )
                )
            }
            return ParseOutcome.Ignored
        }

        // Gate 4: Promo & Failed-Transaction Veto
        if (PROMO_VETO_REGEX.containsMatchIn(combined)) {
            return ParseOutcome.Promo("Promotional/offer alert", packageName, title)
        }
        if (FAILED_VETO_REGEX.containsMatchIn(combined)) {
            return ParseOutcome.Ignored
        }

        // Gate 5: Clause-Scoped Primary Amount Extraction (blocks Avl Bal hijacks)
        val scopedAmount = ClauseSemanticScoper.extractPrimaryAmount(combined) ?: return ParseOutcome.Ignored

        // Gate 6: Mutually Exclusive Transaction Kind Classification
        val kind = when {
            UPCOMING_REGEX.containsMatchIn(combined) -> TransactionKind.UPCOMING
            CARD_BILL_REGEX.containsMatchIn(combined) -> TransactionKind.CARD_BILL
            REVERSAL_REGEX.containsMatchIn(combined) -> TransactionKind.REVERSAL
            ATM_REGEX.containsMatchIn(combined) -> TransactionKind.ATM_WITHDRAWAL
            DEBIT_REGEX.containsMatchIn(combined) -> TransactionKind.DEBIT
            CREDIT_REGEX.containsMatchIn(combined) -> TransactionKind.CREDIT
            else -> return ParseOutcome.Ignored
        }

        val paymentMode = detectPaymentMode(packageName, combined, kind)
        val accountLast4 = ACCOUNT_LAST4_REGEX.find(combined)?.groupValues?.get(1)
        val utrRef = UTR_REGEX.find(combined)?.groupValues?.get(1)
        val rawMerchant = extractMerchant(title, body, packageName)
        val (merchantDisplay, category) = MerchantNormalizer.normalize(rawMerchant, userMerchantRules)

        // Check self-transfer hint if merchant mentions user's own account suffix
        val finalKind = if (
            kind == TransactionKind.DEBIT &&
            ownAccountLast4s.any { it.length == 4 && rawMerchant.contains(it) }
        ) {
            TransactionKind.SELF_TRANSFER
        } else {
            kind
        }

        // Confidence scoring (mirrors SMSLedger / PennyWise review-queue bands)
        var confidence = 55
        if (senderClass == TraiHeaderGate.SenderClass.TRUSTED_BANK_OR_UPI_APP ||
            senderClass == TraiHeaderGate.SenderClass.TRUSTED_DLT_TRANSACTIONAL
        ) confidence += 25
        if (utrRef != null) confidence += 10
        if (accountLast4 != null) confidence += 5
        if (rawMerchant.isNotBlank() && merchantDisplay != "Unknown Merchant") confidence += 5
        confidence = confidence.coerceIn(0, 100)

        return ParseOutcome.Transaction(
            ParsedTransaction(
                amountMinor = scopedAmount.amountMinor,
                currency = scopedAmount.currency,
                kind = finalKind,
                paymentMode = paymentMode,
                merchantDisplay = merchantDisplay,
                merchantRaw = rawMerchant.ifBlank { title },
                category = if (finalKind == TransactionKind.SELF_TRANSFER) "Transfer" else category,
                bankOrIssuer = bankLabel ?: TraiHeaderGate.appLabelForPackage(packageName),
                accountLast4 = accountLast4,
                utrRef = utrRef,
                confidence = confidence,
                sourcePackage = packageName,
                sourceTitle = title,
                timestampMs = timestampMs,
                rawSnippet = body.take(220)
            )
        )
    }

    private fun extractOtpCode(text: String): String? {
        // Avoid matching 4-digit years or card endings after XX
        val sanitized = text.replace(Regex("""(?i)(?:xx+|x{2,}|\*{2,})\d{4}"""), " ")
            .replace(ClauseSemanticScoper.CURRENCY_AMOUNT_REGEX, " ")
        return OTP_CODE_REGEX.findAll(sanitized)
            .map { it.groupValues[1] }
            .firstOrNull { candidate ->
                candidate.length in 4..8 && candidate !in setOf("2024", "2025", "2026", "2027")
            }
    }

    private fun detectPaymentMode(pkg: String, text: String, kind: TransactionKind): PaymentMode {
        val lower = text.lowercase()
        return when {
            kind == TransactionKind.ATM_WITHDRAWAL -> PaymentMode.ATM
            lower.contains("upi") || pkg in setOf(
                "com.google.android.apps.nbu.paisa.user",
                "com.phonepe.app",
                "net.one97.paytm",
                "in.org.npci.upiapp"
            ) -> PaymentMode.UPI
            lower.contains("credit card") || lower.contains("debit card") || lower.contains("card ending") -> PaymentMode.CARD
            lower.contains("imps") || lower.contains("neft") || lower.contains("rtgs") -> PaymentMode.NETBANKING
            lower.contains("wallet") || lower.contains("amazon pay") -> PaymentMode.WALLET
            else -> PaymentMode.UNKNOWN
        }
    }

    private fun extractMerchant(title: String, body: String, pkg: String): String {
        for (regex in MERCHANT_EXTRACT_REGEXES) {
            val m = regex.find(body)?.groupValues?.get(1)?.trim()
            if (!m.isNullOrBlank() && m.length >= 2) return m
        }
        // GPay / PhonePe often put merchant name in notification title ("Paid ₹240 to Swiggy")
        for (regex in MERCHANT_EXTRACT_REGEXES) {
            val m = regex.find(title)?.groupValues?.get(1)?.trim()
            if (!m.isNullOrBlank() && m.length >= 2) return m
        }
        return if (pkg in TraiHeaderGate.TRUSTED_PAYMENT_PACKAGES && title.length in 2..32) title else ""
    }
}
