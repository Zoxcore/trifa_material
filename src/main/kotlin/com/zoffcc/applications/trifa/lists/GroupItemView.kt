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

import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.AppTheme
import GroupActions
import GROUPS_COLUMN_GROUPNAME_LEN_THRESHOLD
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockPerson
import androidx.compose.material.icons.filled.Public
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.Bottom
import androidx.compose.ui.Alignment.Companion.BottomStart
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Alignment.Companion.Start
import androidx.compose.ui.Alignment.Companion.TopStart
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.ToxVars.TOX_CONNECTION
import com.zoffcc.applications.trifa.ToxVars.TOX_GROUP_PRIVACY_STATE
import globalgrpstoreunreadmsgs
import com.zoffcc.applications.trifa.ui.NumberBadge
import com.zoffcc.applications.trifa.ui.Tooltip
import randomDebugBorder

/*
 * One row of the group list.
 *
 *     GroupItemView      reads the unread counter and the offline peers
 *     group_row_state()  makes the texts of the row. No Compose in it
 *     GroupRowLayout     only draws what is in GroupRowState
 *
 * "collapsed" is the narrow form of the list: only two letters of the
 * name and a small peer counter.
 */

private val GROUP_ROW_INDICATOR_GAP = 8.dp
private val GROUP_ROW_INDICATOR_SIZE = 16.dp
private val GROUP_ROW_END_PADDING = 1.dp
private val GROUP_ROW_ICON_HEIGHT = 20.dp
private val GROUP_ROW_ICON_HEIGHT_COLLAPSED = 8.dp
private val GROUP_ROW_ICON_NAME_GAP = 2.dp
// HINT: free space above the name, the unread badge sits in it
private val GROUP_ROW_SPACE_ABOVE_NAME = 16.dp
private val GROUP_ROW_BADGE_OFFSET_X = 6.dp
private val GROUP_ROW_BADGE_OFFSET_Y = (-3).dp
private val PEER_COUNT_CIRCLE_SIZE = 28.dp
private val PEER_COUNT_CIRCLE_SIZE_COLLAPSED = 13.dp
private val PEER_COUNT_CIRCLE_BORDER_WIDTH = 1.dp
private const val GROUP_ROW_COLLAPSED_NAME_LENGTH = 2

/**
 * Everything the row of one group shows.
 */
class GroupRowState(
    val name: String,
    // HINT: a long name is drawn in a smaller text size
    val name_is_long: Boolean,
    val is_private: Boolean,
    val tooltip: String,
    val unread_count: Int,
    val is_connected: Boolean,
    val peer_count: Long,
    val collapsed: Boolean
)

/**
 * Makes the texts of the row of one group. Never throws.
 */
fun group_row_state(groupItem: GroupItem, unread_count: Int, offline_peer_count: Long, collapsed: Boolean): GroupRowState
{
    val is_private = (groupItem.privacyState == TOX_GROUP_PRIVACY_STATE.TOX_GROUP_PRIVACY_STATE_PRIVATE.value)
    // HINT: every state that is not "public" is shown as private in the tooltip
    var privacy_text = "private"
    if (groupItem.privacyState == TOX_GROUP_PRIVACY_STATE.TOX_GROUP_PRIVACY_STATE_PUBLIC.value)
    {
        privacy_text = "public"
    }
    var show_name = groupItem.name
    if (collapsed)
    {
        show_name = groupItem.name.take(GROUP_ROW_COLLAPSED_NAME_LENGTH)
    }
    return GroupRowState(
        name = show_name,
        name_is_long = ((groupItem.name.length > GROUPS_COLUMN_GROUPNAME_LEN_THRESHOLD) && (!collapsed)),
        is_private = is_private,
        tooltip = "Group Name: " + groupItem.name + "\n" +
                "Group ID: " + groupItem.groupId + "\n" +
                "Group Privacy State: " + privacy_text + "\n" +
                "Offline Peers: " + offline_peer_count + "\n",
        unread_count = unread_count,
        is_connected = (groupItem.isConnected != 0),
        peer_count = groupItem.numPeers.toLong(),
        collapsed = collapsed
    )
}

@Composable
fun GroupItemView(
    groupItem: GroupItem,
    modifier: Modifier = Modifier,
    peercollapsed: Boolean,
)
{
    val unread_counts by globalgrpstoreunreadmsgs.stateFlow.collectAsState()
    GroupRowLayout(
        state = group_row_state(
            groupItem = groupItem,
            unread_count = unread_counts.count_of(groupItem.groupId),
            offline_peer_count = GroupActions.offline_peer_count(groupItem.groupId),
            collapsed = peercollapsed
        ),
        modifier = modifier
    )
}

/**
 * Draws the row of one group: privacy icon, name with the unread badge,
 * the connection dot and the number of peers. It only uses its parameters.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GroupRowLayout(state: GroupRowState, modifier: Modifier = Modifier)
{
    var icon = Icons.Filled.Public
    var icon_description = i18n("ui.group.public")
    if (state.is_private)
    {
        icon = Icons.Filled.LockPerson
        icon_description = i18n("ui.group.private")
    }
    var icon_height = GROUP_ROW_ICON_HEIGHT
    var indicator_gap = GROUP_ROW_INDICATOR_GAP
    var peer_count_size = PEER_COUNT_CIRCLE_SIZE
    if (state.collapsed)
    {
        icon_height = GROUP_ROW_ICON_HEIGHT_COLLAPSED
        indicator_gap = 0.dp
        peer_count_size = PEER_COUNT_CIRCLE_SIZE_COLLAPSED
    }
    var name_style = AppTheme.type.body_large
    if (state.name_is_long)
    {
        name_style = AppTheme.type.body_large.copy(fontSize = AppTheme.text.body_small)
    }
    Row(
        horizontalArrangement = spacedBy(indicator_gap),
        verticalAlignment = CenterVertically,
        modifier = modifier.height(IntrinsicSize.Min)
    ) {
        Row(
            verticalAlignment = Bottom,
            modifier = Modifier.weight(1f, fill = true),
        ) {
            Tooltip(text = icon_description) {
                Icon(imageVector = icon, modifier = Modifier.height(icon_height),
                    contentDescription = icon_description)
            }
            if (!state.collapsed)
            {
                Spacer(modifier = Modifier.randomDebugBorder().width(GROUP_ROW_ICON_NAME_GAP))
            }
            Box {
                Column(Modifier.align(BottomStart).randomDebugBorder()) {
                    Spacer(modifier = Modifier.randomDebugBorder().height(GROUP_ROW_SPACE_ABOVE_NAME))
                    Column(
                        horizontalAlignment = Start,
                        modifier = Modifier.randomDebugBorder()
                    ) {
                        Tooltip(text = state.tooltip) {
                            AppText(
                                text = state.name,
                                style = name_style,
                                maxLines = 1,
                                overflow = Ellipsis,
                            )
                        }
                    }
                }
                NumberBadge(
                    num = state.unread_count,
                    modifier = Modifier.align(TopStart).offset(GROUP_ROW_BADGE_OFFSET_X, GROUP_ROW_BADGE_OFFSET_Y)
                )
            }
        }
        if (!state.collapsed)
        {
            // HINT: a group has no UDP or TCP state, "connected" is shown like UDP
            var connection_status = TOX_CONNECTION.TOX_CONNECTION_NONE.value
            if (state.is_connected)
            {
                connection_status = TOX_CONNECTION.TOX_CONNECTION_UDP.value
            }
            ConnectionIndicator(
                modifier = Modifier.padding(end = GROUP_ROW_END_PADDING).requiredSize(GROUP_ROW_INDICATOR_SIZE),
                isConnected = connection_status
            )
        }
        PeerCountCircle(
            peercollapsed = state.collapsed,
            peerCount = state.peer_count,
            modifier = Modifier.padding(end = GROUP_ROW_END_PADDING).requiredSize(peer_count_size)
        )
    }
}

/**
 * The round counter with the number of peers of a group.
 */
@Composable
fun PeerCountCircle(
    peercollapsed: Boolean,
    peerCount: Long,
    modifier: Modifier = Modifier,
)
{
    var border_width = PEER_COUNT_CIRCLE_BORDER_WIDTH
    var text_size = AppTheme.text.caption
    if (peercollapsed)
    {
        border_width = 0.dp
        text_size = AppTheme.text.micro
    }
    Box(
        modifier = modifier
            .border(border_width, AppTheme.colors.base.outline, CircleShape)
            .background(AppTheme.colors.lists.peer_count_background, CircleShape)
    )
    {
        AppText(text = "" + peerCount,
            modifier = Modifier.align(Alignment.Center),
            style = TextStyle(fontSize = text_size)
        )
    }
}
