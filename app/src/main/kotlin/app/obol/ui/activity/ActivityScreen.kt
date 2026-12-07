@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package app.obol.ui.activity

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.obol.R
import app.obol.ui.components.EmptyState
import app.obol.ui.components.MoneyText
import app.obol.ui.components.MonthSwitcher
import app.obol.ui.components.TransactionListItem
import app.obol.ui.components.rememberMoneyFormatter
import app.obol.ui.util.dayHeader
import app.obol.ui.util.obolViewModel

@Composable
fun ActivityScreen(
    onAddTransaction: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
) {
    val vm = obolViewModel { c, _ -> ActivityViewModel(c) }
    val state by vm.state.collectAsStateWithLifecycle()
    val formatter = rememberMoneyFormatter(state.currencyCode)
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.nav_activity)) },
                scrollBehavior = scroll,
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddTransaction) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.add_transaction))
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 88.dp),
        ) {
            item(key = "month") {
                MonthSwitcher(
                    month = state.month,
                    onPrevious = vm::previousMonth,
                    onNext = vm::nextMonth,
                    onToday = vm::currentMonth,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
            item(key = "totals") {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Totals(stringResource(R.string.money_out), state.totalOutCents, formatter)
                    Totals(stringResource(R.string.money_in), state.totalInCents, formatter)
                }
            }
            item(key = "filters") {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ActivityFilter.entries.forEach { f ->
                        FilterChip(
                            selected = state.filter == f,
                            onClick = { vm.setFilter(f) },
                            label = {
                                Text(
                                    stringResource(
                                        when (f) {
                                            ActivityFilter.ALL -> R.string.filter_all
                                            ActivityFilter.EXPENSES -> R.string.filter_expenses
                                            ActivityFilter.INCOME -> R.string.filter_income
                                        },
                                    ),
                                )
                            },
                        )
                    }
                }
            }
            if (!state.loading && state.days.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        title = stringResource(R.string.empty_month_title),
                        body = stringResource(R.string.empty_month_body),
                    )
                }
            }
            state.days.forEach { day ->
                stickyHeader(key = "day-${day.date}") {
                    Surface(color = MaterialTheme.colorScheme.surface) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                dayHeader(day.date, state.today),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            MoneyText(
                                day.netCents,
                                formatter,
                                signed = true,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                items(day.rows, key = { "tx-${it.transaction.id}" }) { row ->
                    TransactionListItem(
                        row = row,
                        mode = state.mode,
                        formatter = formatter,
                        onClick = { onOpenTransaction(row.transaction.id) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun Totals(label: String, cents: Long, formatter: app.obol.domain.money.MoneyFormatter) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        MoneyText(cents, formatter, style = MaterialTheme.typography.titleSmall)
    }
}
