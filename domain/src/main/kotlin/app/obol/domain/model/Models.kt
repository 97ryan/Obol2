package app.obol.domain.model

import java.math.BigDecimal
import java.time.LocalDate

/** Simple = cashflow (in/out only), Detailed = categorised budgeting. */
enum class BudgetMode { SIMPLE, DETAILED }

enum class TransactionType { EXPENSE, INCOME }

/**
 * A single dated money movement. [amountCents] is always positive; [type]
 * gives the direction.
 *
 * When [periodicExpenseId] is set, the transaction is a logged purchase of a
 * periodic item (e.g. the actual $50 supplement order). Its cost is already
 * spread across months by amortization, so budget totals exclude it to avoid
 * double-counting the lump sum.
 */
data class Transaction(
    val id: Long = 0,
    val amountCents: Long,
    val type: TransactionType,
    val categoryId: Long?,
    val note: String,
    val date: LocalDate,
    val createdAtMillis: Long,
    val periodicExpenseId: Long? = null,
) {
    val isAmortizedPurchase: Boolean get() = periodicExpenseId != null
}

data class Category(
    val id: Long = 0,
    val name: String,
    val iconKey: String,
    val colorIndex: Int,
    val sortOrder: Int,
    val isHidden: Boolean = false,
)

/** Unit for a periodic expense's recurrence interval. */
enum class IntervalUnit { DAYS, WEEKS, MONTHS, YEARS }

/**
 * A cost that recurs on a non-monthly cycle, e.g. "$120 car service every
 * 6 months". Its [monthlyCostCents] is what counts toward each month's budget
 * from [startDate] until [endDate] (inclusive month), if any.
 */
data class PeriodicExpense(
    val id: Long = 0,
    val name: String,
    val totalCostCents: Long,
    val categoryId: Long?,
    val intervalValue: BigDecimal,
    val intervalUnit: IntervalUnit,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val lastPurchaseDate: LocalDate? = null,
    val note: String = "",
    val createdAtMillis: Long,
) {
    val isActive: Boolean get() = endDate == null
}

/** User preferences that affect calculations and display. */
data class UserSettings(
    val currencyCode: String,
    val budgetMode: BudgetMode,
    val monthlyCapCents: Long,
    val themeMode: ThemeMode,
    val amoledBlack: Boolean,
    val accent: AccentPalette,
    val onboardingComplete: Boolean,
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Accent choices: wallpaper-based dynamic colour plus curated palettes. */
enum class AccentPalette { DYNAMIC, OLIVE, SLATE, TERRACOTTA, COBALT, MONOCHROME }
