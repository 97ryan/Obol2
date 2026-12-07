package app.obol.domain

import app.obol.domain.money.Money
import app.obol.domain.money.MoneyFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.util.Currency
import java.util.Locale

class MoneyTest {

    @Test fun `parses common input styles to cents`() {
        assertEquals(1250L, Money.parseToCents("12.50"))
        assertEquals(1250L, Money.parseToCents("12,50"))
        assertEquals(1200L, Money.parseToCents("12"))
        assertEquals(1200L, Money.parseToCents("12."))
        assertEquals(123450L, Money.parseToCents("1,234.50"))
        assertEquals(123450L, Money.parseToCents("1.234,50"))
        assertEquals(123400L, Money.parseToCents("1,234"))
        assertEquals(50L, Money.parseToCents(".5"))
        assertEquals(999L, Money.parseToCents("  9.99 "))
    }

    @Test fun `rejects junk and negatives`() {
        assertNull(Money.parseToCents(""))
        assertNull(Money.parseToCents("abc"))
        assertNull(Money.parseToCents("-5"))
        assertNull(Money.parseToCents("."))
    }

    @Test fun `decimal conversion is exact`() {
        assertEquals(BigDecimal("14.29"), Money.toDecimal(1429))
        // Banker's rounding: half a cent rounds to the even neighbour.
        assertEquals(0L, Money.toCents(BigDecimal("0.005")))
        assertEquals(2L, Money.toCents(BigDecimal("0.015")))
        assertEquals("1234.50", Money.toPlainString(123450))
    }

    @Test fun `formats with currency fraction digits`() {
        val cad = MoneyFormatter(Currency.getInstance("CAD"), Locale.CANADA)
        assertEquals("$1,234.50", cad.format(123450))
        assertEquals("$2,500", cad.formatCompact(250000))
        assertEquals("$14.29", cad.formatCompact(1429))
        assertEquals("1234.5", cad.formatForInput(123450))

        val jpy = MoneyFormatter(Currency.getInstance("JPY"), Locale.JAPAN)
        assertEquals(0, jpy.fractionDigits)
        assertEquals("1234", jpy.formatForInput(123450)) // half-even
        assertEquals("1235", jpy.formatForInput(123460))
    }

    @Test fun `signed formatting uses a true minus sign`() {
        val usd = MoneyFormatter(Currency.getInstance("USD"), Locale.US)
        assertEquals("+$5.00", usd.formatSigned(500))
        assertEquals("−$5.00", usd.formatSigned(-500))
    }
}
