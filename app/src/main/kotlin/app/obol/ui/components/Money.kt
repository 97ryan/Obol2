package app.obol.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import app.obol.domain.money.MoneyFormatter
import java.util.Currency
import java.util.Locale

@Composable
fun rememberMoneyFormatter(currencyCode: String): MoneyFormatter {
    val locale = Locale.getDefault()
    return remember(currencyCode, locale) {
        val currency = runCatching { Currency.getInstance(currencyCode) }
            .getOrElse { Currency.getInstance("CAD") }
        MoneyFormatter(currency, locale)
    }
}

/** A currency amount. Styles already carry tabular numerals (see Type.kt). */
@Composable
fun MoneyText(
    cents: Long,
    formatter: MoneyFormatter,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    compact: Boolean = false,
    signed: Boolean = false,
    autoShrink: Boolean = false,
) {
    val text = when {
        signed -> formatter.formatSigned(cents)
        compact -> formatter.formatCompact(cents)
        else -> formatter.format(cents)
    }
    if (!autoShrink) {
        Text(text = text, modifier = modifier, style = style, color = color, maxLines = 1, softWrap = false)
        return
    }
    // Step the font down until the full amount fits: money is never clipped.
    var scaled by remember(text, style) { mutableStateOf(style) }
    var fits by remember(text, style) { mutableStateOf(false) }
    Text(
        text = text,
        modifier = modifier.drawWithContent { if (fits) drawContent() },
        style = scaled,
        color = color,
        maxLines = 1,
        softWrap = false,
        onTextLayout = { layout ->
            if (layout.didOverflowWidth && scaled.fontSize.value > MIN_SHRINK_SP) {
                scaled = scaled.copy(fontSize = scaled.fontSize * 0.9f)
            } else {
                fits = true
            }
        },
    )
}

private const val MIN_SHRINK_SP = 9f

/**
 * A large figure that rolls vertically when it changes: up when the value
 * grows, down when it shrinks. The value itself is never interpolated, so the
 * exact cent amount is always what's displayed.
 */
@Composable
fun AnimatedMoneyText(
    cents: Long,
    formatter: MoneyFormatter,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = LocalContentColor.current,
    compact: Boolean = false,
) {
    AnimatedContent(
        targetState = cents,
        modifier = modifier,
        transitionSpec = {
            val up = targetState > initialState
            (slideInVertically(spring(stiffness = 500f)) { h -> if (up) h / 2 else -h / 2 } + fadeIn())
                .togetherWith(slideOutVertically(spring(stiffness = 500f)) { h -> if (up) -h / 2 else h / 2 } + fadeOut())
        },
        label = "money",
    ) { value ->
        MoneyText(value, formatter, style = style, color = color, compact = compact)
    }
}
