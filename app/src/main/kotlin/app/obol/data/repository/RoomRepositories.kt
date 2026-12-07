package app.obol.data.repository

import androidx.room.withTransaction
import app.obol.data.local.CategoryDao
import app.obol.data.local.ObolDatabase
import app.obol.data.local.TransactionDao
import app.obol.data.local.TransactionEntity
import app.obol.data.local.toDomain
import app.obol.data.local.toEntity
import app.obol.domain.model.Category
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
import app.obol.domain.repository.CategoryRepository
import app.obol.domain.repository.PeriodicExpenseRepository
import app.obol.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/** Room's @Upsert returns -1 when it updated an existing row. */
private fun resolveId(existingId: Long, upsertResult: Long): Long =
    if (existingId != 0L) existingId else upsertResult

class RoomTransactionRepository(private val dao: TransactionDao) : TransactionRepository {
    override fun observeAll(): Flow<List<Transaction>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeBetween(start: LocalDate, endInclusive: LocalDate): Flow<List<Transaction>> =
        dao.observeBetween(start.toEpochDay(), endInclusive.toEpochDay())
            .map { list -> list.map { it.toDomain() } }

    override suspend fun get(id: Long): Transaction? = dao.getById(id)?.toDomain()

    override suspend fun upsert(transaction: Transaction): Long =
        resolveId(transaction.id, dao.upsert(transaction.toEntity()))

    override suspend fun delete(id: Long) = dao.delete(id)
}

class RoomCategoryRepository(private val dao: CategoryDao) : CategoryRepository {
    override fun observeAll(): Flow<List<Category>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun get(id: Long): Category? = dao.getById(id)?.toDomain()

    override suspend fun upsert(category: Category): Long {
        val entity = if (category.id == 0L) {
            category.copy(sortOrder = dao.maxSortOrder() + 1).toEntity()
        } else {
            category.toEntity()
        }
        return resolveId(category.id, dao.upsert(entity))
    }

    override suspend fun setHidden(id: Long, hidden: Boolean) = dao.setHidden(id, hidden)

    override suspend fun delete(id: Long) = dao.delete(id)
}

class RoomPeriodicExpenseRepository(private val db: ObolDatabase) : PeriodicExpenseRepository {
    private val dao = db.periodicExpenseDao()
    private val transactionDao = db.transactionDao()

    override fun observeAll(): Flow<List<PeriodicExpense>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun get(id: Long): PeriodicExpense? = dao.getById(id)?.toDomain()

    override suspend fun upsert(expense: PeriodicExpense): Long =
        resolveId(expense.id, dao.upsert(expense.toEntity()))

    override suspend fun delete(id: Long) = dao.delete(id)

    override suspend fun logPurchase(id: Long, date: LocalDate, amountCents: Long, nowMillis: Long) {
        db.withTransaction {
            val expense = dao.getById(id) ?: return@withTransaction
            transactionDao.upsert(
                TransactionEntity(
                    amountCents = amountCents,
                    type = TransactionType.EXPENSE.name,
                    categoryId = expense.categoryId,
                    note = expense.name,
                    dateEpochDay = date.toEpochDay(),
                    createdAt = nowMillis,
                    periodicExpenseId = id,
                ),
            )
            // Only move the cycle forward; logging an older purchase late
            // shouldn't make the next due date jump backwards.
            val previous = expense.lastPurchaseEpochDay
            if (previous == null || date.toEpochDay() > previous) {
                dao.setLastPurchase(id, date.toEpochDay())
            }
        }
    }
}
