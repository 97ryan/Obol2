package app.obol.domain.budget

import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
import app.obol.domain.money.Money
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

/** How spending is tracking relative to an even spread of the cap. */
enum class Pace { NO_BUDGET, UNDER, ON_TRACK, OVER, EXCEEDED }

data class MonthSummary(
    val month: YearMonth,
    val capCents: Long,
    /** One-off expenses dated in the month (excludes amortized purchases). */
    val oneOffSpentCents: Long,
    /** Sum of monthly equivalents of periodic expenses active this month. */
    val amortizedCents: Long,
    val incomeCents: Long,
    /** Logged lump-sum purchases this month already covered by amortization. */
    val amortizedPurchasesCents: Long,
    /** Ideal cumulative spend by the reference day if spending were even. */
    val expectedByNowCents: Long,
    /** Estimated month-end total (see BudgetCalculator.project). */
    val projectedCents: Long,
    val daysInMonth: Int,
    /** Days of the month that have passed, including today. */
    val elapsedDays: Int,
    /** Days left including today (0 for past months). */
    val daysRemaining: Int,
    val pace: Pace,
) {
    val totalSpentCents: Long get() = oneOffSpentCents + amortizedCents

    /** A projection from fewer than three days of data is mostly noise. */
    val hasProjection: Boolean get() = elapsedDays in MIN_DAYS_FOR_PROJECTION until daysInMonth

    companion object {
        const val MIN_DAYS_FOR_PROJECTION = 3
    }
    val remainingCents: Long get() = capCents - totalSpentCents
    val netCashflowCents: Long get() = incomeCents - oneOffSpentCents - amortizedPurchasesCents

    /** Spent fraction of the cap in [0, ∞) — use only for display. */
    val spentFraction: Float
        get() = if (capCents <= 0) 0f else (totalSpentCents.toDouble() / capCents).toFloat()

    val amortizedFraction: Float
        get() = if (capCents <= 0) 0f else (amortizedCents.toDouble() / capCents).toFloat()

    /** What can still be spent per remaining day without going over. */
    val dailyAllowanceCents: Long
        get() = if (daysRemaining <= 0 || remainingCents <= 0) 0
        else Money.toCents(
            Money.toDecimal(remainingCents)
                .divide(BigDecimal(daysRemaining), MathContext.DECIMAL64)
                .setScale(Money.SCALE, RoundingMode.FLOOR),
        )
}

data class CategorySpend(
    /** null = "Uncategorized". */
    val categoryId: Long?,
    val oneOffCents: Long,
    val amortizedCents: Long,
    val transactionCount: Int,
) {
    val totalCents: Long get() = oneOffCents + amortizedCents
}

object BudgetCalculator {

    /** Tolerance band around the even-spread line that still counts as on track. */
    private const val ON_TRACK_TOLERANCE_PERCENT = 5L

    /**
     * Summarises [month]. [transactions] may include other months; they are
     * filtered here. [today] decides pace: past months use their last day,
     * future months use their first.
     */
    fun summarize(
        month: YearMonth,
        capCents: Long,
        transactions: List<Transaction>,
        periodicExpenses: List<PeriodicExpense>,
        today: LocalDate,
    ): MonthSummary {
        val inMonth = transactions.filter { YearMonth.from(it.date) == month }
        val oneOff = inMonth
            .filter { it.type == TransactionType.EXPENSE && !it.isAmortizedPurchase }
            .sumOf { it.amountCents }
        val amortizedPurchases = inMonth
            .filter { it.type == TransactionType.EXPENSE && it.isAmortizedPurchase }
            .sumOf { it.amountCents }
        val income = inMonth.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents }
        val amortized = periodicExpenses
            .filter { Amortization.appliesTo(it, month) }
            .sumOf { Amortization.monthlyCostCents(it) }

        val daysInMonth = month.lengthOfMonth()
        val currentMonth = YearMonth.from(today)
        val elapsedDays = when {
            month.isBefore(currentMonth) -> daysInMonth
            month.isAfter(currentMonth) -> 0
            else -> today.dayOfMonth
        }
        val daysRemaining = when {
            month.isBefore(currentMonth) -> 0
            month.isAfter(currentMonth) -> daysInMonth
            else -> daysInMonth - today.dayOfMonth + 1
        }

        // Amortized costs are a fixed monthly charge, so only one-off spending
        // is spread over time when computing the even-pace line and projection.
        val flexibleCap = (capCents - amortized).coerceAtLeast(0)
        val expectedByNow = amortized + prorate(flexibleCap, elapsedDays, daysInMonth)
        val projected = amortized + project(inMonth, oneOff, elapsedDays, daysInMonth)

        val total = oneOff + amortized
        val pace = when {
            capCents <= 0 -> Pace.NO_BUDGET
            total > capCents -> Pace.EXCEEDED
            else -> {
                val tolerance = capCents * ON_TRACK_TOLERANCE_PERCENT / 100
                when {
                    total > expectedByNow + tolerance -> Pace.OVER
                    total < expectedByNow - tolerance -> Pace.UNDER
                    else -> Pace.ON_TRACK
                }
            }
        }

        return MonthSummary(
            month = month,
            capCents = capCents,
            oneOffSpentCents = oneOff,
            amortizedCents = amortized,
            incomeCents = income,
            amortizedPurchasesCents = amortizedPurchases,
            expectedByNowCents = expectedByNow,
            projectedCents = projected,
            daysInMonth = daysInMonth,
            elapsedDays = elapsedDays,
            daysRemaining = daysRemaining,
            pace = pace,
        )
    }

    /**
     * Per-category totals for [month], largest first. Transactions and
     * periodic expenses whose category is null (or no longer exists) land in
     * the null "Uncategorized" bucket, so switching from Simple to Detailed
     * mode never hides spending.
     */
    fun categoryBreakdown(
        month: YearMonth,
        transactions: List<Transaction>,
        periodicExpenses: List<PeriodicExpense>,
        knownCategoryIds: Set<Long>,
    ): List<CategorySpend> {
        fun bucket(id: Long?): Long? = id?.takeIf { it in knownCategoryIds }

        val oneOff = mutableMapOf<Long?, Long>()
        val counts = mutableMapOf<Long?, Int>()
        transactions
            .filter {
                YearMonth.from(it.date) == month &&
                    it.type == TransactionType.EXPENSE && !it.isAmortizedPurchase
            }
            .forEach {
                val key = bucket(it.categoryId)
                oneOff[key] = (oneOff[key] ?: 0L) + it.amountCents
                counts[key] = (counts[key] ?: 0) + 1
            }
        val amortized = mutableMapOf<Long?, Long>()
        periodicExpenses
            .filter { Amortization.appliesTo(it, month) }
            .forEach {
                val key = bucket(it.categoryId)
                amortized[key] = (amortized[key] ?: 0L) + Amortization.monthlyCostCents(it)
            }
        return (oneOff.keys + amortized.keys).map { key ->
            CategorySpend(
                categoryId = key,
                oneOffCents = oneOff[key] ?: 0L,
                amortizedCents = amortized[key] ?: 0L,
                transactionCount = counts[key] ?: 0,
            )
        }.sortedByDescending { it.totalCents }
    }

    /**
     * Month-end estimate of one-off spending: what's spent so far plus a daily
     * rate for the days left. The single biggest day is left out of the rate
     * (it's usually a lump like rent or a big shop) so one large purchase
     * doesn't get extrapolated as if it happened every day.
     */
    private fun project(inMonth: List<Transaction>, oneOff: Long, elapsedDays: Int, daysInMonth: Int): Long {
        if (elapsedDays <= 0) return oneOff
        val daily = inMonth
            .filter { it.type == TransactionType.EXPENSE && !it.isAmortizedPurchase }
            .groupBy { it.date }
            .mapValues { (_, list) -> list.sumOf { it.amountCents } }
        val biggestDay = if (elapsedDays >= 2) daily.values.maxOrNull() ?: 0L else 0L
        val rateDays = if (elapsedDays >= 2) elapsedDays - 1 else elapsedDays
        val rest = daysInMonth - elapsedDays
        return oneOff + prorate(oneOff - biggestDay, rest, rateDays)
    }

    /** amount × numerator / denominator, rounded half-even, exact integer maths. */
    private fun prorate(amount: Long, numerator: Int, denominator: Int): Long {
        if (denominator == 0) return 0
        return BigDecimal(amount).multiply(BigDecimal(numerator))
            .divide(BigDecimal(denominator), 0, RoundingMode.HALF_EVEN)
            .longValueExact()
    }
}
