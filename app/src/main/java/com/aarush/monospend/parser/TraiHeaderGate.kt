package com.aarush.monospend.parser

object TraiHeaderGate {

    enum class SenderClass {
        TRUSTED_BANK_OR_UPI_APP,
        TRUSTED_DLT_TRANSACTIONAL,
        HARD_REJECT_PROMO,
        UNVERIFIED
    }

    val TRUSTED_PAYMENT_PACKAGES = setOf(
        "com.google.android.apps.nbu.paisa.user", // Google Pay
        "com.phonepe.app",                        // PhonePe
        "net.one97.paytm",                        // Paytm
        "com.dreamplug.androidapp",               // CRED
        "in.org.npci.upiapp",                     // BHIM
        "in.amazon.mShop.android.shopping",       // Amazon Pay
        "com.csam.icici.bank.imobile",            // ICICI iMobile
        "com.snapwork.hdfc",                      // HDFC Bank
        "com.sbi.lotusintouch",                   // SBI YONO
        "com.axis.mobile",                        // Axis Mobile
        "com.msf.kbank.mobile",                   // Kotak811
        "com.whatsapp"                            // Bank alerts via WhatsApp (content-gated)
    )

    val SMS_CLIENT_PACKAGES = setOf(
        "com.google.android.apps.messaging",
        "com.samsung.android.messaging",
        "com.android.mms",
        "com.oneplus.mms",
        "com.miui.mms",
        "org.thoughtcrime.securesms"
    )

    // Known TRAI DLT 6-char bank/financial headers
    private val KNOWN_BANK_HEADERS = mapOf(
        "HDFCBK" to "HDFC Bank",
        "HDFCCC" to "HDFC Card",
        "ICICIB" to "ICICI Bank",
        "SBIBNK" to "SBI",
        "SBIINB" to "SBI",
        "SBIUPI" to "SBI UPI",
        "SBICRD" to "SBI Card",
        "AXISBK" to "Axis Bank",
        "KOTAKB" to "Kotak Bank",
        "IDFCFB" to "IDFC FIRST",
        "FEDBNK" to "Federal Bank",
        "INDUSB" to "IndusInd Bank",
        "YESBNK" to "Yes Bank",
        "PNBSMS" to "PNB",
        "BOBTXN" to "Bank of Baroda",
        "CANBNK" to "Canara Bank",
        "UBININ" to "Union Bank",
        "PAYTMB" to "Paytm Payments",
        "AMZPAY" to "Amazon Pay",
        "ONECAR" to "OneCard",
        "SLICEI" to "Slice",
        "AMEXIN" to "Amex",
        "CITIBK" to "Citi",
        "HSBCIN" to "HSBC",
        "SCBANK" to "Standard Chartered"
    )

    // TRAI DLT pattern: [2-char op+circle]-[6-char header]-[optional S|T|G|P]
    private val DLT_REGEX = Regex("""^(?:[A-Z]{2})-([A-Z0-9]{5,6})(?:-([STGP]))?$""", RegexOption.IGNORE_CASE)
    private val BARE_PHONE_REGEX = Regex("""^(?:\+?\d{10,13})$""")

    fun classify(packageName: String, title: String): Pair<SenderClass, String?> {
        if (packageName in TRUSTED_PAYMENT_PACKAGES && packageName != "com.whatsapp") {
            return SenderClass.TRUSTED_BANK_OR_UPI_APP to appLabelForPackage(packageName)
        }

        val cleanedTitle = title.trim().uppercase()
        if (BARE_PHONE_REGEX.matches(cleanedTitle.replace(" ", ""))) {
            return SenderClass.HARD_REJECT_PROMO to null
        }

        val dlt = DLT_REGEX.matchEntire(cleanedTitle)
        if (dlt != null) {
            val header = dlt.groupValues[1].uppercase()
            val suffix = dlt.groupValues[2].uppercase()
            if (suffix == "P") {
                return SenderClass.HARD_REJECT_PROMO to null
            }
            val bankName = KNOWN_BANK_HEADERS[header]
            if (bankName != null) {
                return SenderClass.TRUSTED_DLT_TRANSACTIONAL to bankName
            }
            if (suffix == "T" || suffix == "S") {
                return SenderClass.TRUSTED_DLT_TRANSACTIONAL to header
            }
        }

        // Check partial bank header match in title (e.g. "HDFC Bank", "ICICI Bank Alerts")
        for ((code, name) in KNOWN_BANK_HEADERS) {
            if (cleanedTitle.contains(code) || cleanedTitle.contains(name.uppercase())) {
                return SenderClass.TRUSTED_DLT_TRANSACTIONAL to name
            }
        }

        return SenderClass.UNVERIFIED to null
    }

    fun appLabelForPackage(packageName: String): String = when (packageName) {
        "com.google.android.apps.nbu.paisa.user" -> "Google Pay"
        "com.phonepe.app" -> "PhonePe"
        "net.one97.paytm" -> "Paytm"
        "com.dreamplug.androidapp" -> "CRED"
        "in.org.npci.upiapp" -> "BHIM"
        "in.amazon.mShop.android.shopping" -> "Amazon Pay"
        "com.csam.icici.bank.imobile" -> "ICICI iMobile"
        "com.snapwork.hdfc" -> "HDFC Bank"
        "com.sbi.lotusintouch" -> "SBI YONO"
        "com.axis.mobile" -> "Axis Mobile"
        "com.msf.kbank.mobile" -> "Kotak811"
        else -> packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
    }
}
