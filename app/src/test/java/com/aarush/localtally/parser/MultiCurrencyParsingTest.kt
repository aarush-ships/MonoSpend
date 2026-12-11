package com.aarush.localtally.parser

import com.aarush.localtally.data.AppCurrency
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiCurrencyParsingTest {

    private val original = AppCurrency.code

    @After
    fun restore() {
        AppCurrency.code = original
    }

    private fun amount(text: String) = ClauseSemanticScoper.extractPrimaryAmount(text)!!

    @Test
    fun `dollar purchase reads cents and USD`() {
        AppCurrency.code = "USD"
        val a = amount("You spent \$12.50 at Starbucks with card ending 4821. Available balance \$1,203.77")
        assertEquals(1250L, a.amountMinor)
        assertEquals("USD", a.currency)
    }

    @Test
    fun `dollar sign follows a dollar main currency`() {
        AppCurrency.code = "CAD"
        assertEquals("CAD", amount("Purchase of \$40.00 approved").currency)
    }

    @Test
    fun `euro with decimal comma after the amount`() {
        AppCurrency.code = "EUR"
        val a = amount("Kartenzahlung 9,99 € bei REWE")
        assertEquals(999L, a.amountMinor)
        assertEquals("EUR", a.currency)
    }

    @Test
    fun `european grouping with dot thousands`() {
        val a = amount("Payment EUR 1.234,56 to Lufthansa")
        assertEquals(123456L, a.amountMinor)
        assertEquals("EUR", a.currency)
    }

    @Test
    fun `pound and yen symbols`() {
        AppCurrency.code = "GBP"
        assertEquals("GBP", amount("You paid £7.20 to Tesco").currency)
        assertEquals("JPY", amount("¥1,500 charged at Lawson").currency)
    }

    @Test
    fun `indian lakh grouping still works`() {
        val a = amount("Rs 1,50,000 debited from A/c XX1234")
        assertEquals(15000000L, a.amountMinor)
        assertEquals("INR", a.currency)
    }

    @Test
    fun `krona follows main currency`() {
        AppCurrency.code = "NOK"
        val a = amount("Kjøp 120 kr hos Rema 1000")
        assertEquals(12000L, a.amountMinor)
        assertEquals("NOK", a.currency)
    }

    @Test
    fun `currency code inside a word is not matched`() {
        AppCurrency.code = "USD"
        // "years" contains "ars" but must not be read as Argentine pesos
        val a = amount("For 2 years 15 USD charged")
        assertEquals("USD", a.currency)
        assertEquals(1500L, a.amountMinor)
    }

    @Test
    fun `formatting respects zero-decimal currencies`() {
        val s = AppCurrency.format(150_000L, "JPY", showDecimals = true)
        assertTrue(s, !Regex("""[.,]\d{2}$""").containsMatchIn(s))
    }
}
