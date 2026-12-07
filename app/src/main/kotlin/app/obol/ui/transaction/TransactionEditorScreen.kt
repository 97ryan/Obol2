@file:OptIn(ExperimentalMaterial3Api::class)

package app.obol.ui.transaction

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.obol.R
import app.obol.domain.model.BudgetMode
import app.obol.domain.model.TransactionType
import app.obol.ui.components.AmountField
import app.obol.ui.components.CategoryChips
import app.obol.ui.components.DateField
import app.obol.ui.components.SegmentedChoice
import app.obol.ui.components.rememberMoneyFormatter
import app.obol.ui.util.obolViewModel

@Composable
fun TransactionEditorScreen(onDone: () -> Unit) {
    val vm = obolViewModel { c, h -> TransactionEditorViewModel(c, h) }
    val form by vm.form.collectAsStateWithLifecycle()
    val mode by vm.mode.collectAsStateWithLifecycle()
    val currency by vm.currencyCode.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val formatter = rememberMoneyFormatter(currency)
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val amountFocus = remember { FocusRequester() }

    // Jump straight to the amount for new entries: fewest taps to log.
    LaunchedEffect(form.loaded) {
        if (form.loaded && form.isNew) runCatching { amountFocus.requestFocus() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onDone) { Icon(Icons.Rounded.Close, stringResource(R.string.close)) }
                },
                title = { Text(stringResource(if (form.isNew) R.string.new_transaction else R.string.edit_transaction)) },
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
            if (form.periodicExpenseId == null) {
                SegmentedChoice(
                    options = TransactionType.entries,
                    selected = form.type,
                    onSelect = { t -> vm.update { it.copy(type = t) } },
                    label = { stringResource(if (it == TransactionType.EXPENSE) R.string.expense else R.string.income) },
                )
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                    ListItem(
                        leadingContent = { Icon(Icons.Rounded.Autorenew, contentDescription = null) },
                        headlineContent = { Text(form.periodicName ?: stringResource(R.string.nav_periodic)) },
                        supportingContent = { Text(stringResource(R.string.amortized_purchase_explainer)) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
            }
            AmountField(
                value = form.amountText,
                onValueChange = { v -> vm.update { it.copy(amountText = v) } },
                currencySymbol = formatter.symbol,
                label = stringResource(R.string.amount),
                large = true,
                modifier = Modifier.focusRequester(amountFocus),
            )
            AnimatedVisibility(
                visible = mode == BudgetMode.DETAILED && form.type == TransactionType.EXPENSE,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.category),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    CategoryChips(categories, form.categoryId, onSelect = { id -> vm.update { it.copy(categoryId = id) } })
                }
            }
            DateField(
                label = stringResource(R.string.date),
                date = form.date,
                onDateChange = { d -> vm.update { it.copy(date = d) } },
            )
            OutlinedTextField(
                value = form.note,
                onValueChange = { v -> vm.update { it.copy(note = v.take(200)) } },
                label = { Text(stringResource(R.string.note)) },
                placeholder = { Text(stringResource(R.string.optional)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
            )
            if (!form.isNew) {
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

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_transaction_title)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; vm.delete(onDone) }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
