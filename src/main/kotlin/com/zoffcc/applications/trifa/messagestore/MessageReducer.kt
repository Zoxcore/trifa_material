@file:Suppress("PropertyName", "LocalVariableName")

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import com.zoffcc.applications.sorm.Filetransfer
import com.zoffcc.applications.sorm.Message
import com.zoffcc.applications.trifa.Log
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableIntStateOf

sealed interface MessageAction
{
    // data class SendMessagesBulk(val messages: List<UIMessage>, val toxpk: String) : MessageAction
    data class SendMessage(val message: UIMessage) : MessageAction
    // HINT: [older_messages_count] messages are only in the database, because there are too many to show
    data class ReceiveMessagesBulkWithClear(val messages: List<UIMessage>, val toxpk: String,
                                            val older_messages_count: Int) : MessageAction
    data class ReceiveMessage(val message: UIMessage) : MessageAction
    data class UpdateMessage(val message_db: Message, val filetransfer_db: Filetransfer?) : MessageAction
    data class UpdateTextMessage(val message_db: Message) : MessageAction
    data class UpdateReactions(val toxpk: String, val messageId: Long, val reactions: MessageReactions) : MessageAction
    data class EditMessageText(val toxpk: String, val messageId: Long, val text: String, val is_edited: Boolean) : MessageAction
    data class DeleteMessage(val messageId: Long) : MessageAction
    data class DeleteAllMessagesForPubkey(val ContactPubkey: String) : MessageAction
    data class Clear(val dummy: Int) : MessageAction
}

data class MessageState(
    var messages: SnapshotStateList<UIMessage> = mutableStateListOf(),
    // how many older messages of this chat are in the database but not in the list
    val older_messages_count: MutableIntState = mutableIntStateOf(0)
)

const val maxMessages = MAX_ONE_ON_ONE_MESSAGES_TO_SHOW
fun chatReducer(state: MessageState, action: MessageAction): MessageState {
    Snapshot.withMutableSnapshot {
        val messages = state.messages

        when (action)
        {
            is MessageAction.SendMessage ->
            {
                // HINT: the list can be loaded from the database just before this.
                //       The same message twice would crash the message list
                if (messages.none { it.msgDatabaseId == action.message.msgDatabaseId })
                {
                    messages.add(action.message)
                }
            }
            is MessageAction.ReceiveMessagesBulkWithClear ->
            {
                messages.clear()
                messages.addAll(action.messages)
                state.older_messages_count.intValue = action.older_messages_count
            }
            is MessageAction.ReceiveMessage ->
            {
                messages.add(action.message)
            }
            is MessageAction.Clear ->
            {
                messages.clear()
                state.older_messages_count.intValue = 0
            }

            is MessageAction.UpdateMessage ->
            {
                val TAG = "UpdateMessage"
                val item_position = messages.indexOfFirst { it.id == action.message_db.id }
                if (item_position != -1)
                {
                    val item = messages[item_position]
                    val updatedItem = if (action.filetransfer_db != null)
                    {
                        val prev_pos = item.currentfilepos
                        val prev_pos_ts = item.currentfileposTimeMs
                        val cur_pos_ts = System.currentTimeMillis()
                        var start_ts = item.startfileposTimeMs
                        var start_file_pos = item.startfilepos

                        if (start_ts == 0L)
                        {
                            start_ts = cur_pos_ts
                        }
                        if ((start_file_pos == 0L) && (prev_pos == 0L) && (action.filetransfer_db.current_position > 0L))
                        {
                            start_file_pos = action.filetransfer_db.current_position
                        }

                        item.copy(
                            file_state = action.message_db.state,
                            filesize = action.filetransfer_db.filesize,
                            currentfilepos = action.filetransfer_db.current_position,
                            previousfilepos = prev_pos,
                            currentfileposTimeMs = cur_pos_ts,
                            startfilepos = start_file_pos,
                            startfileposTimeMs = start_ts,
                            previousfileposTimeMs = prev_pos_ts,
                            filename_fullpath = action.message_db.filename_fullpath
                        )
                    } else
                    {
                        Log.i(TAG, "UpdateMessage:ft=null")
                        val cur_pos_ts = System.currentTimeMillis()
                        item.copy(
                            file_state = action.message_db.state,
                            filename_fullpath = null,
                            currentfilepos = 0,
                            previousfilepos = 0,
                            previousfileposTimeMs = 0,
                            startfilepos = 0L,
                            startfileposTimeMs = cur_pos_ts,
                            currentfileposTimeMs = cur_pos_ts,
                            filesize = 0
                        )
                    }
                    messages[item_position] = updatedItem
                }
            }
            is MessageAction.UpdateTextMessage ->
            {
                val item_position = messages.indexOfFirst { it.id == action.message_db.id }
                if (item_position != -1)
                {
                    val item = messages[item_position]
                    messages[item_position] = item.copy(
                        sentTimeMs = action.message_db.sent_timestamp,
                        recvTimeMs = action.message_db.rcvd_timestamp,
                        read = action.message_db.read,
                        is_new = action.message_db.is_new,
                        sent_push = action.message_db.sent_push,
                        msg_version = action.message_db.msg_version,
                        msg_id_hash = action.message_db.msg_id_hash,
                        msg_idv3_hash = action.message_db.msg_idv3_hash
                    )
                }
            }
            is MessageAction.EditMessageText ->
            {
                val item_position = messages.indexOfFirst { it.id == action.messageId }
                if (item_position != -1)
                {
                    messages[item_position] = messages[item_position].copy(text = action.text,
                        is_edited = action.is_edited)
                }
            }
            is MessageAction.UpdateReactions ->
            {
                val item_position = messages.indexOfFirst { it.id == action.messageId }
                if (item_position != -1)
                {
                    messages[item_position] = messages[item_position].copy(reactions = action.reactions)
                }
            }
            is MessageAction.DeleteMessage -> {
                messages.removeIf { it.id == action.messageId }
            }
            is MessageAction.DeleteAllMessagesForPubkey -> {
                messages.clear()
                state.older_messages_count.intValue = 0
            }
            else ->
            {
                Log.i(com.zoffcc.applications.trifa.TAG, "MessageAction.Default -> Clear (should never get here)")
                messages.clear()
            }
        }
        if (!contactstore.state.fullHistoryActive)
        {
            // Global trimming logic: Keeps the code clean and handles any action size safely
            val excess = messages.size - maxMessages
            if (excess > 0)
            {
                messages.removeRange(0, excess)
                state.older_messages_count.intValue = state.older_messages_count.intValue + excess
            }
        }
    }
    return state
}
