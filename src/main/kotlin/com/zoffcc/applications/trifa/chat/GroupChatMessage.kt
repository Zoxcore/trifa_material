@file:Suppress("KotlinConstantConditions", "LocalVariableName", "LiftReturnOrAssignment", "FunctionName", "CascadeIf")

import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppText
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.TRIFAGlobals
import com.zoffcc.applications.trifa.ToxVars
import com.zoffcc.applications.trifa.app.timeToString
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.components.AppIconButton

/*
 * One chat bubble in a group. The frame of the bubble and the parts that
 * a friend bubble has too are in ChatBubbleLayout.kt. Here is what only a
 * group has: the sender line with role and private marker, the colored
 * border of founders and moderators, and the "Synced" mark.
 */

private val SENDER_LINE_GAP = 6.dp
private val SYNCED_ICON_BOX_SIZE = 15.dp
private val SYNCED_ICON_SIZE = 13.dp
private val SYNCED_ICON_TEXT_GAP = 2.dp

/** In a group an emoji is only put into the input field, together with the message. */
private val GROUP_EMOJIS = ActionBarEmojis(listOf("\uD83D\uDC4D", "\uD83D\uDC4E", "\u2764\uFE0F"), own_emoji = "")

@Composable
fun GroupChatMessage(isMyMessage: Boolean,
                            groupmessage: UIGroupMessage,
                            ui_scale: Float,
                            modifier: Modifier = Modifier,
                            isFirstInCluster: Boolean = true,
                            isLastInCluster: Boolean = true,
                            onReplySelected: (UIGroupMessage) -> Unit,
                            onDeleteSelected: (UIGroupMessage) -> Unit,
                            onEmojiSelected: (UIGroupMessage, String) -> Unit
) {
    // HINT: private messages have the same background, sent or received
    var bubble_color = AppTheme.colors.chat.others_message
    if (groupmessage.is_private_msg == 1)
    {
        bubble_color = AppTheme.colors.chat.others_private_message
    }
    else if (isMyMessage)
    {
        bubble_color = AppTheme.colors.chat.my_message
    }
    val is_file_message = (groupmessage.trifaMsgType == TRIFAGlobals.TRIFA_MSG_TYPE.TRIFA_MSG_FILE.value)

    ChatBubbleLayout(
        isMyMessage = isMyMessage,
        bubble_color = bubble_color,
        bubble_shape = chat_bubble_shape(isMyMessage, isFirstInCluster, isLastInCluster),
        border_color = group_role_border_color(groupmessage.peer_role),
        message_text = groupmessage.text,
        ui_scale = ui_scale,
        modifier = modifier,
        avatar = { PeerPic(groupmessage.user, peer_name_color(groupmessage.user.toxpk), ui_scale) },
        onReply = { onReplySelected(groupmessage) },
        onDelete = { onDeleteSelected(groupmessage) },
        onEmoji = { emoji -> onEmojiSelected(groupmessage, emoji) },
        emojis = GROUP_EMOJIS,
        time_line = {
            if (groupmessage.was_synced)
            {
                SyncedMark()
            }
            MessageTimeText(
                time_text = timeToString(groupmessage.timeMs),
                tooltip = group_message_time_tooltip(groupmessage, isMyMessage)
            )
        }
    ) {
        group_sender_line(groupmessage, isMyMessage, ui_scale, isFirstInCluster)

        if (is_file_message)
        {
            // HINT: file messages show the file name in their own view
            Box {
                FinishedFileView(groupmessage.filename_fullpath, groupmessage.text, ui_scale, small_icons = false)
            }
        }
        else
        {
            FoldableText(groupmessage.msgDatabaseId, ui_scale) {
                MessageTextWithLinks(groupmessage.text, ui_scale)
            }
        }
    }
}

/**
 * The first line inside a group bubble: the sender name, the role badge and
 * the private marker. Own messages have no name. Name and role badge are
 * only drawn on the first bubble of a cluster of one sender.
 */
@Composable
fun group_sender_line(groupmessage: UIGroupMessage, isMyMessage: Boolean, ui_scale: Float, isFirstInCluster: Boolean)
{
    Row(verticalAlignment = Alignment.CenterVertically)
    {
        // HINT: the name and the role are only shown on the first bubble of a cluster
        if (!isMyMessage && isFirstInCluster)
        {
            SenderNameText(groupmessage.user.name, peer_name_color(groupmessage.user.toxpk), ui_scale)
            Spacer(modifier = Modifier.width(SENDER_LINE_GAP * ui_scale))
        }
        if (isFirstInCluster)
        {
            RoleBadge(groupmessage.peer_role, ui_scale)
        }
        // HINT: own private messages also get marked with the "orange circle"
        if (groupmessage.is_private_msg == 1)
        {
            Spacer(modifier = Modifier.width(SENDER_LINE_GAP * ui_scale))
            PrivateMarker(ui_scale)
            // HINT: every private message shows its recipient, on every bubble of a cluster
            Spacer(modifier = Modifier.width(SENDER_LINE_GAP * ui_scale))
            PrivateRecipient(groupmessage, isMyMessage, ui_scale)
        }
    }
}

// Extracted reusable Tooltip content helper to prevent code duplication
@Composable
fun ActionTooltip(text: String, ui_scale: Float) {
    Surface(
        shadowElevation = AppTheme.sizes.elevation_medium,
        shape = AppTheme.shapes.small,
        color = AppTheme.colors.chat.quote_background,
        modifier = Modifier.padding(top = AppTheme.spacing.extra_small)
    ) {
        AppText(
            text = text,
            color = AppTheme.colors.chat.quote_text,
            fontFamily = DefaultFont,
            style = AppTheme.type.body_small.copy(
                fontWeight = FontWeight.Medium,
                fontSize = AppTheme.text.small * ui_scale
            ),
            modifier = Modifier.padding(horizontal = AppTheme.spacing.small, vertical = AppTheme.spacing.extra_small)
        )
    }
}

/**
 * The color of the border around the bubbles of a founder or a
 * moderator, null for everybody else (no border).
 */
fun group_role_border_color(peer_role: Int): Color?
{
    if (peer_role == ToxVars.Tox_Group_Role.TOX_GROUP_ROLE_FOUNDER.value)
    {
        return AppTheme.colors.roles.founder_border
    }
    if (peer_role == ToxVars.Tox_Group_Role.TOX_GROUP_ROLE_MODERATOR.value)
    {
        return AppTheme.colors.roles.moderator_border
    }
    return null
}

/**
 * The tooltip of the time of a group message.
 */
fun group_message_time_tooltip(groupmessage: UIGroupMessage, isMyMessage: Boolean): String
{
    var file_info_lines = ""
    if (groupmessage.trifaMsgType == TRIFAGlobals.TRIFA_MSG_TYPE.TRIFA_MSG_FILE.value)
    {
        file_info_lines = file_message_tooltip_lines(groupmessage.filename_fullpath)
    }
    var is_private_text = i18n("ui.no")
    var private_peer_text = ""
    if (groupmessage.is_private_msg == 1)
    {
        is_private_text = i18n("ui.yes")
        if (isMyMessage)
        {
            private_peer_text = i18n("ui.peer.to") + " " + groupmessage.sent_privately_to_tox_group_peer_pubkey + "\n"
        }
        else
        {
            private_peer_text = i18n("ui.tip.sender") + " " + groupmessage.toxpk + "\n"
        }
    }
    var was_synced_text = i18n("ui.no")
    if (groupmessage.was_synced)
    {
        was_synced_text = i18n("ui.yes")
    }
    return i18n("ui.tip.sent_at") + " " + timeToString(groupmessage.timeMs) + "\n" +
            "Message ID: " + groupmessage.message_id_tox + "\n" +
            i18n("ui.bubble.private_message") + ": " + is_private_text + "\n" +
            private_peer_text +
            i18n("ui.tip.message_size_bytes") + " " + message_size_tooltip_text(groupmessage.text) + "\n" +
            file_info_lines +
            i18n("ui.bubble.synced") + ": " + was_synced_text
}

/**
 * Shown before the time of a message that came from the history sync of
 * other peers: an info icon, the word Synced and a dot.
 */
@Composable
fun SyncedMark()
{
    AppIconButton(
        modifier = Modifier.size(SYNCED_ICON_BOX_SIZE),
        icon = Icons.Filled.Info,
        iconTint = AppTheme.colors.chat.synced_icon,
        enabled = false,
        iconSize = SYNCED_ICON_SIZE,
        contentDescription = i18n("ui.tip.synced"),
        onClick = {}
    )
    Spacer(modifier = Modifier.width(SYNCED_ICON_TEXT_GAP))
    AppText(
        text = i18n("ui.bubble.synced") + " \u00B7 ",
        fontFamily = DefaultFont,
        style = AppTheme.type.subtitle.copy(fontSize = AppTheme.text.very_small, lineHeight = TextUnit.Unspecified),
        color = AppTheme.colors.chat.synced_text
    )
}
