@file:Suppress("LocalVariableName")

package org.briarproject.briar.desktop.contact

import com.zoffcc.applications.trifa.IgnoredErrors
import GroupActions
import BG_COLOR_OWN_RELAY_CONTACT_ITEM
import FriendActions
import BG_COLOR_RELAY_CONTACT_ITEM
import CONTACTITEM_HEIGHT
import CONTACT_COLUMN_WIDTH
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
import org.briarproject.briar.desktop.ui.ListItemView
import org.briarproject.briar.desktop.ui.VerticallyScrollableArea
import org.briarproject.briar.desktop.utils.InternationalizationUtils.i18n
import randomDebugBorder

/*
 * The friend list on the left, its right click menu, and the dialogs for
 * deleting a friend, deleting messages and inviting a friend to a group.
 */

@OptIn(DelicateCoroutinesApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ContactList(
    contactList: StateContacts,
) = Column(
    modifier = Modifier.fillMaxHeight().width(CONTACT_COLUMN_WIDTH).background(Color.Transparent),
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
            title = "Delete Contact",
            question = "Are you sure you want to delete this contact and all associated messages and files?",
            confirm_label = "Delete",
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
            title = "Delete All Messages and Files",
            question = "Are you sure you want to delete all messages and files for this contact? The contact itself will remain",
            confirm_label = "Delete All",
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
            title = "Confirm Invitation",
            question = "You are about to invite the following contact:",
            confirm_label = "Invite",
            destructive = false,
            contact = invite.contact,
            onConfirm = {
                pendingInvite = null
                GlobalScope.launch {
                    GroupActions.invite_friend(invite.group_id, invite.contact.pubkey)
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

    VerticallyScrollableArea(modifier = Modifier.randomDebugBorder().fillMaxSize()) { scrollState ->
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
                        globalfrndstoreunreadmsgs.hard_clear_unread_per_friend_message_count(item.pubkey)
                        contactstore.select(item.pubkey)
                        contactstore.fullHistoryActive(false)
                    },
                    selected = (contactList.selectedContactPubkey == item.pubkey)
                ) {
                    var bgcolor = if (item.is_relay) Color(BG_COLOR_RELAY_CONTACT_ITEM) else Color.Transparent
                    try
                    {
                        if (is_own_relay(item.pubkey))
                        {
                            bgcolor = Color(BG_COLOR_OWN_RELAY_CONTACT_ITEM)
                        }
                    }
                    catch(e: Exception)
                    {
                        IgnoredErrors.log("ContactList.kt:ContactList", e)
                    }
                    val modifier = Modifier
                        .heightIn(min = CONTACTITEM_HEIGHT)
                        .fillMaxWidth()
                        .background(bgcolor)
                        .padding(vertical = 8.dp)
                        .padding(start = 16.dp, end = 4.dp)
                    ContextMenuArea(items = {
                        listOf(
                            ContextMenuItem("invite to group") {
                                contactToPickGroupFor = item
                            },
                            ContextMenuItem("delete") {
                                itemToDelete = item
                            },
                            ContextMenuItem("delete all messages and files") {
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
