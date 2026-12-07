package app.obol.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.obol.R
import java.util.Currency
import java.util.Locale

/** Most-used currencies are pinned to the top; everything else follows A–Z. */
private val POPULAR = listOf("CAD", "USD", "EUR", "GBP", "JPY", "AUD", "CHF", "MXN", "INR", "CNY")

data class CurrencyOption(val code: String, val name: String, val symbol: String)

fun currencyOption(code: String, locale: Locale = Locale.getDefault()): CurrencyOption {
    val c = runCatching { Currency.getInstance(code) }.getOrElse { Currency.getInstance("CAD") }
    return CurrencyOption(c.currencyCode, c.getDisplayName(locale).replaceFirstChar { it.titlecase(locale) }, c.getSymbol(locale))
}

private fun allCurrencies(locale: Locale): List<CurrencyOption> {
    val all = Currency.getAvailableCurrencies()
        .map { currencyOption(it.currencyCode, locale) }
        // Drop precious metals, test and fund codes ("XAU", "XTS", …).
        .filterNot { it.code.startsWith("X") && it.code !in setOf("XAF", "XOF", "XCD", "XPF") }
    val popular = POPULAR.mapNotNull { code -> all.firstOrNull { it.code == code } }
    return popular + (all - popular.toSet()).sortedBy { it.name.lowercase(locale) }
}

@Composable
fun CurrencyPickerDialog(
    selectedCode: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val locale = Locale.getDefault()
    val options = remember(locale) { allCurrencies(locale) }
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(query, options) {
        val q = query.trim()
        if (q.isEmpty()) options
        else options.filter { it.code.contains(q, ignoreCase = true) || it.name.contains(q, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.currency)) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text(stringResource(R.string.search_currencies)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                )
                LazyColumn(Modifier.heightIn(max = 400.dp).padding(top = 8.dp)) {
                    items(filtered, key = { it.code }) { option ->
                        ListItem(
                            headlineContent = { Text(option.name) },
                            supportingContent = { Text("${option.code} · ${option.symbol}") },
                            trailingContent = {
                                if (option.code == selectedCode) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { onSelect(option.code) },
                        )
                        if (option.code == POPULAR.last() && query.isBlank()) HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
