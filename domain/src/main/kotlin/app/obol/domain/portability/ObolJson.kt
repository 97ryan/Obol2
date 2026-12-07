package app.obol.domain.portability

import app.obol.domain.model.BudgetMode
import app.obol.domain.model.Category
import app.obol.domain.model.IntervalUnit
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
import app.obol.domain.money.Money
import kotlinx.serialization.json.Json
import java.math.BigDecimal
import java.time.LocalDate

class ImportException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** A decoded backup, converted back into domain models and validated. */
data class ImportedData(
    val currencyCode: String,
    val budgetMode: BudgetMode,
    val monthlyCapCents: Long,
    val categories: List<Category>,
    val transactions: List<Transaction>,
    val periodicExpenses: List<PeriodicExpense>,
)

object ObolJson {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true // forward-compatible with newer minor additions
        encodeDefaults = true
    }

    fun encode(
        exportedAt: String,
        currencyCode: String,
        budgetMode: BudgetMode,
        monthlyCapCents: Long,
        categories: List<Category>,
        transactions: List<Transaction>,
        periodicExpenses: List<PeriodicExpense>,
    ): String = json.encodeToString(
        ExportBundle.serializer(),
        ExportBundle(
            exportedAt = exportedAt,
            settings = ExportSettings(currencyCode, budgetMode.name, Money.toPlainString(monthlyCapCents)),
            categories = categories.map {
                ExportCategory(it.id, it.name, it.iconKey, it.colorIndex, it.sortOrder, it.isHidden)
            },
            transactions = transactions.map {
                ExportTransaction(
                    id = it.id,
                    amount = Money.toPlainString(it.amountCents),
                    type = it.type.name,
                    categoryId = it.categoryId,
                    note = it.note,
                    date = it.date.toString(),
                    createdAtMillis = it.createdAtMillis,
                    periodicExpenseId = it.periodicExpenseId,
                )
            },
            periodicExpenses = periodicExpenses.map {
                ExportPeriodicExpense(
                    id = it.id,
                    name = it.name,
                    totalCost = Money.toPlainString(it.totalCostCents),
                    categoryId = it.categoryId,
                    intervalValue = it.intervalValue.toPlainString(),
                    intervalUnit = it.intervalUnit.name,
                    startDate = it.startDate.toString(),
                    endDate = it.endDate?.toString(),
                    lastPurchaseDate = it.lastPurchaseDate?.toString(),
                    note = it.note,
                    createdAtMillis = it.createdAtMillis,
                )
            },
        ),
    )

    /** Parses and validates a backup. Throws [ImportException] with a readable reason. */
    fun decode(text: String): ImportedData {
        val bundle = try {
            json.decodeFromString(ExportBundle.serializer(), text)
        } catch (e: Exception) {
            throw ImportException("This file isn't an Obol backup.", e)
        }
        if (bundle.app != "Obol") throw ImportException("This file isn't an Obol backup.")
        if (bundle.schemaVersion > ExportBundle.CURRENT_SCHEMA) {
            throw ImportException("This backup was made by a newer version of Obol. Please update the app first.")
        }
        return try {
            val categories = bundle.categories.map {
                Category(it.id, it.name.trim(), it.icon, it.colorIndex, it.sortOrder, it.hidden)
            }
            val categoryIds = categories.map { it.id }.toSet()
            val periodics = bundle.periodicExpenses.map {
                PeriodicExpense(
                    id = it.id,
                    name = it.name,
                    totalCostCents = Money.toCents(BigDecimal(it.totalCost)).also(::requireNonNegative),
                    categoryId = it.categoryId?.takeIf { id -> id in categoryIds },
                    intervalValue = BigDecimal(it.intervalValue).also {
                        v -> require(v.signum() > 0) { "Interval must be positive" }
                    },
                    intervalUnit = IntervalUnit.valueOf(it.intervalUnit),
                    startDate = LocalDate.parse(it.startDate),
                    endDate = it.endDate?.let(LocalDate::parse),
                    lastPurchaseDate = it.lastPurchaseDate?.let(LocalDate::parse),
                    note = it.note,
                    createdAtMillis = it.createdAtMillis,
                )
            }
            val periodicIds = periodics.map { it.id }.toSet()
            val transactions = bundle.transactions.map {
                Transaction(
                    id = it.id,
                    amountCents = Money.toCents(BigDecimal(it.amount)).also(::requireNonNegative),
                    type = TransactionType.valueOf(it.type),
                    categoryId = it.categoryId?.takeIf { id -> id in categoryIds },
                    note = it.note,
                    date = LocalDate.parse(it.date),
                    createdAtMillis = it.createdAtMillis,
                    periodicExpenseId = it.periodicExpenseId?.takeIf { id -> id in periodicIds },
                )
            }
            ImportedData(
                currencyCode = bundle.settings.currencyCode,
                budgetMode = BudgetMode.valueOf(bundle.settings.budgetMode),
                monthlyCapCents = Money.toCents(BigDecimal(bundle.settings.monthlyCap)),
                categories = categories,
                transactions = transactions,
                periodicExpenses = periodics,
            )
        } catch (e: ImportException) {
            throw e
        } catch (e: Exception) {
            throw ImportException("The backup is damaged: ${e.message}", e)
        }
    }

    private fun requireNonNegative(cents: Long) = require(cents >= 0) { "Negative amount" }
}
