package app.obol.ui.overview

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.obol.R
import app.obol.domain.budget.MonthSummary
import app.obol.domain.budget.Pace
import app.obol.domain.model.BudgetMode
import app.obol.domain.money.MoneyFormatter
import app.obol.ui.components.AnimatedMoneyText
import app.obol.ui.components.BudgetBar
import app.obol.ui.components.CategoryBadge
import app.obol.ui.components.EmptyState
import app.obol.ui.components.MiniBar
import app.obol.ui.components.MoneyText
import app.obol.ui.components.MonthSwitcher
import app.obol.ui.components.SectionHeader
import app.obol.ui.components.TransactionListItem
import app.obol.ui.components.rememberMoneyFormatter
import app.obol.ui.theme.UncategorizedColor
import app.obol.ui.theme.categoryColor
import app.obol.ui.util.obolViewModel

@Composable
fun OverviewScreen(
    onAddTransaction: (income: Boolean) -> Unit,
    onOpenTransaction: (Long) -> Unit,
    onSeeAllActivity: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val vm = obolViewModel { c, _ -> OverviewViewModel(c) }
    val state by vm.state.collectAsStateWithLifecycle()
    val formatter = rememberMoneyFormatter(state.currencyCode)
    val listState = rememberLazyListState()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onAddTransaction(false) },
                expanded = fabExpanded,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.add)) },
            )
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 96.dp),
        ) {
            item(key = "month") {
                MonthSwitcher(
                    month = state.month,
                    onPrevious = vm::previousMonth,
                    onNext = vm::nextMonth,
                    onToday = vm::currentMonth,
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                )
            }
            val summary = state.summary ?: return@LazyColumn
            item(key = "hero") {
                HeroCard(summary, state.isCurrentMonth, formatter, onOpenSettings)
            }
            item(key = "stats") {
                StatsRow(summary, state.mode, formatter)
            }
            if (state.mode == BudgetMode.DETAILED && state.categories.isNotEmpty()) {
                item(key = "catHeader") { SectionHeader(stringResource(R.string.by_category)) }
                items(state.categories, key = { "cat-${it.category?.id ?: "none"}" }) { row ->
                    CategoryRowItem(row, summary.capCents, formatter, Modifier.animateItem())
                }
            }
            item(key = "recentHeader") {
                Row(
                    Modifier.fillMaxWidth().padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionHeader(stringResource(R.string.recent), Modifier.weight(1f))
                    if (state.recent.isNotEmpty()) {
                        TextButton(onClick = onSeeAllActivity, modifier = Modifier.padding(top = 16.dp)) {
                            Text(stringResource(R.string.see_all))
                        }
                    }
                }
            }
            if (state.recent.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        title = stringResource(R.string.empty_month_title),
                        body = stringResource(R.string.empty_month_body),
                    )
                }
            } else {
                items(state.recent, key = { "tx-${it.transaction.id}" }) { row ->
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
private fun HeroCard(
    summary: MonthSummary,
    isCurrentMonth: Boolean,
    formatter: MoneyFormatter,
    onOpenSettings: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (summary.capCents <= 0) {
                Text(stringResource(R.string.spent_this_month), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AnimatedMoneyText(summary.totalSpentCents, formatter, style = MaterialTheme.typography.displayMedium)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.no_budget_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(onClick = onOpenSettings) { Text(stringResource(R.string.set_budget)) }
                return@Column
            }

            val over = summary.remainingCents < 0
            AnimatedContent(over, label = "leftLabel") { isOver ->
                Text(
                    stringResource(if (isOver) R.string.over_budget_by else R.string.left_to_spend),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedMoneyText(
                cents = kotlin.math.abs(summary.remainingCents),
                formatter = formatter,
                style = MaterialTheme.typography.displayMedium,
                color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                stringResource(R.string.of_budget, formatter.formatCompact(summary.capCents)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            BudgetBar(
                amortizedFraction = summary.amortizedFraction,
                oneOffFraction = summary.spentFraction - summary.amortizedFraction,
                paceFraction = if (isCurrentMonth) (summary.expectedByNowCents.toDouble() / summary.capCents).toFloat() else null,
                overBudget = over,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot(MaterialTheme.colorScheme.primary, stringResource(R.string.one_off), summary.oneOffSpentCents, formatter)
                LegendDot(MaterialTheme.colorScheme.tertiary, stringResource(R.string.amortized), summary.amortizedCents, formatter)
            }
            Spacer(Modifier.height(12.dp))
            PaceLine(summary, isCurrentMonth, formatter)
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String, cents: Long, formatter: MoneyFormatter) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        MoneyText(cents, formatter, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun PaceLine(summary: MonthSummary, isCurrentMonth: Boolean, formatter: MoneyFormatter) {
    val (title, color) = when (summary.pace) {
        Pace.UNDER -> stringResource(R.string.pace_under) to MaterialTheme.colorScheme.primary
        Pace.ON_TRACK -> stringResource(R.string.pace_on_track) to MaterialTheme.colorScheme.primary
        Pace.OVER -> stringResource(R.string.pace_over) to MaterialTheme.colorScheme.tertiary
        Pace.EXCEEDED -> stringResource(R.string.pace_exceeded) to MaterialTheme.colorScheme.error
        Pace.NO_BUDGET -> "" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    val detail = when {
        !isCurrentMonth && summary.daysRemaining == 0 ->
            stringResource(R.string.month_closed, formatter.format(summary.totalSpentCents))
        !isCurrentMonth -> stringResource(R.string.month_upcoming)
        summary.dailyAllowanceCents > 0 -> pluralStringResource(
            R.plurals.daily_allowance,
            summary.daysRemaining,
            formatter.format(summary.dailyAllowanceCents),
            summary.daysRemaining,
        )
        else -> stringResource(R.string.projected, formatter.format(summary.projectedCents))
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (isCurrentMonth && title.isNotEmpty()) {
            AnimatedContent(title, label = "pace") {
                Text(it, style = MaterialTheme.typography.titleSmall, color = color)
            }
        }
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (isCurrentMonth && summary.dailyAllowanceCents > 0) {
            Text(
                stringResource(R.string.projected, formatter.format(summary.projectedCents)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatsRow(summary: MonthSummary, mode: BudgetMode, formatter: MoneyFormatter) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (mode == BudgetMode.SIMPLE) {
            StatTile(stringResource(R.string.money_in), summary.incomeCents, formatter, Modifier.weight(1f), MaterialTheme.colorScheme.primary)
            StatTile(stringResource(R.string.money_out), summary.totalSpentCents, formatter, Modifier.weight(1f))
            StatTile(stringResource(R.string.net), summary.incomeCents - summary.totalSpentCents, formatter, Modifier.weight(1f), signed = true)
        } else {
            StatTile(stringResource(R.string.one_off), summary.oneOffSpentCents, formatter, Modifier.weight(1f))
            StatTile(stringResource(R.string.amortized), summary.amortizedCents, formatter, Modifier.weight(1f), MaterialTheme.colorScheme.tertiary)
            StatTile(stringResource(R.string.income), summary.incomeCents, formatter, Modifier.weight(1f), MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    cents: Long,
    formatter: MoneyFormatter,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.onSurface,
    signed: Boolean = false,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            MoneyText(
                cents = cents,
                formatter = formatter,
                compact = !signed,
                signed = signed && cents != 0L,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
            )
        }
    }
}

@Composable
private fun CategoryRowItem(row: CategoryRow, capCents: Long, formatter: MoneyFormatter, modifier: Modifier = Modifier) {
    var expanded by rememberSaveable(row.category?.id) { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "chevron")
    val color = row.category?.let { categoryColor(it.colorIndex) } ?: UncategorizedColor
    val name = row.category?.name ?: stringResource(R.string.uncategorized)

    Column(
        modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryBadge(row.category, size = 36.dp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                MiniBar(row.relativeFraction, color)
            }
            MoneyText(row.spend.totalCents, formatter, style = MaterialTheme.typography.titleMedium)
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = null,
                modifier = Modifier.padding(start = 4.dp).rotate(rotation),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(Modifier.padding(start = 48.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                DetailLine(
                    pluralStringResource(R.plurals.one_off_count, row.spend.transactionCount, row.spend.transactionCount),
                    row.spend.oneOffCents,
                    formatter,
                )
                if (row.spend.amortizedCents > 0) {
                    DetailLine(stringResource(R.string.amortized_monthly), row.spend.amortizedCents, formatter)
                }
                if (capCents > 0) {
                    val percent = (row.spend.totalCents * 100 / capCents)
                    Text(
                        stringResource(R.string.percent_of_budget, percent),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, cents: Long, formatter: MoneyFormatter) {
    Row(Modifier.fillMaxWidth().padding(end = 28.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        MoneyText(cents, formatter, style = MaterialTheme.typography.bodySmall)
    }
}
