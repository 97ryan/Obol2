package app.obol.ui.navigation

import kotlinx.serialization.Serializable

/*
 * Navigation graph (type-safe routes)
 *
 *   Onboarding ──(finish)──► Overview ◄─┐
 *                                       ├── bottom bar: Overview · Activity · Periodic · Settings
 *   Overview / Activity ──► TransactionEditor(id?)
 *   Periodic            ──► PeriodicEditor(id?)
 *   Settings            ──► Categories, Changelog
 */

@Serializable data object OnboardingRoute
@Serializable data object OverviewRoute
@Serializable data object ActivityRoute
@Serializable data object PeriodicRoute
@Serializable data object SettingsRoute
@Serializable data object CategoriesRoute
@Serializable data object ChangelogRoute

/** id = 0 creates a new transaction; [income] pre-selects the Income type. */
@Serializable data class TransactionEditorRoute(val id: Long = 0L, val income: Boolean = false)

/** id = 0 creates a new periodic expense. */
@Serializable data class PeriodicEditorRoute(val id: Long = 0L)
