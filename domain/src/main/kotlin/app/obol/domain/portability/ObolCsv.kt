package app.obol.domain.portability

import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
import app.obol.domain.money.Money
import java.math.BigDecimal
import java.time.LocalDate

/** One parsed CSV line, before categories are resolved by name. */
data class CsvRow(
    val date: LocalDate,
    val type: TransactionType,
    val amountCents: Long,
    val categoryName: String?,
    val note: String,
    val periodicName: String?,
)

data class CsvParseResult(val rows: List<CsvRow>, val skippedLines: List<Int>)

/**
 * Spreadsheet-friendly transaction export (RFC 4180 quoting). Import is
 * lenient: column order follows the header, unknown columns are ignored and
 * bad lines are reported rather than aborting the whole file.
 */
object ObolCsv {
    val HEADER = listOf("date", "type", "amount", "currency", "category", "note", "periodic_item")

    fun encode(
        transactions: List<Transaction>,
        currencyCode: String,
        categoryName: (Long?) -> String,
        periodicName: (Long?) -> String,
    ): String = buildString {
        appendLine(HEADER.joinToString(","))
        transactions.sortedWith(compareBy({ it.date }, { it.createdAtMillis })).forEach { t ->
            appendLine(
                listOf(
                    t.date.toString(),
                    t.type.name.lowercase(),
                    Money.toPlainString(t.amountCents),
                    currencyCode,
                    categoryName(t.categoryId),
                    t.note,
                    periodicName(t.periodicExpenseId),
                ).joinToString(",") { escape(it) },
            )
        }
    }

    fun parse(text: String): CsvParseResult {
        val records = splitRecords(text.removePrefix("﻿"))
        if (records.isEmpty()) throw ImportException("The CSV file is empty.")
        val header = records.first().map { it.trim().lowercase() }
        fun col(name: String) = header.indexOf(name)
        val iDate = col("date")
        val iAmount = col("amount")
        if (iDate < 0 || iAmount < 0) {
            throw ImportException("The CSV needs at least 'date' and 'amount' columns.")
        }
        val iType = col("type")
        val iCategory = col("category")
        val iNote = col("note")
        val iPeriodic = col("periodic_item")

        val rows = mutableListOf<CsvRow>()
        val skipped = mutableListOf<Int>()
        records.drop(1).forEachIndexed { index, fields ->
            val lineNumber = index + 2
            if (fields.all { it.isBlank() }) return@forEachIndexed
            val row = runCatching {
                fun field(i: Int) = if (i in fields.indices) fields[i].trim() else ""
                val rawAmount = field(iAmount)
                val signed = BigDecimal(rawAmount.replace(",", ""))
                val type = when (field(iType).lowercase()) {
                    "income", "in" -> TransactionType.INCOME
                    "expense", "out" -> TransactionType.EXPENSE
                    // No type column: this is a budgeting app, so treat rows as spending.
                    "" -> TransactionType.EXPENSE
                    else -> error("Unknown type")
                }
                CsvRow(
                    date = LocalDate.parse(field(iDate)),
                    type = type,
                    amountCents = Money.toCents(signed.abs()),
                    categoryName = field(iCategory).ifBlank { null },
                    note = field(iNote),
                    periodicName = field(iPeriodic).ifBlank { null },
                )
            }.getOrNull()
            if (row == null) skipped += lineNumber else rows += row
        }
        return CsvParseResult(rows, skipped)
    }

    private fun escape(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }

    /** Splits CSV text into records of fields, honouring quoted newlines. */
    private fun splitRecords(text: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        var fields = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                inQuotes && c == '"' && i + 1 < text.length && text[i + 1] == '"' -> {
                    field.append('"'); i++
                }
                c == '"' -> inQuotes = !inQuotes
                !inQuotes && c == ',' -> { fields += field.toString(); field.clear() }
                !inQuotes && (c == '\n' || c == '\r') -> {
                    if (c == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    fields += field.toString(); field.clear()
                    records += fields; fields = mutableListOf()
                }
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || fields.isNotEmpty()) {
            fields += field.toString()
            records += fields
        }
        return records
    }
}
