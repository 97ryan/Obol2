package app.obol.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.obol.R
import app.obol.domain.model.IntervalUnit
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private fun locale(): Locale = Locale.getDefault()

/** "December 2026" (stand-alone month form for correct grammar in all locales). */
fun monthTitle(month: YearMonth): String =
    month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale()))
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale()) else it.toString() }

/** "7 Dec 2026" / "Dec 7, 2026" depending on locale. */
fun longDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale()))

/** "Today", "Yesterday", or "Mon, 7 Dec". */
@Composable
fun dayHeader(date: LocalDate, today: LocalDate): String = when (date) {
    today -> stringResource(R.string.today)
    today.minusDays(1) -> stringResource(R.string.yesterday)
    else -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM", locale()))
}

/** "3.5" rather than "3.50" or "3.5E+0". */
fun BigDecimal.pretty(): String = stripTrailingZeros().toPlainString()

/** "every month", "every 3.5 months", "every 2 weeks"… */
@Composable
fun intervalLabel(value: BigDecimal, unit: IntervalUnit): String {
    if (value.compareTo(BigDecimal.ONE) == 0) {
        return stringResource(
            when (unit) {
                IntervalUnit.DAYS -> R.string.every_day
                IntervalUnit.WEEKS -> R.string.every_week
                IntervalUnit.MONTHS -> R.string.every_month
                IntervalUnit.YEARS -> R.string.every_year
            },
        )
    }
    return stringResource(
        when (unit) {
            IntervalUnit.DAYS -> R.string.every_n_days
            IntervalUnit.WEEKS -> R.string.every_n_weeks
            IntervalUnit.MONTHS -> R.string.every_n_months
            IntervalUnit.YEARS -> R.string.every_n_years
        },
        value.pretty(),
    )
}

@Composable
fun unitLabel(unit: IntervalUnit): String = stringResource(
    when (unit) {
        IntervalUnit.DAYS -> R.string.unit_days
        IntervalUnit.WEEKS -> R.string.unit_weeks
        IntervalUnit.MONTHS -> R.string.unit_months
        IntervalUnit.YEARS -> R.string.unit_years
    },
)

/** "Due today", "Due in 12 days", "Overdue by 3 days". */
@Composable
fun dueLabel(daysUntil: Long): String = when {
    daysUntil == 0L -> stringResource(R.string.due_today)
    daysUntil > 0 -> pluralStringResource(R.plurals.due_in_days, daysUntil.toInt().coerceAtMost(9999), daysUntil.toInt())
    else -> pluralStringResource(R.plurals.overdue_by_days, (-daysUntil).toInt().coerceAtMost(9999), (-daysUntil).toInt())
}
