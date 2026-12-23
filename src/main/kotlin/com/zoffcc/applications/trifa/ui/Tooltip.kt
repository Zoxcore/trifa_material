/*
 * Briar Desktop
 * Copyright (C) 2021-2023 The Briar Project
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

import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.TooltipArea
import androidx.compose.foundation.TooltipPlacement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

// HINT: sizes that only this file uses
private val TOOLTIP_OFFSET_Y = 16.dp

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun Tooltip(
    text: String?,
    textcolor: Color? = null,
    modifier: Modifier = Modifier,
    delayMillis: Int = 500,
    tooltipPlacement: TooltipPlacement = TooltipPlacement.CursorPoint(
        offset = DpOffset(0.dp, TOOLTIP_OFFSET_Y)
    ),
    content: @Composable () -> Unit,
) {
    if (text.isNullOrEmpty()) {
        Box(modifier = modifier) {
            content()
        }
    } else {
        TooltipArea(
            tooltip = {
                Surface(
                    modifier = Modifier.shadow(AppTheme.sizes.elevation_medium),
                    shape = AppTheme.shapes.small,
                ) {
                    if (textcolor != null)
                    {
                        AppText(
                            color = textcolor,
                            text = text,
                            modifier = Modifier.padding(AppTheme.spacing.extra_small),
                        )
                    }
                    else
                    {
                        AppText(
                            text = text,
                            modifier = Modifier.padding(AppTheme.spacing.extra_small),
                        )
                    }
                }
            },
            delayMillis = delayMillis,
            tooltipPlacement = tooltipPlacement,
            modifier = modifier, // todo: use tooltip text for semantic description
            content = content,
        )
    }
}
