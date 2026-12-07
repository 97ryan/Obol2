package app.obol.ui.util

import androidx.compose.runtime.Composable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.obol.ObolApplication
import app.obol.di.AppContainer

/**
 * Creates a ViewModel scoped to the current navigation entry, handing it the
 * app's [AppContainer] and the entry's [SavedStateHandle] (which carries the
 * type-safe route arguments).
 */
@Composable
inline fun <reified VM : ViewModel> obolViewModel(
    crossinline create: (container: AppContainer, handle: SavedStateHandle) -> VM,
): VM = viewModel(
    factory = viewModelFactory {
        initializer {
            val app = this[APPLICATION_KEY] as ObolApplication
            create(app.container, createSavedStateHandle())
        }
    },
)
