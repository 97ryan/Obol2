@file:OptIn(ExperimentalMaterial3Api::class)

package app.obol.ui.periodic

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.obol.R
import app.obol.domain.model.BudgetMode
import app.obol.domain.money.MoneyFormatter
import app.obol.ui.components.AnimatedMoneyText
import app.obol.ui.components.CategoryBadge
import app.obol.ui.components.EmptyState
import app.obol.ui.components.IconBadge
import app.obol.ui.components.MoneyText
import app.obol.ui.components.SectionHeader
import app.obol.ui.components.rememberMoneyFormatter
import app.obol.ui.util.dueLabel
import app.obol.ui.util.intervalLabel
import app.obol.ui.util.obolViewModel

@Composable
fun PeriodicScreen(onAdd: () -> Unit, onOpen: (Long) -> Unit) {
    val vm = obolViewModel { c, _ -> PeriodicViewModel(c) }
    val state by vm.state.collectAsStateWithLifecycle()
    val formatter = rememberMoneyFormatter(state.currencyCode)
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(title = { Text(stringResource(R.string.nav_periodic)) }, scrollBehavior = scroll)
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.add_periodic)) },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 96.dp),
        ) {
            item(key = "summary") {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    shape = MaterialTheme.shapes.extraLarge,
                ) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(R.string.amortized_per_month),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        AnimatedMoneyText(
                            state.monthlyTotalCents,
                            formatter,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        Text(
                            stringResource(R.string.amortized_explainer, formatter.format(state.yearlyTotalCents)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }
            if (!state.loading && state.active.isEmpty() && state.stopped.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        icon = Icons.Rounded.Autorenew,
                        title = stringResource(R.string.empty_periodic_title),
                        body = stringResource(R.string.empty_periodic_body),
                    )
                }
            }
            items(state.active, key = { "p-${it.expense.id}" }) { row ->
                PeriodicListItem(row, state.mode, formatter, onClick = { onOpen(row.expense.id) }, modifier = Modifier.animateItem())
            }
            if (state.stopped.isNotEmpty()) {
                item(key = "stoppedHeader") { SectionHeader(stringResource(R.string.stopped)) }
                items(state.stopped, key = { "p-${it.expense.id}" }) { row ->
                    PeriodicListItem(
                        row, state.mode, formatter,
                        onClick = { onOpen(row.expense.id) },
                        modifier = Modifier.animateItem().alpha(0.6f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodicListItem(
    row: PeriodicRow,
    mode: BudgetMode,
    formatter: MoneyFormatter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val e = row.expense
    ListItem(
        modifier = modifier.clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
            if (mode == BudgetMode.DETAILED) {
                CategoryBadge(row.category)
            } else {
                IconBadge(Icons.Rounded.Autorenew, MaterialTheme.colorScheme.tertiary)
            }
        },
        headlineContent = { Text(e.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Column {
                Text("${formatter.format(e.totalCostCents)} ${intervalLabel(e.intervalValue, e.intervalUnit)}")
                if (e.isActive) {
                    Text(
                        dueLabel(row.daysUntilDue),
                        color = if (row.daysUntilDue < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        trailingContent = {
            Column(horizontalAlignment = Alignment.End) {
                MoneyText(row.monthlyCents, formatter, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)
                Text(stringResource(R.string.per_month_short), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}
