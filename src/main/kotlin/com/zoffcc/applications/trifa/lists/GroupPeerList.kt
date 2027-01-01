@file:Suppress("FunctionName", "SpellCheckingInspection", "LiftReturnOrAssignment", "LocalVariableName", "ConvertToStringTemplate")

package com.zoffcc.applications.trifa.lists

import com.zoffcc.applications.trifa.GroupSilentPeers
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.components.AppDialog
import com.zoffcc.applications.trifa.design.components.AppOutlinedTextField
import com.zoffcc.applications.trifa.design.components.AppTextButton
import com.zoffcc.applications.trifa.design.components.AppButton
import com.zoffcc.applications.trifa.design.AppTheme
import GroupActions
import com.zoffcc.applications.trifa.HelperGeneric.PeerPubkeyShort
import GroupPrivateLock
import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.HelperGeneric.get_self_group_role
import com.zoffcc.applications.trifa.HelperGeneric.is_peer_self
import com.zoffcc.applications.trifa.HelperGeneric.is_self_group_role_founder
import com.zoffcc.applications.trifa.HelperGeneric.is_self_group_role_moderator
import com.zoffcc.applications.trifa.StateGroupPeers
import com.zoffcc.applications.trifa.ToxVars
import kotlinx.coroutines.DelicateCoroutinesApi
import com.zoffcc.applications.trifa.ui.ConfirmDialog
import com.zoffcc.applications.trifa.ui.ListItemView
import com.zoffcc.applications.trifa.ui.VerticallyScrollableArea
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.chat.MessagePartsInfo
import privateLockLine
import send_text_in_parts
import split_message
import randomDebugBorder
import send_private_group_message
import kotlin.math.min

// HINT: sizes that only this file uses
private val PRIVATE_MESSAGE_DIALOG_MAX_WIDTH = 1200.dp
private val PRIVATE_MESSAGE_FIELD_HEIGHT = 130.dp

/*
 * The peer list of the open group, its right click menu (roles, kick,
 * private chat) and the dialogs that belong to it.
 */

@OptIn(DelicateCoroutinesApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GroupPeerList(
    grouppeerList: StateGroupPeers,
    peercollapsed: Boolean,
) = Column(
    modifier = Modifier.fillMaxHeight().
    width(if(peercollapsed) AppTheme.sizes.group_collapsed_peer_column_width else AppTheme.sizes.group_peer_column_width).
    background(Color.Transparent)
) {
    // HINT: each of these is null while its dialog is closed
    var activePmPeer by remember { mutableStateOf<GroupPeerItem?>(null) }
    var kickPeer by remember { mutableStateOf<GroupPeerItem?>(null) }

    val kick_peer_item = kickPeer
    if (kick_peer_item != null)
    {
        KickPeerDialog(
            peer = kick_peer_item,
            onConfirm = {
                kickPeer = null
                GroupActions.kick_peer_in_background(kick_peer_item.groupID, kick_peer_item.pubkey)
            },
            onDismiss = {
                kickPeer = null
            }
        )
    }

    val pm_peer_item = activePmPeer
    if (pm_peer_item != null)
    {
        PrivateMessageDialog(
            peer = pm_peer_item,
            onSend = { text ->
                send_private_group_message(pm_peer_item.groupID, pm_peer_item.pubkey, text)
            },
            onDismiss = {
                activePmPeer = null
            }
        )
    }

    VerticallyScrollableArea(modifier = Modifier.randomDebugBorder().fillMaxSize()) { scrollState ->
        LazyColumn(
            state = scrollState,
            modifier = Modifier
                .semantics {
                    contentDescription = i18n("ui.access_group_peerlist")
                }
                .selectableGroup()
        ) {
            items(
                items = grouppeerList.grouppeers,
                key = { item -> item.pubkey },
                contentType = { item -> item::class }
            ) { item ->
                ListItemView(
                    onSelect = {
                        // HINT: if the group is locked, a click on another online peer moves the lock to it
                        if (GroupPrivateLock.get_locked_peer(item.groupID) != null)
                        {
                            if ((item.connectionStatus != 0) && (!is_peer_self(item.groupID, item.pubkey)))
                            {
                                GroupPrivateLock.lock(item.groupID, item.pubkey)
                            }
                        }
                        },
                    selected = (grouppeerList.selectedGrouppeerPubkey == item.pubkey)
                ) {
                    val is_locked_peer = GroupPrivateLock.is_locked_peer(item.groupID, item.pubkey)
                    // HINT: in a locked group a click on another online peer moves the lock to it
                    val can_switch_lock = (GroupPrivateLock.get_locked_peer(item.groupID) != null) &&
                            (!is_locked_peer) && (item.connectionStatus != 0) && (!is_peer_self(item.groupID, item.pubkey))
                    val modifier = Modifier
                        .heightIn(min = AppTheme.sizes.group_peer_height)
                        .fillMaxWidth()
                        .randomDebugBorder()
                        .background(GroupPeerListBgColor(item))
                        .privateLockLine(is_locked_peer)
                        .padding(vertical = AppTheme.spacing.small)
                        .padding(start = if(peercollapsed) AppTheme.spacing.tiny else AppTheme.spacing.tiny_plus, end = if(peercollapsed) 0.dp else AppTheme.spacing.tiny_plus)
                    ContextMenuArea(items = {
                        peer_context_menu_items(
                            item = item,
                            onKick = {
                                kickPeer = item
                            },
                            onSendOnePrivateMessage = {
                                activePmPeer = item.copy()
                            }
                        )
                    }) {
                        GrouppeerItemView(
                            grouppeerItem = item,
                            modifier = modifier,
                            peercollapsed = peercollapsed,
                            privateSwitchHint = can_switch_lock,
                        )
                    }
                }
            }
        }
    }
}

fun GroupPeerListBgColor(item: GroupPeerItem): Color
{
    // HINT: the peer that the group is locked to for private messages
    if (GroupPrivateLock.is_locked_peer(item.groupID, item.pubkey))
    {
        return AppTheme.colors.private_lock.banner_background
    }
    if (is_peer_self(item.groupID.lowercase(), item.pubkey))
    {
        return AppTheme.colors.lists.self_peer_row_background
    }
    else
    {
        return Color.Transparent
    }
}

/**
 * The entries of the right click menu of a peer. Which entries there are
 * depends on our own role in the group: moderators and the founder can
 * kick and change roles, only the founder can make a moderator.
 * There is no entry that acts on ourselves.
 */
fun peer_context_menu_items(item: GroupPeerItem,
                            onKick: () -> Unit,
                            onSendOnePrivateMessage: () -> Unit): List<ContextMenuItem>
{
    val is_admin = is_self_group_role_founder(get_self_group_role(item.groupID))
    val is_mod = is_self_group_role_moderator(get_self_group_role(item.groupID))
    val is_self = is_peer_self(item.groupID, item.pubkey)
    val menu_items_list = mutableListOf<ContextMenuItem>()
    if (is_self)
    {
        return menu_items_list
    }
    if (is_admin || is_mod)
    {
        menu_items_list.add(ContextMenuItem(i18n("ui.peer.menu_kick")) {
            onKick()
        })
        menu_items_list.add(ContextMenuItem(i18n("ui.peer.menu_observer")) {
            GroupActions.set_peer_role_in_background(item.groupID, item.pubkey,
                ToxVars.Tox_Group_Role.TOX_GROUP_ROLE_OBSERVER.value)
        })
        menu_items_list.add(ContextMenuItem(i18n("ui.peer.menu_user")) {
            GroupActions.set_peer_role_in_background(item.groupID, item.pubkey,
                ToxVars.Tox_Group_Role.TOX_GROUP_ROLE_USER.value)
        })
    }
    if (is_admin)
    {
        menu_items_list.add(ContextMenuItem(i18n("ui.peer.menu_moderator")) {
            GroupActions.set_peer_role_in_background(item.groupID, item.pubkey,
                ToxVars.Tox_Group_Role.TOX_GROUP_ROLE_MODERATOR.value)
        })
    }
    menu_items_list.add(ContextMenuItem(i18n("ui.peer.menu_private_chat")) {
        // HINT: all messages of this group go to this peer until the lock is opened
        GroupPrivateLock.lock(item.groupID, item.pubkey)
    })
    menu_items_list.add(ContextMenuItem(i18n("ui.peer.menu_private_message")) {
        onSendOnePrivateMessage()
    })
    if (GroupSilentPeers.is_silent(item.groupID, item.pubkey))
    {
        menu_items_list.add(ContextMenuItem(i18n("ui.peer.menu_not_silent")) {
            GroupSilentPeers.set_silent(item.groupID, item.pubkey, false)
        })
    }
    else
    {
        menu_items_list.add(ContextMenuItem(i18n("ui.peer.menu_silent")) {
            GroupSilentPeers.set_silent(item.groupID, item.pubkey, true)
        })
    }
    return menu_items_list
}

private val KICK_DIALOG_CONTENT_SPACING = 12.dp

/**
 * Asks if the peer should really be kicked out of the group.
 */
@Composable
fun KickPeerDialog(peer: GroupPeerItem, onConfirm: () -> Unit, onDismiss: () -> Unit)
{
    ConfirmDialog(
        title = i18n("ui.peer.kick_title"),
        question = i18n("ui.peer.kick_question"),
        confirm_label = i18n("ui.peer.kick"),
        destructive = true,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        content_spacing = KICK_DIALOG_CONTENT_SPACING
    ) {
            Surface(
                shape = AppTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = androidx.compose.ui.Modifier.fillMaxWidth()
            ) {
                AppText(
                    text = "${PeerPubkeyShort(peer.pubkey)} / ${peer.name.take(20)}",
                    style = AppTheme.type.body,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = androidx.compose.ui.Modifier.padding(AppTheme.spacing.medium),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
    }
}

/**
 * A dialog to write a private message to [peer]. A text that is too long
 * for one message is sent as several messages. [onSend] sends one message,
 * and returns false if it could not be sent.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateMessageDialog(peer: GroupPeerItem, onSend: (String) -> Boolean, onDismiss: () -> Unit)
{
    var pmTextMessage by remember { mutableStateOf("") }
    val message = remember(pmTextMessage) { split_message(pmTextMessage, ToxVars.TOX_MAX_MESSAGE_LENGTH) }
    var send_label = i18n("ui.send")
    if ((message.parts.size > 1) && (message.letters_too_many == 0))
    {
        send_label = send_label + " " + message.parts.size
    }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
    AppDialog(onDismiss = onDismiss, max_width = PRIVATE_MESSAGE_DIALOG_MAX_WIDTH) {
        Column(
            modifier = Modifier.padding(AppTheme.spacing.extra_large)
        ) {
            // Modern Two-Tier Header Layout
            Column(modifier = Modifier.padding(bottom = AppTheme.spacing.large)) {
                AppText(
                    text = i18n("ui.peer.private_message_title"),
                    style = AppTheme.type.dialog_title,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(AppTheme.spacing.tiny))
                AppText(
                    text = i18n("ui.peer.to") + " ${PeerPubkeyShort(peer.pubkey)} / ${peer.name.take(20)}",
                    style = AppTheme.type.body_large,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Beautifully Styled Text Field Container
            AppOutlinedTextField(
                value = pmTextMessage,
                onValueChange = { pmTextMessage = it },
                textStyle = AppTheme.type.body_large.copy(fontWeight = FontWeight.Normal),
                label = { AppText(i18n("ui.peer.your_message")) },
                singleLine = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(PRIVATE_MESSAGE_FIELD_HEIGHT)
                    .focusRequester(focusRequester)
            )
            MessagePartsInfo(message = message, background = Color.Transparent)

            Spacer(modifier = Modifier.height(AppTheme.spacing.extra_large))

            // Modern Action Buttons Layer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppTextButton(
                    onClick = onDismiss
                ) {
                    AppText(
                        text = i18n("ui.cancel"),
                        style = AppTheme.type.button,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.width(AppTheme.spacing.small))

                AppButton(
                    enabled = pmTextMessage.isNotBlank() && (message.letters_too_many == 0),
                    onClick = {
                        if (pmTextMessage.isNotBlank())
                        {
                            // HINT: the dialog stays open with the text that could not be sent
                            pmTextMessage = send_text_in_parts(pmTextMessage, ToxVars.TOX_MAX_MESSAGE_LENGTH, onSend)
                            if (pmTextMessage.isEmpty())
                            {
                                onDismiss()
                            }
                        }
                    }
                ) {
                    AppText(
                        text = send_label,
                        style = AppTheme.type.button,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
