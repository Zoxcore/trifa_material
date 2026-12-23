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

import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment.Companion.Center
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// HINT: sizes that only this file uses
private val NUMBER_BADGE_SIZE = 20.dp

@Composable
fun NumberBadge(num: Int, modifier: Modifier = Modifier) {
    val outlineColor = AppTheme.colors.lists.unread_badge_outline
    if (num > 0) {
        Box(
            modifier = modifier
                .height(NUMBER_BADGE_SIZE)
                .widthIn(min = NUMBER_BADGE_SIZE, max = Dp.Infinity)
                .border(AppTheme.sizes.border_thin, outlineColor, CircleShape)
                .background(AppTheme.colors.lists.unread_badge_background, CircleShape)
                .padding(horizontal = AppTheme.spacing.small_minus)
        ) {
            AppText(
                modifier = Modifier.align(Center),
                style = AppTheme.type.badge,
                textAlign = TextAlign.Center,
                text = num.toString(),
                maxLines = 1
            )
        }
    }
}
