/*
 * Briar Desktop
 * Copyright (C) 2021-2022 The Briar Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.zoffcc.applications.trifa.ui

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

// HINT: the highlight of the selected row does not touch the edges of the list
private val LIST_ROW_HIGHLIGHT_PADDING_START = 4.dp
// HINT: room for the scrollbar of the list (it is 10 wide), so that it
//       does not lie on top of the rows
private val LIST_ROW_HIGHLIGHT_PADDING_END = 13.dp
private val LIST_ROW_HIGHLIGHT_PADDING_VERTICAL = 1.dp

/**
 * One row of a list (friends, groups, peers). The selected row gets a
 * highlight with round corners. There are no lines between the rows.
 */
@Composable
fun ListItemView(
    selected: Boolean? = null,
    onSelect: () -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) = Column(modifier.fillMaxWidth()) {
    var bgColor = Color.Transparent
    if (selected != null && selected)
    {
        bgColor = AppTheme.colors.lists.selected_row_background
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = LIST_ROW_HIGHLIGHT_PADDING_START, end = LIST_ROW_HIGHLIGHT_PADDING_END,
                top = LIST_ROW_HIGHLIGHT_PADDING_VERTICAL, bottom = LIST_ROW_HIGHLIGHT_PADDING_VERTICAL)
            .clip(AppTheme.shapes.large)
            .background(bgColor)
            .then(
                if (selected != null) {
                    Modifier
                        .semantics {
                            contentDescription = if (selected) i18n("access.list.selected.yes")
                            else i18n("access.list.selected.no")
                            stateDescription = if (selected) "selected" else "not selected"
                        }
                        .selectable(selected, onClick = onSelect, role = Role.Button)
                } else Modifier
            )
    ) {
        content()
    }
}
