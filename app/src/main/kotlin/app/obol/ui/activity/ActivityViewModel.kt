package app.obol.ui.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.obol.di.AppContainer
import app.obol.domain.model.BudgetMode
import app.obol.domain.model.TransactionType
import app.obol.ui.overview.TransactionRow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth

enum class ActivityFilter { ALL, EXPENSES, INCOME }

data class DayGroup(val date: LocalDate, val rows: List<TransactionRow>, val netCents: Long)

data class ActivityUiState(
    val loading: Boolean = true,
    val month: YearMonth = YearMonth.now(),
    val today: LocalDate = LocalDate.now(),
    val currencyCode: String = "CAD",
    val mode: BudgetMode = BudgetMode.SIMPLE,
    val filter: ActivityFilter = ActivityFilter.ALL,
    val days: List<DayGroup> = emptyList(),
    val totalOutCents: Long = 0,
    val totalInCents: Long = 0,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ActivityViewModel(private val container: AppContainer) : ViewModel() {
    private val filter = MutableStateFlow(ActivityFilter.ALL)

    private val monthTransactions = container.selectedMonth.flatMapLatest { month ->
        container.transactionRepository.observeBetween(month.atDay(1), month.atEndOfMonth())
    }

    val state: StateFlow<ActivityUiState> = combine(
        container.settingsRepository.settings,
        container.selectedMonth,
        monthTransactions,
        container.categoryRepository.observeAll(),
        combine(container.periodicExpenseRepository.observeAll(), filter, ::Pair),
    ) { settings, month, transactions, categories, (periodics, filter) ->
        val categoryById = categories.associateBy { it.id }
        val periodicNames = periodics.associate { it.id to it.name }
        val visible = transactions.filter {
            when (filter) {
                ActivityFilter.ALL -> true
                ActivityFilter.EXPENSES -> it.type == TransactionType.EXPENSE
                ActivityFilter.INCOME -> it.type == TransactionType.INCOME
            }
        }
        val days = visible.groupBy { it.date }.map { (date, list) ->
            DayGroup(
                date = date,
                rows = list.map {
                    TransactionRow(it, it.categoryId?.let(categoryById::get), it.periodicExpenseId?.let(periodicNames::get))
                },
                netCents = list.sumOf { if (it.type == TransactionType.INCOME) it.amountCents else -it.amountCents },
            )
        }.sortedByDescending { it.date }
        ActivityUiState(
            loading = false,
            month = month,
            today = container.today(),
            currencyCode = settings.currencyCode,
            mode = settings.budgetMode,
            filter = filter,
            days = days,
            totalOutCents = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents },
            totalInCents = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ActivityUiState())

    fun setFilter(value: ActivityFilter) = filter.update { value }
    fun previousMonth() = container.selectedMonth.update { it.minusMonths(1) }
    fun nextMonth() = container.selectedMonth.update { it.plusMonths(1) }
    fun currentMonth() = container.selectedMonth.update { YearMonth.now(container.clock) }
}
