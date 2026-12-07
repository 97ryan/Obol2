package app.obol.ui.periodic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.obol.di.AppContainer
import app.obol.domain.budget.Amortization
import app.obol.domain.model.BudgetMode
import app.obol.domain.model.Category
import app.obol.domain.model.PeriodicExpense
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth

data class PeriodicRow(
    val expense: PeriodicExpense,
    val category: Category?,
    val monthlyCents: Long,
    val daysUntilDue: Long,
)

data class PeriodicUiState(
    val loading: Boolean = true,
    val currencyCode: String = "CAD",
    val mode: BudgetMode = BudgetMode.SIMPLE,
    val active: List<PeriodicRow> = emptyList(),
    val stopped: List<PeriodicRow> = emptyList(),
    /** Amortized total that applies to the current month. */
    val monthlyTotalCents: Long = 0,
    val yearlyTotalCents: Long = 0,
)

class PeriodicViewModel(container: AppContainer) : ViewModel() {
    val state: StateFlow<PeriodicUiState> = combine(
        container.settingsRepository.settings,
        container.periodicExpenseRepository.observeAll(),
        container.categoryRepository.observeAll(),
    ) { settings, expenses, categories ->
        val today = container.today()
        val thisMonth = YearMonth.from(today)
        val byId = categories.associateBy { it.id }
        val rows = expenses.map {
            PeriodicRow(
                expense = it,
                category = it.categoryId?.let(byId::get),
                monthlyCents = Amortization.monthlyCostCents(it),
                daysUntilDue = Amortization.daysUntilDue(it, today),
            )
        }
        val monthly = rows.filter { Amortization.appliesTo(it.expense, thisMonth) }.sumOf { it.monthlyCents }
        PeriodicUiState(
            loading = false,
            currencyCode = settings.currencyCode,
            mode = settings.budgetMode,
            active = rows.filter { it.expense.isActive }.sortedBy { it.daysUntilDue },
            stopped = rows.filterNot { it.expense.isActive },
            monthlyTotalCents = monthly,
            yearlyTotalCents = monthly * 12,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PeriodicUiState())
}
