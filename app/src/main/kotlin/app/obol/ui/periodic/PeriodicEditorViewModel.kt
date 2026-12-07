package app.obol.ui.periodic

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import app.obol.di.AppContainer
import app.obol.domain.budget.Amortization
import app.obol.domain.model.BudgetMode
import app.obol.domain.model.Category
import app.obol.domain.model.IntervalUnit
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.money.Money
import app.obol.ui.navigation.PeriodicEditorRoute
import app.obol.ui.util.pretty
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate

data class PeriodicForm(
    val id: Long = 0,
    val name: String = "",
    val costText: String = "",
    val intervalText: String = "",
    val unit: IntervalUnit = IntervalUnit.MONTHS,
    val categoryId: Long? = null,
    val startDate: LocalDate = LocalDate.now(),
    val lastPurchaseDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val note: String = "",
    val createdAtMillis: Long = 0,
    val loaded: Boolean = false,
) {
    val isNew: Boolean get() = id == 0L
    val costCents: Long? get() = Money.parseToCents(costText)?.takeIf { it > 0 }
    val interval: BigDecimal? get() = intervalText.replace(',', '.').toBigDecimalOrNull()?.takeIf { it.signum() > 0 }

    /** Live preview of the monthly equivalent, null until inputs are valid. */
    val monthlyCents: Long?
        get() {
            val cost = costCents ?: return null
            val value = interval ?: return null
            return runCatching { Amortization.monthlyCostCents(cost, value, unit) }.getOrNull()
        }

    val canSave: Boolean get() = name.isNotBlank() && monthlyCents != null
}

class PeriodicEditorViewModel(
    private val container: AppContainer,
    handle: SavedStateHandle,
) : ViewModel() {
    private val route = handle.toRoute<PeriodicEditorRoute>()
    private val repo = container.periodicExpenseRepository

    private val _form = MutableStateFlow(PeriodicForm(startDate = container.today()))
    val form: StateFlow<PeriodicForm> = _form.asStateFlow()

    val mode: StateFlow<BudgetMode> = container.settingsRepository.settings.map { it.budgetMode }
        .stateIn(viewModelScope, SharingStarted.Eagerly, BudgetMode.SIMPLE)
    val currencyCode: StateFlow<String> = container.settingsRepository.settings.map { it.currencyCode }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "CAD")
    val categories: StateFlow<List<Category>> = container.categoryRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            val existing = if (route.id != 0L) repo.get(route.id) else null
            _form.value = existing?.let {
                PeriodicForm(
                    id = it.id,
                    name = it.name,
                    costText = Money.toInputString(it.totalCostCents),
                    intervalText = it.intervalValue.pretty(),
                    unit = it.intervalUnit,
                    categoryId = it.categoryId,
                    startDate = it.startDate,
                    lastPurchaseDate = it.lastPurchaseDate,
                    endDate = it.endDate,
                    note = it.note,
                    createdAtMillis = it.createdAtMillis,
                    loaded = true,
                )
            } ?: _form.value.copy(loaded = true)
        }
    }

    fun update(transform: (PeriodicForm) -> PeriodicForm) = _form.update(transform)

    fun save(onDone: () -> Unit) {
        val f = _form.value
        val cost = f.costCents ?: return
        val interval = f.interval ?: return
        viewModelScope.launch {
            repo.upsert(
                PeriodicExpense(
                    id = f.id,
                    name = f.name.trim(),
                    totalCostCents = cost,
                    categoryId = f.categoryId,
                    intervalValue = interval,
                    intervalUnit = f.unit,
                    startDate = f.startDate,
                    endDate = f.endDate,
                    lastPurchaseDate = f.lastPurchaseDate,
                    note = f.note.trim(),
                    createdAtMillis = if (f.isNew) container.clock.millis() else f.createdAtMillis,
                ),
            )
            onDone()
        }
    }

    /** Stop counting from next month (keeps history), or resume. */
    fun toggleStopped(onDone: () -> Unit) {
        val f = _form.value
        _form.value = f.copy(endDate = if (f.endDate == null) container.today() else null)
        save(onDone)
    }

    fun logPurchase(date: LocalDate, amountText: String, onDone: () -> Unit) {
        val f = _form.value
        val cents = Money.parseToCents(amountText)?.takeIf { it > 0 } ?: return
        viewModelScope.launch {
            repo.logPurchase(f.id, date, cents, container.clock.millis())
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        val id = _form.value.id
        viewModelScope.launch {
            if (id != 0L) repo.delete(id)
            onDone()
        }
    }
}
