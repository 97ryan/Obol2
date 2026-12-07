package app.obol.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.obol.R
import app.obol.domain.model.BudgetMode
import app.obol.ui.components.AmountField
import app.obol.ui.components.CurrencyPickerDialog
import app.obol.ui.components.ObolMark
import app.obol.ui.components.currencyOption
import app.obol.ui.components.rememberMoneyFormatter
import app.obol.ui.util.obolViewModel

@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val vm = obolViewModel { c, _ -> OnboardingViewModel(c.settingsRepository) }
    val state by vm.state.collectAsStateWithLifecycle()
    BackHandler(enabled = state.step > 0) { vm.back() }

    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        StepDots(current = state.step, count = OnboardingState.LAST_STEP + 1)
        AnimatedContent(
            targetState = state.step,
            transitionSpec = {
                val forward = targetState > initialState
                (slideInHorizontally { w -> if (forward) w / 4 else -w / 4 } + fadeIn())
                    .togetherWith(slideOutHorizontally { w -> if (forward) -w / 4 else w / 4 } + fadeOut())
            },
            modifier = Modifier.weight(1f),
            label = "onboarding",
        ) { step ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (step) {
                    0 -> WelcomeStep()
                    1 -> BudgetStep(state, vm::setCurrency, vm::setCapText)
                    else -> ModeStep(state.mode, vm::setMode)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AnimatedVisibility(visible = state.step > 0) {
                TextButton(onClick = vm::back) { Text(stringResource(R.string.back)) }
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = { if (state.step == OnboardingState.LAST_STEP) vm.finish(onFinished) else vm.next() },
                enabled = state.canContinue,
            ) {
                Text(stringResource(if (state.step == OnboardingState.LAST_STEP) R.string.get_started else R.string.next))
            }
        }
    }
}

@Composable
private fun StepDots(current: Int, count: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { i ->
            val width by animateDpAsState(if (i == current) 24.dp else 8.dp, label = "dot")
            val color by animateColorAsState(
                if (i <= current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                label = "dotColor",
            )
            Box(Modifier.height(8.dp).width(width).clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun WelcomeStep() {
    ObolMark(size = 96.dp)
    Text(stringResource(R.string.welcome_title), style = MaterialTheme.typography.displaySmall)
    Text(
        stringResource(R.string.welcome_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        ListItem(
            leadingContent = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            headlineContent = { Text(stringResource(R.string.welcome_privacy_title)) },
            supportingContent = { Text(stringResource(R.string.welcome_privacy_body)) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}

@Composable
private fun BudgetStep(
    state: OnboardingState,
    onCurrency: (String) -> Unit,
    onCap: (String) -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val formatter = rememberMoneyFormatter(state.currencyCode)
    val option = currencyOption(state.currencyCode)

    Text(stringResource(R.string.onboarding_budget_title), style = MaterialTheme.typography.headlineMedium)
    Text(
        stringResource(R.string.onboarding_budget_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    OutlinedCard(onClick = { picking = true }, modifier = Modifier.fillMaxWidth()) {
        ListItem(
            overlineContent = { Text(stringResource(R.string.currency)) },
            headlineContent = { Text("${option.name} (${option.code})") },
            trailingContent = { Text(option.symbol, style = MaterialTheme.typography.titleLarge) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
    AmountField(
        value = state.capText,
        onValueChange = onCap,
        currencySymbol = formatter.symbol,
        label = stringResource(R.string.monthly_budget),
        isError = state.capText.isNotBlank() && state.capCents == null,
        large = true,
        imeAction = ImeAction.Done,
    )
    Text(
        stringResource(R.string.onboarding_budget_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (picking) {
        CurrencyPickerDialog(
            selectedCode = state.currencyCode,
            onSelect = { onCurrency(it); picking = false },
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun ModeStep(selected: BudgetMode, onSelect: (BudgetMode) -> Unit) {
    Text(stringResource(R.string.onboarding_mode_title), style = MaterialTheme.typography.headlineMedium)
    Text(
        stringResource(R.string.onboarding_mode_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    ModeCard(
        icon = Icons.Rounded.SwapVert,
        title = stringResource(R.string.mode_simple),
        body = stringResource(R.string.mode_simple_description),
        selected = selected == BudgetMode.SIMPLE,
        onClick = { onSelect(BudgetMode.SIMPLE) },
    )
    ModeCard(
        icon = Icons.Rounded.Category,
        title = stringResource(R.string.mode_detailed),
        body = stringResource(R.string.mode_detailed_description),
        selected = selected == BudgetMode.DETAILED,
        onClick = { onSelect(BudgetMode.DETAILED) },
    )
}

@Composable
fun ModeCard(icon: ImageVector, title: String, body: String, selected: Boolean, onClick: () -> Unit) {
    val border by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        label = "modeBorder",
    )
    val container by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        label = "modeContainer",
    )
    OutlinedCard(
        onClick = onClick,
        border = BorderStroke(if (selected) 2.dp else 1.dp, border),
        colors = CardDefaults.outlinedCardColors(containerColor = container),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
            Column(Modifier.padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
