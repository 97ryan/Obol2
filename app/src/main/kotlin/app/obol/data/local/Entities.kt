package app.obol.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Room schema (v1)
 *
 *  categories ─┐ (SET NULL on delete → item becomes "Uncategorized")
 *              ├─< transactions >─┐ (CASCADE: deleting a periodic item removes
 *              └─< periodic_expenses   the purchases logged against it)
 *
 * Money is INTEGER cents; dates are INTEGER epoch days (LocalDate); interval
 * values are TEXT so decimals like "3.5" survive exactly as BigDecimal.
 */

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "icon_key") val iconKey: String,
    @ColumnInfo(name = "color_index") val colorIndex: Int,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    @ColumnInfo(name = "is_hidden", defaultValue = "0") val isHidden: Boolean = false,
)

@Entity(
    tableName = "periodic_expenses",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("category_id")],
)
data class PeriodicExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "total_cost_cents") val totalCostCents: Long,
    @ColumnInfo(name = "category_id") val categoryId: Long?,
    @ColumnInfo(name = "interval_value") val intervalValue: String,
    @ColumnInfo(name = "interval_unit") val intervalUnit: String,
    @ColumnInfo(name = "start_epoch_day") val startEpochDay: Long,
    @ColumnInfo(name = "end_epoch_day") val endEpochDay: Long?,
    @ColumnInfo(name = "last_purchase_epoch_day") val lastPurchaseEpochDay: Long?,
    val note: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = PeriodicExpenseEntity::class,
            parentColumns = ["id"],
            childColumns = ["periodic_expense_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("date_epoch_day"),
        Index("category_id"),
        Index("periodic_expense_id"),
    ],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    /** "EXPENSE" or "INCOME". */
    val type: String,
    @ColumnInfo(name = "category_id") val categoryId: Long?,
    val note: String,
    @ColumnInfo(name = "date_epoch_day") val dateEpochDay: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "periodic_expense_id") val periodicExpenseId: Long?,
)
