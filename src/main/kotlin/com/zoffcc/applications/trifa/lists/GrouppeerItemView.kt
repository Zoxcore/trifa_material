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
@file:Suppress("FunctionName", "SpellCheckingInspection", "CascadeIf", "LocalVariableName", "ReplaceIsEmptyWithIfEmpty", "ReplaceSizeCheckWithIsNotEmpty")

package com.zoffcc.applications.trifa.lists

import com.zoffcc.applications.trifa.GroupSilentPeers
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppText
import androidx.compose.material3.Switch
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.HelperGeneric.PeerPubkeyShort
import DefaultFont
import GROUP_PEER_COLUMN_PEERNAME_LEN_THRESHOLD
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Alignment.Companion.Start
import androidx.compose.ui.Alignment.Companion.Top
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoffcc.applications.trifa.ui.Tooltip
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18nF

/*
 * One row of the peer list of a group.
 *
 *     GrouppeerItemView  the entry point, it has nothing to read
 *     peer_row_state()   makes the texts of the row. No Compose in it
 *     PeerRowLayout      only draws what is in PeerRowState
 *
 * "collapsed" is the narrow form of the list: only two letters of the name.
 */

private val PEER_ROW_INDICATOR_GAP = 8.dp
private val PEER_ROW_INDICATOR_SIZE = 16.dp
private val PEER_ROW_INDICATOR_END_PADDING = 5.dp
private val PEER_ROW_ROLE_CIRCLE_SIZE = 15.dp
private val PEER_ROW_ROLE_CIRCLE_SIZE_COLLAPSED = 8.dp
private val PEER_ROW_ROLE_CIRCLE_PADDING = 8.dp
private val PEER_ROW_ROLE_NAME_GAP = 2.dp
private val PEER_ROLE_CIRCLE_BORDER_WIDTH = 1.dp
private const val PEER_ROW_COLLAPSED_NAME_LENGTH = 2
// HINT: with an IP address in the second line the text is this much smaller
private const val PEER_ROW_TEXT_SHRINK_WITH_IP_SP = 4

/**
 * Everything the row of one peer shows.
 */
class PeerRowState(
    // HINT: the name, and in the wide form the IP address in a second line
    val text: String,
    val max_lines: Int,
    // HINT: a long name is drawn in a smaller text size
    val name_is_long: Boolean,
    val has_ip_line: Boolean,
    val tooltip: String,
    val role: Int,
    val connection_status: Int,
    val is_silent: Boolean,
    val collapsed: Boolean
)

/**
 * Makes the texts of the row of one peer. [private_switch_hint] is true
 * in a locked group: a click on the row then moves the private chat lock
 * to this peer, and the tooltip says so.
 */
fun peer_row_state(grouppeerItem: GroupPeerItem, private_switch_hint: Boolean, collapsed: Boolean): PeerRowState
{
    var show_peer_name = grouppeerItem.name
    if (show_peer_name.isEmpty())
    {
        show_peer_name = PeerPubkeyShort(grouppeerItem.pubkey)
    }
    var switch_hint_text = ""
    if (private_switch_hint)
    {
        switch_hint_text = i18nF("ui.tip.switch_private_chat", show_peer_name) + "\n\n"
    }
    val is_silent = GroupSilentPeers.is_silent(grouppeerItem.groupID, grouppeerItem.pubkey)
    var silent_text = ""
    if (is_silent)
    {
        silent_text = i18n("ui.tip.peer_silent") + "\n"
    }
    var text = show_peer_name
    var max_lines = 2
    var has_ip_line = false
    if (collapsed)
    {
        text = show_peer_name.take(PEER_ROW_COLLAPSED_NAME_LENGTH)
        max_lines = 1
    }
    else if (grouppeerItem.ip_addr.isNotEmpty())
    {
        text = show_peer_name + "\n" + grouppeerItem.ip_addr
        has_ip_line = true
    }
    return PeerRowState(
        text = text,
        max_lines = max_lines,
        name_is_long = ((grouppeerItem.name.length > GROUP_PEER_COLUMN_PEERNAME_LEN_THRESHOLD) && (!collapsed)),
        has_ip_line = has_ip_line,
        tooltip = switch_hint_text + i18n("ui.tip.name") + " " + grouppeerItem.name + "\n" +
                i18n("ui.tip.role") + " " + GroupPeerRoleAsStringLong(grouppeerItem.peerRole) + "\n" +
                silent_text +
                "Pubkey: " + grouppeerItem.pubkey + "\n" +
                "IP: " + grouppeerItem.ip_addr,
        role = grouppeerItem.peerRole,
        connection_status = grouppeerItem.connectionStatus,
        is_silent = is_silent,
        collapsed = collapsed
    )
}

@Composable
fun GrouppeerItemView(
    grouppeerItem: GroupPeerItem,
    modifier: Modifier = Modifier,
    peercollapsed: Boolean,
    privateSwitchHint: Boolean = false,
)
{
    PeerRowLayout(
        state = peer_row_state(grouppeerItem, privateSwitchHint, peercollapsed),
        modifier = modifier
    )
}

/**
 * Draws the row of one peer: role circle, name (and IP address) and the
 * connection dot. It only uses its parameters.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PeerRowLayout(state: PeerRowState, modifier: Modifier = Modifier)
{
    var text_style = AppTheme.type.body_large.copy(lineHeight = TextUnit.Unspecified)
    if (state.name_is_long)
    {
        text_style = text_style.copy(fontSize = AppTheme.text.caption)
    }
    if (state.has_ip_line)
    {
        text_style = text_style.copy(fontSize = (text_style.fontSize.value - PEER_ROW_TEXT_SHRINK_WITH_IP_SP).sp)
    }
    var indicator_gap = PEER_ROW_INDICATOR_GAP
    var role_circle_size = PEER_ROW_ROLE_CIRCLE_SIZE
    if (state.collapsed)
    {
        indicator_gap = 0.dp
        role_circle_size = PEER_ROW_ROLE_CIRCLE_SIZE_COLLAPSED
    }
    Row(
        horizontalArrangement = spacedBy(indicator_gap),
        verticalAlignment = CenterVertically,
        modifier = modifier
            // allows content to be bottom-aligned
            .height(IntrinsicSize.Min)
    ) {
        Row(
            verticalAlignment = CenterVertically,
            modifier = Modifier.weight(1f, fill = true),
        ) {
            Box(Modifier.align(Top).padding(vertical = PEER_ROW_ROLE_CIRCLE_PADDING)) {
                PeerRoleCircle(state.role, state.collapsed, Modifier.size(role_circle_size))
            }
            if (!state.collapsed)
            {
                Spacer(Modifier.width(PEER_ROW_ROLE_NAME_GAP))
            }
            Column(horizontalAlignment = Start) {
                Tooltip(text = state.tooltip) {
                    AppText(
                        text = state.text,
                        fontFamily = DefaultFont,
                        style = text_style,
                        maxLines = state.max_lines,
                        overflow = Ellipsis,
                    )
                }
            }
        }
        if (!state.collapsed)
        {
            ConnectionIndicator(
                modifier = Modifier.padding(end = PEER_ROW_INDICATOR_END_PADDING).requiredSize(PEER_ROW_INDICATOR_SIZE),
                isConnected = state.connection_status,
                is_silent = state.is_silent
            )
        }
    }
}

/**
 * The round mark with the role of a peer: "*" founder, "@" moderator,
 * "~" observer, empty for a normal user.
 */
@Composable
fun PeerRoleCircle(peer_role: Int, collapsed: Boolean, modifier: Modifier = Modifier)
{
    var border_width = PEER_ROLE_CIRCLE_BORDER_WIDTH
    var text_size = AppTheme.text.very_small
    if (collapsed)
    {
        border_width = 0.dp
        text_size = PEER_ROLE_TEXT_SIZE_COLLAPSED
    }
    Box(
        modifier = modifier
            .border(border_width, AppTheme.colors.base.outline, CircleShape)
            .background(GroupPeerRoleAsBgColor(peer_role), CircleShape)
    )
    {
        AppText(text = GroupPeerRoleAsStringShort(peer_role),
            modifier = Modifier.align(Alignment.Center),
            style = TextStyle(fontSize = text_size)
        )
    }
}

private val PEER_ROLE_TEXT_SIZE_COLLAPSED = 5.sp

@Composable
fun GroupPeerItemRoleCircle(
    peercollapsed: Boolean,
    grouppeerItem: GroupPeerItem,
    modifier: Modifier = Modifier,
)
{
    PeerRoleCircle(grouppeerItem.peerRole, peercollapsed, modifier)
}

fun GroupPeerRoleAsStringLong(peerRole: Int) : String
{
    if (peerRole == 0) // Founder
    {
        return i18n("ui.role.founder")
    }
    else if (peerRole == 1) // Moderator
    {
        return i18n("ui.role.moderator")
    }
    else if (peerRole == 2) // User
    {
        return i18n("ui.role.user")
    }
    else // Observer (muted)
    {
        return i18n("ui.role.observer")
    }
}

fun GroupPeerRoleAsStringShort(peerRole: Int) : String
{
    if (peerRole == 0) // Founder
    {
        return "*"
    }
    else if (peerRole == 1) // Moderator
    {
        return "@"
    }
    else if (peerRole == 2) // User
    {
        return ""
    }
    else // Observer (muted)
    {
        return "~"
    }
}

fun GroupPeerRoleAsBgColor(peerRole: Int) : Color
{
    if (peerRole == 0) // Founder
    {
        return AppTheme.colors.lists.peer_role_founder
    }
    else if (peerRole == 1) // Moderator
    {
        return AppTheme.colors.lists.peer_role_moderator
    }
    else if (peerRole == 2) // User
    {
        return Color.Transparent
    }
    else // Observer (muted)
    {
        return AppTheme.colors.lists.peer_role_observer
    }
}
