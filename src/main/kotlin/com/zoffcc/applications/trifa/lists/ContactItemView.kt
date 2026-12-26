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

import androidx.compose.ui.Alignment.Companion.BottomEnd
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.HelperGeneric.FriendPubkeyShort
import CONTACT_COLUMN_CONTACTNAME_LEN_THRESHOLD
import PUSHURL_SHOW_LEN_THRESHOLD
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Alignment.Companion.Start
import androidx.compose.ui.Alignment.Companion.Top
import androidx.compose.ui.Alignment.Companion.TopEnd
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow.Companion.Ellipsis
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.HelperFriend.get_friend_name_from_pubkey
import com.zoffcc.applications.trifa.IgnoredErrors
import com.zoffcc.applications.trifa.HelperRelay.get_friend_of_relay
import com.zoffcc.applications.trifa.HelperRelay.get_relay_for_friend
import com.zoffcc.applications.trifa.HelperRelay.is_any_relay
import globalfrndstoreunreadmsgs
import com.zoffcc.applications.trifa.ui.NumberBadge
import com.zoffcc.applications.trifa.ui.Tooltip
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

/*
 * One row of the friend list.
 *
 *     ContactItemView      reads the unread counter and the relay names
 *     contact_row_state()  makes the texts of the row. No Compose in it
 *     ContactRowLayout     only draws what is in ContactRowState
 */

private val CONTACT_ROW_AVATAR_SIZE = 45.dp
private val CONTACT_ROW_AVATAR_TEXT_GAP = 6.dp
private val CONTACT_ROW_INDICATOR_GAP = 8.dp
private val CONTACT_ROW_INDICATOR_SIZE = 16.dp
private val CONTACT_ROW_INDICATOR_OFFSET = 2.dp
private val CONTACT_ROW_START_PADDING = 6.dp
private val CONTACT_ROW_BADGE_OFFSET_X = 6.dp
private val CONTACT_ROW_BADGE_OFFSET_Y = (-6).dp

/**
 * Everything the row of one friend shows.
 */
class ContactRowState(
    // HINT: the avatar is loaded from this
    val contact: ContactItem,
    val name: String,
    // HINT: a long name is drawn in a smaller text size
    val name_is_long: Boolean,
    // HINT: "" when the IP address is not known
    val ip_address: String,
    val ip_address_is_long: Boolean,
    val tooltip: String,
    val unread_count: Int,
    val connection_status: Int
)

/**
 * Makes the texts of the row of one friend. Never throws.
 */
fun contact_row_state(contactItem: ContactItem, unread_count: Int): ContactRowState
{
    var show_name = contactItem.name
    if (show_name.isEmpty())
    {
        show_name = FriendPubkeyShort(contactItem.pubkey)
    }
    var relay_text = ""
    var pushurl_text = ""
    try
    {
        // HINT: a relay shows the name of the friend that it belongs to
        if (is_any_relay(contactItem.pubkey.uppercase()))
        {
            val friendpubkey_for_relay = get_friend_of_relay(contactItem.pubkey.uppercase())
            if (!friendpubkey_for_relay.isNullOrEmpty())
            {
                val friend_name_for_relay = get_friend_name_from_pubkey(friendpubkey_for_relay)
                if (!friend_name_for_relay.isNullOrEmpty())
                {
                    show_name = show_name + " (" + friend_name_for_relay + ")"
                }
            }
        }
        val friend_relay = get_relay_for_friend(contactItem.pubkey.uppercase())
        if (!friend_relay.isNullOrEmpty())
        {
            relay_text = "\n" + "Relay (ToxProxy): " + friend_relay
        }
    }
    catch (e: Exception)
    {
        IgnoredErrors.log("ContactItemView.kt:contact_row_state", e)
    }
    if (!contactItem.push_url.isNullOrEmpty())
    {
        pushurl_text = "\n" + "Push URL: " + contactItem.push_url
    }
    if (pushurl_text.length > PUSHURL_SHOW_LEN_THRESHOLD)
    {
        pushurl_text = pushurl_text.take(PUSHURL_SHOW_LEN_THRESHOLD) + "..."
    }
    var shown_unread_count = unread_count
    if (contactItem.is_relay)
    {
        shown_unread_count = 0
    }
    return ContactRowState(
        contact = contactItem,
        name = show_name,
        name_is_long = (show_name.length > CONTACT_COLUMN_CONTACTNAME_LEN_THRESHOLD),
        ip_address = contactItem.ip_addr,
        ip_address_is_long = (contactItem.ip_addr.length > CONTACT_COLUMN_CONTACTNAME_LEN_THRESHOLD),
        tooltip = i18n("ui.tip.name") + " " + show_name + "\n" +
                "Pubkey: " + contactItem.pubkey + relay_text + pushurl_text + "\n" +
                "IP: " + contactItem.ip_addr,
        unread_count = shown_unread_count,
        connection_status = contactItem.isConnected
    )
}

@Composable
fun ContactItemView(
    contactItem: ContactItem,
    modifier: Modifier = Modifier,
)
{
    val unread_counts by globalfrndstoreunreadmsgs.stateFlow.collectAsState()
    ContactRowLayout(
        state = contact_row_state(contactItem, unread_counts.count_of(contactItem.pubkey)),
        modifier = modifier
    )
}

/**
 * Draws the row of one friend: avatar with the unread badge and the
 * connection dot on it, name and IP address. It only uses its parameters.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContactRowLayout(state: ContactRowState, modifier: Modifier = Modifier)
{
    val normal_style: TextStyle = AppTheme.type.body_large.copy(lineHeight = TextUnit.Unspecified)
    var name_style = normal_style
    if (state.name_is_long)
    {
        name_style = normal_style.copy(fontSize = AppTheme.text.body_small)
    }
    // HINT: an empty second line keeps the small size, so that the row height stays the same
    var ip_style = normal_style.copy(fontSize = AppTheme.text.body_small)
    if (state.ip_address.isNotEmpty())
    {
        ip_style = normal_style
        if (state.ip_address_is_long)
        {
            ip_style = normal_style.copy(fontSize = AppTheme.text.caption)
        }
    }
    Row(
        horizontalArrangement = spacedBy(CONTACT_ROW_INDICATOR_GAP),
        verticalAlignment = CenterVertically,
        modifier = modifier
            // allows content to be bottom-aligned
            .height(IntrinsicSize.Min)
    ) {
        Row(
            verticalAlignment = CenterVertically,
            modifier = Modifier.weight(1f, fill = true).padding(start = CONTACT_ROW_START_PADDING),
        ) {
            Box(Modifier.align(Top)) {
                ProfileCircle(CONTACT_ROW_AVATAR_SIZE, state.contact)
                NumberBadge(
                    num = state.unread_count,
                    modifier = Modifier.align(TopEnd).offset(CONTACT_ROW_BADGE_OFFSET_X, CONTACT_ROW_BADGE_OFFSET_Y)
                )
                // HINT: the connection dot sits on the lower right edge of the avatar
                ConnectionIndicator(
                    modifier = Modifier.align(BottomEnd)
                        .offset(CONTACT_ROW_INDICATOR_OFFSET, CONTACT_ROW_INDICATOR_OFFSET)
                        .requiredSize(CONTACT_ROW_INDICATOR_SIZE),
                    isConnected = state.connection_status
                )
            }
            Column(
                horizontalAlignment = Start,
                modifier = Modifier.padding(start = CONTACT_ROW_AVATAR_TEXT_GAP)
            ) {
                Tooltip(text = state.tooltip) {
                    Column {
                        AppText(
                            text = state.name,
                            style = name_style,
                            maxLines = 1,
                            overflow = Ellipsis,
                        )
                        AppText(
                            text = state.ip_address,
                            style = ip_style,
                            maxLines = 1,
                            overflow = Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
