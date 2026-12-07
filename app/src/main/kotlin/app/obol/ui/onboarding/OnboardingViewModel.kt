package app.obol.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.obol.domain.model.BudgetMode
import app.obol.domain.money.Money
import app.obol.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingState(
    val step: Int = 0,
    val currencyCode: String = "CAD",
    val capText: String = "",
    val mode: BudgetMode = BudgetMode.SIMPLE,
) {
    val capCents: Long? get() = Money.parseToCents(capText)
    val canContinue: Boolean get() = step != 1 || capText.isBlank() || capCents != null

    companion object {
        const val LAST_STEP = 2
    }
}

class OnboardingViewModel(private val settings: SettingsRepository) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val current = settings.settings.first()
            _state.update { it.copy(currencyCode = current.currencyCode, mode = current.budgetMode) }
        }
    }

    fun next() = _state.update { it.copy(step = (it.step + 1).coerceAtMost(OnboardingState.LAST_STEP)) }
    fun back() = _state.update { it.copy(step = (it.step - 1).coerceAtLeast(0)) }
    fun setCurrency(code: String) = _state.update { it.copy(currencyCode = code) }
    fun setCapText(text: String) = _state.update { it.copy(capText = text) }
    fun setMode(mode: BudgetMode) = _state.update { it.copy(mode = mode) }

    fun finish(onDone: () -> Unit) {
        val s = _state.value
        viewModelScope.launch {
            settings.setCurrency(s.currencyCode)
            settings.setMonthlyCap(s.capCents ?: 0L)
            settings.setBudgetMode(s.mode)
            settings.setOnboardingComplete(true)
            onDone()
        }
    }
}
