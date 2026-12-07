package app.obol.domain

import app.obol.domain.budget.BudgetCalculator
import app.obol.domain.budget.Pace
import app.obol.domain.model.IntervalUnit
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

class BudgetCalculatorTest {

    private val june = YearMonth.of(2026, 6) // 30 days

    private fun tx(
        cents: Long,
        day: Int,
        type: TransactionType = TransactionType.EXPENSE,
        category: Long? = null,
        periodic: Long? = null,
        month: YearMonth = june,
    ) = Transaction(
        amountCents = cents, type = type, categoryId = category, note = "",
        date = month.atDay(day), createdAtMillis = 0, periodicExpenseId = periodic,
    )

    private val supplements = PeriodicExpense(
        id = 7, name = "Supplements", totalCostCents = 5000, categoryId = 3,
        intervalValue = BigDecimal("3.5"), intervalUnit = IntervalUnit.MONTHS,
        startDate = LocalDate.of(2026, 1, 1), createdAtMillis = 0,
    )

    @Test fun `amortized costs count, logged lump sums do not double count`() {
        val s = BudgetCalculator.summarize(
            month = june,
            capCents = 250000,
            transactions = listOf(
                tx(10000, 2),
                tx(5000, 3, periodic = 7), // the real $50 supplement order
                tx(300000, 1, TransactionType.INCOME),
                tx(99999, 1, month = YearMonth.of(2026, 5)), // other month, ignored
            ),
            periodicExpenses = listOf(supplements),
            today = LocalDate.of(2026, 6, 15),
        )
        assertEquals(10000L, s.oneOffSpentCents)
        assertEquals(1429L, s.amortizedCents)
        assertEquals(11429L, s.totalSpentCents)
        assertEquals(238571L, s.remainingCents)
        assertEquals(5000L, s.amortizedPurchasesCents)
        assertEquals(300000L, s.incomeCents)
        assertEquals(16, s.daysRemaining)
    }

    @Test fun `pace bands`() {
        val today = LocalDate.of(2026, 6, 15) // halfway
        fun pace(spent: Long) = BudgetCalculator.summarize(
            june, 300000, listOf(tx(spent, 1)), emptyList(), today,
        ).pace
        assertEquals(Pace.UNDER, pace(50000))
        assertEquals(Pace.ON_TRACK, pace(150000))
        assertEquals(Pace.OVER, pace(200000))
        assertEquals(Pace.EXCEEDED, pace(300001))
        assertEquals(
            Pace.NO_BUDGET,
            BudgetCalculator.summarize(june, 0, emptyList(), emptyList(), today).pace,
        )
    }

    @Test fun `daily allowance`() {
        val s = BudgetCalculator.summarize(
            june, 300000, listOf(tx(60000, 1)), emptyList(), LocalDate.of(2026, 6, 11),
        )
        // 2400 left over 20 days (11th..30th inclusive)
        assertEquals(20, s.daysRemaining)
        assertEquals(12000L, s.dailyAllowanceCents)
    }

    @Test fun `projection ignores the single biggest day so rent isn't extrapolated`() {
        val s = BudgetCalculator.summarize(
            june, 300000,
            listOf(tx(145000, 1), tx(1000, 2), tx(2000, 5), tx(1000, 5)),
            listOf(supplements),
            LocalDate.of(2026, 6, 11),
        )
        // Rate excludes day 1: 40 over 10 days = 4/day; 19 days left -> +76.
        assertEquals(149000L + 7600L + 1429L, s.projectedCents)
        assertEquals(true, s.hasProjection)
        assertEquals(
            false,
            BudgetCalculator.summarize(june, 1, emptyList(), emptyList(), LocalDate.of(2026, 6, 2)).hasProjection,
        )
    }

    @Test fun `past month is fully elapsed`() {
        val s = BudgetCalculator.summarize(
            june, 300000, emptyList(), emptyList(), LocalDate.of(2026, 8, 1),
        )
        assertEquals(0, s.daysRemaining)
        assertEquals(300000L, s.expectedByNowCents)
    }

    @Test fun `breakdown sends unknown and null categories to uncategorized`() {
        val rows = BudgetCalculator.categoryBreakdown(
            june,
            listOf(tx(1000, 1, category = 1), tx(500, 2, category = null), tx(700, 3, category = 99)),
            listOf(supplements),
            knownCategoryIds = setOf(1L, 3L),
        )
        val byId = rows.associateBy { it.categoryId }
        assertEquals(1000L, byId[1L]!!.totalCents)
        assertEquals(1200L, byId[null]!!.oneOffCents)
        assertEquals(2, byId[null]!!.transactionCount)
        assertEquals(1429L, byId[3L]!!.amortizedCents)
        assertEquals(listOf(3L, null, 1L), rows.map { it.categoryId })
    }
}
