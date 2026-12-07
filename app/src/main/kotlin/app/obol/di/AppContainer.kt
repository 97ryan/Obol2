package app.obol.di

import android.content.Context
import app.obol.data.backup.BackupManager
import app.obol.data.changelog.ChangelogRepository
import app.obol.data.local.ObolDatabase
import app.obol.data.repository.DataStoreSettingsRepository
import app.obol.data.repository.RoomCategoryRepository
import app.obol.data.repository.RoomPeriodicExpenseRepository
import app.obol.data.repository.RoomTransactionRepository
import app.obol.data.repository.settingsDataStore
import app.obol.domain.repository.CategoryRepository
import app.obol.domain.repository.PeriodicExpenseRepository
import app.obol.domain.repository.SettingsRepository
import app.obol.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.util.Currency
import java.util.Locale

/**
 * Hand-rolled dependency container. Obol is small enough that a DI framework
 * would add more build complexity than it removes.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val clock: Clock = Clock.systemDefaultZone()

    val database: ObolDatabase = ObolDatabase.build(appContext)

    val settingsRepository: SettingsRepository =
        DataStoreSettingsRepository(appContext.settingsDataStore, defaultCurrencyCode())

    val transactionRepository: TransactionRepository =
        RoomTransactionRepository(database.transactionDao())

    val categoryRepository: CategoryRepository =
        RoomCategoryRepository(database.categoryDao())

    val periodicExpenseRepository: PeriodicExpenseRepository =
        RoomPeriodicExpenseRepository(database)

    val backupManager = BackupManager(appContext, database, settingsRepository, clock)

    val changelogRepository = ChangelogRepository(appContext.assets)

    /** Month shared by Overview and Activity so both tabs stay in sync. */
    val selectedMonth = MutableStateFlow(YearMonth.now(clock))

    fun today(): LocalDate = LocalDate.now(clock)

    private fun defaultCurrencyCode(): String =
        runCatching { Currency.getInstance(Locale.getDefault()).currencyCode }.getOrNull() ?: "CAD"
}
