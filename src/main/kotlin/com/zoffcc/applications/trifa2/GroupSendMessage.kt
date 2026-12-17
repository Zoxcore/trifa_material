import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.InsertEmoticon
import androidx.compose.material.icons.filled.Send
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.vanniktech.emoji.search.SearchEmojiManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.briarproject.briar.desktop.ui.Tooltip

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
                     sendGroupMessage: (String) -> Unit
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
            delay(5000)
            GroupPrivateLock.clear_notice(selectedGroupId)
        }
    }

    // HINT: detect that the lock moved from one peer to another peer. This must be
    //       impossible to miss, because private messages now go to somebody else
    var tracked_pubkey by remember(selectedGroupId) { mutableStateOf<String?>(null) }
    var tracked_name by remember(selectedGroupId) { mutableStateOf<String?>(null) }
    var switch_text by remember(selectedGroupId) { mutableStateOf<String?>(null) }
    var switch_counter by remember(selectedGroupId) { mutableStateOf(0) }
    val flash_value = remember { Animatable(0f) }
    LaunchedEffect(locked_peer?.name)
    {
        if ((locked_peer != null) && (tracked_pubkey != null))
        {
            tracked_name = private_lock_short_name(locked_peer.pubkey, locked_peer.name)
        }
    }
    LaunchedEffect(locked_pubkey)
    {
        val old_pubkey = tracked_pubkey
        val old_name = tracked_name
        var new_name: String? = null
        if (locked_pubkey != null)
        {
            new_name = private_lock_short_name(locked_pubkey, locked_peer?.name)
        }
        if ((old_pubkey != null) && (locked_pubkey != null) && (old_pubkey.uppercase() != locked_pubkey.uppercase()))
        {
            val message = "Private chat switched: " + (old_name ?: "unknown peer") + " \u2192 " + (new_name ?: "unknown peer")
            switch_text = message
            switch_counter = switch_counter + 1
            SnackBarToast(message, 5000L)
        }
        tracked_pubkey = locked_pubkey
        tracked_name = new_name
    }
    // HINT: the banner blinks three times and the orange strip stays for 6 seconds
    LaunchedEffect(switch_counter)
    {
        if (switch_counter > 0)
        {
            repeat(3)
            {
                flash_value.animateTo(1f, tween(150))
                flash_value.animateTo(0f, tween(250))
            }
            delay(5000)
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
            delay(3000)
            val left_name = private_lock_short_name(locked_pubkey, last_peer_name)
            GroupPrivateLock.unlock(selectedGroupId, left_name + " left the group. Private chat unlocked", true)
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
                onUnlock = {
                    show_peer_picker = false
                    GroupPrivateLock.unlock(selectedGroupId, "Unlocked. Messages go to the whole group again", false)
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
        // HINT: the banner above spans the full width. The input line and the
        //       button at its end (attach file) sit side by side below it
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom)
        {
            Box(modifier = Modifier.weight(1f))
            {
                GroupSendMessageField(
                    focusRequester = focusRequester,
                    selectedGroupId = selectedGroupId,
                    replyingTo = replyingTo,
                    onCancelReply = onCancelReply,
                    emojiingTo = emojiingTo,
                    emojiText = emojiText,
                    onCancelEmoji = onCancelEmoji,
                    privateTo = private_to,
                    privateSendBlocked = !peer_online && (private_to != null),
                    sendGroupMessage = sendGroupMessage
                )
            }
            inputEnd()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GroupSendMessageField(focusRequester: FocusRequester, selectedGroupId: String?,
                     replyingTo: UIGroupMessage?,
                     onCancelReply: () -> Unit,
                     emojiingTo: UIGroupMessage?,
                     emojiText: String?,
                     onCancelEmoji: () -> Unit,
                     privateTo: String?,
                     privateSendBlocked: Boolean,
                     sendGroupMessage: (String) -> Unit
                     ) {
    var inputTextV by remember {
        val textFieldValue = TextFieldValue(text = "")
        mutableStateOf(textFieldValue)
    }
    LaunchedEffect(selectedGroupId)
    {
        // Log.i(TAG, "selected group changed, reset input text")
        inputTextV = TextFieldValue(text = "")
    }
    val emoji_typing_box_offset_x_px_init = 2.dp.DpAsPx.toInt()
    var show_emoji_popup by remember { mutableStateOf(false) }
    val show_typing_emoji_popup by remember { mutableStateOf(true) }
    var emoji_typing_box_offset_x_px by remember { mutableStateOf(emoji_typing_box_offset_x_px_init) }
    var emoji_typing_box_offset_y_px by remember { mutableStateOf(0) }
    emoji_typing_box_offset_x_px = emoji_typing_box_offset_x_px_init
    emoji_typing_box_offset_y_px = -(70.dp).DpAsPx.toInt()
    @Suppress("UNUSED_VARIABLE")
    val single_letter = 5.dp.DpAsPx.toInt()

    LaunchedEffect(replyingTo) {
        if (replyingTo != null) {
            val replyTextToInsert = "--\n" + replyingTo.text + "\n--\n"
            val currentSelection = inputTextV.selection
            val currentText = inputTextV.text
            val newText = StringBuilder(currentText)
                .insert(currentSelection.start, replyTextToInsert)
                .toString()
            val newCursorPosition = currentSelection.start + replyTextToInsert.length
            inputTextV = TextFieldValue(
                text = newText,
                selection = TextRange(newCursorPosition)
            )
            onCancelReply()
            // 2. Force the UI focus back onto the text box instantly
            focusRequester.requestFocus()
        }
    }

    LaunchedEffect(emojiingTo) {
        if ((emojiingTo != null) && (emojiText != null)) {
            val replyTextToInsert = "--\n" + emojiingTo.text + "\n--\n" + emojiText
            val currentSelection = inputTextV.selection
            val currentText = inputTextV.text
            val newText = StringBuilder(currentText)
                .insert(currentSelection.start, replyTextToInsert)
                .toString()
            val newCursorPosition = currentSelection.start + replyTextToInsert.length
            inputTextV = TextFieldValue(
                text = newText,
                selection = TextRange(newCursorPosition)
            )
            onCancelEmoji()
            // 2. Force the UI focus back onto the text box instantly
            focusRequester.requestFocus()
        }
    }

    if (show_typing_emoji_popup)
    {
        Popup(alignment = Alignment.BottomStart,
            properties = PopupProperties(focusable = false, dismissOnClickOutside = true),
            onDismissRequest = {},
            offset = IntOffset(emoji_typing_box_offset_x_px, emoji_typing_box_offset_y_px)) {
            Row(
                Modifier
                    .size(305.dp, 40.dp)
                    .randomDebugBorder()
                    .padding(top = 1.dp, bottom = 1.dp)
                    .clip(RoundedCornerShape(18.dp, 18.dp, 18.dp, 18.dp))
                    .background(MaterialTheme.colors.background)
            )
            {
                var li = -1
                try {
                    li = inputTextV.text.lastIndexOf(string = ":", ignoreCase = true)
                } catch(_: Exception)
                {}
                if (li != -1)
                {
                    var emoji_search_str = ""
                    try {
                        if ((inputTextV.text.length - li) <= MAX_EMOJI_POP_SEARCH_LEN)
                        {
                            emoji_search_str = inputTextV.text.takeLast(inputTextV.text.length - li - 1)
                        }
                    } catch(_: Exception)
                    {}
                    SearchEmojiManager().search(query = emoji_search_str).take(MAX_EMOJI_POP_RESULT)
                        .forEach {
                            Row(modifier = Modifier.fillMaxWidth().height(40.dp).randomDebugBorder()) {
                                val emojistr = it.emoji.unicode
                                val placeholder = "?"
                                var curtext by remember { mutableStateOf(placeholder) }
                                val scope = rememberCoroutineScope()
                                Tooltip(text = it.shortcode) {
                                    // Log.i(TAG, "" + it.shortcode + "  " + emojistr)
                                    IconButton(modifier = Modifier.width(40.dp).height(40.dp),
                                        onClick = {
                                            var li2 = -1
                                            try
                                            {
                                                li2 = inputTextV.text.lastIndexOf(string = ":", ignoreCase = true)
                                            } catch (_: Exception)
                                            {
                                            }
                                            if (li2 != -1)
                                            {
                                                try
                                                {
                                                    if ((inputTextV.text.length - li2) <= MAX_EMOJI_POP_SEARCH_LEN)
                                                    {
                                                        val new_input_text = inputTextV.text.take(li2) + emojistr
                                                        val new_selection = TextRange(new_input_text.length)
                                                        inputTextV = TextFieldValue(text = new_input_text, selection = new_selection)
                                                    }
                                                } catch (_: Exception)
                                                {
                                                }
                                            }
                                        }) {
                                        Text(text = curtext, fontFamily = NotoEmojiFont, color = Color.Black, fontSize = 30.sp, maxLines = 1)
                                        scope.launch {
                                            delay(62)
                                            curtext = emojistr
                                        }
                                    }
                                }
                            }
                        }
                }
            }
        }
    }
    // HINT: a locked group has a tinted input bar and says that the message is private
    var input_bg_color = Color(ChatColorsConfig.LIGHT__TEXTFIELD_BGCOLOR)
    var placeholder_text = "Type Group Message..."
    var send_label = "Send"
    var send_icon_color = MaterialTheme.colors.primary
    var send_text_color = Color.Unspecified
    if (privateTo != null)
    {
        input_bg_color = ChatColorsConfig.PRIVATE_LOCK_INPUT_BACKGROUND
        placeholder_text = "Private message to " + privateTo + "..."
        send_label = "Send"
        send_icon_color = ChatColorsConfig.PRIVATE_LOCK_SEND_TEXT
        send_text_color = ChatColorsConfig.PRIVATE_LOCK_SEND_TEXT
        if (privateSendBlocked)
        {
            // HINT: the peer is offline: grey input bar, the text stays but can not be sent
            input_bg_color = ChatColorsConfig.PRIVATE_LOCK_OFFLINE_INPUT_BACKGROUND
            send_icon_color = ChatColorsConfig.PRIVATE_LOCK_OFFLINE_TEXT
            send_text_color = ChatColorsConfig.PRIVATE_LOCK_OFFLINE_TEXT
        }
    }
    TextField(
        modifier = Modifier.fillMaxWidth()
            .background(MaterialTheme.colors.background)
            .padding(1.dp)
            .focusRequester(focusRequester)
            .onPreviewKeyEvent {
                when {
                    // Handle Shift + Enter to insert newline
                    it.isShiftPressed && it.key == Key.Enter && it.type == KeyEventType.KeyDown -> {
                        val currentText = inputTextV.text
                        val selection = inputTextV.selection
                        val start = selection.start
                        val end = selection.end

                        // Insert newline at cursor position
                        val newText = currentText.substring(0, start) + "\n" + currentText.substring(end)
                        val newCursorPosition = start + 1

                        inputTextV = TextFieldValue(
                            text = newText,
                            selection = TextRange(newCursorPosition)
                        )
                        true
                    }
                    (!it.isMetaPressed && !it.isAltPressed && !it.isCtrlPressed && !it.isShiftPressed && it.key == Key.Enter && it.type == KeyEventType.KeyDown) -> {
                        if ((inputTextV.text.isNotEmpty()) && (!privateSendBlocked))
                        {
                            sendGroupMessage(inputTextV.text)
                            inputTextV = TextFieldValue(text = "")
                        }
                        true
                    }
                    (!it.isMetaPressed && !it.isAltPressed && !it.isCtrlPressed && !it.isShiftPressed && it.key == Key.NumPadEnter && it.type == KeyEventType.KeyDown) -> {
                        if ((inputTextV.text.isNotEmpty()) && (!privateSendBlocked))
                        {
                            sendGroupMessage(inputTextV.text)
                            inputTextV = TextFieldValue(text = "")
                        }
                        true
                    }
                    (!it.isMetaPressed && !it.isAltPressed && !it.isCtrlPressed && !it.isShiftPressed && it.key == Key.Enter && it.type == KeyEventType.KeyUp) -> {
                        true
                    }
                    (!it.isMetaPressed && !it.isAltPressed && !it.isCtrlPressed && !it.isShiftPressed && it.key == Key.NumPadEnter && it.type == KeyEventType.KeyUp) -> {
                        true
                    }
                    else -> false
                }
            },
        colors = TextFieldDefaults.textFieldColors(backgroundColor = input_bg_color),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrect = false,
        ),
        value = inputTextV,
        placeholder = {
            Text(text = placeholder_text, fontSize = 14.sp)
        },
        onValueChange = {
            inputTextV = it
        },
        trailingIcon = {
            if (inputTextV.text.isNotEmpty()) {
                Row() {
                    Row(
                    modifier = Modifier
                        .clickable {
                            if (!privateSendBlocked)
                            {
                                sendGroupMessage(inputTextV.text)
                                inputTextV = TextFieldValue(text = "")
                            }
                        }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                        ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Send",
                            tint = send_icon_color
                        )
                        Text(send_label, color = send_text_color)
                    }
                    IconButton(
                        icon = Icons.Filled.InsertEmoticon,
                        iconTint = Color.DarkGray,
                        iconSize = 25.dp,
                        modifier = Modifier.width(40.dp).padding(end = 8.dp),
                        contentDescription = "",
                        onClick = {
                            if (show_emoji_popup == true)
                            {
                                show_emoji_popup = false
                            }
                            else
                            {
                                show_emoji_popup = true
                            }
                            // CRITICAL: Prevent focus loss so the user can keep typing immediately
                            focusRequester.requestFocus()
                        }
                    )
                }
            }
            else
            {
                Row(modifier = Modifier.padding(end = 0.dp)) {
                    IconButton(
                        icon = Icons.Filled.InsertEmoticon,
                        iconTint = Color.DarkGray,
                        iconSize = 25.dp,
                        modifier = Modifier.width(40.dp),
                        contentDescription = "",
                        onClick = {
                            if (show_emoji_popup == true)
                            {
                                show_emoji_popup = false
                            }
                            else
                            {
                                show_emoji_popup = true
                            }
                        }
                    )
                }
            }
            if (show_emoji_popup)
            {
                val emoji_box_width_dp = 250.dp
                val emoji_box_height_dp = 230.dp
                val emoji_box_offset_x_px = 100.dp.DpAsPx.toInt()
                val emoji_box_offset_y_px = -(emoji_box_height_dp + 10.dp).DpAsPx.toInt()
                var cur_emoji_cat by remember { mutableStateOf(0) }
                Popup(alignment = Alignment.TopCenter,
                    properties = PopupProperties(focusable = false, dismissOnClickOutside = true),
                    onDismissRequest = {},
                    offset = IntOffset(emoji_box_offset_x_px, emoji_box_offset_y_px)) {
                    Box(
                        Modifier
                            .size(emoji_box_width_dp, emoji_box_height_dp)
                            .padding(top = 1.dp, bottom = 1.dp)
                            .background(MaterialTheme.colors.background)
                            .border(1.dp, color = Color.Black, RoundedCornerShape(10.dp))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(top = 4.dp, bottom = 4.dp, end = 1.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Top
                        ) {
                            Row() {
                                for(k in 0..(emojis_cat_all_gropued.size - 1))
                                {
                                    Tooltip(text = emojis_cat_all_cat_names.get(k)) {
                                        IconButton(modifier = Modifier.width(30.dp).height(30.dp),
                                            onClick = { cur_emoji_cat = k }) {
                                            Text(text = emojis_cat_all_cat_emoji.get(k),
                                                fontFamily = NotoEmojiFont,
                                                color = Color.Black, fontSize = 20.sp, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.fillMaxWidth().height(2.dp).background(Color.LightGray))
                            val listState = rememberLazyListState()
                            Box(Modifier.fillMaxSize()) {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize().padding(start = 1.dp, end = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    state = listState,
                                ) {
                                    items(items = emojis_cat_all_gropued.get(cur_emoji_cat)) {
                                        Row(modifier = Modifier.fillMaxWidth().height(40.dp)) {
                                            for (k in 0..(it.size - 1))
                                            {
                                                val emojistr = it[k]
                                                val placeholder = "?"
                                                var curtext by remember { mutableStateOf(placeholder) }
                                                val scope = rememberCoroutineScope()
                                                Tooltip(text = if (emojistr.name.isEmpty()) "" else emojistr.name) {
                                                    IconButton(modifier = Modifier.width(40.dp).height(40.dp),
                                                        onClick = {
                                                            val currentText = inputTextV.text
                                                            val selectionStart = inputTextV.selection.start

                                                            // 1. Insert the emoji string exactly at the active cursor position
                                                            val newText = StringBuilder(currentText)
                                                                .insert(selectionStart, emojistr.char)
                                                                .toString()

                                                            // 2. Compute the new cursor index (moving it forward by the length of the emoji)
                                                            val newCursorPosition = selectionStart + emojistr.char.length

                                                            // 3. Update state with both text data and structural selection details
                                                            inputTextV = TextFieldValue(
                                                                text = newText,
                                                                selection = androidx.compose.ui.text.TextRange(newCursorPosition)
                                                            )
                                                            // 4. CRITICAL: Prevent focus loss so the user can keep typing immediately
                                                            focusRequester.requestFocus()
                                                        }
                                                    ) {
                                                        Text(text = curtext, fontFamily = NotoEmojiFont, color = Color.Black, fontSize = 30.sp, maxLines = 1)
                                                        scope.launch {
                                                            delay(62)
                                                            curtext = emojistr.char
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                VerticalScrollbar(
                                    adapter = rememberScrollbarAdapter(listState),
                                    modifier = Modifier.fillMaxHeight().align(Alignment.CenterEnd).width(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    ).run {  }
}