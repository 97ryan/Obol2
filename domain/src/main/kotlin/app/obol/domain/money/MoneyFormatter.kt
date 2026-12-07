package app.obol.domain.money

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * Locale-aware currency formatting. The [Currency] decides the number of
 * fraction digits (JPY → 0, CAD → 2), the [Locale] decides separators and
 * symbol placement ("$1,234.50" in en-CA, "1 234,50 $" in fr-CA).
 */
class MoneyFormatter(
    val currency: Currency,
    private val locale: Locale = Locale.getDefault(),
) {
    val fractionDigits: Int = currency.defaultFractionDigits.coerceAtLeast(0)

    private val currencyFormat: NumberFormat =
        NumberFormat.getCurrencyInstance(locale).apply {
            this.currency = this@MoneyFormatter.currency
            minimumFractionDigits = fractionDigits
            maximumFractionDigits = fractionDigits
            roundingMode = RoundingMode.HALF_EVEN
        }

    private val compactFormat: NumberFormat =
        NumberFormat.getCurrencyInstance(locale).apply {
            this.currency = this@MoneyFormatter.currency
            minimumFractionDigits = 0
            maximumFractionDigits = fractionDigits
            roundingMode = RoundingMode.HALF_EVEN
        }

    private val plainFormat: NumberFormat =
        NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = fractionDigits
            isGroupingUsed = false
            roundingMode = RoundingMode.HALF_EVEN
        }

    /** The currency's symbol in this locale, e.g. "$", "€", "¥", "CA$". */
    val symbol: String = currency.getSymbol(locale)

    /** "$1,234.50" — always shows the currency's full fraction digits. */
    fun format(cents: Long): String = currencyFormat.format(Money.toDecimal(cents))

    /** "$1,234.5" → "$1,234.50", but whole amounts drop the decimals: "$2,500". */
    fun formatCompact(cents: Long): String {
        val decimal: BigDecimal = Money.toDecimal(cents)
        return if (decimal.stripTrailingZeros().scale() <= 0) {
            compactFormat.format(decimal)
        } else {
            currencyFormat.format(decimal)
        }
    }

    /** "+$12.00" / "−$12.00" with a true minus sign for signed deltas. */
    fun formatSigned(cents: Long): String {
        val body = format(kotlin.math.abs(cents))
        return when {
            cents > 0 -> "+$body"
            cents < 0 -> "−$body"
            else -> body
        }
    }

    /** Number only, no symbol, for pre-filling editable text fields: "1234.5". */
    fun formatForInput(cents: Long): String {
        val text = plainFormat.format(Money.toDecimal(cents))
        // Editing always uses '.', which Money.parseToCents understands.
        val sep = (plainFormat as? DecimalFormat)?.decimalFormatSymbols?.decimalSeparator ?: '.'
        return if (sep != '.') text.replace(sep, '.') else text
    }
}
