package app.obol.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.obol.R
import app.obol.domain.model.BudgetMode
import app.obol.domain.model.TransactionType
import app.obol.domain.money.MoneyFormatter
import app.obol.ui.overview.TransactionRow

/**
 * One transaction. Logged purchases of periodic items are marked
 * "Amortized" and their amount is muted to show they don't count again
 * against this month's budget.
 */
@Composable
fun TransactionListItem(
    row: TransactionRow,
    mode: BudgetMode,
    formatter: MoneyFormatter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
) {
    val t = row.transaction
    val income = t.type == TransactionType.INCOME
    val title = when {
        t.note.isNotBlank() -> t.note
        income -> stringResource(R.string.income)
        mode == BudgetMode.DETAILED -> row.category?.name ?: stringResource(R.string.uncategorized)
        else -> stringResource(R.string.expense)
    }
    val subtitle = buildList {
        if (mode == BudgetMode.DETAILED && !income && t.note.isNotBlank()) {
            add(row.category?.name ?: stringResource(R.string.uncategorized))
        }
        supporting?.let(::add)
    }.joinToString(" · ")

    ListItem(
        modifier = modifier.clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
            when {
                income -> IconBadge(Icons.Rounded.SouthWest, MaterialTheme.colorScheme.primary)
                mode == BudgetMode.DETAILED -> CategoryBadge(row.category)
                else -> IconBadge(Icons.Rounded.NorthEast, MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        headlineContent = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = when {
            t.isAmortizedPurchase -> {
                {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            Icons.Rounded.Autorenew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            stringResource(R.string.amortized_purchase_label),
                            color = MaterialTheme.colorScheme.tertiary,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            subtitle.isNotBlank() -> { { Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
            else -> null
        },
        trailingContent = {
            MoneyText(
                cents = if (income) t.amountCents else -t.amountCents,
                formatter = formatter,
                signed = true,
                style = MaterialTheme.typography.titleMedium,
                color = when {
                    income -> MaterialTheme.colorScheme.primary
                    t.isAmortizedPurchase -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.onSurface
                },
            )
        },
    )
}
