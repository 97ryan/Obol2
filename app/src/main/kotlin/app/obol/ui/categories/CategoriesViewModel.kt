package app.obol.ui.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.obol.di.AppContainer
import app.obol.domain.model.Category
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CategoriesViewModel(container: AppContainer) : ViewModel() {
    private val repo = container.categoryRepository

    val categories: StateFlow<List<Category>?> =
        repo.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun save(category: Category) = viewModelScope.launch { repo.upsert(category.copy(name = category.name.trim())) }
    fun setHidden(category: Category, hidden: Boolean) = viewModelScope.launch { repo.setHidden(category.id, hidden) }
    fun delete(category: Category) = viewModelScope.launch { repo.delete(category.id) }
}
