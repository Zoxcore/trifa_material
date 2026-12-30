@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.lists.CollapsibleListColumn
import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import com.zoffcc.applications.trifa.FriendSettingDetails
import com.zoffcc.applications.trifa.GroupSettingDetails
import com.zoffcc.applications.trifa.MainActivity.Companion.PREF__ngc_mid_active
import com.zoffcc.applications.trifa.TrifaToxService.Companion.clear_grouppeers
import com.zoffcc.applications.trifa.TrifaToxService.Companion.load_grouppeers
import com.zoffcc.applications.trifa.TrifaToxService.Companion.update_group_peers_ui_from_middleware
import kotlinx.coroutines.launch
import com.zoffcc.applications.trifa.settings.SettingDetails
import com.zoffcc.applications.trifa.lists.ContactList
import com.zoffcc.applications.trifa.lists.GroupList
import com.zoffcc.applications.trifa.lists.GroupPeerList
import com.zoffcc.applications.trifa.ui.AboutScreen
import com.zoffcc.applications.trifa.ui.AddFriend
import com.zoffcc.applications.trifa.ui.AddGroup
import com.zoffcc.applications.trifa.ui.ExplainerChat
import com.zoffcc.applications.trifa.ui.ExplainerGroup
import com.zoffcc.applications.trifa.ui.ExplainerInfoIsRelay
import com.zoffcc.applications.trifa.ui.ExplainerToxNotRunning
import com.zoffcc.applications.trifa.ui.ListPosition
import com.zoffcc.applications.trifa.ui.NetprofScreen
import com.zoffcc.applications.trifa.ui.UiMode
import com.zoffcc.applications.trifa.ui.UiPlaceholder
import com.zoffcc.applications.trifa.ui.VerticalDivider

/*
 * The big area below the top bar. Which screen it shows depends on the
 * button that is selected in the sidebar on the left (uiMode).
 */

@Composable
fun MainContent(uiMode: UiMode, tox_running_state: String, ui_scale: Float)
{
    // HINT: these stay here while another screen is shown, so that the lists
    //       can come back at the same position
    val contact_list_position = remember { ListPosition() }
    val group_list_position = remember { ListPosition() }

    when (uiMode)
    {
        UiMode.CONTACTS ->
        {
            ContactsScreen(ui_scale = ui_scale, list_position = contact_list_position)
        }
        UiMode.GROUPS ->
        {
            GroupsScreen(ui_scale = ui_scale, list_position = group_list_position)
        }
        UiMode.ADDFRIEND ->
        {
            hide_lists_and_settings()
            if (tox_running_state == "running") AddFriend()
            else ExplainerToxNotRunning()
        }
        UiMode.ADDGROUP ->
        {
            hide_lists_and_settings()
            if (tox_running_state == "running") AddGroup()
            else ExplainerToxNotRunning()
        }
        UiMode.SETTINGS ->
        {
            hide_lists_and_settings()
            SettingDetails()
        }
        UiMode.NETPROFILER ->
        {
            hide_lists_and_settings()
            NetprofScreen()
        }
        UiMode.ABOUT ->
        {
            hide_lists_and_settings()
            AboutScreen()
        }
        else ->
        {
            hide_lists_and_settings()
            UiPlaceholder()
        }
    }
}

@Composable
private fun ContactsScreen(ui_scale: Float, list_position: ListPosition)
{
    groupsettingsstore.visible(false)
    contactstore.visible(true)
    groupstore.visible(false)
    val focusRequester = remember { FocusRequester() }
    Row(modifier = Modifier.randomDebugBorder()) {
        val contacts by contactstore.stateFlow.collectAsState()
        val ContactListScope = rememberCoroutineScope()
        ContactList(contactList = contacts, position = list_position)
        VerticalDivider()
        val friendsettings by friendsettingsstore.stateFlow.collectAsState()
        if ((friendsettings.visible) && (contacts.selectedContactPubkey != null)) // show friend settings
        {
            FriendSettingDetails(contacts.selectedContactPubkey)
        }
        else // -- show friend messages
        {
            if (contacts.selectedContactPubkey == null)
            {
                ExplainerChat()
            }
            else
            {
                if ((contacts.selectedContact != null) && (contacts.selectedContact!!.is_relay))
                {
                    ExplainerInfoIsRelay(contacts.selectedContact)
                }
                else
                {
                    load_messages_for_friend(contacts.selectedContactPubkey, contacts.fullHistoryActive)
                    ContactListScope.launch {
                        globalstore.try_clear_unread_message_count()
                        globalfrndstoreunreadmsgs.try_clear(contacts.selectedContactPubkey)
                    }
                    ChatAppWithScaffold(focusRequester = focusRequester, contactList = contacts, ui_scale = ui_scale)
                    LaunchedEffect(contacts.selectedContactPubkey) {
                        // HINT: focus on the message input field
                        focusRequester.requestFocus()
                        contactstore.messageresetFilter()
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupsScreen(ui_scale: Float, list_position: ListPosition)
{
    friendsettingsstore.visible(false)
    contactstore.visible(false)
    groupstore.visible(true)
    val groupfocusRequester = remember { FocusRequester() }
    val groups by groupstore.stateFlow.collectAsState()
    val grouppeers by grouppeerstore.stateFlow.collectAsState()
    val globalstore__ by globalstore.stateFlow.collectAsState()
    Row(modifier = Modifier.randomDebugBorder()) {
        CollapsibleListColumn(
            collapsed = globalstore__.peerListCollapse,
            expanded_width = AppTheme.sizes.groups_column_width,
            collapsed_width = AppTheme.sizes.groups_collapsed_column_width
        ) { show_narrow_rows ->
            GroupList(groupList = groups, position = list_position, peercollapsed = show_narrow_rows)
        }
        VerticalDivider()
        val groupsettings by groupsettingsstore.stateFlow.collectAsState()
        if (groups.selectedGroupId == null)
        {
            ExplainerGroup()
        }
        else
        {
            if ((groupsettings.visible) && (groups.selectedGroupId != null)) // show group settings
            {
                GroupSettingDetails(groups.selectedGroupId)
            }
            else // -- show group messages and peer
            {
                clear_grouppeers()
                if (groups.selectedGroupId != null)
                {
                    if (!PREF__ngc_mid_active)
                    {
                        load_grouppeers(groups.selectedGroupId!!)
                    }
                    else
                    {
                        update_group_peers_ui_from_middleware(groups.selectedGroupId!!)
                    }
                }
                val GroupPeerListScope = rememberCoroutineScope()
                CollapsibleListColumn(
                    collapsed = globalstore__.peerListCollapse,
                    expanded_width = AppTheme.sizes.group_peer_column_width,
                    collapsed_width = AppTheme.sizes.group_collapsed_peer_column_width
                ) { show_narrow_rows ->
                    GroupPeerList(grouppeerList = grouppeers, peercollapsed = show_narrow_rows)
                }
                VerticalDivider()
                load_groupmessages(groups.selectedGroupId, groups.fullHistoryActive)
                GroupPeerListScope.launch {
                    globalstore.try_clear_unread_group_message_count()
                    globalgrpstoreunreadmsgs.try_clear(groups.selectedGroupId)
                }
                GroupAppWithScaffold(focusRequester = groupfocusRequester, groupList = groups, ui_scale = ui_scale)
                LaunchedEffect(groups.selectedGroupId) {
                    // HINT: focus on the group message input field
                    groupfocusRequester.requestFocus()
                    groupstore.groupmessageresetFilter()
                }
            }
        }
    }
}

/**
 * Tells the stores that the friend list, the group list and both settings
 * pages are not on screen. The stores use this to decide if a new message
 * has to be counted as unread.
 */
fun hide_lists_and_settings()
{
    groupsettingsstore.visible(false)
    friendsettingsstore.visible(false)
    contactstore.visible(false)
    groupstore.visible(false)
}
