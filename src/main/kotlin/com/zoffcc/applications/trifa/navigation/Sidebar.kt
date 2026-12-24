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

import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import com.zoffcc.applications.trifa.design.components.AppText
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

// HINT: sizes that only this file uses
private val SIDEBAR_BADGE_OFFSET_X = (-12).dp

val SIDEBAR_WIDTH = 56.dp

/**
 * What the sidebar shows.
 */
class SidebarState(
    val selected_mode: UiMode,
    val unread_friend_messages: Int,
    val unread_group_messages: Int,
    // HINT: the arrow at the bottom that makes the lists narrow. Only there while Tox runs
    val show_collapse_button: Boolean,
    val lists_collapsed: Boolean
)

/**
 * Collects what the sidebar shows and what its buttons do, and draws it
 * with SidebarLayout.
 */
@OptIn(DelicateCoroutinesApi::class)
@Composable
fun Sidebar(
    uiMode: UiMode,
    setUiMode: (UiMode) -> Unit,
)
{
    val global_state by globalstore.stateFlow.collectAsState()
    SidebarLayout(
        state = SidebarState(
            selected_mode = uiMode,
            unread_friend_messages = global_state.contacts_unread_message_count,
            unread_group_messages = global_state.contacts_unread_group_message_count,
            show_collapse_button = global_state.toxRunning,
            lists_collapsed = globalstore.isPeerListCollapse()
        ),
        onSelectMode = { mode ->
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
        onToggleCollapse = {
            globalstore.updatePeerListCollapse(!globalstore.isPeerListCollapse())
            Log.i(TAG, "PeerListCollapse=" + globalstore.isPeerListCollapse())
        }
    )
}

/**
 * Draws the sidebar. It only uses its parameters, so its look can be
 * changed without touching what the buttons do.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SidebarLayout(state: SidebarState,
                  onSelectMode: (UiMode) -> Unit,
                  onToggleCollapse: () -> Unit)
{
    @Composable
    fun ModeButton(mode: UiMode, messageCount: Int = 0)
    {
        var button_state: SidebarButtonState = None
        if (messageCount != 0)
        {
            button_state = UnreadMessages(messageCount)
        }
        SidebarButton(
            selected = (state.selected_mode == mode),
            // HINT: a test build can press these as sidebar_contacts, sidebar_groups, sidebar_settings ...
            onClick = ui_test_clickable("sidebar_" + mode.name.lowercase()) {
                onSelectMode(mode)
            },
            icon = mode.icon,
            contentDescription = "",
            tooltip = null,
            sideBarButtonState = button_state,
        )
    }

    Column(
        modifier = Modifier.randomDebugBorder().width(SIDEBAR_WIDTH)
            .fillMaxHeight().background(AppTheme.colors.base.panel_background).padding(vertical = AppTheme.spacing.extra_small).selectableGroup(),
        verticalArrangement = spacedBy(AppTheme.spacing.extra_small),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(AppTheme.spacing.extra_small))
        ModeButton(UiMode.CONTACTS, messageCount = state.unread_friend_messages)
        ModeButton(UiMode.GROUPS, messageCount = state.unread_group_messages)
        Tooltip(text = i18n("ui.settings_headline")) {
            ModeButton(UiMode.SETTINGS)
        }
        Tooltip(text = i18n("ui.sidebar.add_friend")) {
            ModeButton(UiMode.ADDFRIEND)
        }
        Tooltip(text = i18n("ui.sidebar.add_group")) {
            ModeButton(UiMode.ADDGROUP)
        }
        Tooltip(text = i18n("ui.profiler.title")) {
            ModeButton(UiMode.NETPROFILER)
        }
        ModeButton(UiMode.ABOUT)
        if (state.show_collapse_button)
        {
            var collapse_tooltip = i18n("ui.sidebar.collapse")
            var collapse_icon = Icons.AutoMirrored.Filled.ArrowBack
            if (state.lists_collapsed)
            {
                collapse_tooltip = i18n("ui.sidebar.expand")
                collapse_icon = Icons.AutoMirrored.Filled.ArrowForward
            }
            SidebarButton(
                selected = false,
                onClick = onToggleCollapse,
                tooltip = collapse_tooltip,
                icon = collapse_icon,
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
fun SidebarButton(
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
                modifier = Modifier.offset(SIDEBAR_BADGE_OFFSET_X, AppTheme.spacing.medium),
                containerColor = AppTheme.colors.lists.unread_badge_background,
            )
            {
                if (sideBarButtonState.messageCount < 90)
                {
                    AppText("" + sideBarButtonState.messageCount)
                }
                else
                {
                    AppText("+")
                }
            }
        } else if (sideBarButtonState is Warning)
        {
            Icon(Icons.Default.Error, i18n("ui.generic_error"), modifier = Modifier.offset(SIDEBAR_BADGE_OFFSET_X, AppTheme.spacing.medium).size(AppTheme.sizes.icon_medium), tint = MaterialTheme.colorScheme.error)
        }
    },
) {
    if (tooltip.isNullOrEmpty())
    {
        SidebarIcon(selected = selected, icon = icon, contentDescription = contentDescription, onClick = onClick)
    }
    else
    {
        Tooltip(text = tooltip, textcolor = AppTheme.colors.base.tooltip_text) {
            SidebarIcon(selected = selected, icon = icon, contentDescription = contentDescription, onClick = onClick)
        }
    }
}

private val SIDEBAR_TILE_SIZE = 48.dp

/**
 * The icon of a sidebar button. The button of the page that is open
 * gets a tile in a soft color behind its icon.
 */
@Composable
private fun SidebarIcon(selected: Boolean, icon: ImageVector, contentDescription: String, onClick: () -> Unit)
{
    var tile_color = Color.Transparent
    var tint = MaterialTheme.colorScheme.onSurface
    if (selected)
    {
        tile_color = AppTheme.colors.base.tonal_background
        tint = AppTheme.colors.base.tonal_text
    }
    // HINT: clip before clickable, so the highlight under the mouse has
    //       the same round corners as the tile (an icon button would
    //       draw a circle there)
    Box(
        modifier = Modifier.size(SIDEBAR_TILE_SIZE)
            .clip(AppTheme.shapes.large)
            .background(tile_color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(AppTheme.sizes.icon_sidebar)
        )
    }
}
