import com.zoffcc.applications.trifa.ToxVars
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18nF
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay

// HINT: how long the notice above the input ("... left the group ...") stays
private const val PRIVATE_LOCK_NOTICE_VISIBLE_MS = 5000L
// HINT: the banner flashes when the lock moves to another peer
private const val PRIVATE_LOCK_SWITCH_FLASH_COUNT = 3
private const val PRIVATE_LOCK_SWITCH_FLASH_IN_MS = 150
private const val PRIVATE_LOCK_SWITCH_FLASH_OUT_MS = 250
private const val PRIVATE_LOCK_SWITCH_TEXT_VISIBLE_MS = 5000L
// HINT: the peer list is reloaded from time to time. The lock is only
//       opened if the locked peer is still missing after this time
private const val PRIVATE_LOCK_PEER_GONE_GRACE_MS = 3000L

private const val TAG = "trifa.SendGroupMessage"

/**
 * The group input bar with the private chat lock on top of it. If the group
 * is locked to a peer, the banner is shown and the input bar is tinted.
 */
@Composable
fun GroupSendMessage(focusRequester: FocusRequester, selectedGroupId: String?,
                     replyingTo: UIGroupMessage?,
                     onCancelReply: () -> Unit,
                     emojiingTo: UIGroupMessage?,
                     emojiText: String?,
                     onCancelEmoji: () -> Unit,
                     inputEnd: @Composable () -> Unit = {},
                     sendGroupMessage: (String) -> Boolean
                     ) {
    val grouppeers by grouppeerstore.stateFlow.collectAsState()
    val locked_pubkey = GroupPrivateLock.get_locked_peer(selectedGroupId)
    val locked_peer = find_group_peer(grouppeers.grouppeers, selectedGroupId, locked_pubkey)
    val notice = GroupPrivateLock.get_notice(selectedGroupId)
    // HINT: a private message can only be sent to a peer that is online
    val peer_online = (locked_peer != null) && (locked_peer.connectionStatus != 0)
    var show_peer_picker by remember(selectedGroupId) { mutableStateOf(false) }

    // HINT: hide the notice after a few seconds
    LaunchedEffect(notice)
    {
        if ((notice != null) && (selectedGroupId != null))
        {
            delay(PRIVATE_LOCK_NOTICE_VISIBLE_MS)
            GroupPrivateLock.clear_notice(selectedGroupId)
        }
    }

    // HINT: detect that the lock moved from one peer to another peer. This must be
    //       impossible to miss, because private messages now go to somebody else
    var tracked_pubkey by remember(selectedGroupId) { mutableStateOf<String?>(null) }
    var switch_text by remember(selectedGroupId) { mutableStateOf<String?>(null) }
    var switch_counter by remember(selectedGroupId) { mutableStateOf(0) }
    val flash_value = remember { Animatable(0f) }
    LaunchedEffect(locked_pubkey)
    {
        val old_pubkey = tracked_pubkey
        var new_name: String? = null
        if (locked_pubkey != null)
        {
            new_name = private_lock_short_name(locked_pubkey, locked_peer?.name)
        }
        if ((old_pubkey != null) && (locked_pubkey != null) && (old_pubkey.uppercase() != locked_pubkey.uppercase()))
        {
            val message = i18nF("ui.chat.private_switched_to", new_name ?: i18n("ui.bubble.unknown_peer"))
            switch_text = message
            switch_counter = switch_counter + 1
            SnackBarToast(message, 5000L)
        }
        tracked_pubkey = locked_pubkey
    }
    // HINT: the banner blinks three times and the orange strip stays for 6 seconds
    LaunchedEffect(switch_counter)
    {
        if (switch_counter > 0)
        {
            repeat(PRIVATE_LOCK_SWITCH_FLASH_COUNT)
            {
                flash_value.animateTo(1f, tween(PRIVATE_LOCK_SWITCH_FLASH_IN_MS))
                flash_value.animateTo(0f, tween(PRIVATE_LOCK_SWITCH_FLASH_OUT_MS))
            }
            delay(PRIVATE_LOCK_SWITCH_TEXT_VISIBLE_MS)
            switch_text = null
        }
    }

    // HINT: remember the name of the locked peer, it is needed after the peer is gone
    var last_peer_name by remember(locked_pubkey) { mutableStateOf<String?>(null) }
    LaunchedEffect(locked_peer)
    {
        if (locked_peer != null)
        {
            last_peer_name = locked_peer.name
        }
    }

    // HINT: the locked peer is missing in a peer list that has other peers. The list is
    //       reloaded from time to time, so the lock is only opened if the peer stays gone
    val group_has_peers = grouppeers.grouppeers.any { it.groupID.lowercase() == selectedGroupId?.lowercase() }
    val locked_peer_missing = (locked_pubkey != null) && (locked_peer == null) && group_has_peers
    LaunchedEffect(locked_peer_missing)
    {
        if (locked_peer_missing && (locked_pubkey != null) && (selectedGroupId != null))
        {
            delay(PRIVATE_LOCK_PEER_GONE_GRACE_MS)
            val left_name = private_lock_short_name(locked_pubkey, last_peer_name)
            GroupPrivateLock.unlock(selectedGroupId, i18nF("ui.lock.peer_left", left_name), true)
        }
    }

    Column(modifier = Modifier.fillMaxWidth())
    {
        var private_to: String? = null
        if ((locked_pubkey != null) && (selectedGroupId != null))
        {
            private_to = private_lock_short_name(locked_pubkey, locked_peer?.name)
            val current_switch_text = switch_text
            if (current_switch_text != null)
            {
                PrivateSwitchStrip(current_switch_text)
            }
            PrivateLockBanner(
                flash = flash_value.value,
                peer_pubkey = locked_pubkey,
                peer_name = locked_peer?.name,
                peer_online = peer_online,
                onChange = { show_peer_picker = true },
                onUnlock = ui_test_clickable("group_private_unlock") {
                    show_peer_picker = false
                    GroupPrivateLock.unlock(selectedGroupId, i18n("ui.chat.unlocked_notice"), false)
                }
            )
            if (show_peer_picker)
            {
                PrivatePeerPicker(
                    groupId = selectedGroupId,
                    peers = grouppeers.grouppeers,
                    current_pubkey = locked_pubkey,
                    onPick = { picked_pubkey ->
                        GroupPrivateLock.lock(selectedGroupId, picked_pubkey)
                        show_peer_picker = false
                    },
                    onDismiss = { show_peer_picker = false }
                )
            }
        }
        else if (notice != null)
        {
            PrivateLockNoticeStrip(notice)
        }
        val private_send_blocked = !peer_online && (private_to != null)
        // HINT: a locked group has a tinted input bar and says that the message is private
        var input_bg_color = AppTheme.colors.base.text_field_background
        var placeholder_text = i18n("ui.chat.type_group_message")
        var send_label = i18n("ui.send")
        var send_icon_color: Color? = null
        var send_text_color = Color.Unspecified
        if (private_to != null)
        {
            input_bg_color = AppTheme.colors.private_lock.input_background
            placeholder_text = i18nF("ui.chat.private_message_to", private_to)
            send_label = i18n("ui.send")
            send_icon_color = AppTheme.colors.private_lock.send_text
            send_text_color = AppTheme.colors.private_lock.send_text
            if (private_send_blocked)
            {
                // HINT: the peer is offline: grey input bar, the text stays but can not be sent
                input_bg_color = AppTheme.colors.private_lock.offline_input_background
                send_icon_color = AppTheme.colors.private_lock.offline_text
                send_text_color = AppTheme.colors.private_lock.offline_text
            }
        }
        // HINT: the banner above spans the full width. The input line and the
        //       button at its end (attach file) sit side by side below it
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom)
        {
            Box(modifier = Modifier.weight(1f))
            {
                MessageInputField(
                    focusRequester = focusRequester,
                    chatKey = selectedGroupId,
                    style = MessageInputStyle(
                        background = input_bg_color,
                        placeholder = placeholder_text,
                        send_label = send_label,
                        send_icon_color = send_icon_color,
                        send_text_color = send_text_color
                    ),
                    testNamePrefix = "group",
                    replyingTo = replyingTo,
                    replyingToText = replyingTo?.text,
                    onCancelReply = onCancelReply,
                    emojiingTo = emojiingTo,
                    emojiingToText = emojiingTo?.text,
                    emojiText = emojiText,
                    onCancelEmoji = onCancelEmoji,
                    sendBlocked = private_send_blocked,
                    max_message_bytes = ToxVars.TOX_MAX_MESSAGE_LENGTH,
                    sendText = sendGroupMessage
                )
            }
            inputEnd()
        }
    }
}
