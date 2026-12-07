package app.obol.domain.money

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Obol stores every amount as a [Long] number of *cents* (fixed scale 2),
 * regardless of the display currency. This keeps arithmetic exact (no Float or
 * Double anywhere near money) and means switching the display currency never
 * rewrites stored data.
 *
 * Currencies with 0 fraction digits (e.g. JPY) are simply displayed rounded;
 * currencies with 3 (e.g. KWD) are stored to 2 places, which is an accepted
 * trade-off for a personal budget.
 */
object Money {
    const val SCALE = 2

    /** Exact conversion from cents to a decimal amount, e.g. 1429 -> 14.29. */
    fun toDecimal(cents: Long): BigDecimal = BigDecimal.valueOf(cents, SCALE)

    /** Converts a decimal amount to cents using banker's rounding (HALF_EVEN). */
    fun toCents(amount: BigDecimal): Long =
        amount.setScale(SCALE, RoundingMode.HALF_EVEN).unscaledValue().longValueExact()

    /**
     * Parses user input such as "1,234.50", "12", "12.5" or "  9.99 " into cents.
     * Accepts either '.' or ',' as the decimal separator (the *last* separator
     * followed by 1–2 digits wins); other separators are treated as grouping.
     * Returns null for blank, malformed or negative input.
     */
    fun parseToCents(input: String): Long? {
        val raw = input.trim().replace(" ", "").replace(" ", "").replace("'", "")
        if (raw.isEmpty()) return null
        if (!raw.all { it.isDigit() || it == '.' || it == ',' }) return null
        val lastSep = raw.indexOfLast { it == '.' || it == ',' }
        val normalized = if (lastSep >= 0 && raw.length - lastSep - 1 in 1..2) {
            val intPart = raw.substring(0, lastSep).filter { it.isDigit() }
            val frac = raw.substring(lastSep + 1)
            "${intPart.ifEmpty { "0" }}.$frac"
        } else if (lastSep == raw.length - 1) {
            // Trailing separator while typing, e.g. "12."
            raw.filter { it.isDigit() }
        } else {
            raw.filter { it.isDigit() }
        }
        if (normalized.isEmpty() || normalized == ".") return null
        return runCatching { toCents(BigDecimal(normalized)) }.getOrNull()
    }

    /** Minimal editable form for text fields: 123450 -> "1234.5", 1200 -> "12". */
    fun toInputString(cents: Long): String = toDecimal(cents).stripTrailingZeros().toPlainString()

    /** Plain, locale-independent representation used in exports: "1234.50". */
    fun toPlainString(cents: Long): String = toDecimal(cents).toPlainString()

    /** Rounds cents to what the currency can display (e.g. whole yen). */
    fun roundToFractionDigits(cents: Long, fractionDigits: Int): Long {
        if (fractionDigits >= SCALE) return cents
        val digits = fractionDigits.coerceAtLeast(0)
        return toCents(toDecimal(cents).setScale(digits, RoundingMode.HALF_EVEN))
    }
}
