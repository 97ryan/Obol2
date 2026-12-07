package app.obol.ui.transaction

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import app.obol.di.AppContainer
import app.obol.domain.model.BudgetMode
import app.obol.domain.model.Category
import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
import app.obol.domain.money.Money
import app.obol.ui.navigation.TransactionEditorRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TransactionForm(
    val id: Long = 0,
    val amountText: String = "",
    val type: TransactionType = TransactionType.EXPENSE,
    val categoryId: Long? = null,
    val note: String = "",
    val date: LocalDate = LocalDate.now(),
    val createdAtMillis: Long = 0,
    val periodicExpenseId: Long? = null,
    val periodicName: String? = null,
    val loaded: Boolean = false,
) {
    val isNew: Boolean get() = id == 0L
    val amountCents: Long? get() = Money.parseToCents(amountText)?.takeIf { it > 0 }
    val canSave: Boolean get() = amountCents != null
}

class TransactionEditorViewModel(
    private val container: AppContainer,
    handle: SavedStateHandle,
) : ViewModel() {
    private val route = handle.toRoute<TransactionEditorRoute>()
    private val repo = container.transactionRepository

    private val _form = MutableStateFlow(
        TransactionForm(
            type = if (route.income) TransactionType.INCOME else TransactionType.EXPENSE,
            date = defaultDate(),
        ),
    )
    val form: StateFlow<TransactionForm> = _form.asStateFlow()

    val mode: StateFlow<BudgetMode> = container.settingsRepository.settings.map { it.budgetMode }
        .stateIn(viewModelScope, SharingStarted.Eagerly, BudgetMode.SIMPLE)
    val currencyCode: StateFlow<String> = container.settingsRepository.settings.map { it.currencyCode }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "CAD")
    val categories: StateFlow<List<Category>> = container.categoryRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            val existing = if (route.id != 0L) repo.get(route.id) else null
            _form.value = existing?.let { t ->
                TransactionForm(
                    id = t.id,
                    amountText = Money.toInputString(t.amountCents),
                    type = t.type,
                    categoryId = t.categoryId,
                    note = t.note,
                    date = t.date,
                    createdAtMillis = t.createdAtMillis,
                    periodicExpenseId = t.periodicExpenseId,
                    periodicName = t.periodicExpenseId?.let { container.periodicExpenseRepository.get(it)?.name },
                    loaded = true,
                )
            } ?: _form.value.copy(loaded = true)
        }
    }

    /**
     * New entries default to today, unless the user is browsing another
     * month — then the first day of that month, so it lands where they look.
     */
    private fun defaultDate(): LocalDate {
        val today = container.today()
        val month = container.selectedMonth.value
        return if (month.atDay(1) <= today && today <= month.atEndOfMonth()) today else month.atDay(1)
    }

    fun update(transform: (TransactionForm) -> TransactionForm) = _form.update(transform)

    fun save(onDone: () -> Unit) {
        val f = _form.value
        val cents = f.amountCents ?: return
        viewModelScope.launch {
            repo.upsert(
                Transaction(
                    id = f.id,
                    amountCents = cents,
                    type = f.type,
                    // Income isn't budgeted by category.
                    categoryId = if (f.type == TransactionType.INCOME) null else f.categoryId,
                    note = f.note.trim(),
                    date = f.date,
                    createdAtMillis = if (f.isNew) container.clock.millis() else f.createdAtMillis,
                    periodicExpenseId = f.periodicExpenseId,
                ),
            )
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
