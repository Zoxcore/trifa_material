

import com.zoffcc.applications.trifa.ToxVars
import count_letters_too_many
import SplitMessage
import MessagePart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.TextFieldDefaults
import com.zoffcc.applications.trifa.chat.MessagePartsInfo
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import send_text_in_parts
import split_message
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.components.AppMessageTextField
import androidx.compose.foundation.text.input.TextFieldState
import com.zoffcc.applications.trifa.design.components.AppIconButton
import com.zoffcc.applications.trifa.design.AppTheme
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.InsertEmoticon
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterEnd
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.zoffcc.applications.trifa.ui.Tooltip

// HINT: sizes that only this file uses
private val EMOJI_BOX_GAP_ABOVE_INPUT = 10.dp
private val EMOJI_BUTTON_SIZE = 40.dp
private val EMOJI_CATEGORY_BUTTON_SIZE = 30.dp

/*
 * The text input field at the bottom of a chat. The friend chat (SendMessage)
 * and the group chat (GroupSendMessage) both use it.
 *
 * It has: the text field, sending on Enter (Shift+Enter makes a new line),
 * the Send button, the emoji button with its popup, the emoji suggestions
 * while typing ":name", and putting a quoted message into the field for a reply.
 */

// HINT: an emoji is first drawn as an empty text and filled in a moment later,
//       so that opening a list of many emojis does not block the UI
private const val EMOJI_GLYPH_SHOW_DELAY_MS = 62L

private const val TAG = "trifa.MessageInput"

/**
 * How the input field looks. The group chat changes this while a private chat lock is on.
 * [send_icon_color] null means: use the normal theme color.
 */
class MessageInputStyle(
    val background: Color,
    val placeholder: String,
    val send_label: String = i18n("ui.send"),
    val send_icon_color: Color? = null,
    val send_text_color: Color = Color.Unspecified
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageInputField(focusRequester: FocusRequester,
                      chatKey: String?,
                      style: MessageInputStyle,
                      testNamePrefix: String,
                      replyingTo: Any?,
                      replyingToText: String?,
                      onCancelReply: () -> Unit,
                      emojiingTo: Any?,
                      emojiingToText: String?,
                      emojiText: String?,
                      onCancelEmoji: () -> Unit,
                      sendBlocked: Boolean = false,
                      onPasteImage: (() -> Boolean)? = null,
                      max_message_bytes: Int,
                      editing: MessageEditing? = null,
                      onEditLastMessage: () -> Unit = {},
                      sendText: (String) -> Boolean)
{
    // HINT: input_state holds the text, inputTextV is the simple way to use it
    val input_state = remember { TextFieldState() }
    val input_text = remember { MessageInputText(input_state) }
    var inputTextV by input_text
    // HINT: names for automated tests. They do nothing in normal builds, see UiTestAutomation.kt
    UiTestTextTarget(testNamePrefix + "_message_input") { inputTextV = TextFieldValue(text = it) }
    ui_test_clickable(testNamePrefix + "_message_focus") { focusRequester.requestFocus() }
    // a text that is too long for one message is sent as several messages
    val typed_text = inputTextV.text
    val message = remember(typed_text, max_message_bytes, editing) {
        if (editing != null)
        {
            // HINT: an edit is always only one message and is never split
            val letters_too_many = count_letters_too_many(typed_text, ToxVars.TOX_MESSAGEV2_MAX_TEXT_LENGTH)
            SplitMessage(parts = listOf(MessagePart(typed_text, 0)), letters_too_many = letters_too_many)
        }
        else
        {
            split_message(typed_text, max_message_bytes)
        }
    }
    // what the user has typed before he started to edit a message. It comes back after that
    var text_before_edit by remember { mutableStateOf<TextFieldValue?>(null) }
    // HINT: the text stays in the field if it could not be sent, so the user
    //       does not have to type it again. If only some of the messages were
    //       sent, the rest of the text stays
    val send_typed_text: () -> Unit = {
        if (editing != null)
        {
            if (inputTextV.text.isNotBlank() && (message.letters_too_many == 0) && editing.onSave(inputTextV.text))
            {
                editing.onCancel()
            }
        }
        else if ((inputTextV.text.isNotBlank()) && (!sendBlocked))
        {
            val not_sent_text = send_text_in_parts(inputTextV.text, max_message_bytes, sendText)
            if (not_sent_text != inputTextV.text)
            {
                inputTextV = TextFieldValue(text = not_sent_text, selection = TextRange(not_sent_text.length))
            }
        }
    }
    ui_test_clickable(testNamePrefix + "_message_send") { send_typed_text() }
    LaunchedEffect(chatKey)
    {
        inputTextV = TextFieldValue(text = "")
        text_before_edit = null
    }
    // HINT: this must be before the reply and emoji code below. If the user stops an edit with a
    //       reply, then first his old text comes back and after that the reply is added to it
    LaunchedEffect(editing?.message?.id) {
        if (editing != null)
        {
            if (text_before_edit == null)
            {
                text_before_edit = inputTextV
            }
            inputTextV = TextFieldValue(text = editing.message.text, selection = TextRange(editing.message.text.length))
            focusRequester.requestFocus()
        }
        else
        {
            val old_text = text_before_edit
            if (old_text != null)
            {
                inputTextV = old_text
                text_before_edit = null
            }
        }
    }
    var show_emoji_popup by remember { mutableStateOf(false) }

    LaunchedEffect(replyingTo) {
        if ((replyingTo != null) && (replyingToText != null)) {
            val replyTextToInsert = "--\n" + replyingToText + "\n--\n"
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
        if ((emojiingTo != null) && (emojiingToText != null) && (emojiText != null)) {
            val replyTextToInsert = "--\n" + emojiingToText + "\n--\n" + emojiText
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

    val emoji_state = remember { EmojiSuggestionState() }
    val pick_emoji: (EmojiSuggestion) -> Unit = { suggestion ->
        val emoji_query = find_emoji_query(inputTextV)
        if (emoji_query != null)
        {
            inputTextV = insert_emoji(inputTextV, emoji_query, suggestion.emoji)
            EmojiUsage.picked(suggestion.emoji)
        }
        // HINT: after a click with the mouse the user can go on typing
        focusRequester.requestFocus()
    }
    EmojiSuggestionPopup(input = inputTextV, state = emoji_state, on_pick = pick_emoji)
    val input_transformation = remember {
        message_input_transformation { old_input, typed_input ->
            var new_input = typed_input
            if (!emoji_state.closed)
            {
                new_input = finish_emoji_name(old_input, typed_input)
            }
            emoji_state.text_changed(new_input)
            new_input
        }
    }
    var send_label = style.send_label
    var send_icon_color = style.send_icon_color ?: MaterialTheme.colorScheme.primary
    var send_text_color = style.send_text_color
    if (message.letters_too_many > 0)
    {
        send_icon_color = AppTheme.colors.base.text_soft
        send_text_color = AppTheme.colors.base.text_soft
    }
    else if (message.parts.size > 1)
    {
        send_label = send_label + " " + message.parts.size
    }
    var send_icon = Icons.AutoMirrored.Filled.Send
    if (editing != null)
    {
        send_label = i18n("ui.save")
        send_icon = Icons.Filled.Check
    }
    Column(modifier = Modifier.fillMaxWidth()) {
    if (editing != null)
    {
        EditMessageBar(message = editing.message, onCancel = editing.onCancel)
    }
    MessagePartsInfo(message = message, background = style.background)
    AppMessageTextField(
        state = input_state,
        inputTransformation = input_transformation,
        modifier = Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(AppTheme.spacing.hairline)
            .focusRequester(focusRequester)
            .onPreviewKeyEvent {
                when {
                    // HINT: first the keys of the emoji popup. If it is open, Enter
                    //       takes the emoji and does not send the message
                    handle_emoji_key(it, inputTextV, emoji_state, pick_emoji) -> true

                    ((editing != null) && it.key == Key.Escape && it.type == KeyEventType.KeyDown) -> {
                        editing.onCancel()
                        true
                    }

                    // HINT: only in the empty field, otherwise this key moves the cursor
                    (inputTextV.text.isEmpty() && (editing == null) && !it.isShiftPressed && !it.isCtrlPressed && !it.isAltPressed &&
                            it.key == Key.DirectionUp && it.type == KeyEventType.KeyDown) -> {
                        onEditLastMessage()
                        true
                    }

                    ((onPasteImage != null) && it.isCtrlPressed && it.key == Key.V && it.type == KeyEventType.KeyDown) -> {
                        // HINT: true means a picture from the clipboard was sent, so the key is used up
                        onPasteImage()
                    }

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
                        send_typed_text()
                        true
                    }
                    (!it.isMetaPressed && !it.isAltPressed && !it.isCtrlPressed && !it.isShiftPressed && it.key == Key.NumPadEnter && it.type == KeyEventType.KeyDown) -> {
                        send_typed_text()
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
        colors = TextFieldDefaults.colors(
            focusedContainerColor = style.background,
            unfocusedContainerColor = style.background,
            disabledContainerColor = style.background
        ),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
        ),
        placeholder = {
            AppText(text = style.placeholder, fontSize = AppTheme.text.body)
        },
        trailingIcon = {
            if (inputTextV.text.isNotBlank()) {
                Row() {
                    Row(
                    modifier = Modifier
                        .clickable {
                            send_typed_text()
                        }
                        .padding(AppTheme.spacing.small_plus),
                    verticalAlignment = Alignment.CenterVertically,
                        ) {
                        Icon(
                            imageVector = send_icon,
                            contentDescription = i18n("ui.send"),
                            tint = send_icon_color
                        )
                        AppText(send_label, color = send_text_color)
                    }
                    AppIconButton(
                        icon = Icons.Filled.InsertEmoticon,
                        iconTint = AppTheme.colors.chat.input_icon,
                        iconSize = AppTheme.sizes.icon_button,
                        modifier = Modifier.width(AppTheme.sizes.input_button_size).padding(end = AppTheme.spacing.small),
                        contentDescription = "",
                        onClick = ui_test_clickable(testNamePrefix + "_emoji_toggle") {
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
                    AppIconButton(
                        icon = Icons.Filled.InsertEmoticon,
                        iconTint = AppTheme.colors.chat.input_icon,
                        iconSize = AppTheme.sizes.icon_button,
                        modifier = Modifier.width(AppTheme.sizes.input_button_size),
                        contentDescription = "",
                        onClick = ui_test_clickable(testNamePrefix + "_emoji_toggle") {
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
                val emoji_box_offset_y_px = -(emoji_box_height_dp + EMOJI_BOX_GAP_ABOVE_INPUT).DpAsPx.toInt()
                var cur_emoji_cat by remember { mutableStateOf(0) }
                Popup(alignment = Alignment.TopCenter,
                    properties = PopupProperties(focusable = false, dismissOnClickOutside = true),
                    onDismissRequest = {},
                    offset = IntOffset(emoji_box_offset_x_px, emoji_box_offset_y_px)) {
                    Box(
                        Modifier
                            .size(emoji_box_width_dp, emoji_box_height_dp)
                            .padding(top = AppTheme.spacing.hairline, bottom = AppTheme.spacing.hairline)
                            .background(MaterialTheme.colorScheme.background)
                            .border(AppTheme.sizes.border_thin, color = AppTheme.colors.chat.emoji_suggestion_border, AppTheme.shapes.medium_plus)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(top = AppTheme.spacing.extra_small, bottom = AppTheme.spacing.extra_small, end = AppTheme.spacing.hairline),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Top
                        ) {
                            Row() {
                                for(k in 0..(emojis_cat_all_gropued.size - 1))
                                {
                                    Tooltip(text = emojis_cat_all_cat_names.get(k)) {
                                        IconButton(modifier = Modifier.width(EMOJI_CATEGORY_BUTTON_SIZE).height(EMOJI_CATEGORY_BUTTON_SIZE),
                                            onClick = { cur_emoji_cat = k }) {
                                            AppText(text = emojis_cat_all_cat_emoji.get(k),
                                                fontFamily = NotoEmojiFont,
                                                color = AppTheme.colors.chat.emoji_text, fontSize = AppTheme.text.title_small, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.fillMaxWidth().height(AppTheme.spacing.tiny).background(AppTheme.colors.chat.emoji_suggestion_divider))
                            val listState = rememberLazyListState()
                            Box(Modifier.fillMaxSize()) {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize().padding(start = AppTheme.spacing.hairline, end = AppTheme.spacing.small_plus),
                                    verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.extra_small_plus),
                                    state = listState,
                                ) {
                                    items(items = emojis_cat_all_gropued.get(cur_emoji_cat)) {
                                        Row(modifier = Modifier.fillMaxWidth().height(EMOJI_BUTTON_SIZE)) {
                                            for (k in 0..(it.size - 1))
                                            {
                                                val emojistr = it[k]
                                                val placeholder = "?"
                                                var curtext by remember { mutableStateOf(placeholder) }
                                                val scope = rememberCoroutineScope()
                                                Tooltip(text = if (emojistr.name.isEmpty()) "" else emojistr.name) {
                                                    IconButton(modifier = Modifier.width(EMOJI_BUTTON_SIZE).height(EMOJI_BUTTON_SIZE),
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
                                                            EmojiUsage.picked(emojistr.char)
                                                            // 4. CRITICAL: Prevent focus loss so the user can keep typing immediately
                                                            focusRequester.requestFocus()
                                                        }
                                                    ) {
                                                        AppText(text = curtext, fontFamily = NotoEmojiFont, color = AppTheme.colors.chat.emoji_text, fontSize = AppTheme.text.emoji, maxLines = 1)
                                                        scope.launch {
                                                            delay(EMOJI_GLYPH_SHOW_DELAY_MS)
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
                                    modifier = Modifier.fillMaxHeight().align(Alignment.CenterEnd).width(AppTheme.sizes.scrollbar_width)
                                )
                            }
                        }
                    }
                }
            }
        }
    ).run {  }
    }
}
