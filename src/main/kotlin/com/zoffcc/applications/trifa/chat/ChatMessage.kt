@file:Suppress("unused", "LocalVariableName", "PropertyName", "ClassName", "FunctionName", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.HelperMessageEdit
import com.zoffcc.applications.trifa.HelperMessageReaction
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowCircleUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.HelperGeneric.cancel_ft_from_ui
import com.zoffcc.applications.trifa.HelperMessage.set_message_queueing_from_id
import com.zoffcc.applications.trifa.TRIFAGlobals
import com.zoffcc.applications.trifa.TRIFAGlobals.TRIFA_MSG_TYPE
import com.zoffcc.applications.trifa.ToxVars
import com.zoffcc.applications.trifa.app.timeToString
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.components.AppIconButton
import com.zoffcc.applications.trifa.ui.Tooltip
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

/*
 * One chat bubble in a friend chat. The frame of the bubble and the parts
 * that a group bubble has too are in ChatBubbleLayout.kt. Here is what
 * only a friend chat has: the delivery checkmarks and file transfers
 * that can be started, watched and stopped.
 */

private val CHECKMARK_GAP = 4.dp
private val EDITED_MARK_GAP = 4.dp
// HINT: the second check mark of "delivered and confirmed" is moved to the right by this part of its size
private const val DOUBLE_CHECKMARK_SHIFT = 0.4f
private const val MILLIS_PER_SECOND_FLOAT = 1000f
private const val BYTES_PER_KILOBYTE_FLOAT = 1024f

@Composable
fun ChatMessage(isMyMessage: Boolean,
                       message: UIMessage,
                       ui_scale: Float,
                       modifier: Modifier = Modifier,
                       isFirstInCluster: Boolean = true,
                       isLastInCluster: Boolean = true,
                       onReplySelected: (UIMessage) -> Unit,
                       onDeleteSelected: (UIMessage) -> Unit,
                       onEmojiSelected: (UIMessage, String) -> Unit,
                       onEditSelected: (UIMessage) -> Unit
) {
    var bubble_color = AppTheme.colors.chat.others_message
    if (isMyMessage)
    {
        bubble_color = AppTheme.colors.chat.my_message
    }
    val is_file_message = (message.trifaMsgType == TRIFA_MSG_TYPE.TRIFA_MSG_FILE.value)
    val msg_version_int = friend_message_version(message)

    ChatBubbleLayout(
        isMyMessage = isMyMessage,
        bubble_color = bubble_color,
        bubble_shape = chat_bubble_shape(isMyMessage, isFirstInCluster, isLastInCluster),
        border_color = null,
        message_text = message.text,
        ui_scale = ui_scale,
        modifier = modifier,
        avatar = { UserPic(message.user, friend_name_color(), ui_scale) },
        onReply = { onReplySelected(message) },
        onDelete = { onDeleteSelected(message) },
        onEmoji = { emoji -> onEmojiSelected(message, emoji) },
        reactions = BubbleReactions(
            emojis = reaction_emojis(message.reactions.own_emoji),
            can_react = { HelperMessageReaction.can_react_to_message(message.id) },
            onReact = { emoji -> react_with(message, emoji) }
        ),
        onEdit = { onEditSelected(message) },
        can_edit = { HelperMessageEdit.can_edit_message(message.id) },
        time_line = {
            ReactionsInBubble(message, ui_scale)
            if (message.is_edited)
            {
                EditedMark(message)
                Spacer(modifier = Modifier.width(EDITED_MARK_GAP))
            }
            MessageTimeText(
                time_text = timeToString(message.timeMs),
                tooltip = friend_message_time_tooltip(message, msg_version_int)
            )
            if (isMyMessage && (message.read || (message.sent_push == 1)))
            {
                Spacer(modifier = Modifier.width(CHECKMARK_GAP))
            }
            message_checkmarks(isMyMessage, message, msg_version_int)
        }
    ) {
        // HINT: the name is only shown on the first bubble of a cluster
        if (!isMyMessage && isFirstInCluster)
        {
            SenderNameText(message.user.name, friend_name_color(), ui_scale)
        }

        if (is_file_message)
        {
            // HINT: file messages show the file name in their own view
            Box {
                if (message.direction == TRIFAGlobals.TRIFA_MSG_DIRECTION.TRIFA_MSG_DIRECTION_RECVD.value)
                {
                    incoming_filetransfer(message, ui_scale)
                }
                else
                {
                    outgoing_filetransfer(message, ui_scale)
                }
            }
        }
        else
        {
            FoldableText(message.msgDatabaseId, ui_scale) {
                MessageTextWithLinks(message.text, ui_scale)
            }
        }
    }
}

/**
 * Which kind of Tox message this is: 1 (old), 2 (MessageV2) or 3 (MessageV3).
 */
fun friend_message_version(message: UIMessage): Int
{
    if (message.msg_version == 1)
    {
        return 2
    }
    if (message.msg_idv3_hash.isNullOrEmpty())
    {
        return 1
    }
    return 3
}

/**
 * The tooltip of the time of a friend message.
 */
fun friend_message_time_tooltip(message: UIMessage, msg_version_int: Int): String
{
    var file_info_lines = ""
    if (message.trifaMsgType == TRIFA_MSG_TYPE.TRIFA_MSG_FILE.value)
    {
        file_info_lines = file_message_tooltip_lines(message.filename_fullpath)
    }
    return i18n("ui.tip.sent_at") + " " + timeToString(message.sentTimeMs) + "\n" +
            i18n("ui.tip.received_at") + " " + timeToString(message.recvTimeMs) + "\n" +
            i18n("ui.tip.message_size_bytes") + " " + message_size_tooltip_text(message.text) + "\n" +
            "Message version: " + msg_version_int + "\n" +
            "Message V2 Hash: " + (message.msg_id_hash ?: "") + "\n" +
            "Message V3 Hash: " + (message.msg_idv3_hash ?: "") + "\n" +
            file_info_lines +
            i18n("ui.tip.clock_hint")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun message_checkmarks(isMyMessage: Boolean, message: UIMessage, msg_version_int: Int, tint_override: Color? = null)
{
    if (isMyMessage)
    {
        if (message.read)
        {
            if (msg_version_int == 2)
            {
                Box(
                    modifier = Modifier.height(AppTheme.sizes.message_checkmarks_container_size)
                        .background(Color.Transparent, CircleShape),
                ) {
                    Tooltip(text = i18n("ui.tip.delivery_confirmed"), textcolor = AppTheme.colors.base.tooltip_text) {
                        Icon(Icons.Filled.Check, tint = tint_override ?: AppTheme.colors.chat.delivery_checkmark,
                            contentDescription = "Message delivered")
                        Icon(Icons.Filled.Check, tint = tint_override ?: AppTheme.colors.chat.delivery_checkmark,
                            modifier = Modifier.padding(
                                start = AppTheme.sizes.message_checkmarks_container_size * DOUBLE_CHECKMARK_SHIFT),
                            contentDescription = "Message delivery (confirmed)")
                    }
                }
            } else
            {
                AppIconButton(
                    modifier = Modifier.size(AppTheme.sizes.message_checkmarks_container_size)
                        .background(Color.Transparent, CircleShape),
                    icon = Icons.Filled.Check,
                    iconTint = tint_override ?: AppTheme.colors.chat.delivery_checkmark,
                    enabled = false,
                    iconSize = AppTheme.sizes.message_checkmarks_icon_size,
                    contentDescription = i18n("ui.tip.delivered"),
                    onClick = {}
                )
            }
        } else if (message.sent_push == 1)
        {
            AppIconButton(
                modifier = Modifier.size(AppTheme.sizes.message_checkmarks_container_size)
                    .background(Color.Transparent, CircleShape),
                icon = Icons.Filled.ArrowCircleUp,
                iconTint = tint_override ?: AppTheme.colors.chat.push_checkmark,
                enabled = false,
                iconSize = AppTheme.sizes.message_checkmarks_icon_size,
                contentDescription = i18n("ui.tip.push_sent"),
                onClick = {}
            )
        }
    }
}

/**
 * How fast a file transfer is, as text. [bytes] were moved in [millis].
 */
fun transfer_speed_text(bytes: Float, millis: Long): String
{
    var speed_kilobytes_per_second = 0f
    if (millis > 0)
    {
        speed_kilobytes_per_second = (bytes / BYTES_PER_KILOBYTE_FLOAT) / (millis / MILLIS_PER_SECOND_FLOAT)
    }
    return formatSpeed(speed_kilobytes_per_second)
}

/**
 * The card of a file transfer that is running, with a cancel button.
 * [bytes_since_start] is what was moved since the transfer (re)started.
 */
@Composable
fun running_filetransfer(message: UIMessage, bytes_since_start: Float, ui_scale: Float)
{
    TransferFileCard(
        file_name = file_card_name(message.filename_fullpath, message.text),
        filesize = message.filesize,
        currentfilepos = message.currentfilepos,
        speed_text = transfer_speed_text(bytes_since_start, message.currentfileposTimeMs - message.startfileposTimeMs),
        ui_scale = ui_scale,
        on_cancel = {
            cancel_ft_from_ui(message)
        }
    )
}

@Composable
fun outgoing_filetransfer(message: UIMessage, ui_scale: Float)
{
    if (message.filename_fullpath == null)
    {
        FinishedFileView(null, message.text, ui_scale, small_icons = true)
    }
    else if (message.file_state == ToxVars.TOX_FILE_CONTROL.TOX_FILE_CONTROL_PAUSE.value)
    {
        // we have the option to start or cancel the outgoing FT here
        WaitingFileCard(
            fullpath = message.filename_fullpath,
            fallback_name = message.text,
            ui_scale = ui_scale,
            on_start = {
                set_message_queueing_from_id(message.msgDatabaseId, true)
            },
            on_cancel = {
                cancel_ft_from_ui(message)
            }
        )
    }
    else if (message.file_state == ToxVars.TOX_FILE_CONTROL.TOX_FILE_CONTROL_CANCEL.value)
    {
        // filetransfer finished (either because of CANCEL or OK)
        FinishedFileView(message.filename_fullpath, message.text, ui_scale, small_icons = true)
    }
    else // TOX_FILE_CONTROL_RESUME
    {
        running_filetransfer(message, message.currentfilepos.toFloat() - message.startfilepos.toFloat(), ui_scale)
    }
}

@Composable
fun incoming_filetransfer(message: UIMessage, ui_scale: Float)
{
    if (is_filetransfer_in_progress(message))
    {
        running_filetransfer(message, message.currentfilepos.toFloat(), ui_scale)
    }
    else
    {
        FinishedFileView(message.filename_fullpath, message.text, ui_scale, small_icons = true)
    }
}

fun is_filetransfer_in_progress(message: UIMessage): Boolean
{
    if ((message.filesize > 0.0f) && (message.currentfilepos < message.filesize))
    {
        return true
    }
    else
    {
        return false
    }
}

fun is_filetransfer_finished_or_canceled(message: UIMessage, direction_outgoing: Boolean): Boolean
{
    if (direction_outgoing)
    {
        if (message.filename_fullpath != null)
        {
            if (message.file_state == ToxVars.TOX_FILE_CONTROL.TOX_FILE_CONTROL_CANCEL.value)
            {
                // filetransfer finished (either because of CANCEL or OK) ------------
                return true
            }
        }
    }
    return false
}
