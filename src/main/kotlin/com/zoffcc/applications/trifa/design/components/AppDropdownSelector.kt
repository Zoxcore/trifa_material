@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa.design.components

import com.zoffcc.applications.trifa.design.components.AppText
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.design.AppTheme

private val SELECTOR_MIN_WIDTH = 160.dp
private val SELECTOR_PADDING_HORIZONTAL = 12.dp
private val SELECTOR_PADDING_VERTICAL = 8.dp

/**
 * Shows the chosen entry of [options] with a small arrow. A click opens
 * the list of all entries, a click on an entry calls [onSelect] with
 * its position in [options].
 */
@Composable
fun AppDropdownSelector(options: List<String>,
                        selected_index: Int,
                        onSelect: (Int) -> Unit,
                        modifier: Modifier = Modifier)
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
                .widthIn(min = SELECTOR_MIN_WIDTH)
                .clip(AppTheme.shapes.button)
                .clickable { list_is_open = true }
                .padding(horizontal = SELECTOR_PADDING_HORIZONTAL, vertical = SELECTOR_PADDING_VERTICAL),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppText(text = selected_text, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = list_is_open, onDismissRequest = { list_is_open = false }) {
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
