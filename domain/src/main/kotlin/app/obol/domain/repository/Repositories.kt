package app.obol.domain.repository

import app.obol.domain.model.AccentPalette
import app.obol.domain.model.BudgetMode
import app.obol.domain.model.Category
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.ThemeMode
import app.obol.domain.model.Transaction
import app.obol.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/*
 * Repository contracts. The domain layer owns these interfaces; the data
 * layer (Room + DataStore in :app) implements them.
 */

interface TransactionRepository {
    fun observeAll(): Flow<List<Transaction>>
    fun observeBetween(start: LocalDate, endInclusive: LocalDate): Flow<List<Transaction>>
    suspend fun get(id: Long): Transaction?
    suspend fun upsert(transaction: Transaction): Long
    suspend fun delete(id: Long)
}

interface CategoryRepository {
    fun observeAll(): Flow<List<Category>>
    suspend fun get(id: Long): Category?
    suspend fun upsert(category: Category): Long
    suspend fun setHidden(id: Long, hidden: Boolean)
    /** Deleting a category moves its items to "Uncategorized"; nothing else is lost. */
    suspend fun delete(id: Long)
    suspend fun reorder(idsInOrder: List<Long>)
}

interface PeriodicExpenseRepository {
    fun observeAll(): Flow<List<PeriodicExpense>>
    suspend fun get(id: Long): PeriodicExpense?
    suspend fun upsert(expense: PeriodicExpense): Long
    /** Deletes the item and any purchases logged against it. */
    suspend fun delete(id: Long)
    /**
     * Records the real lump-sum purchase as a transaction linked to the item
     * (excluded from budget totals) and advances its last-purchase date.
     */
    suspend fun logPurchase(id: Long, date: LocalDate, amountCents: Long, nowMillis: Long)
}

interface SettingsRepository {
    val settings: Flow<UserSettings>
    suspend fun setCurrency(code: String)
    suspend fun setBudgetMode(mode: BudgetMode)
    suspend fun setMonthlyCap(cents: Long)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setAmoledBlack(enabled: Boolean)
    suspend fun setAccent(accent: AccentPalette)
    suspend fun setOnboardingComplete(complete: Boolean)
}
