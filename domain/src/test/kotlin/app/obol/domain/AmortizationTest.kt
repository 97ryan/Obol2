package app.obol.domain

import app.obol.domain.budget.Amortization
import app.obol.domain.model.IntervalUnit
import app.obol.domain.model.PeriodicExpense
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

class AmortizationTest {

    private fun periodic(
        total: Long,
        value: String,
        unit: IntervalUnit,
        start: LocalDate = LocalDate.of(2026, 1, 15),
        end: LocalDate? = null,
        last: LocalDate? = null,
    ) = PeriodicExpense(
        name = "x", totalCostCents = total, categoryId = null,
        intervalValue = BigDecimal(value), intervalUnit = unit,
        startDate = start, endDate = end, lastPurchaseDate = last, createdAtMillis = 0,
    )

    @Test fun `supplements example - 50 dollars every 3_5 months is 14_29`() {
        assertEquals(1429L, Amortization.monthlyCostCents(5000, BigDecimal("3.5"), IntervalUnit.MONTHS))
    }

    @Test fun `car service - 120 every 6 months is 20`() {
        assertEquals(2000L, Amortization.monthlyCostCents(12000, BigDecimal("6"), IntervalUnit.MONTHS))
    }

    @Test fun `weeks and days use 30_4375 days per month`() {
        // 2 weeks = 14 / 30.4375 months -> $10 / 0.45996 = $21.74
        assertEquals(2174L, Amortization.monthlyCostCents(1000, BigDecimal("2"), IntervalUnit.WEEKS))
        // 30.4375 days is exactly one month
        assertEquals(1000L, Amortization.monthlyCostCents(1000, BigDecimal("30.4375"), IntervalUnit.DAYS))
        // 90 days for $60 -> 60 / 2.9569 = 20.29
        assertEquals(2029L, Amortization.monthlyCostCents(6000, BigDecimal("90"), IntervalUnit.DAYS))
    }

    @Test fun `years convert to twelve months`() {
        assertEquals(1000L, Amortization.monthlyCostCents(12000, BigDecimal("1"), IntervalUnit.YEARS))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `zero interval is rejected`() {
        Amortization.monthlyCostCents(1000, BigDecimal.ZERO, IntervalUnit.MONTHS)
    }

    @Test fun `applies from start month through end month`() {
        val p = periodic(1000, "1", IntervalUnit.MONTHS, end = LocalDate.of(2026, 3, 2))
        assertFalse(Amortization.appliesTo(p, YearMonth.of(2025, 12)))
        assertTrue(Amortization.appliesTo(p, YearMonth.of(2026, 1)))
        assertTrue(Amortization.appliesTo(p, YearMonth.of(2026, 3)))
        assertFalse(Amortization.appliesTo(p, YearMonth.of(2026, 4)))
    }

    @Test fun `next due date follows last purchase`() {
        val p = periodic(5000, "3.5", IntervalUnit.MONTHS, last = LocalDate.of(2026, 6, 1))
        // 3.5 * 30.4375 = 106.53 -> 107 days
        assertEquals(LocalDate.of(2026, 9, 16), Amortization.nextDueDate(p))
        assertEquals(LocalDate.of(2026, 1, 29), Amortization.nextDueDate(periodic(1, "2", IntervalUnit.WEEKS)))
    }
}
