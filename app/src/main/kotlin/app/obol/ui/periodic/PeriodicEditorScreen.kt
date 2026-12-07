@file:OptIn(ExperimentalMaterial3Api::class)

package app.obol.ui.periodic

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.obol.R
import app.obol.domain.budget.Amortization
import app.obol.domain.model.BudgetMode
import app.obol.domain.model.IntervalUnit
import app.obol.domain.money.Money
import app.obol.domain.money.MoneyFormatter
import app.obol.ui.components.AmountField
import app.obol.ui.components.CategoryChips
import app.obol.ui.components.DateField
import app.obol.ui.components.MoneyText
import app.obol.ui.components.SegmentedChoice
import app.obol.ui.components.rememberMoneyFormatter
import app.obol.ui.util.obolViewModel
import app.obol.ui.util.pretty
import app.obol.ui.util.unitLabel
import java.math.MathContext
import java.math.RoundingMode
import java.time.LocalDate

@Composable
fun PeriodicEditorScreen(onDone: () -> Unit) {
    val vm = obolViewModel { c, h -> PeriodicEditorViewModel(c, h) }
    val form by vm.form.collectAsStateWithLifecycle()
    val mode by vm.mode.collectAsStateWithLifecycle()
    val currency by vm.currencyCode.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val formatter = rememberMoneyFormatter(currency)
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var logging by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onDone) { Icon(Icons.Rounded.Close, stringResource(R.string.close)) }
                },
                title = { Text(stringResource(if (form.isNew) R.string.new_periodic else R.string.edit_periodic)) },
                actions = {
                    TextButton(onClick = { vm.save(onDone) }, enabled = form.canSave) {
                        Text(stringResource(R.string.save))
                    }
                },
            )
        },
    ) { padding ->
        if (!form.loaded) return@Scaffold
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = form.name,
                onValueChange = { v -> vm.update { it.copy(name = v) } },
                label = { Text(stringResource(R.string.item_name)) },
                placeholder = { Text(stringResource(R.string.item_name_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
            )
            AmountField(
                value = form.costText,
                onValueChange = { v -> vm.update { it.copy(costText = v) } },
                currencySymbol = formatter.symbol,
                label = stringResource(R.string.total_cost),
                isError = form.costText.isNotBlank() && form.costCents == null,
            )
            Text(stringResource(R.string.repeats_every), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(
                value = form.intervalText,
                onValueChange = { v -> vm.update { it.copy(intervalText = v.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(8)) } },
                label = { Text(stringResource(R.string.interval)) },
                placeholder = { Text("3.5") },
                suffix = { Text(unitLabel(form.unit)) },
                singleLine = true,
                isError = form.intervalText.isNotBlank() && form.interval == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
            )
            SegmentedChoice(
                options = IntervalUnit.entries,
                selected = form.unit,
                onSelect = { u -> vm.update { it.copy(unit = u) } },
                label = { unitLabel(it) },
            )
            MonthlyPreview(form, formatter)

            if (mode == BudgetMode.DETAILED) {
                Text(stringResource(R.string.category), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                CategoryChips(categories, form.categoryId, onSelect = { id -> vm.update { it.copy(categoryId = id) } })
            }
            DateField(
                label = stringResource(R.string.counts_from),
                date = form.startDate,
                onDateChange = { d -> vm.update { it.copy(startDate = d) } },
            )
            DateField(
                label = stringResource(R.string.last_purchased),
                date = form.lastPurchaseDate,
                placeholder = stringResource(R.string.optional),
                onDateChange = { d -> vm.update { it.copy(lastPurchaseDate = d) } },
            )
            OutlinedTextField(
                value = form.note,
                onValueChange = { v -> vm.update { it.copy(note = v) } },
                label = { Text(stringResource(R.string.note)) },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
            )

            AnimatedVisibility(visible = !form.isNew) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { logging = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                            Text(stringResource(R.string.log_purchase))
                        }
                        OutlinedButton(onClick = { vm.toggleStopped(onDone) }, modifier = Modifier.weight(1f)) {
                            Icon(
                                if (form.endDate == null) Icons.Rounded.PauseCircle else Icons.Rounded.PlayCircle,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp),
                            )
                            Text(stringResource(if (form.endDate == null) R.string.stop_tracking else R.string.resume_tracking))
                        }
                    }
                    Text(
                        stringResource(R.string.log_purchase_explainer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                        Text(stringResource(R.string.delete))
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_periodic_title)) },
            text = { Text(stringResource(R.string.delete_periodic_body)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; vm.delete(onDone) }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (logging) {
        LogPurchaseDialog(
            defaultAmount = form.costCents?.let(Money::toInputString).orEmpty(),
            symbol = formatter.symbol,
            onDismiss = { logging = false },
            onConfirm = { date, amount -> logging = false; vm.logPurchase(date, amount, onDone) },
        )
    }
}

/** "≈ $14.29 / month — $50.00 ÷ 3.5 months" */
@Composable
private fun MonthlyPreview(form: PeriodicForm, formatter: MoneyFormatter) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.counts_toward_budget),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            AnimatedContent(
                targetState = form.monthlyCents,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "preview",
            ) { monthly ->
                Row(verticalAlignment = Alignment.Bottom) {
                    if (monthly == null) {
                        Text("—", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    } else {
                        MoneyText(monthly, formatter, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        Text(
                            stringResource(R.string.per_month),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                        )
                    }
                }
            }
            val cost = form.costCents
            val interval = form.interval
            if (cost != null && interval != null) {
                val months = Amortization.toMonths(interval, form.unit)
                    .round(MathContext(4, RoundingMode.HALF_EVEN))
                Text(
                    stringResource(R.string.amortization_formula, formatter.format(cost), months.pretty()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
    }
}

@Composable
private fun LogPurchaseDialog(
    defaultAmount: String,
    symbol: String,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, String) -> Unit,
) {
    var date by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var amount by rememberSaveable { mutableStateOf(defaultAmount) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.log_purchase)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.log_purchase_dialog_body), style = MaterialTheme.typography.bodyMedium)
                AmountField(value = amount, onValueChange = { amount = it }, currencySymbol = symbol, label = stringResource(R.string.amount))
                DateField(label = stringResource(R.string.date), date = date, onDateChange = { date = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(date, amount) }, enabled = Money.parseToCents(amount)?.let { it > 0 } == true) {
                Text(stringResource(R.string.log))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
