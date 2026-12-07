package app.obol.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import app.obol.data.local.CategoryEntity
import app.obol.data.local.ObolDatabase
import app.obol.data.local.TransactionEntity
import app.obol.data.local.toDomain
import app.obol.data.local.toEntity
import app.obol.domain.portability.ImportException
import app.obol.domain.portability.ObolCsv
import app.obol.domain.portability.ObolJson
import app.obol.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Outcome of an import, for user feedback. */
sealed interface ImportResult {
    data class Restored(val transactions: Int, val periodic: Int, val categories: Int) : ImportResult
    data class Appended(val transactions: Int, val skippedLines: List<Int>, val newCategories: Int) : ImportResult
}

/**
 * Local-only data portability through the Storage Access Framework: the user
 * picks where files go, and Obol never touches the network.
 */
class BackupManager(
    private val context: Context,
    private val db: ObolDatabase,
    private val settings: SettingsRepository,
    private val clock: Clock,
) {
    fun suggestedFileName(extension: String): String =
        "obol-${LocalDate.now(clock).format(DateTimeFormatter.ISO_LOCAL_DATE)}.$extension"

    suspend fun exportJson(uri: Uri) = withContext(Dispatchers.IO) {
        val s = settings.settings.first()
        val text = ObolJson.encode(
            exportedAt = Instant.now(clock).toString(),
            currencyCode = s.currencyCode,
            budgetMode = s.budgetMode,
            monthlyCapCents = s.monthlyCapCents,
            categories = db.categoryDao().getAll().map { it.toDomain() },
            transactions = db.transactionDao().getAll().map { it.toDomain() },
            periodicExpenses = db.periodicExpenseDao().getAll().map { it.toDomain() },
        )
        write(uri, text)
    }

    suspend fun exportCsv(uri: Uri) = withContext(Dispatchers.IO) {
        val s = settings.settings.first()
        val categories = db.categoryDao().getAll().associate { it.id to it.name }
        val periodics = db.periodicExpenseDao().getAll().associate { it.id to it.name }
        val text = ObolCsv.encode(
            transactions = db.transactionDao().getAll().map { it.toDomain() },
            currencyCode = s.currencyCode,
            categoryName = { id -> id?.let(categories::get).orEmpty() },
            periodicName = { id -> id?.let(periodics::get).orEmpty() },
        )
        write(uri, text)
    }

    /** Full restore: replaces all data and budget settings with the backup's. */
    suspend fun importJson(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        val data = ObolJson.decode(read(uri))
        db.withTransaction {
            db.transactionDao().deleteAll()
            db.periodicExpenseDao().deleteAll()
            db.categoryDao().deleteAll()
            db.categoryDao().insertAll(data.categories.map { it.toEntity() })
            db.periodicExpenseDao().insertAll(data.periodicExpenses.map { it.toEntity() })
            db.transactionDao().insertAll(data.transactions.map { it.toEntity() })
        }
        settings.setCurrency(data.currencyCode)
        settings.setBudgetMode(data.budgetMode)
        settings.setMonthlyCap(data.monthlyCapCents)
        ImportResult.Restored(data.transactions.size, data.periodicExpenses.size, data.categories.size)
    }

    /**
     * Appends transactions from a CSV. Categories are matched by name
     * (case-insensitive) and created when missing; rows naming a periodic item
     * that exists are linked to it so they aren't double-counted.
     */
    suspend fun importCsv(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        val parsed = ObolCsv.parse(read(uri))
        if (parsed.rows.isEmpty()) throw ImportException("No transactions found in that CSV.")
        val now = clock.millis()
        var created = 0
        db.withTransaction {
            val categoryDao = db.categoryDao()
            val byName = categoryDao.getAll().associateBy { it.name.lowercase() }.toMutableMap()
            val periodicByName = db.periodicExpenseDao().getAll().associateBy { it.name.lowercase() }
            var nextOrder = categoryDao.maxSortOrder() + 1
            val entities = parsed.rows.mapIndexed { index, row ->
                val categoryId = row.categoryName?.let { name ->
                    byName[name.lowercase()]?.id ?: run {
                        val entity = CategoryEntity(
                            name = name,
                            iconKey = "category",
                            colorIndex = nextOrder,
                            sortOrder = nextOrder++,
                        )
                        val id = categoryDao.upsert(entity)
                        byName[name.lowercase()] = entity.copy(id = id)
                        created++
                        id
                    }
                }
                TransactionEntity(
                    amountCents = row.amountCents,
                    type = row.type.name,
                    categoryId = categoryId,
                    note = row.note,
                    dateEpochDay = row.date.toEpochDay(),
                    createdAt = now + index,
                    periodicExpenseId = row.periodicName?.let { periodicByName[it.lowercase()]?.id },
                )
            }
            db.transactionDao().insertAll(entities)
        }
        ImportResult.Appended(parsed.rows.size, parsed.skippedLines, created)
    }

    private fun write(uri: Uri, text: String) {
        val stream = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw ImportException("Couldn't open the file for writing.")
        stream.bufferedWriter(Charsets.UTF_8).use { it.write(text) }
    }

    private fun read(uri: Uri): String {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw ImportException("Couldn't open that file.")
        return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
}
