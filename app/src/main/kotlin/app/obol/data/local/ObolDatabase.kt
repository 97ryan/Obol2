package app.obol.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import app.obol.R

@Database(
    entities = [CategoryEntity::class, PeriodicExpenseEntity::class, TransactionEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class ObolDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun periodicExpenseDao(): PeriodicExpenseDao

    companion object {
        private const val NAME = "obol.db"

        fun build(context: Context): ObolDatabase =
            Room.databaseBuilder(context, ObolDatabase::class.java, NAME)
                .addCallback(SeedCallback(context))
                .build()
    }

    /** Seeds the default categories, localised, the first time the DB is created. */
    private class SeedCallback(private val context: Context) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            DefaultCategories.all.forEachIndexed { index, seed ->
                val values = ContentValues().apply {
                    put("name", context.getString(seed.nameRes))
                    put("icon_key", seed.iconKey)
                    put("color_index", index)
                    put("sort_order", index)
                    put("is_hidden", 0)
                }
                db.insert("categories", SQLiteDatabase.CONFLICT_ABORT, values)
            }
        }
    }
}

object DefaultCategories {
    data class Seed(val nameRes: Int, val iconKey: String)

    val all = listOf(
        Seed(R.string.category_home, "home"),
        Seed(R.string.category_transport, "car"),
        Seed(R.string.category_food, "food"),
        Seed(R.string.category_bills, "receipt"),
        Seed(R.string.category_utilities, "bolt"),
        Seed(R.string.category_discretionary, "bag"),
        Seed(R.string.category_savings, "savings"),
        Seed(R.string.category_health, "health"),
    )
}
