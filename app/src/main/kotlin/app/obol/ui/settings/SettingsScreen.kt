@file:OptIn(ExperimentalMaterial3Api::class)

package app.obol.ui.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.obol.BuildConfig
import app.obol.R
import app.obol.data.backup.ImportResult
import app.obol.domain.model.AccentPalette
import app.obol.domain.model.BudgetMode
import app.obol.domain.model.ThemeMode
import app.obol.domain.money.Money
import app.obol.ui.components.AmountField
import app.obol.ui.components.CurrencyPickerDialog
import app.obol.ui.components.SectionHeader
import app.obol.ui.components.SegmentedChoice
import app.obol.ui.components.currencyOption
import app.obol.ui.components.rememberMoneyFormatter
import app.obol.ui.theme.isDarkTheme
import app.obol.ui.theme.supportsDynamicColor
import app.obol.ui.theme.swatchColor
import app.obol.ui.util.obolViewModel

private const val SOURCE_URL = "https://github.com/97ryan/Obol2"
private const val LICENSE_URL = "https://www.gnu.org/licenses/gpl-3.0.html"

@Composable
fun SettingsScreen(onOpenCategories: () -> Unit, onOpenChangelog: () -> Unit) {
    val vm = obolViewModel { c, _ -> SettingsViewModel(c) }
    val settings = vm.settings.collectAsStateWithLifecycle().value ?: return
    val formatter = rememberMoneyFormatter(settings.currencyCode)
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var editingCap by rememberSaveable { mutableStateOf(false) }
    var pickingCurrency by rememberSaveable { mutableStateOf(false) }
    var confirmRestore by rememberSaveable { mutableStateOf(false) }

    val exportJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(vm::exportJson)
    }
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(vm::exportCsv)
    }
    val importJson = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(vm::importJson)
    }
    val importCsv = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(vm::importCsv)
    }

    val exportedText = stringResource(R.string.export_done)
    val failedText = stringResource(R.string.import_failed)
    val res = context.resources
    LaunchedEffect(vm) {
        vm.messages.collect { message ->
            val text = when (message) {
                SettingsMessage.Exported -> exportedText
                is SettingsMessage.Failed -> message.reason ?: failedText
                is SettingsMessage.Imported -> when (val r = message.result) {
                    is ImportResult.Restored -> res.getQuantityString(R.plurals.restored_count, r.transactions, r.transactions, r.periodic)
                    is ImportResult.Appended -> buildString {
                        append(res.getQuantityString(R.plurals.imported_count, r.transactions, r.transactions))
                        if (r.skippedLines.isNotEmpty()) {
                            append(" ")
                            append(res.getQuantityString(R.plurals.skipped_lines, r.skippedLines.size, r.skippedLines.size))
                        }
                    }
                }
            }
            snackbar.showSnackbar(text)
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = { LargeTopAppBar(title = { Text(stringResource(R.string.nav_settings)) }, scrollBehavior = scroll) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp),
        ) {
            // ── Budget ──────────────────────────────────────────────
            item { SectionHeader(stringResource(R.string.section_budget)) }
            item {
                SettingRow(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = stringResource(R.string.monthly_budget),
                    subtitle = if (settings.monthlyCapCents > 0) formatter.formatCompact(settings.monthlyCapCents) else stringResource(R.string.not_set),
                    onClick = { editingCap = true },
                )
            }
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.tracking_mode), style = MaterialTheme.typography.bodyLarge)
                    SegmentedChoice(
                        options = BudgetMode.entries,
                        selected = settings.budgetMode,
                        onSelect = vm::setMode,
                        label = { stringResource(if (it == BudgetMode.SIMPLE) R.string.mode_simple else R.string.mode_detailed) },
                    )
                    AnimatedContent(
                        settings.budgetMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "modeDescription",
                    ) { mode ->
                        Text(
                            stringResource(if (mode == BudgetMode.SIMPLE) R.string.mode_simple_description else R.string.mode_detailed_description),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item {
                AnimatedVisibility(
                    visible = settings.budgetMode == BudgetMode.DETAILED,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    SettingRow(Icons.Rounded.Category, stringResource(R.string.manage_categories), null, onClick = onOpenCategories, chevron = true)
                }
            }
            item {
                val option = currencyOption(settings.currencyCode)
                SettingRow(
                    icon = Icons.Rounded.Payments,
                    title = stringResource(R.string.currency),
                    subtitle = "${option.name} · ${option.code} (${option.symbol})",
                    onClick = { pickingCurrency = true },
                )
            }

            // ── Appearance ─────────────────────────────────────────
            item { SectionHeader(stringResource(R.string.section_appearance)) }
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.theme), style = MaterialTheme.typography.bodyLarge)
                    SegmentedChoice(
                        options = ThemeMode.entries,
                        selected = settings.themeMode,
                        onSelect = vm::setThemeMode,
                        label = {
                            stringResource(
                                when (it) {
                                    ThemeMode.SYSTEM -> R.string.theme_system
                                    ThemeMode.LIGHT -> R.string.theme_light
                                    ThemeMode.DARK -> R.string.theme_dark
                                },
                            )
                        },
                    )
                }
            }
            item {
                val darkActive = isDarkTheme(settings.themeMode)
                ListItem(
                    leadingContent = { Icon(Icons.Rounded.Contrast, contentDescription = null) },
                    headlineContent = { Text(stringResource(R.string.amoled_black)) },
                    supportingContent = {
                        Text(stringResource(if (darkActive) R.string.amoled_black_description else R.string.amoled_black_inactive))
                    },
                    trailingContent = { Switch(checked = settings.amoledBlack, onCheckedChange = vm::setAmoled) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { vm.setAmoled(!settings.amoledBlack) },
                )
            }
            item {
                Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.accent_colour), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 20.dp))
                    val palettes = AccentPalette.entries.filter { it != AccentPalette.DYNAMIC || supportsDynamicColor }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(palettes) { palette ->
                            AccentSwatch(palette, selected = palette == settings.accent, onClick = { vm.setAccent(palette) })
                        }
                    }
                    if (!supportsDynamicColor && settings.accent == AccentPalette.DYNAMIC) {
                        Text(
                            stringResource(R.string.dynamic_unavailable),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }
            }

            // ── Data ───────────────────────────────────────────────
            item { SectionHeader(stringResource(R.string.section_data)) }
            item {
                SettingRow(Icons.Rounded.FileDownload, stringResource(R.string.export_backup), stringResource(R.string.export_backup_description)) {
                    exportJson.launch(vm.suggestedName("json"))
                }
            }
            item {
                SettingRow(Icons.Rounded.TableChart, stringResource(R.string.export_csv), stringResource(R.string.export_csv_description)) {
                    exportCsv.launch(vm.suggestedName("csv"))
                }
            }
            item {
                SettingRow(Icons.Rounded.FileUpload, stringResource(R.string.restore_backup), stringResource(R.string.restore_backup_description)) {
                    confirmRestore = true
                }
            }
            item {
                SettingRow(Icons.Rounded.Description, stringResource(R.string.import_csv), stringResource(R.string.import_csv_description)) {
                    importCsv.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/csv"))
                }
            }

            // ── About ──────────────────────────────────────────────
            item { SectionHeader(stringResource(R.string.section_about)) }
            item { SettingRow(Icons.Rounded.NewReleases, stringResource(R.string.whats_new), null, onClick = onOpenChangelog, chevron = true) }
            item {
                SettingRow(Icons.Rounded.Info, stringResource(R.string.version), BuildConfig.VERSION_NAME, onClick = null)
            }
            item {
                SettingRow(Icons.Rounded.Gavel, stringResource(R.string.license), stringResource(R.string.license_name)) {
                    openUrl(context, LICENSE_URL)
                }
            }
            item {
                SettingRow(Icons.Rounded.Code, stringResource(R.string.source_code), SOURCE_URL.removePrefix("https://")) {
                    openUrl(context, SOURCE_URL)
                }
            }
            item {
                Text(
                    stringResource(R.string.privacy_footer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )
            }
        }
    }

    if (editingCap) {
        CapDialog(
            initial = settings.monthlyCapCents.takeIf { it > 0 }?.let(Money::toInputString).orEmpty(),
            symbol = formatter.symbol,
            onDismiss = { editingCap = false },
            onSave = { vm.setCap(it); editingCap = false },
        )
    }
    if (pickingCurrency) {
        CurrencyPickerDialog(
            selectedCode = settings.currencyCode,
            onSelect = { vm.setCurrency(it); pickingCurrency = false },
            onDismiss = { pickingCurrency = false },
        )
    }
    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text(stringResource(R.string.restore_confirm_title)) },
            text = { Text(stringResource(R.string.restore_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmRestore = false
                    importJson.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                }) { Text(stringResource(R.string.choose_file)) }
            },
            dismissButton = { TextButton(onClick = { confirmRestore = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    chevron: Boolean = false,
    onClick: (() -> Unit)?,
) {
    ListItem(
        leadingContent = { Icon(icon, contentDescription = null) },
        headlineContent = { Text(title) },
        supportingContent = subtitle?.let { { Text(it) } },
        trailingContent = if (chevron) {
            { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null) }
        } else {
            null
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
    )
}

@Composable
private fun AccentSwatch(palette: AccentPalette, selected: Boolean, onClick: () -> Unit) {
    val ring by animateDpAsState(if (selected) 3.dp else 0.dp, label = "ring")
    val name = stringResource(
        when (palette) {
            AccentPalette.DYNAMIC -> R.string.accent_dynamic
            AccentPalette.OLIVE -> R.string.accent_olive
            AccentPalette.SLATE -> R.string.accent_slate
            AccentPalette.TERRACOTTA -> R.string.accent_terracotta
            AccentPalette.COBALT -> R.string.accent_cobalt
            AccentPalette.MONOCHROME -> R.string.accent_monochrome
        },
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .border(ring, MaterialTheme.colorScheme.primary, CircleShape)
                .padding(5.dp)
                .clip(CircleShape)
                .background(if (palette == AccentPalette.DYNAMIC) MaterialTheme.colorScheme.primaryContainer else swatchColor(palette))
                .clickable(onClickLabel = name, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            when {
                selected -> Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = if (palette == AccentPalette.DYNAMIC) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                )
                palette == AccentPalette.DYNAMIC -> Icon(
                    Icons.Rounded.Wallpaper,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        Text(name, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun CapDialog(initial: String, symbol: String, onDismiss: () -> Unit, onSave: (Long) -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    val cents = Money.parseToCents(text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.monthly_budget)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AmountField(
                    value = text,
                    onValueChange = { text = it },
                    currencySymbol = symbol,
                    isError = text.isNotBlank() && cents == null,
                    imeAction = ImeAction.Done,
                )
                Text(stringResource(R.string.budget_zero_hint), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(cents ?: 0L) }, enabled = text.isBlank() || cents != null) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Opening a link hands off to the user's browser; Obol itself has no network access. */
private fun openUrl(context: android.content.Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        // No browser installed: nothing sensible to do.
    }
}

