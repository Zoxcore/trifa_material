@file:Suppress("PropertyName", "LocalVariableName")

import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.ui.graphics.Color
import com.zoffcc.applications.trifa.ToxVars

// HINT: use the constructor without [id] below. The id must always be the same as [msgDatabaseId]
data class UIMessage(
    val user: User,
    val timeMs: Long,
    val sentTimeMs: Long,
    val recvTimeMs: Long,
    var text: String,
    val id: Long,
    val direction: Int,
    val read: Boolean,
    val sent_push: Int,
    val is_new: Boolean,
    val toxpk: String,
    val trifaMsgType: Int,
    val msg_idv3_hash: String?,
    val msg_id_hash: String?,
    val msg_version: Int,
    val msgDatabaseId: Long,
    val filesize: Long = 0L,
    val startfilepos: Long = 0L,
    val currentfilepos: Long = 0L,
    val previousfilepos: Long = 0L,
    val startfileposTimeMs: Long = 0L,
    val currentfileposTimeMs: Long = 0L,
    val previousfileposTimeMs: Long = 0L,
    val filename_fullpath: String?,
    val file_state: Int = ToxVars.TOX_FILE_CONTROL.TOX_FILE_CONTROL_PAUSE.value,
    val is_edited: Boolean = false,
    val reactions: MessageReactions = NO_REACTIONS
) {
    constructor(
        user: User,
        timeMs: Long,
        sentTimeMs: Long,
        recvTimeMs: Long,
        text: String,
        direction: Int,
        read: Boolean,
        sent_push: Int,
        is_new: Boolean = true,
        toxpk: String,
        trifaMsgType: Int,
        msg_idv3_hash: String?,
        msg_id_hash: String?,
        msg_version: Int,
        msgDatabaseId: Long,
        filesize: Long = 0L,
        startfilepos: Long = 0L,
        currentfilepos: Long = 0L,
        previousfilepos: Long = 0L,
        startfileposTimeMs: Long = 0L,
        currentfileposTimeMs: Long = 0L,
        previousfileposTimeMs: Long = 0L,
        filename_fullpath: String?,
        file_state: Int = ToxVars.TOX_FILE_CONTROL.TOX_FILE_CONTROL_PAUSE.value,
        is_edited: Boolean = false,
        reactions: MessageReactions = NO_REACTIONS
    ) : this(
        user = user,
        timeMs = timeMs,
        sentTimeMs = sentTimeMs,
        recvTimeMs = recvTimeMs,
        text = text,
        direction = direction,
        read = read,
        sent_push = sent_push,
        is_new = is_new,
        id = msgDatabaseId,
        msgDatabaseId = msgDatabaseId,
        toxpk = toxpk,
        trifaMsgType = trifaMsgType,
        msg_idv3_hash = msg_idv3_hash,
        msg_id_hash = msg_id_hash,
        msg_version = msg_version,
        filesize = filesize,
        startfilepos = startfilepos,
        currentfilepos = currentfilepos,
        previousfilepos = previousfilepos,
        startfileposTimeMs = startfileposTimeMs,
        currentfileposTimeMs = currentfileposTimeMs,
        previousfileposTimeMs = previousfileposTimeMs,
        filename_fullpath = filename_fullpath,
        file_state = file_state,
        is_edited = is_edited,
        reactions = reactions
    )
}

/**
 * The sender of a message. The color of the name is not kept here, it
 * is chosen when the message is drawn, so that it follows the look of
 * the app (see friend_name_color() and peer_name_color()).
 */
data class User(
    val name: String,
    val picture: String?,
    var toxpk: String
)

/**
 * The color of the name of a friend in a friend chat.
 */
fun friend_name_color(): Color
{
    return AppTheme.colors.lists.friend_name_in_chat
}

/**
 * The color of the name of a group peer. The same public key always
 * gives the same color of the current look.
 */
fun peer_name_color(peer_pubkey: String?): Color
{
    return AppTheme.colors.peers.color_for(peer_pubkey)
}
