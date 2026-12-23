@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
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
import org.briarproject.briar.desktop.SettingDetails
import org.briarproject.briar.desktop.contact.ContactList
import org.briarproject.briar.desktop.contact.GroupList
import org.briarproject.briar.desktop.contact.GroupPeerList
import org.briarproject.briar.desktop.ui.AboutScreen
import org.briarproject.briar.desktop.ui.AddFriend
import org.briarproject.briar.desktop.ui.AddGroup
import org.briarproject.briar.desktop.ui.ExplainerChat
import org.briarproject.briar.desktop.ui.ExplainerGroup
import org.briarproject.briar.desktop.ui.ExplainerInfoIsRelay
import org.briarproject.briar.desktop.ui.ExplainerToxNotRunning
import org.briarproject.briar.desktop.ui.NetprofScreen
import org.briarproject.briar.desktop.ui.UiMode
import org.briarproject.briar.desktop.ui.UiPlaceholder
import org.briarproject.briar.desktop.ui.VerticalDivider

/*
 * The big area below the top bar. Which screen it shows depends on the
 * button that is selected in the sidebar on the left (uiMode).
 */

@Composable
fun MainContent(uiMode: UiMode, tox_running_state: String, ui_scale: Float)
{
    when (uiMode)
    {
        UiMode.CONTACTS ->
        {
            groupsettingsstore.visible(false)
            contactstore.visible(true)
            groupstore.visible(false)
            val focusRequester = remember { FocusRequester() }
            Row(modifier = Modifier.randomDebugBorder()) {
                val contacts by contactstore.stateFlow.collectAsState()
                val ContactListScope = rememberCoroutineScope()
                ContactList(contactList = contacts)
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
                            // Log.i(TAG, "CONTACTS -> draw")
                            load_messages_for_friend(contacts.selectedContactPubkey, contacts.fullHistoryActive)
                            ContactListScope.launch {
                                globalstore.try_clear_unread_message_count()
                                globalfrndstoreunreadmsgs.try_clear_unread_per_friend_message_count(contacts.selectedContactPubkey)
                            }
                            ChatAppWithScaffold(focusRequester = focusRequester, contactList = contacts, ui_scale = ui_scale)
                            LaunchedEffect(contacts.selectedContactPubkey) {
                                // HINT: focus on the message input field
                                focusRequester.requestFocus()
                                // Log.i(TAG, "FFFFFF1111111111111: focus on the message input field")
                                contactstore.messageresetFilter()
                            }
                        }
                    }
                }
            }
        }
        UiMode.GROUPS ->
        {
            friendsettingsstore.visible(false)
            contactstore.visible(false)
            groupstore.visible(true)
            val groupfocusRequester = remember { FocusRequester() }
            val groups by groupstore.stateFlow.collectAsState()
            val grouppeers by grouppeerstore.stateFlow.collectAsState()
            val globalstore__ by globalstore.stateFlow.collectAsState()
            Row(modifier = Modifier.randomDebugBorder()) {
                Box(modifier = Modifier.animateContentSize()) {
                    GroupList(groupList = groups, peercollapsed = globalstore__.peerListCollapse)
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
                        Box(modifier = Modifier.animateContentSize()) {
                            GroupPeerList(grouppeerList = grouppeers, peercollapsed = globalstore__.peerListCollapse)
                        }
                        VerticalDivider()
                        // Log.i(TAG, "GROUPS -> draw")
                        load_groupmessages(groups.selectedGroupId, groups.fullHistoryActive)
                        GroupPeerListScope.launch {
                            globalstore.try_clear_unread_group_message_count()
                            globalgrpstoreunreadmsgs.try_clear_unread_per_group_message_count(groups.selectedGroupId)
                        }
                        GroupAppWithScaffold(focusRequester = groupfocusRequester, groupList = groups, ui_scale = ui_scale)
                        LaunchedEffect(groups.selectedGroupId) {
                            // HINT: focus on the group message input field
                            groupfocusRequester.requestFocus()
                            // Log.i(TAG, "FFFFgg1111111111111: focus on the group message input field")
                            groupstore.groupmessageresetFilter()
                        }
                    }
                }
            }
        }
        UiMode.ADDFRIEND ->
        {
            groupsettingsstore.visible(false)
            friendsettingsstore.visible(false)
            contactstore.visible(false)
            groupstore.visible(false)
            if (tox_running_state == "running") AddFriend()
            else ExplainerToxNotRunning()
        }
        UiMode.ADDGROUP ->
        {
            groupsettingsstore.visible(false)
            friendsettingsstore.visible(false)
            contactstore.visible(false)
            groupstore.visible(false)
            if (tox_running_state == "running") AddGroup()
            else ExplainerToxNotRunning()
        }
        UiMode.SETTINGS ->
        {
            groupsettingsstore.visible(false)
            friendsettingsstore.visible(false)
            contactstore.visible(false)
            groupstore.visible(false)
            SettingDetails()
        }
        UiMode.NETPROFILER ->
        {
            groupsettingsstore.visible(false)
            friendsettingsstore.visible(false)
            contactstore.visible(false)
            groupstore.visible(false)
            NetprofScreen()
        }
        UiMode.ABOUT ->
        {
            groupsettingsstore.visible(false)
            friendsettingsstore.visible(false)
            contactstore.visible(false)
            groupstore.visible(false)
            AboutScreen()
        }
        else ->
        {
            groupsettingsstore.visible(false)
            friendsettingsstore.visible(false)
            contactstore.visible(false)
            groupstore.visible(false)
            UiPlaceholder()
        }
    }
}
