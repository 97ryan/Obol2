package app.obol.domain.budget

import app.obol.domain.model.IntervalUnit
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.money.Money
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * Spreads non-monthly purchases evenly across months.
 *
 * monthly = total / intervalInMonths, where days and weeks convert using the
 * mean Gregorian month of 30.4375 days (365.25 / 12).
 */
object Amortization {
    val DAYS_PER_MONTH: BigDecimal = BigDecimal("30.4375")
    private val SEVEN = BigDecimal(7)
    private val TWELVE = BigDecimal(12)
    private val MC = MathContext.DECIMAL64

    /** Converts an interval to (possibly fractional) months. */
    fun toMonths(value: BigDecimal, unit: IntervalUnit): BigDecimal = when (unit) {
        IntervalUnit.MONTHS -> value
        IntervalUnit.YEARS -> value.multiply(TWELVE, MC)
        IntervalUnit.WEEKS -> value.multiply(SEVEN, MC).divide(DAYS_PER_MONTH, MC)
        IntervalUnit.DAYS -> value.divide(DAYS_PER_MONTH, MC)
    }

    /**
     * Monthly equivalent in cents, rounded HALF_EVEN to the cent.
     * Example: $50 every 3.5 months → 5000 / 3.5 = 1428.57… → 1429 ($14.29).
     */
    fun monthlyCostCents(totalCents: Long, value: BigDecimal, unit: IntervalUnit): Long {
        val months = toMonths(value, unit)
        require(months.signum() > 0) { "Interval must be positive" }
        return Money.toDecimal(totalCents)
            .divide(months, MC)
            .setScale(Money.SCALE, RoundingMode.HALF_EVEN)
            .let(Money::toCents)
    }

    fun monthlyCostCents(expense: PeriodicExpense): Long =
        monthlyCostCents(expense.totalCostCents, expense.intervalValue, expense.intervalUnit)

    /** True when the expense contributes to [month]'s budget. */
    fun appliesTo(expense: PeriodicExpense, month: YearMonth): Boolean {
        val start = YearMonth.from(expense.startDate)
        val end = expense.endDate?.let(YearMonth::from)
        return !month.isBefore(start) && (end == null || !month.isAfter(end))
    }

    /**
     * When the next purchase is expected: last purchase (or start) plus the
     * interval. Fractional months are converted through days.
     */
    fun nextDueDate(expense: PeriodicExpense): LocalDate {
        val from = expense.lastPurchaseDate ?: expense.startDate
        val days = when (expense.intervalUnit) {
            IntervalUnit.DAYS -> expense.intervalValue
            IntervalUnit.WEEKS -> expense.intervalValue.multiply(SEVEN, MC)
            IntervalUnit.MONTHS -> expense.intervalValue.multiply(DAYS_PER_MONTH, MC)
            IntervalUnit.YEARS -> expense.intervalValue.multiply(TWELVE, MC).multiply(DAYS_PER_MONTH, MC)
        }.setScale(0, RoundingMode.HALF_UP).toLong()
        return from.plusDays(days)
    }

    /** Negative when overdue. */
    fun daysUntilDue(expense: PeriodicExpense, today: LocalDate): Long =
        ChronoUnit.DAYS.between(today, nextDueDate(expense))
}
