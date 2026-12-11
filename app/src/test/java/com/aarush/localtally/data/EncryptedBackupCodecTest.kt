package com.aarush.localtally.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EncryptedBackupCodecTest {

    private fun samplePayload() = BackupPayload(
        exportedAtMs = 1_733_300_000_000L,
        transactions = listOf(
            TransactionEntity(
                amountMinor = 24550L,
                currency = "INR",
                kind = "DEBIT",
                paymentMode = "UPI",
                merchantDisplay = "Swiggy",
                merchantRaw = "swiggy@icici",
                category = "Food & Dining",
                bankOrIssuer = "HDFC Bank",
                accountLast4 = "4821",
                utrRef = "433912849102",
                confidence = 95,
                isReviewed = true,
                isExcluded = false,
                sourceCount = 2,
                mergedSources = "HDFC Bank|Google Pay",
                sourcePackage = "com.google.android.apps.nbu.paisa.user",
                timestampMs = 1_733_299_000_000L,
                rawSnippet = "Paid \"₹245.50\" to Swiggy\nRef 433912849102",
                contentHash = "abc123hash"
            )
        ),
        merchantRules = listOf(
            MerchantRuleEntity(matchPattern = "swiggy", displayName = "Swiggy", category = "Food & Dining", updatedAtMs = 100L)
        ),
        muteRules = listOf(
            MuteRuleEntity(packageName = "*", appLabel = "Any App", keyword = "Pre-approved", autoDismiss = true, dismissedCount = 4, createdAtMs = 200L)
        ),
        ownAccounts = listOf(
            OwnAccountEntity(bankName = "HDFC Bank", last4 = "4821")
        )
    )

    @Test
    fun `encrypt and decrypt round trips all tables accurately`() {
        val original = samplePayload()
        val encrypted = EncryptedBackupCodec.encrypt(original, "CorrectHorseBattery99!")
        val restored = EncryptedBackupCodec.decrypt(encrypted, "CorrectHorseBattery99!")

        assertEquals(original.exportedAtMs, restored.exportedAtMs)
        assertEquals(1, restored.transactions.size)
        assertEquals(24550L, restored.transactions[0].amountMinor)
        assertEquals("Swiggy", restored.transactions[0].merchantDisplay)
        assertEquals(original.transactions[0].rawSnippet, restored.transactions[0].rawSnippet)
        assertEquals(1, restored.merchantRules.size)
        assertEquals(1, restored.muteRules.size)
        assertEquals(1, restored.ownAccounts.size)
        assertEquals("4821", restored.ownAccounts[0].last4)
    }

    @Test
    fun `each export generates unique random salt and iv`() {
        val payload = samplePayload()
        val enc1 = EncryptedBackupCodec.encrypt(payload, "StrongPassphrase123")
        val enc2 = EncryptedBackupCodec.encrypt(payload, "StrongPassphrase123")
        assertNotEquals(enc1, enc2)
    }

    @Test
    fun `wrong passphrase throws InvalidBackupPassphraseException`() {
        val encrypted = EncryptedBackupCodec.encrypt(samplePayload(), "StrongPassphrase123")
        assertThrows(InvalidBackupPassphraseException::class.java) {
            EncryptedBackupCodec.decrypt(encrypted, "WrongPassphrase999")
        }
    }

    @Test
    fun `tampered ciphertext fails GCM authentication tag`() {
        val encrypted = EncryptedBackupCodec.encrypt(samplePayload(), "StrongPassphrase123")
        val tampered = encrypted.replaceFirst("\"ciphertext\":\"", "\"ciphertext\":\"AA")
        assertThrows(InvalidBackupPassphraseException::class.java) {
            EncryptedBackupCodec.decrypt(tampered, "StrongPassphrase123")
        }
    }
}
