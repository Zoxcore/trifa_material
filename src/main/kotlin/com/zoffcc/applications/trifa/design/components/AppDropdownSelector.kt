@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.design.AppTheme

// HINT: a fixed width, so the selector stands on the right side of its row like a switch does
private val SELECTOR_WIDTH = 220.dp
private val SELECTOR_PADDING_HORIZONTAL = 12.dp
private val SELECTOR_PADDING_VERTICAL = 8.dp

/**
 * A box with a thin border that shows the chosen entry of [options] and
 * a small arrow. A click opens the list of all entries (as wide as the
 * box), a click on an entry calls [onSelect] with its position in [options].
 * With [enabled] false the box only shows the chosen entry.
 */
@Composable
fun AppDropdownSelector(options: List<String>,
                        selected_index: Int,
                        onSelect: (Int) -> Unit,
                        modifier: Modifier = Modifier,
                        enabled: Boolean = true)
{
    var list_is_open by remember { mutableStateOf(false) }
    var selected_text = ""
    if ((selected_index >= 0) && (selected_index < options.size))
    {
        selected_text = options[selected_index]
    }
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .width(SELECTOR_WIDTH)
                .clip(AppTheme.shapes.field)
                .background(AppTheme.colors.base.text_field_background)
                .border(AppTheme.sizes.border_thin, AppTheme.colors.base.field_border, AppTheme.shapes.field)
                .clickable(enabled = enabled) { list_is_open = true }
                .padding(horizontal = SELECTOR_PADDING_HORIZONTAL, vertical = SELECTOR_PADDING_VERTICAL),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppText(text = selected_text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (enabled)
            {
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            }
        }
        DropdownMenu(
            expanded = list_is_open,
            onDismissRequest = { list_is_open = false },
            modifier = Modifier.width(SELECTOR_WIDTH)
        ) {
            for (index in options.indices)
            {
                DropdownMenuItem(
                    text = { AppText(options[index]) },
                    onClick = {
                        list_is_open = false
                        onSelect(index)
                    }
                )
            }
        }
    }
}
