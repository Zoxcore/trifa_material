@file:Suppress("LocalVariableName")

package com.zoffcc.applications.trifa.lists

import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.IgnoredErrors
import GroupActions
import FriendActions
import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.HelperRelay.is_own_relay
import com.zoffcc.applications.trifa.StateContacts
import contactstore
import friendsettingsstore
import globalfrndstoreunreadmsgs
import globalstore
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import com.zoffcc.applications.trifa.ui.ListItemView
import com.zoffcc.applications.trifa.ui.ListPosition
import com.zoffcc.applications.trifa.ui.VerticallyScrollableArea
import com.zoffcc.applications.trifa.ui.rememberListStateWithPosition
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import randomDebugBorder
import SnackBarToast

/*
 * The friend list on the left, its right click menu, and the dialogs for
 * deleting a friend, deleting messages and inviting a friend to a group.
 */

@OptIn(DelicateCoroutinesApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ContactList(
    contactList: StateContacts,
    position: ListPosition,
) = Column(
    modifier = Modifier.fillMaxHeight().width(AppTheme.sizes.contact_column_width).background(Color.Transparent),
) {
    // HINT: each of these is null while its dialog is closed
    var itemToDelete by remember { mutableStateOf<ContactItem?>(null) }
    var itemToDeleteAllMessages by remember { mutableStateOf<ContactItem?>(null) }
    var contactToPickGroupFor by remember { mutableStateOf<ContactItem?>(null) }
    var pendingInvite by remember { mutableStateOf<PendingGroupInvite?>(null) }

    val delete_item = itemToDelete
    if (delete_item != null)
    {
        ConfirmContactDialog(
            title = i18n("ui.contact.delete_title"),
            question = i18n("ui.contact.delete_question"),
            confirm_label = i18n("ui.delete"),
            destructive = true,
            contact = delete_item,
            onConfirm = {
                itemToDelete = null
                FriendActions.delete_friend_or_relay(delete_item.pubkey)
            },
            onDismiss = {
                itemToDelete = null
            }
        )
    }

    val delete_messages_item = itemToDeleteAllMessages
    if (delete_messages_item != null)
    {
        ConfirmContactDialog(
            title = i18n("ui.contact.delete_all_title"),
            question = i18n("ui.contact.delete_all_question"),
            confirm_label = i18n("ui.contact.delete_all"),
            destructive = true,
            contact = delete_messages_item,
            onConfirm = {
                itemToDeleteAllMessages = null
                FriendActions.delete_all_messages_and_files(delete_messages_item.pubkey)
            },
            onDismiss = {
                itemToDeleteAllMessages = null
            }
        )
    }

    val invite = pendingInvite
    if (invite != null)
    {
        ConfirmContactDialog(
            title = i18n("ui.contact.invite_title"),
            question = i18n("ui.contact.invite_question"),
            confirm_label = i18n("ui.contact.invite"),
            destructive = false,
            contact = invite.contact,
            onConfirm = {
                pendingInvite = null
                GlobalScope.launch {
                    if (GroupActions.invite_friend(invite.group_id, invite.contact.pubkey))
                    {
                        SnackBarToast(i18n("ui.contact.invite_sent"))
                    }
                    else
                    {
                        SnackBarToast(i18n("ui.contact.invite_failed"))
                    }
                }
            },
            onDismiss = {
                pendingInvite = null
            },
            extra_content = {
                InviteTargetGroupCard(invite.group_id, invite.group_name)
            }
        )
    }

    val pick_group_contact = contactToPickGroupFor
    if (pick_group_contact != null)
    {
        InviteToGroupDialog(
            contact = pick_group_contact,
            onGroupChosen = { group_id, group_name ->
                contactToPickGroupFor = null
                pendingInvite = PendingGroupInvite(pick_group_contact, group_id, group_name)
            },
            onDismiss = {
                contactToPickGroupFor = null
            }
        )
    }

    val list_state = rememberListStateWithPosition(
        position = position,
        keys = contactList.contacts.map { it.pubkey },
        selected_key = contactList.selectedContactPubkey
    )
    VerticallyScrollableArea(modifier = Modifier.randomDebugBorder().fillMaxSize(), scrollState = list_state) { scrollState ->
        LazyColumn(
            state = scrollState,
            modifier = Modifier
                .semantics {
                    contentDescription = i18n("ui.access_contact_list")
                }
                .selectableGroup()
        ) {
            items(
                items = contactList.contacts,
                key = { item -> item.pubkey },
                contentType = { item -> item::class }
            ) { item ->
                val ListItemViewScope = rememberCoroutineScope()
                ListItemView(
                    onSelect = {
                        friendsettingsstore.visible(false)
                        ListItemViewScope.launch { globalstore.try_clear_unread_message_count() }
                        globalfrndstoreunreadmsgs.hard_clear(item.pubkey)
                        contactstore.select(item.pubkey)
                        contactstore.fullHistoryActive(false)
                    },
                    selected = (contactList.selectedContactPubkey == item.pubkey)
                ) {
                    var bgcolor = if (item.is_relay) AppTheme.colors.lists.relay_row_background else Color.Transparent
                    try
                    {
                        if (is_own_relay(item.pubkey))
                        {
                            bgcolor = AppTheme.colors.lists.own_relay_row_background
                        }
                    }
                    catch(e: Exception)
                    {
                        IgnoredErrors.log("ContactList.kt:ContactList", e)
                    }
                    val modifier = Modifier
                        .heightIn(min = AppTheme.sizes.contactitem_height)
                        .fillMaxWidth()
                        .background(bgcolor)
                        .padding(vertical = AppTheme.spacing.small)
                        .padding(start = AppTheme.spacing.large, end = AppTheme.spacing.extra_small)
                    ContextMenuArea(items = {
                        listOf(
                            ContextMenuItem(i18n("ui.contact.menu_invite")) {
                                contactToPickGroupFor = item
                            },
                            ContextMenuItem(i18n("ui.contact.menu_delete")) {
                                itemToDelete = item
                            },
                            ContextMenuItem(i18n("ui.contact.menu_delete_all")) {
                                itemToDeleteAllMessages = item
                            },
                        )
                    }) {
                        ContactItemView(
                            contactItem = item,
                            modifier = modifier
                        )
                    }
                }
            }
        }
    }
}

/**
 * An invite the user has picked a group for, but not confirmed yet.
 */
class PendingGroupInvite(val contact: ContactItem, val group_id: String, val group_name: String)
