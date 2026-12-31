@file:Suppress("FunctionName", "LocalVariableName")

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.background
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.zoffcc.applications.trifa.HelperMessageEdit
import com.zoffcc.applications.trifa.app.timeToString
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.components.AppButton
import com.zoffcc.applications.trifa.design.components.AppDialog
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/*
 * What a friend chat shows for a message that was edited: the small word
 * "edited" in the bubble, and a window with all older texts.
 */

// HINT: if an edit is delivered while the window is open, the window shows it after this time
private const val CHECK_DELIVERED_EVERY_MS = 2000L

/** The word "edited" in the time line of a bubble. A click shows the older texts. */
@Composable
fun EditedMark(message: UIMessage)
{
    var show_older_texts by remember { mutableStateOf(false) }
    AppText(
        text = i18n("ui.bubble.edited"),
        style = message_time_style(),
        color = AppTheme.colors.chat.time_text,
        textDecoration = TextDecoration.Underline,
        modifier = Modifier.clickable(onClick = ui_test_clickable("friend_message_edited") { show_older_texts = true })
    )
    if (show_older_texts)
    {
        OlderTextsDialog(message = message, onDismiss = { show_older_texts = false })
    }
}

@Composable
private fun OlderTextsDialog(message: UIMessage, onDismiss: () -> Unit)
{
    var texts by remember { mutableStateOf<List<HelperMessageEdit.MessageTextVersion>>(emptyList()) }
    // HINT: message.text is a key, so that a new edit is shown while the window is open
    LaunchedEffect(message.id, message.text) {
        do
        {
            texts = withContext(Dispatchers.IO) { HelperMessageEdit.find_all_texts(message.id) }
            delay(CHECK_DELIVERED_EVERY_MS)
        }
        while (texts.any { !it.is_delivered })
    }

    AppDialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier.padding(AppTheme.spacing.extra_large),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.large)
        ) {
            AppText(
                text = i18n("ui.edit.older_texts"),
                style = AppTheme.type.dialog_title,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            val scroll_state = rememberScrollState()
            // HINT: only the texts scroll, the button below is always visible
            Box(modifier = Modifier.weight(1f, fill = false).fillMaxWidth()) {
                SelectionContainer {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(scroll_state),
                        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
                    ) {
                        for (text_version in texts)
                        {
                            TextVersion(text_version, is_newest = (text_version === texts.first()))
                        }
                    }
                }
                // HINT: moved into the empty edge of the window, so it covers no text
                Box(
                    modifier = Modifier.matchParentSize().offset(x = AppTheme.spacing.medium),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    VerticalScrollbar(adapter = rememberScrollbarAdapter(scroll_state))
                }
            }
            AppButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                AppText(i18n("ui.ok"), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun TextVersion(text_version: HelperMessageEdit.MessageTextVersion, is_newest: Boolean)
{
    var info_text = timeToString(text_version.timeMs)
    if (is_newest)
    {
        info_text = info_text + ", " + i18n("ui.edit.now")
    }
    if (text_version.is_original)
    {
        info_text = info_text + ", " + i18n("ui.edit.original")
    }
    if (!text_version.is_delivered)
    {
        info_text = info_text + ", " + i18n("ui.edit.not_delivered")
    }
    Column {
        AppText(text = info_text, fontSize = AppTheme.text.caption, color = AppTheme.colors.base.text_soft)
        AppText(text = text_version.text, style = AppTheme.type.body, color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * The user is changing the text of this message in the input field.
 * [onSave] gets the new text and returns false if it can not be used.
 */
class MessageEditing(val message: UIMessage, val onSave: (String) -> Boolean, val onCancel: () -> Unit)

/** The line above the input field while a message is edited. The button at the end cancels. */
@Composable
fun EditMessageBar(message: UIMessage, onCancel: () -> Unit)
{
    Row(
        modifier = Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = AppTheme.spacing.large, vertical = AppTheme.spacing.extra_small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppText(
            text = i18n("ui.edit.title") + ": " + message.text.replace("\n", " "),
            fontSize = AppTheme.text.caption,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = i18n("ui.cancel"),
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.clickable(onClick = ui_test_clickable("friend_edit_cancel", onCancel))
        )
    }
}

/** Connects the input field with the message that the user wants to edit. [message] null means: no edit. */
fun message_editing(message: UIMessage?, onDone: () -> Unit): MessageEditing?
{
    if (message == null)
    {
        return null
    }
    return MessageEditing(
        message = message,
        onSave = { new_text ->
            val can_be_edited = HelperMessageEdit.edit_message(message.id, new_text)
            if (!can_be_edited)
            {
                SnackBarToast(i18n("ui.edit.failed"))
            }
            can_be_edited
        },
        onCancel = onDone
    )
}
