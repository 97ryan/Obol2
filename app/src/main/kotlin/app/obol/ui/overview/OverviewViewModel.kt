package app.obol.ui.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.obol.di.AppContainer
import app.obol.domain.budget.BudgetCalculator
import app.obol.domain.budget.CategorySpend
import app.obol.domain.budget.MonthSummary
import app.obol.domain.model.BudgetMode
import app.obol.domain.model.Category
import app.obol.domain.model.Transaction
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.YearMonth

data class CategoryRow(
    val category: Category?,
    val spend: CategorySpend,
    /** Share of the largest category, for the mini bars. Display only. */
    val relativeFraction: Float,
)

data class TransactionRow(
    val transaction: Transaction,
    val category: Category?,
    val periodicName: String?,
)

data class OverviewUiState(
    val loading: Boolean = true,
    val month: YearMonth = YearMonth.now(),
    val isCurrentMonth: Boolean = true,
    val currencyCode: String = "CAD",
    val mode: BudgetMode = BudgetMode.SIMPLE,
    val summary: MonthSummary? = null,
    val categories: List<CategoryRow> = emptyList(),
    val recent: List<TransactionRow> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class OverviewViewModel(private val container: AppContainer) : ViewModel() {
    private val monthTransactions = container.selectedMonth.flatMapLatest { month ->
        container.transactionRepository.observeBetween(month.atDay(1), month.atEndOfMonth())
    }

    val state: StateFlow<OverviewUiState> = combine(
        container.settingsRepository.settings,
        container.selectedMonth,
        monthTransactions,
        container.periodicExpenseRepository.observeAll(),
        container.categoryRepository.observeAll(),
    ) { settings, month, transactions, periodics, categories ->
        val today = container.today()
        val byId = categories.associateBy { it.id }
        val periodicNames = periodics.associate { it.id to it.name }
        val summary = BudgetCalculator.summarize(
            month = month,
            capCents = settings.monthlyCapCents,
            transactions = transactions,
            periodicExpenses = periodics,
            today = today,
        )
        val breakdown = BudgetCalculator.categoryBreakdown(month, transactions, periodics, byId.keys)
        val max = breakdown.maxOfOrNull { it.totalCents }?.takeIf { it > 0 } ?: 1L
        OverviewUiState(
            loading = false,
            month = month,
            isCurrentMonth = month == YearMonth.from(today),
            currencyCode = settings.currencyCode,
            mode = settings.budgetMode,
            summary = summary,
            categories = breakdown.map {
                CategoryRow(it.categoryId?.let(byId::get), it, (it.totalCents.toDouble() / max).toFloat())
            },
            recent = transactions.take(RECENT_COUNT).map {
                TransactionRow(it, it.categoryId?.let(byId::get), it.periodicExpenseId?.let(periodicNames::get))
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OverviewUiState())

    fun previousMonth() = container.selectedMonth.update { it.minusMonths(1) }
    fun nextMonth() = container.selectedMonth.update { it.plusMonths(1) }
    fun currentMonth() = container.selectedMonth.update { YearMonth.now(container.clock) }

    private companion object {
        const val RECENT_COUNT = 5
    }
}
