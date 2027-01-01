@file:Suppress("LocalVariableName", "FunctionName", "SpellCheckingInspection", "PackageDirectoryMismatch")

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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

/*
 * The scrolling list of messages in a friend chat. One message is drawn by ChatMessage().
 */

// ============================================================================
// 1-ON-1 UI COMPOSABLE
// ============================================================================

@Composable
internal fun Messages(ui_scale: Float, selectedContactPubkey: String?,
                      onReplySelected: (UIMessage) -> Unit,
                      onDeleteSelected: (UIMessage) -> Unit,
                      onEmojiSelected: (UIMessage, String) -> Unit,
                      onEditSelected: (UIMessage) -> Unit)
{
    val msgs by messagestore.stateFlow.collectAsState()
    val contacts by contactstore.stateFlow.collectAsState()
    MessageList(
        selectedRoomId = selectedContactPubkey,
        messages = msgs.messages,
        message_id = { it.msgDatabaseId },
        sender = { it.user },
        older_messages_count = { msgs.older_messages_count.intValue },
        onLoadFullHistory = { contactstore.fullHistoryActive(true) },
        keep_bottom_when_list_gets_shorter = false,
        is_searching = contacts.messageFilterActive && (!contacts.messageFilterString.isNullOrBlank()),
        log_name = "Messages"
    ) { item, is_first, is_last ->
        ChatMessage(
            isMyMessage = (item.user == myUser),
            message = item,
            ui_scale = ui_scale,
            isFirstInCluster = is_first,
            isLastInCluster = is_last,
            onReplySelected = onReplySelected,
            onDeleteSelected = onDeleteSelected,
            onEmojiSelected = onEmojiSelected,
            onEditSelected = onEditSelected
        )
    }
}

fun calc_avatar_size(avatar_size: Float): Float
{
    if (avatar_size > AppTheme.sizes.max_avatar_size)
    {
        return AppTheme.sizes.max_avatar_size
    }
    return avatar_size
}

@Composable
fun UserPic(user: User, color: Color, ui_scale: Float) {
    val imageSize = (calc_avatar_size(AppTheme.sizes.avatar_size * ui_scale))
    val painter = user.picture?.let {
        avatar_picture_painter(it)
    } ?: object : Painter() {
        override val intrinsicSize: Size = Size(imageSize, imageSize)
        override fun DrawScope.onDraw() {
            drawRect(color, size = Size(imageSize * 4, imageSize * 4))
        }
    }
    Image(
        modifier = Modifier.size(imageSize.dp).clip(CircleShape),
        contentScale = ContentScale.Crop,
        painter = painter,
        contentDescription = "User picture"
    )
}
