package app.obol.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val barSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioLowBouncy,
    stiffness = Spring.StiffnessLow,
)

/**
 * Stacked budget bar: amortized (fixed) share first, then one-off spending,
 * with a thin marker where an even pace would be today. Fractions are relative
 * to the monthly cap and are only used for drawing, never for money maths.
 */
@Composable
fun BudgetBar(
    amortizedFraction: Float,
    oneOffFraction: Float,
    paceFraction: Float?,
    overBudget: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
    amortizedColor: Color = MaterialTheme.colorScheme.tertiary,
    oneOffColor: Color = MaterialTheme.colorScheme.primary,
) {
    val amortized by animateFloatAsState(amortizedFraction.coerceIn(0f, 1f), barSpring, label = "amortized")
    val total by animateFloatAsState((amortizedFraction + oneOffFraction).coerceIn(0f, 1f), barSpring, label = "total")
    val pace by animateFloatAsState((paceFraction ?: 0f).coerceIn(0f, 1f), barSpring, label = "pace")
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val error = MaterialTheme.colorScheme.error
    val marker = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)

    Canvas(modifier.fillMaxWidth().height(height)) {
        val radius = CornerRadius(size.height / 2, size.height / 2)
        drawRoundRect(track, cornerRadius = radius)
        // Clip both segments to the rounded track so they share its ends.
        clipRect(right = size.width * total) {
            drawRoundRect(if (overBudget) error else oneOffColor, cornerRadius = radius, size = Size(size.width, size.height))
        }
        if (!overBudget && amortized > 0f) {
            clipRect(right = size.width * amortized) {
                drawRoundRect(amortizedColor, cornerRadius = radius)
            }
            // Hairline gap between segments for legibility.
            if (total > amortized) {
                drawRect(track, topLeft = Offset(size.width * amortized - 1.dp.toPx() / 2, 0f), size = Size(1.5.dp.toPx(), size.height))
            }
        }
        if (paceFraction != null && pace > 0f && pace < 1f) {
            val x = size.width * pace
            drawLine(marker, Offset(x, -3.dp.toPx()), Offset(x, size.height + 3.dp.toPx()), strokeWidth = 2.dp.toPx())
        }
    }
}

/** Slim single-colour bar for category rows. */
@Composable
fun MiniBar(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    val animated by animateFloatAsState(fraction.coerceIn(0f, 1f), barSpring, label = "mini")
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Canvas(modifier.fillMaxWidth().height(6.dp)) {
        val r = CornerRadius(size.height / 2, size.height / 2)
        drawRoundRect(track, cornerRadius = r)
        if (animated > 0f) {
            drawRoundRect(color, cornerRadius = r, size = Size(maxOf(size.width * animated, size.height), size.height))
        }
    }
}
