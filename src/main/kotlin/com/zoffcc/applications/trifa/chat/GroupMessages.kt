@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection", "PackageDirectoryMismatch", "SimplifyBooleanWithConstants")

import androidx.compose.ui.graphics.Color
import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

/*
 * The scrolling list of messages in a group. One message is drawn by GroupChatMessage().
 */

// ============================================================================
// UI COMPOSABLES
// ============================================================================

@Composable
internal fun GroupMessages(ui_scale: Float, selectedGroupId: String?,
                           onReplySelected: (UIGroupMessage) -> Unit,
                           onDeleteSelected: (UIGroupMessage) -> Unit,
                           onEmojiSelected: (UIGroupMessage, String) -> Unit)
{
    val grpmsgs by groupmessagestore.stateFlow.collectAsState()
    val groups by groupstore.stateFlow.collectAsState()
    MessageList(
        selectedRoomId = selectedGroupId,
        messages = grpmsgs.groupmessages,
        message_id = { it.msgDatabaseId },
        sender = { it.user },
        older_messages_count = { grpmsgs.older_messages_count.intValue },
        onLoadFullHistory = { groupstore.fullHistoryActive(true) },
        // HINT: the private chat banner can appear above the input
        keep_bottom_when_list_gets_shorter = true,
        is_searching = groups.groupmessageFilterActive && (!groups.groupmessageFilterString.isNullOrBlank()),
        log_name = "GroupMessages"
    ) { item, is_first, is_last ->
        GroupChatMessage(
            isMyMessage = (item.user == myUser),
            groupmessage = item,
            ui_scale = ui_scale,
            isFirstInCluster = is_first,
            isLastInCluster = is_last,
            onReplySelected = onReplySelected,
            onDeleteSelected = onDeleteSelected,
            onEmojiSelected = onEmojiSelected
        )
    }
}

@Composable
fun PeerPic(user: User, color: Color, ui_scale: Float) {
    val imageSize = calc_avatar_size(AppTheme.sizes.avatar_size * ui_scale)

    val painter = user.picture?.let {
        avatar_picture_painter(it)
    } ?: object : Painter() {
        override val intrinsicSize: Size = Size(imageSize, imageSize)

        override fun DrawScope.onDraw() {
            drawRect(color, size = Size(imageSize * 4, imageSize * 4))
        }
    }

    Image(
        modifier = Modifier
            .size(imageSize.dp)
            .clip(CircleShape),
        contentScale = ContentScale.Crop,
        painter = painter,
        contentDescription = "Peer picture",
        colorFilter = ColorFilter.tint(color, BlendMode.Modulate)
    )
}
