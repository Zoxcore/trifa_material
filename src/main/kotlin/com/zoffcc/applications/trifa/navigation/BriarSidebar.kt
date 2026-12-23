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

package com.zoffcc.applications.trifa.navigation

import com.zoffcc.applications.trifa.design.components.AppIconButton
import com.zoffcc.applications.trifa.design.AppTheme
import ui_test_clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Error
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.Log
import com.zoffcc.applications.trifa.TAG
import globalstore
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import com.zoffcc.applications.trifa.navigation.SidebarButtonState.None
import com.zoffcc.applications.trifa.navigation.SidebarButtonState.UnreadMessages
import com.zoffcc.applications.trifa.navigation.SidebarButtonState.Warning
import com.zoffcc.applications.trifa.ui.Tooltip
import com.zoffcc.applications.trifa.ui.UiMode
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import randomDebugBorder

val SIDEBAR_WIDTH = 56.dp

@OptIn(DelicateCoroutinesApi::class, ExperimentalFoundationApi::class)
@Composable
fun BriarSidebar(
    uiMode: UiMode,
    setUiMode: (UiMode) -> Unit,
)
{
    @Composable
    fun BriarSidebarButtonFunc(
        mode: UiMode,
        messageCount: Int = 0,
    ) = BriarSidebarButton(
        selected = uiMode == mode,
        onClick = ui_test_clickable("sidebar_" + mode.name.lowercase()) {
                    setUiMode(mode)
            if (mode == UiMode.CONTACTS)
            {
                GlobalScope.launch { globalstore.try_clear_unread_message_count() }
            }
            else if (mode == UiMode.GROUPS)
            {
                GlobalScope.launch { globalstore.try_clear_unread_group_message_count() }
            }
                  },
        icon = mode.icon,
        contentDescription = "",
        tooltip = null,
        sideBarButtonState = if (messageCount == 0) None else UnreadMessages(messageCount),
    )

    Column(
        modifier = Modifier.randomDebugBorder().width(SIDEBAR_WIDTH)
            .fillMaxHeight().padding(vertical = 4.dp).selectableGroup(),
        verticalArrangement = spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { // profile button
        Spacer(Modifier.height(4.dp))
        val current_globalstate by globalstore.stateFlow.collectAsState()
        BriarSidebarButtonFunc(UiMode.CONTACTS, messageCount = current_globalstate.contacts_unread_message_count)
        BriarSidebarButtonFunc(UiMode.GROUPS, messageCount = current_globalstate.contacts_unread_group_message_count)
        Tooltip(text = "Settings") {
            BriarSidebarButtonFunc(UiMode.SETTINGS)
        }
        Tooltip(text = "Add Friend") {
            BriarSidebarButtonFunc(UiMode.ADDFRIEND)
        }
        Tooltip(text = "Add Group") {
            BriarSidebarButtonFunc(UiMode.ADDGROUP)
        }
        Tooltip(text = "Tox Profiler") {
            BriarSidebarButtonFunc(UiMode.NETPROFILER)
        }
        BriarSidebarButtonFunc(UiMode.ABOUT)
        val global_store by globalstore.stateFlow.collectAsState()
        if (global_store.toxRunning)
        {
            val targetState = globalstore.isPeerListCollapse()
                BriarSidebarButton(
                    selected = false,
                    onClick = {
                        globalstore.updatePeerListCollapse(!globalstore.isPeerListCollapse())
                        Log.i(TAG, "PeerListCollapse=" + globalstore.isPeerListCollapse())
                    },
                    tooltip = if (targetState) "expand" else "collapse",
                    icon = if (targetState) Icons.AutoMirrored.Filled.ArrowForward
                    else Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "",
                    sideBarButtonState = None
                )
        }

    }
}

sealed class SidebarButtonState
{
    data object None : SidebarButtonState()
    class UnreadMessages(val messageCount: Int) : SidebarButtonState()
    data object Warning : SidebarButtonState()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BriarSidebarButton(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    tooltip: String?,
    sideBarButtonState: SidebarButtonState,
) = BadgedBox(
    badge = {
        if (sideBarButtonState is UnreadMessages && sideBarButtonState.messageCount > 0)
        {
            Badge(
                modifier = Modifier.offset((-12).dp, 12.dp),
                containerColor = AppTheme.colors.lists.unread_badge_background,
            )
            {
                if (sideBarButtonState.messageCount < 90)
                {
                    Text("" + sideBarButtonState.messageCount)
                }
                else
                {
                    Text("+")
                }
            }
        } else if (sideBarButtonState is Warning)
        {
            Icon(Icons.Default.Error, i18n("ui.generic_error"), modifier = Modifier.offset((-12).dp, 12.dp).size(16.dp), tint = MaterialTheme.colorScheme.error)
        }
    },
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    if (tooltip.isNullOrEmpty())
    {
        AppIconButton(
            icon = icon,
            iconSize = 30.dp,
            iconTint = tint,
            contentDescription = contentDescription,
            onClick = onClick,
        )
    }
    else
    {
        Tooltip(text = tooltip, textcolor = AppTheme.colors.base.tooltip_text) {
            AppIconButton(
                icon = icon,
                iconSize = 30.dp,
                iconTint = tint,
                contentDescription = contentDescription,
                onClick = onClick,
            )
        }
    }
}
