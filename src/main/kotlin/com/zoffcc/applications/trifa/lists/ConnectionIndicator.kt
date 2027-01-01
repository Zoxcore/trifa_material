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

package com.zoffcc.applications.trifa.lists

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.ToxVars.TOX_CONNECTION

val notConnectedColor: Color = Color.Transparent

// HINT: a ring in the color of the list around the dot, so the dot is
//       easy to see when it sits on the edge of an avatar
private val CONNECTION_DOT_RING_WIDTH = 2.dp
private val SILENT_RING_WIDTH = 3.dp

/**
 * The dot that shows if somebody is online. [is_silent] draws only a ring: this
 * group peer does not create notifications.
 */
@Composable
fun ConnectionIndicator(
    modifier: Modifier = Modifier.size(16.dp),
    isConnected: Int,
    is_silent: Boolean = false,
) = Box(
    modifier = if (is_silent)
            modifier
            .background(AppTheme.colors.base.panel_background, CircleShape)
            .padding(CONNECTION_DOT_RING_WIDTH)
            .border(SILENT_RING_WIDTH, silent_ring_color(isConnected), CircleShape)
         else if (isConnected == 0)
            modifier
            .background(getConnectionColor(isConnected), CircleShape)
         else
             modifier
            .background(AppTheme.colors.base.panel_background, CircleShape)
            .padding(CONNECTION_DOT_RING_WIDTH)
            .background(getConnectionColor(isConnected), CircleShape)
)

private fun silent_ring_color(connection_status: Int): Color
{
    // HINT: normally there is no dot for somebody who is offline. A silent peer still needs his ring
    if (connection_status == 0)
    {
        return AppTheme.colors.base.outline
    }
    return getConnectionColor(connection_status)
}

fun getConnectionColor(connection_status : Int): Color {
    return when(connection_status) {
        TOX_CONNECTION.TOX_CONNECTION_TCP.value -> AppTheme.colors.status.connected_tcp
        TOX_CONNECTION.TOX_CONNECTION_UDP.value -> AppTheme.colors.status.connected_udp
        else -> notConnectedColor
    }
}
