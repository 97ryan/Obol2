package app.obol.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.obol.domain.model.AccentPalette
import app.obol.domain.model.BudgetMode
import app.obol.domain.model.ThemeMode
import app.obol.domain.model.UserSettings
import app.obol.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class DataStoreSettingsRepository(
    private val store: DataStore<Preferences>,
    private val defaultCurrencyCode: String,
) : SettingsRepository {

    private object Keys {
        val currency = stringPreferencesKey("currency_code")
        val mode = stringPreferencesKey("budget_mode")
        val cap = longPreferencesKey("monthly_cap_cents")
        val theme = stringPreferencesKey("theme_mode")
        val amoled = booleanPreferencesKey("amoled_black")
        val accent = stringPreferencesKey("accent_palette")
        val onboarded = booleanPreferencesKey("onboarding_complete")
    }

    override val settings: Flow<UserSettings> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            UserSettings(
                currencyCode = p[Keys.currency] ?: defaultCurrencyCode,
                budgetMode = p[Keys.mode].toEnum(BudgetMode.SIMPLE),
                monthlyCapCents = p[Keys.cap] ?: 0L,
                themeMode = p[Keys.theme].toEnum(ThemeMode.SYSTEM),
                amoledBlack = p[Keys.amoled] ?: false,
                accent = p[Keys.accent].toEnum(AccentPalette.DYNAMIC),
                onboardingComplete = p[Keys.onboarded] ?: false,
            )
        }

    override suspend fun setCurrency(code: String) = set(Keys.currency, code)
    override suspend fun setBudgetMode(mode: BudgetMode) = set(Keys.mode, mode.name)
    override suspend fun setMonthlyCap(cents: Long) = set(Keys.cap, cents.coerceAtLeast(0))
    override suspend fun setThemeMode(mode: ThemeMode) = set(Keys.theme, mode.name)
    override suspend fun setAmoledBlack(enabled: Boolean) = set(Keys.amoled, enabled)
    override suspend fun setAccent(accent: AccentPalette) = set(Keys.accent, accent.name)
    override suspend fun setOnboardingComplete(complete: Boolean) = set(Keys.onboarded, complete)

    private suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        store.edit { it[key] = value }
    }

    private inline fun <reified E : Enum<E>> String?.toEnum(default: E): E =
        this?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default
}
