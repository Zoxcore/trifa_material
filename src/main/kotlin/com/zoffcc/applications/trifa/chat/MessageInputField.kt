

import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.components.AppTextField
import com.zoffcc.applications.trifa.design.components.AppIconButton
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.IgnoredErrors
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.InsertEmoticon
import androidx.compose.material.icons.filled.Send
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
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.vanniktech.emoji.search.SearchEmojiManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.zoffcc.applications.trifa.ui.Tooltip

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
    val send_label: String = "Send",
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
                      sendText: (String) -> Unit)
{
    var inputTextV by remember {
        val textFieldValue = TextFieldValue(text = "")
        mutableStateOf(textFieldValue)
    }
    // HINT: names for automated tests. They do nothing in normal builds, see UiTestAutomation.kt
    UiTestTextTarget(testNamePrefix + "_message_input") { inputTextV = TextFieldValue(text = it) }
    ui_test_clickable(testNamePrefix + "_message_focus") { focusRequester.requestFocus() }
    ui_test_clickable(testNamePrefix + "_message_send") {
        if ((inputTextV.text.isNotEmpty()) && (!sendBlocked))
        {
            sendText(inputTextV.text)
            inputTextV = TextFieldValue(text = "")
        }
    }
    LaunchedEffect(chatKey)
    {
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
                    .background(MaterialTheme.colorScheme.background)
            )
            {
                var li = -1
                try {
                    li = inputTextV.text.lastIndexOf(string = ":", ignoreCase = true)
                } catch(e: Exception)
                {
                    IgnoredErrors.log("MessageInputField.kt:MessageInputField", e)
                }
                if (li != -1)
                {
                    var emoji_search_str = ""
                    try {
                        if ((inputTextV.text.length - li) <= MAX_EMOJI_POP_SEARCH_LEN)
                        {
                            emoji_search_str = inputTextV.text.takeLast(inputTextV.text.length - li - 1)
                        }
                    } catch(e: Exception)
                    {
                        IgnoredErrors.log("MessageInputField.kt:MessageInputField#2", e)
                    }
                    SearchEmojiManager().search(query = emoji_search_str).take(MAX_EMOJI_POP_RESULT)
                        .forEach {
                            Row(modifier = Modifier.fillMaxWidth().height(40.dp).randomDebugBorder()) {
                                val emojistr = it.emoji.unicode
                                val placeholder = "?"
                                var curtext by remember { mutableStateOf(placeholder) }
                                val scope = rememberCoroutineScope()
                                Tooltip(text = it.shortcode) {
                                    IconButton(modifier = Modifier.width(40.dp).height(40.dp),
                                        onClick = {
                                            var li2 = -1
                                            try
                                            {
                                                li2 = inputTextV.text.lastIndexOf(string = ":", ignoreCase = true)
                                            } catch (e: Exception)
                                            {
                                                IgnoredErrors.log("MessageInputField.kt:MessageInputField#3", e)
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
                                                } catch (e: Exception)
                                                {
                                                    IgnoredErrors.log("MessageInputField.kt:MessageInputField#4", e)
                                                }
                                            }
                                        }) {
                                        AppText(text = curtext, fontFamily = NotoEmojiFont, color = AppTheme.colors.chat.emoji_text, fontSize = AppTheme.text.emoji, maxLines = 1)
                                        scope.launch {
                                            delay(EMOJI_GLYPH_SHOW_DELAY_MS)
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
    AppTextField(
        modifier = Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(1.dp)
            .focusRequester(focusRequester)
            .onPreviewKeyEvent {
                when {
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
                        if ((inputTextV.text.isNotEmpty()) && (!sendBlocked))
                        {
                            sendText(inputTextV.text)
                            inputTextV = TextFieldValue(text = "")
                        }
                        true
                    }
                    (!it.isMetaPressed && !it.isAltPressed && !it.isCtrlPressed && !it.isShiftPressed && it.key == Key.NumPadEnter && it.type == KeyEventType.KeyDown) -> {
                        if ((inputTextV.text.isNotEmpty()) && (!sendBlocked))
                        {
                            sendText(inputTextV.text)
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
        colors = TextFieldDefaults.colors(
            focusedContainerColor = style.background,
            unfocusedContainerColor = style.background,
            disabledContainerColor = style.background
        ),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrect = false,
        ),
        value = inputTextV,
        placeholder = {
            AppText(text = style.placeholder, fontSize = AppTheme.text.body)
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
                            if (!sendBlocked)
                            {
                                sendText(inputTextV.text)
                                inputTextV = TextFieldValue(text = "")
                            }
                        }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                        ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Send",
                            tint = style.send_icon_color ?: MaterialTheme.colorScheme.primary
                        )
                        AppText(style.send_label, color = style.send_text_color)
                    }
                    AppIconButton(
                        icon = Icons.Filled.InsertEmoticon,
                        iconTint = AppTheme.colors.chat.input_icon,
                        iconSize = 25.dp,
                        modifier = Modifier.width(40.dp).padding(end = 8.dp),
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
                        iconSize = 25.dp,
                        modifier = Modifier.width(40.dp),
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
                            .background(MaterialTheme.colorScheme.background)
                            .border(1.dp, color = AppTheme.colors.chat.emoji_suggestion_border, AppTheme.shapes.medium_plus)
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
                                            AppText(text = emojis_cat_all_cat_emoji.get(k),
                                                fontFamily = NotoEmojiFont,
                                                color = AppTheme.colors.chat.emoji_text, fontSize = AppTheme.text.title_small, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.fillMaxWidth().height(2.dp).background(AppTheme.colors.chat.emoji_suggestion_divider))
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
