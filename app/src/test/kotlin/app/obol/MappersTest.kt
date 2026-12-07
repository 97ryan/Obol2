package app.obol

import app.obol.data.local.toDomain
import app.obol.data.local.toEntity
import app.obol.domain.model.IntervalUnit
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class MappersTest {
    @Test fun `periodic expense survives a database round trip exactly`() {
        val p = PeriodicExpense(
            id = 3, name = "Supplements", totalCostCents = 5000, categoryId = 8,
            intervalValue = BigDecimal("3.5"), intervalUnit = IntervalUnit.MONTHS,
            startDate = LocalDate.of(2026, 1, 1), endDate = null,
            lastPurchaseDate = LocalDate.of(2026, 11, 2), note = "", createdAtMillis = 42,
        )
        val entity = p.toEntity()
        assertEquals("3.5", entity.intervalValue)
        assertEquals(p, entity.toDomain())
    }

    @Test fun `transaction survives a database round trip`() {
        val t = Transaction(
            id = 9, amountCents = 1999, type = TransactionType.INCOME, categoryId = null,
            note = "Refund", date = LocalDate.of(2026, 12, 7), createdAtMillis = 1, periodicExpenseId = null,
        )
        assertEquals(t, t.toEntity().toDomain())
    }
}
