package com.aarush.localtally.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationParserEngineTest {

    private val engine = NotificationParserEngine()

    @Test
    fun `hdfc upi debit parses amount ignoring avl bal`() {
        val out = engine.parse(
            packageName = "com.google.android.apps.messaging",
            title = "VM-HDFCBK-S",
            body = "Amt Sent Rs.245.50 From HDFC Bank A/C *4821 To swiggy@icici On 04-12-26 Ref 433912849102. Avl Bal Rs.45,890.00",
            timestampMs = 1_700_000_000_000L
        )
        assertTrue(out is ParseOutcome.Transaction)
        val txn = (out as ParseOutcome.Transaction).txn
        assertEquals(24550L, txn.amountMinor)
        assertEquals(TransactionKind.DEBIT, txn.kind)
        assertEquals("4821", txn.accountLast4)
        assertEquals("433912849102", txn.utrRef)
        assertEquals("Food & Dining", txn.category)
    }

    @Test
    fun `promotional dlt header with -P suffix is hard rejected`() {
        val out = engine.parse(
            packageName = "com.google.android.apps.messaging",
            title = "AX-LOANBK-P",
            body = "Congratulations! Pre-approved loan of Rs 5,00,000 credited to your eligibility. Apply now!",
            timestampMs = 1_700_000_000_000L
        )
        assertTrue(out is ParseOutcome.Promo)
    }

    @Test
    fun `otp quoting purchase amount never books spend`() {
        val out = engine.parse(
            packageName = "com.google.android.apps.messaging",
            title = "VM-HDFCBK-S",
            body = "Your OTP is 482910 for transaction of Rs 1,299.00 at Amazon. Do not share with anyone. Valid for 5 min.",
            timestampMs = 1_700_000_000_000L
        )
        assertTrue(out is ParseOutcome.Otp)
        val otp = (out as ParseOutcome.Otp).otp
        assertEquals("482910", otp.code)
        assertEquals(300, otp.validitySeconds)
    }

    @Test
    fun `android 15 redacted notification is explicitly flagged`() {
        val out = engine.parse(
            packageName = "com.google.android.apps.messaging",
            title = "VM-ICICIB-S",
            body = "Sensitive notification content hidden",
            timestampMs = 1_700_000_000_000L
        )
        assertTrue(out is ParseOutcome.RedactedByOs)
    }

    @Test
    fun `credit card bill payment does not double count as regular debit`() {
        val out = engine.parse(
            packageName = "com.dreamplug.androidapp",
            title = "CRED",
            body = "Credit card bill payment of Rs 14,500 towards your HDFC Credit Card XX9012 received.",
            timestampMs = 1_700_000_000_000L
        )
        assertTrue(out is ParseOutcome.Transaction)
        assertEquals(TransactionKind.CARD_BILL, (out as ParseOutcome.Transaction).txn.kind)
    }

    @Test
    fun `upcoming autopay pre-debit notice is classified as UPCOMING`() {
        val out = engine.parse(
            packageName = "com.google.android.apps.messaging",
            title = "VM-AXISBK-S",
            body = "Reminder: Rs 649 will be debited on 06-12-26 for Netflix upcoming auto-pay mandate.",
            timestampMs = 1_700_000_000_000L
        )
        assertTrue(out is ParseOutcome.Transaction)
        assertEquals(TransactionKind.UPCOMING, (out as ParseOutcome.Transaction).txn.kind)
    }

    @Test
    fun `failed upi attempt is ignored`() {
        val out = engine.parse(
            packageName = "com.google.android.apps.nbu.paisa.user",
            title = "Google Pay",
            body = "Payment of ₹320 to Zomato failed due to insufficient funds.",
            timestampMs = 1_700_000_000_000L
        )
        assertTrue(out is ParseOutcome.Ignored)
    }
}
