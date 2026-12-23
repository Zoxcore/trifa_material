@file:Suppress("FunctionName", "SpellCheckingInspection", "LiftReturnOrAssignment", "LocalVariableName", "ConvertToStringTemplate")

package org.briarproject.briar.desktop.contact

import GroupActions
import com.zoffcc.applications.trifa.HelperGeneric.PeerPubkeyShort
import GROUP_COLLAPSED_PEER_COLUMN_WIDTH
import GROUP_PEER_COLUMN_WIDTH
import ChatColorsConfig
import GROUP_PEER_HEIGHT
import GroupPrivateLock
import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.window.DialogProperties
import com.zoffcc.applications.trifa.HelperGeneric.get_self_group_role
import com.zoffcc.applications.trifa.HelperGeneric.is_peer_self
import com.zoffcc.applications.trifa.HelperGeneric.is_self_group_role_founder
import com.zoffcc.applications.trifa.HelperGeneric.is_self_group_role_moderator
import com.zoffcc.applications.trifa.StateGroupPeers
import com.zoffcc.applications.trifa.ToxVars
import kotlinx.coroutines.DelicateCoroutinesApi
import org.briarproject.briar.desktop.ui.ConfirmDialog
import org.briarproject.briar.desktop.ui.ListItemView
import org.briarproject.briar.desktop.ui.VerticallyScrollableArea
import org.briarproject.briar.desktop.utils.InternationalizationUtils.i18n
import privateLockLine
import randomDebugBorder
import send_private_group_message
import kotlin.math.max
import kotlin.math.min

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
    width(if(peercollapsed) GROUP_COLLAPSED_PEER_COLUMN_WIDTH else GROUP_PEER_COLUMN_WIDTH).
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
                activePmPeer = null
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
                               //grouppeerstore.select(item.pubkey)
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
                        .heightIn(min = GROUP_PEER_HEIGHT)
                        .fillMaxWidth()
                        .randomDebugBorder()
                        .background(GroupPeerListBgColor(item))
                        .privateLockLine(is_locked_peer)
                        .padding(vertical = 8.dp)
                        .padding(start = if(peercollapsed) 2.dp else 3.dp, end = if(peercollapsed) 0.dp else 3.dp)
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
        return ChatColorsConfig.PRIVATE_LOCK_BANNER_BACKGROUND
    }
    if (is_peer_self(item.groupID.lowercase(), item.pubkey))
    {
        return Color(0x12FF00FF)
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
        menu_items_list.add(ContextMenuItem("kick") {
            onKick()
        })
        menu_items_list.add(ContextMenuItem("make observer") {
            GroupActions.set_peer_role_in_background(item.groupID, item.pubkey,
                ToxVars.Tox_Group_Role.TOX_GROUP_ROLE_OBSERVER.value)
        })
        menu_items_list.add(ContextMenuItem("make normal user") {
            GroupActions.set_peer_role_in_background(item.groupID, item.pubkey,
                ToxVars.Tox_Group_Role.TOX_GROUP_ROLE_USER.value)
        })
    }
    if (is_admin)
    {
        menu_items_list.add(ContextMenuItem("make moderator") {
            GroupActions.set_peer_role_in_background(item.groupID, item.pubkey,
                ToxVars.Tox_Group_Role.TOX_GROUP_ROLE_MODERATOR.value)
        })
    }
    menu_items_list.add(ContextMenuItem("start private chat") {
        // HINT: all messages of this group go to this peer until the lock is opened
        GroupPrivateLock.lock(item.groupID, item.pubkey)
    })
    menu_items_list.add(ContextMenuItem("send private message (one message)") {
        onSendOnePrivateMessage()
    })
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
        title = "Kick Peer",
        question = "Are you sure you want to kick this peer out of the group?",
        confirm_label = "Kick",
        destructive = true,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        content_spacing = KICK_DIALOG_CONTENT_SPACING
    ) {
            androidx.compose.material3.Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = androidx.compose.ui.Modifier.fillMaxWidth()
            ) {
                androidx.compose.material3.Text(
                    text = "${PeerPubkeyShort(peer.pubkey)} / ${peer.name.take(20)}",
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = androidx.compose.ui.Modifier.padding(12.dp),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
    }
}

/**
 * A dialog to write one private message to [peer]. [onSend] gets the
 * text when the user presses Send. Nothing is sent here.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateMessageDialog(peer: GroupPeerItem, onSend: (String) -> Unit, onDismiss: () -> Unit)
{
    var pmTextMessage by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(24.dp)
            .wrapContentHeight()
            .widthIn(max = 1200.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                // Modern Two-Tier Header Layout
                Column(modifier = Modifier.padding(bottom = 16.dp)) {
                    Text(
                        text = "Private Message",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "To: ${PeerPubkeyShort(peer.pubkey)} / ${peer.name.take(20)}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Beautifully Styled Text Field Container
                OutlinedTextField(
                    value = pmTextMessage,
                    onValueChange = { pmTextMessage = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal),
                    label = { Text("Your Message") },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .focusRequester(focusRequester),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Modern Action Buttons Layer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        enabled = pmTextMessage.isNotBlank(), // UX Improvement: Disables when input is empty
                        shape = RoundedCornerShape(100.dp),
                        onClick = {
                            if (pmTextMessage.isNotBlank())
                            {
                                onSend(pmTextMessage)
                            }
                        }
                    ) {
                        Text(
                            text = "Send",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
