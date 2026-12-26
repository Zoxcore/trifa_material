@file:Suppress("FunctionName", "LocalVariableName")

import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppText
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.components.AppTextField
import com.zoffcc.applications.trifa.design.components.AppTitleBar
import com.zoffcc.applications.trifa.ui.Tooltip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type

/*
 * The top of a chat: the search field for filtering messages (only while
 * the filter is on) and the title bar with its buttons. The friend chat
 * and the group chat both use it.
 *
 * This file only draws. What the buttons do is decided by the callers
 * (ChatAppWithScaffold and GroupAppWithScaffold in ChatApp.kt).
 */

/**
 * Closes the message search with the Escape key, wherever the focus is in
 * the chat. While the search is closed the key is left to others.
 */
fun Modifier.close_search_with_escape(search_is_open: Boolean, onClose: () -> Unit): Modifier
{
    return this.onKeyEvent { event ->
        if (search_is_open && (event.key == Key.Escape) && (event.type == KeyEventType.KeyDown))
        {
            onClose()
            true
        }
        else
        {
            false
        }
    }
}

/**
 * What the top of a chat shows.
 */
class ChatHeaderState(
    val title: String,
    val filter_active: Boolean,
    val filter_text: String,
    val settings_tooltip: String,
    // HINT: only a friend chat has the call buttons
    val show_call_buttons: Boolean,
    val call_active: Boolean
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatHeaderLayout(state: ChatHeaderState,
                     message_input_focus: FocusRequester,
                     onFilterTextChange: (String) -> Unit,
                     onToggleFilter: () -> Unit,
                     onOpenSettings: () -> Unit,
                     onCall: () -> Unit)
{
    val filter_field_focus = remember { FocusRequester() }
    if (state.filter_active)
    {
        var filter_text by remember { mutableStateOf(state.filter_text) }
        AppTextField(enabled = true, singleLine = true,
            modifier = Modifier.fillMaxWidth().focusRequester(filter_field_focus),
            textStyle = TextStyle(fontSize = AppTheme.text.body_large),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrect = false,
            ),
            placeholder = {
                AppText(i18n("ui.chat.search_placeholder"), fontSize = AppTheme.text.body_large)
            },
            value = filter_text,
            onValueChange = {
                filter_text = it
                onFilterTextChange(it)
            })
        LaunchedEffect(state.filter_active) {
            // HINT: focus on the search input field when search input field is opened
            filter_field_focus.requestFocus()
        }
    }
    else
    {
        LaunchedEffect(state.filter_active) {
            // HINT: focus on the message input field, when search input field is closed
            message_input_focus.requestFocus()
        }
    }

    AppTitleBar(title = state.title) {
        Tooltip(text = i18n("ui.chat.filter_messages")) {
            IconButton(onClick = onToggleFilter) {
                Icon(Icons.Filled.Search, null)
            }
        }
        Tooltip(text = state.settings_tooltip) {
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, null)
            }
        }
        if (state.show_call_buttons)
        {
            Tooltip(text = i18n("ui.chat.use_video_call_button")) {
                // HINT: audio only calls are not built yet, this button does nothing
                IconButton(onClick = { }) {
                    Icon(Icons.Filled.Call, null)
                }
            }
            Tooltip(text = i18n("ui.chat.start_call")) {
                IconButton(onClick = onCall) {
                    var call_icon_color = LocalContentColor.current
                    if (state.call_active)
                    {
                        call_icon_color = AppTheme.colors.chat.call_button_active
                    }
                    Icon(imageVector = Icons.Filled.Videocam, contentDescription = null, tint = call_icon_color)
                }
            }
        }
    }
}
