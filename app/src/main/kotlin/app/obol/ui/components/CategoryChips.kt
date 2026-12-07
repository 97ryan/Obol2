@file:OptIn(ExperimentalLayoutApi::class)

package app.obol.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.obol.R
import app.obol.domain.model.Category
import app.obol.ui.theme.UncategorizedColor
import app.obol.ui.theme.categoryColor

/**
 * Category selector. Hidden categories are left out unless already selected,
 * so editing an old item never silently changes its category.
 */
@Composable
fun CategoryChips(
    categories: List<Category>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        categories.filter { !it.isHidden || it.id == selectedId }.forEach { category ->
            FilterChip(
                selected = category.id == selectedId,
                onClick = { onSelect(category.id) },
                label = { Text(category.name) },
                leadingIcon = {
                    Icon(
                        CategoryIcons.forKey(category.iconKey),
                        contentDescription = null,
                        tint = categoryColor(category.colorIndex),
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
        }
        FilterChip(
            selected = selectedId == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.uncategorized)) },
            leadingIcon = {
                Icon(CategoryIcons.forKey(null), contentDescription = null, tint = UncategorizedColor, modifier = Modifier.size(18.dp))
            },
        )
    }
}
