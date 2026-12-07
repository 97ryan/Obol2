package app.obol

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.obol.domain.model.AccentPalette
import app.obol.domain.model.BudgetMode
import app.obol.domain.model.IntervalUnit
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.ThemeMode
import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
import app.obol.ui.ObolRoot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.math.BigDecimal
import java.time.LocalDate

/**
 * Renders the real app (real Room DB, real DataStore) on the JVM and saves
 * PNGs to app/build/screenshots. Opt-in only:
 *
 *     ./gradlew testDebugUnitTest -Pobol.screenshots=true
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rCA-w400dp-h860dp-xhdpi")
class ScreenshotTest {

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val app: ObolApplication = ApplicationProvider.getApplicationContext()
    private val c get() = app.container
    private val outDir = File("build/screenshots").apply { mkdirs() }

    @Test fun tour() {
        var generation by mutableIntStateOf(0)
        runBlocking { c.settingsRepository.setAccent(AccentPalette.OLIVE); c.settingsRepository.setThemeMode(ThemeMode.LIGHT) }
        compose.setContent { key(generation) { ObolRoot(c) } }

        waitForText("Welcome to Obol")
        shot("01-onboarding")

        seed()
        generation++ // rebuild the nav graph now that onboarding is complete
        waitForText("Left to spend")
        shot("02-overview-light")

        click("Activity")
        waitForText("Expenses")
        shot("03-activity")

        click("Periodic")
        waitForText("Amortized per month")
        shot("04-periodic")

        click("Supplements")
        waitForText("Counts toward each month's budget")
        shot("05-periodic-editor")
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

        click("Settings")
        waitForText("Accent colour")
        shot("06-settings")

        runBlocking { c.settingsRepository.setThemeMode(ThemeMode.DARK) }
        click("Overview")
        waitForText("Left to spend")
        shot("07-overview-dark")

        runBlocking { c.settingsRepository.setBudgetMode(BudgetMode.SIMPLE); c.settingsRepository.setAmoledBlack(true) }
        waitForText("Net")
        shot("08-overview-simple-amoled")
    }

    /** A realistic month for a Canadian with a $2,500 cap. */
    private fun seed() = runBlocking {
        val s = c.settingsRepository
        s.setCurrency("CAD")
        s.setMonthlyCap(250_000)
        s.setBudgetMode(BudgetMode.DETAILED)
        s.setOnboardingComplete(true)

        val categories = c.categoryRepository.observeAll().first().associateBy { it.iconKey }
        fun cat(key: String) = categories.getValue(key).id
        val today = c.today()
        val month = today.withDayOfMonth(1)
        fun day(d: Int): LocalDate = month.withDayOfMonth(minOf(d, today.dayOfMonth))

        val supplementsId = c.periodicExpenseRepository.upsert(
            periodic("Supplements", 5_000, "3.5", IntervalUnit.MONTHS, cat("health"), today.minusDays(1)),
        )
        c.periodicExpenseRepository.upsert(periodic("Car service", 12_000, "6", IntervalUnit.MONTHS, cat("car"), today.minusMonths(2)))
        c.periodicExpenseRepository.upsert(periodic("Contact lenses", 9_000, "12", IntervalUnit.WEEKS, cat("health"), today.minusWeeks(11)))
        c.periodicExpenseRepository.upsert(periodic("Rent", 145_000, "1", IntervalUnit.MONTHS, cat("home"), month))
        c.periodicExpenseRepository.upsert(periodic("Domain renewal", 2_500, "1", IntervalUnit.YEARS, cat("bag"), today.minusMonths(5)))

        val tx = c.transactionRepository
        var t = 0L
        fun add(cents: Long, d: Int, note: String, category: Long?, type: TransactionType = TransactionType.EXPENSE) =
            Transaction(amountCents = cents, type = type, categoryId = category, note = note, date = day(d), createdAtMillis = ++t)
        tx.upsert(add(320_000, 1, "Paycheque", null, TransactionType.INCOME))
        tx.upsert(add(8_640, 2, "Groceries", cat("food")))
        tx.upsert(add(7_420, 3, "Hydro", cat("bolt")))
        tx.upsert(add(6_210, 4, "Gas", cat("car")))
        tx.upsert(add(575, 5, "Coffee with Sam", cat("bag")))
        tx.upsert(add(4_399, 6, "Phone plan", cat("receipt")))
        tx.upsert(add(2_380, 7, "", null))
        c.periodicExpenseRepository.logPurchase(supplementsId, today.minusDays(1), 5_000, ++t)
    }

    private fun periodic(name: String, cents: Long, interval: String, unit: IntervalUnit, category: Long, last: LocalDate) =
        PeriodicExpense(
            name = name, totalCostCents = cents, categoryId = category,
            intervalValue = BigDecimal(interval), intervalUnit = unit,
            startDate = LocalDate.of(2026, 1, 1), lastPurchaseDate = last, createdAtMillis = 0,
        )

    private fun click(text: String) {
        compose.onAllNodesWithText(text).onFirst().performClick()
        compose.waitForIdle()
    }

    private fun waitForText(text: String) {
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        // Let Room/DataStore emissions land and spring animations settle.
        repeat(3) { Thread.sleep(150); compose.waitForIdle() }
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        File(outDir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
