package app.obol.domain

import app.obol.domain.model.BudgetMode
import app.obol.domain.model.Category
import app.obol.domain.model.IntervalUnit
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
import app.obol.domain.portability.ImportException
import app.obol.domain.portability.ObolCsv
import app.obol.domain.portability.ObolJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class PortabilityTest {

    private val category = Category(1, "Food", "restaurant", 2, 0)
    private val periodic = PeriodicExpense(
        id = 4, name = "Car service", totalCostCents = 12000, categoryId = 1,
        intervalValue = BigDecimal("6"), intervalUnit = IntervalUnit.MONTHS,
        startDate = LocalDate.of(2026, 2, 1), createdAtMillis = 5,
    )
    private val transactions = listOf(
        Transaction(10, 1999, TransactionType.EXPENSE, 1, "Lunch, with \"Sam\"", LocalDate.of(2026, 3, 4), 1),
        Transaction(11, 12000, TransactionType.EXPENSE, null, "", LocalDate.of(2026, 3, 5), 2, periodicExpenseId = 4),
        Transaction(12, 250000, TransactionType.INCOME, null, "Pay", LocalDate.of(2026, 3, 1), 3),
    )

    @Test fun `json round trip preserves everything`() {
        val text = ObolJson.encode(
            "2026-12-07T10:00:00Z", "CAD", BudgetMode.DETAILED, 250000,
            listOf(category), transactions, listOf(periodic),
        )
        val back = ObolJson.decode(text)
        assertEquals("CAD", back.currencyCode)
        assertEquals(BudgetMode.DETAILED, back.budgetMode)
        assertEquals(250000L, back.monthlyCapCents)
        assertEquals(listOf(category), back.categories)
        assertEquals(transactions, back.transactions)
        assertEquals(listOf(periodic), back.periodicExpenses)
    }

    @Test fun `json import drops dangling references instead of failing`() {
        val text = ObolJson.encode(
            "now", "CAD", BudgetMode.SIMPLE, 0, emptyList(), transactions, emptyList(),
        )
        val back = ObolJson.decode(text)
        assertNull(back.transactions[0].categoryId)
        assertNull(back.transactions[1].periodicExpenseId)
    }

    @Test(expected = ImportException::class)
    fun `json rejects foreign files`() {
        ObolJson.decode("{\"hello\": 1}")
    }

    @Test fun `csv round trip with quoting`() {
        val csv = ObolCsv.encode(
            transactions, "CAD",
            categoryName = { if (it == 1L) "Food" else "" },
            periodicName = { if (it == 4L) "Car service" else "" },
        )
        val parsed = ObolCsv.parse(csv)
        assertEquals(emptyList<Int>(), parsed.skippedLines)
        assertEquals(3, parsed.rows.size)
        val lunch = parsed.rows.first { it.amountCents == 1999L }
        assertEquals("Lunch, with \"Sam\"", lunch.note)
        assertEquals("Food", lunch.categoryName)
        assertEquals("Car service", parsed.rows.first { it.amountCents == 12000L }.periodicName)
        assertEquals(TransactionType.INCOME, parsed.rows.first { it.note == "Pay" }.type)
    }

    @Test fun `csv import is lenient and reports bad lines`() {
        val parsed = ObolCsv.parse(
            "﻿Amount,Date,Note\r\n-12.50,2026-01-02,coffee\r\nnope,2026-01-03,x\r\n\r\n3,2026-01-04,\r\n",
        )
        assertEquals(listOf(3), parsed.skippedLines)
        assertEquals(listOf(1250L, 300L), parsed.rows.map { it.amountCents })
        assertEquals(TransactionType.EXPENSE, parsed.rows[0].type)
    }
}
