@file:OptIn(ExperimentalComposeUiApi::class)
@file:Suppress("FunctionName", "SpellCheckingInspection", "LocalVariableName", "ConvertToStringTemplate")

import com.zoffcc.applications.trifa.HelperMessageEdit
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppChatBackground
import com.zoffcc.applications.trifa.design.components.AppIconButton
import com.zoffcc.applications.trifa.design.AppThemeRoot
import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.AVState
import com.zoffcc.applications.trifa.HelperMessage.take_screen_shot_with_selection
import com.zoffcc.applications.trifa.MainActivity.Companion.add_ngc_outgoing_file
import com.zoffcc.applications.trifa.MainActivity.Companion.add_outgoing_file
import com.zoffcc.applications.trifa.StateContacts
import com.zoffcc.applications.trifa.StateGroups
import com.zoffcc.applications.trifa.createAVStateStore
import com.zoffcc.applications.trifa.createAVStateStoreCallState
import com.zoffcc.applications.trifa.createAVStateStoreVideoCaptureFpsState
import com.zoffcc.applications.trifa.createAVStateStoreVideoPlayFpsState
import com.zoffcc.applications.trifa.createContactStore
import com.zoffcc.applications.trifa.createFriendSettingsStore
import com.zoffcc.applications.trifa.createGlobalStore
import com.zoffcc.applications.trifa.createGroupPeerStore
import com.zoffcc.applications.trifa.createGroupSettingsStore
import com.zoffcc.applications.trifa.createGroupStore
import com.zoffcc.applications.trifa.UnreadCounterStore
import com.zoffcc.applications.trifa.count_unread_friend_messages_in_database
import com.zoffcc.applications.trifa.count_unread_group_messages_in_database
import com.zoffcc.applications.trifa.createSavepathStore
import com.zoffcc.applications.trifa.createToxDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.zoffcc.applications.trifa.utils.FilePicker.pickFileUsingDialog
import org.jetbrains.compose.resources.ExperimentalResourceApi

// HINT: sizes that only this file uses
private val FRIEND_CHAT_BUTTONS_WIDTH = 80.dp

/*
 * The chat area for a friend (ChatApp...) and for a group (GroupApp...):
 * title bar with search, settings and call buttons, the message list, the
 * input field, the attach button and drag and drop of files.
 *
 * Also creates all stores of the app, once, at the top of this file.
 */

private const val TAG = "trifa.Chatapp"
val myUser = User("Me", picture = null, toxpk = "AAA")
val messagestore = CoroutineScope(SupervisorJob()).createMessageStore()
val globalstore = CoroutineScope(SupervisorJob()).createGlobalStore()
val globalfrndstoreunreadmsgs = UnreadCounterStore(::count_unread_friend_messages_in_database)
val globalgrpstoreunreadmsgs = UnreadCounterStore(::count_unread_group_messages_in_database)
val groupmessagestore = CoroutineScope(SupervisorJob()).createGroupMessageStore()
val contactstore = CoroutineScope(SupervisorJob()).createContactStore()
val grouppeerstore = CoroutineScope(SupervisorJob()).createGroupPeerStore()
val groupsettingsstore = CoroutineScope(SupervisorJob()).createGroupSettingsStore()
val friendsettingsstore = CoroutineScope(SupervisorJob()).createFriendSettingsStore()
val groupstore = CoroutineScope(SupervisorJob()).createGroupStore()
val savepathstore = CoroutineScope(SupervisorJob()).createSavepathStore()
val toxdatastore = CoroutineScope(SupervisorJob()).createToxDataStore()
val avstatestore = CoroutineScope(SupervisorJob()).createAVStateStore()
val avstatestorecallstate = CoroutineScope(SupervisorJob()).createAVStateStoreCallState()
val avstatestorevcapfpsstate = CoroutineScope(SupervisorJob()).createAVStateStoreVideoCaptureFpsState()
val avstatestorevplayfpsstate = CoroutineScope(SupervisorJob()).createAVStateStoreVideoPlayFpsState()

@Composable
fun ChatAppWithScaffold(focusRequester: FocusRequester, displayTextField: Boolean = true, contactList: StateContacts, ui_scale: Float)
{
    val current_callstate by avstatestorecallstate.stateFlow.collectAsState()
    var chat_title = ""
    val selected_contact = contactList.selectedContact
    if (selected_contact != null)
    {
        chat_title = selected_contact.name
    }
    Column(modifier = Modifier.fillMaxWidth()
        .close_search_with_escape(contactList.messageFilterActive) { contactstore.messageresetFilter() })
    {
        ChatHeaderLayout(
            state = ChatHeaderState(
                title = chat_title,
                filter_active = contactList.messageFilterActive,
                filter_text = contactList.messageFilterString,
                settings_tooltip = i18n("ui.chat.friend_settings_tooltip"),
                show_call_button = true,
                call_active = (current_callstate.call_state == AVState.CALL_STATUS.CALL_STATUS_CALLING)
            ),
            message_input_focus = focusRequester,
            onFilterTextChange = {
                contactstore.messagefilterString(it)
            },
            onToggleFilter = {
                contactstore.messagefilterString("")
                contactstore.messagefilterActive(!contactstore.state.messageFilterActive)
            },
            onOpenSettings = {
                friendsettingsstore.visible(true)
            },
            onCall = ui_test_clickable("friend_video_call") {
                CallActions.start_or_end_call(contactList.selectedContactPubkey)
            }
        )
        Box(modifier = Modifier.weight(1f)) {
            ChatApp(focusRequester = focusRequester, displayTextField = displayTextField, contactList.selectedContactPubkey, ui_scale)
        }
    }
}

@Composable
fun GroupAppWithScaffold(focusRequester: FocusRequester, displayTextField: Boolean = true, groupList: StateGroups, ui_scale: Float)
{
    var chat_title = ""
    val selected_group = groupList.selectedGroup
    if (selected_group != null)
    {
        chat_title = selected_group.name
    }
    Column(modifier = Modifier.fillMaxWidth()
        .close_search_with_escape(groupList.groupmessageFilterActive) { groupstore.groupmessageresetFilter() })
    {
        ChatHeaderLayout(
            state = ChatHeaderState(
                title = chat_title,
                filter_active = groupList.groupmessageFilterActive,
                filter_text = groupList.groupmessageFilterString,
                settings_tooltip = i18n("ui.chat.group_settings_tooltip"),
                show_call_button = false,
                call_active = false
            ),
            message_input_focus = focusRequester,
            onFilterTextChange = {
                groupstore.groupmessagefilterString(it)
            },
            onToggleFilter = {
                groupstore.groupmessagefilterString("")
                groupstore.groupmessagefilterActive(!groupstore.state.groupmessageFilterActive)
            },
            onOpenSettings = {
                groupsettingsstore.visible(true)
            },
            onCall = {
            }
        )
        Box(modifier = Modifier.weight(1f)) {
            GroupApp(focusRequester = focusRequester, displayTextField = displayTextField, groupList.selectedGroupId, ui_scale)
        }
    }
}

@OptIn(ExperimentalResourceApi::class, ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class, DelicateCoroutinesApi::class)
@Composable
fun ChatApp(focusRequester: FocusRequester, displayTextField: Boolean = true, selectedContactPubkey: String?, ui_scale: Float)
{
    AppThemeRoot {
        Surface {
            Box(modifier = Modifier.fillMaxSize().randomDebugBorder()) {
                AppChatBackground(modifier = Modifier.fillMaxSize())
                Column(modifier = Modifier.fillMaxSize()) {
                    var activeReplyTarget by remember { mutableStateOf<UIMessage?>(null) }
                    var activeEmojiTarget by remember { mutableStateOf<UIMessage?>(null) }
                    var activeEmojiText by remember { mutableStateOf<String?>(null) }
                    // HINT: starts again with null when another friend is selected
                    var activeEditTarget by remember(selectedContactPubkey) { mutableStateOf<UIMessage?>(null) }

                    FileDropArea(
                        key = selectedContactPubkey,
                        mayDrop = {
                            true
                        },
                        onFileDropped = { dir, file ->
                            add_outgoing_file(dir, file, selectedContactPubkey)
                        }
                    ) {
                        Messages(ui_scale = ui_scale, selectedContactPubkey = selectedContactPubkey,
                            onReplySelected = { chosenMessage ->
                                activeEditTarget = null
                                activeReplyTarget = chosenMessage
                            },
                            onDeleteSelected = { chosenMessage ->
                                if (activeEditTarget?.id == chosenMessage.id)
                                {
                                    activeEditTarget = null
                                }
                                messagestore.remove(chosenMessage.id)
                                GlobalScope.launch(context = Dispatchers.IO, block = {
                                    // HINT: if the database delete fails the message is only gone from the screen and comes back when the chat is opened again
                                    MessageRepository.delete_friend_message(selectedContactPubkey, chosenMessage.id)
                                })
                            },
                            onEmojiSelected = { chosenMessage, emoji_text ->
                                activeEditTarget = null
                                activeEmojiTarget = chosenMessage
                                activeEmojiText = emoji_text
                            },
                            onEditSelected = { chosenMessage ->
                                activeEditTarget = chosenMessage
                            }
                        )
                    }
                    // HINT: the row has the background color and the buttons stand at its
                    //       bottom. Without that the chat wallpaper showed below the buttons
                    //       when the input field had more than one line
                    Row(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background),
                        verticalAlignment = Alignment.Bottom) {
                        if (displayTextField)
                        {
                            Box(Modifier.weight(1f)) {
                                SendMessage(focusRequester = focusRequester,
                                    selectedContactPubkey = selectedContactPubkey,
                                    replyingTo = activeReplyTarget,
                                    onCancelReply = { activeReplyTarget = null },
                                    emojiingTo = activeEmojiTarget,
                                    emojiText = activeEmojiText,
                                    onCancelEmoji = { activeEmojiTarget = null ; activeEmojiText = null },
                                    editing = message_editing(activeEditTarget) { activeEditTarget = null },
                                    onEditLastMessage = {
                                        val last_message = messagestore.state.messages.lastOrNull { it.user == myUser }
                                        if ((last_message != null) && HelperMessageEdit.can_edit_message(last_message.id))
                                        {
                                            activeEditTarget = last_message
                                        }
                                    }
                                ) { text ->
                                    val was_sent = send_friend_chat_text(selectedContactPubkey, text)
                                    if (was_sent)
                                    {
                                        // HINT: show the whole chat, so the user sees the new message
                                        contactstore.messageresetFilter()
                                    }
                                    was_sent
                                }
                            }
                        }
                        Box(Modifier.width(FRIEND_CHAT_BUTTONS_WIDTH).height(AppTheme.sizes.message_input_line_height).
                        background(MaterialTheme.colorScheme.background)) {
                            Row(modifier = Modifier.width(FRIEND_CHAT_BUTTONS_WIDTH)){
                                AppIconButton(
                                    icon = Icons.Filled.AttachFile,
                                    iconTint = AppTheme.colors.chat.input_icon,
                                    iconSize = AppTheme.sizes.icon_button,
                                    modifier = Modifier.width(AppTheme.sizes.input_button_size),
                                    contentDescription = i18n("ui.file.send"),
                                    onClick = {
                                        pickFileUsingDialog(onCloseRequest = { dir, file ->
                                            add_outgoing_file(dir, file, selectedContactPubkey)
                                        })
                                    }
                                )
                                AppIconButton(
                                    icon = Icons.Filled.Screenshot,
                                    iconTint = AppTheme.colors.chat.input_icon,
                                    iconSize = AppTheme.sizes.icon_button,
                                    modifier = Modifier.width(AppTheme.sizes.input_button_size),
                                    contentDescription = i18n("ui.chat.take_screenshot"),
                                    onClick = {
                                        take_screen_shot_with_selection(selectedContactPubkey)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalResourceApi::class, ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class, DelicateCoroutinesApi::class)
@Composable
fun GroupApp(focusRequester: FocusRequester, displayTextField: Boolean = true, selectedGroupId: String?, ui_scale: Float)
{
    AppThemeRoot {
        Surface {
            Box(modifier = Modifier.fillMaxSize().randomDebugBorder()) {
                AppChatBackground(modifier = Modifier.fillMaxSize())
                Column(modifier = Modifier.fillMaxSize()) {
                    var activeReplyTarget by remember { mutableStateOf<UIGroupMessage?>(null) }
                    var activeEmojiTarget by remember { mutableStateOf<UIGroupMessage?>(null) }
                    var activeEmojiText by remember { mutableStateOf<String?>(null) }

                    FileDropArea(
                        key = selectedGroupId,
                        mayDrop = {
                            group_files_allowed(selectedGroupId)
                        },
                        onFileDropped = { dir, file ->
                            add_ngc_outgoing_file(dir, file, selectedGroupId)
                        }
                    ) {
                        GroupMessages(ui_scale = ui_scale, selectedGroupId = selectedGroupId,
                            onReplySelected = { chosenMessage ->
                                activeReplyTarget = chosenMessage
                            },
                            onDeleteSelected = { chosenMessage ->
                                groupmessagestore.remove(chosenMessage.id)
                                GlobalScope.launch(context = Dispatchers.IO, block = {
                                    // HINT: if the database delete fails the message is only gone from the screen and comes back when the chat is opened again
                                    MessageRepository.delete_group_message(selectedGroupId, chosenMessage.id)
                                })
                            },
                            onEmojiSelected = { chosenMessage, emoji_text ->
                                activeEmojiTarget = chosenMessage
                                activeEmojiText = emoji_text
                            },
                        )
                    }
                    val attach_file_button: @Composable () -> Unit = {
                        Box(Modifier.width(AppTheme.sizes.input_button_size).height(AppTheme.sizes.message_input_line_height).
                        background(MaterialTheme.colorScheme.background)) {
                            Row(modifier = Modifier.width(AppTheme.sizes.input_button_size)){
                                AppIconButton(
                                    icon = Icons.Filled.AttachFile,
                                    iconTint = AppTheme.colors.chat.input_icon,
                                    iconSize = AppTheme.sizes.icon_button,
                                    modifier = Modifier.width(AppTheme.sizes.input_button_size),
                                    contentDescription = i18n("ui.file.send"),
                                    onClick = {
                                        if (group_files_allowed(selectedGroupId))
                                        {
                                            pickFileUsingDialog(onCloseRequest = { dir, file ->
                                                add_ngc_outgoing_file(dir, file, selectedGroupId)
                                            })
                                        }
                                    }
                                )
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                        if (displayTextField)
                        {
                            Box(Modifier.weight(1f)) {
                                GroupSendMessage (focusRequester = focusRequester,
                                    inputEnd = attach_file_button,
                                    selectedGroupId = selectedGroupId,
                                    replyingTo = activeReplyTarget,
                                    onCancelReply = { activeReplyTarget = null },
                                    emojiingTo = activeEmojiTarget,
                                    emojiText = activeEmojiText,
                                    onCancelEmoji = { activeEmojiTarget = null ; activeEmojiText = null }
                                ) { text ->
                                    // HINT: send_group_chat_text() decides if the text goes to one peer (locked group) or to the whole group
                                    val was_sent = send_group_chat_text(selectedGroupId, text)
                                    if (was_sent)
                                    {
                                        // HINT: show the whole chat, so the user sees the new message
                                        groupstore.groupmessageresetFilter()
                                    }
                                    was_sent
                                }
                            }
                        }
                        else
                        {
                            attach_file_button()
                        }
                    }
                }
            }
        }
    }
}

/**
 * Files can not be sent privately, so they must not go out while the
 * group is locked to one peer. Returns true if files may be sent to
 * the group now. If not, the user is told why.
 */
fun group_files_allowed(group_id: String?): Boolean
{
    if (GroupPrivateLock.get_locked_peer(group_id) != null)
    {
        SnackBarToast(i18n("ui.chat.files_go_to_group"))
        return false
    }
    return true
}
