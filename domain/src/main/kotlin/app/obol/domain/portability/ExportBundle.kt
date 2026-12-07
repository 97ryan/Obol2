package app.obol.domain.portability

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Versioned, human-readable backup format. Amounts are decimal strings
 * ("14.29") and dates ISO-8601 ("2026-12-07") so a file is readable, diffable
 * and exact. Bump [ExportBundle.CURRENT_SCHEMA] and add a migration in
 * ObolJson.decode whenever the shape changes.
 */

@Serializable
data class ExportBundle(
    val app: String = "Obol",
    @SerialName("schema_version") val schemaVersion: Int = CURRENT_SCHEMA,
    @SerialName("exported_at") val exportedAt: String,
    val settings: ExportSettings,
    val categories: List<ExportCategory>,
    val transactions: List<ExportTransaction>,
    @SerialName("periodic_expenses") val periodicExpenses: List<ExportPeriodicExpense>,
) {
    companion object {
        const val CURRENT_SCHEMA = 1
    }
}

@Serializable
data class ExportSettings(
    @SerialName("currency") val currencyCode: String,
    @SerialName("mode") val budgetMode: String,
    @SerialName("monthly_cap") val monthlyCap: String,
)

@Serializable
data class ExportCategory(
    val id: Long,
    val name: String,
    val icon: String,
    @SerialName("color_index") val colorIndex: Int,
    @SerialName("sort_order") val sortOrder: Int,
    val hidden: Boolean = false,
)

@Serializable
data class ExportTransaction(
    val id: Long,
    val amount: String,
    val type: String,
    @SerialName("category_id") val categoryId: Long? = null,
    val note: String = "",
    val date: String,
    @SerialName("created_at") val createdAtMillis: Long,
    @SerialName("periodic_expense_id") val periodicExpenseId: Long? = null,
)

@Serializable
data class ExportPeriodicExpense(
    val id: Long,
    val name: String,
    @SerialName("total_cost") val totalCost: String,
    @SerialName("category_id") val categoryId: Long? = null,
    @SerialName("interval_value") val intervalValue: String,
    @SerialName("interval_unit") val intervalUnit: String,
    @SerialName("start_date") val startDate: String,
    @SerialName("end_date") val endDate: String? = null,
    @SerialName("last_purchase_date") val lastPurchaseDate: String? = null,
    val note: String = "",
    @SerialName("created_at") val createdAtMillis: Long,
)
