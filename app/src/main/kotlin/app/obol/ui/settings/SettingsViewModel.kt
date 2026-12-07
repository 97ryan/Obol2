package app.obol.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.obol.data.backup.ImportResult
import app.obol.di.AppContainer
import app.obol.domain.model.AccentPalette
import app.obol.domain.model.BudgetMode
import app.obol.domain.model.ThemeMode
import app.obol.domain.model.UserSettings
import app.obol.domain.portability.ImportException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One-off feedback shown in a snackbar. */
sealed interface SettingsMessage {
    data object Exported : SettingsMessage
    data class Imported(val result: ImportResult) : SettingsMessage
    data class Failed(val reason: String?) : SettingsMessage
}

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.settingsRepository
    private val backup = container.backupManager

    val settings: StateFlow<UserSettings?> =
        repo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _messages = Channel<SettingsMessage>(Channel.BUFFERED)
    val messages: Flow<SettingsMessage> = _messages.receiveAsFlow()

    fun setCap(cents: Long) = launch { repo.setMonthlyCap(cents) }
    fun setMode(mode: BudgetMode) = launch { repo.setBudgetMode(mode) }
    fun setCurrency(code: String) = launch { repo.setCurrency(code) }
    fun setThemeMode(mode: ThemeMode) = launch { repo.setThemeMode(mode) }
    fun setAmoled(enabled: Boolean) = launch { repo.setAmoledBlack(enabled) }
    fun setAccent(accent: AccentPalette) = launch { repo.setAccent(accent) }

    fun suggestedName(extension: String) = backup.suggestedFileName(extension)

    fun exportJson(uri: Uri) = io { backup.exportJson(uri); SettingsMessage.Exported }
    fun exportCsv(uri: Uri) = io { backup.exportCsv(uri); SettingsMessage.Exported }
    fun importJson(uri: Uri) = io { SettingsMessage.Imported(backup.importJson(uri)) }
    fun importCsv(uri: Uri) = io { SettingsMessage.Imported(backup.importCsv(uri)) }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    private fun io(block: suspend () -> SettingsMessage) {
        viewModelScope.launch {
            val message = try {
                block()
            } catch (e: ImportException) {
                SettingsMessage.Failed(e.message)
            } catch (e: Exception) {
                SettingsMessage.Failed(e.localizedMessage)
            }
            _messages.send(message)
        }
    }
}
