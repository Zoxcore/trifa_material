import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import com.zoffcc.applications.trifa.Log
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableIntStateOf

sealed interface GroupMessageAction {
    data class SendMessagesBulk(val messages: List<UIGroupMessage>, val groupid: String) : GroupMessageAction
    data class SendGroupMessage(val groupmessage: UIGroupMessage) : GroupMessageAction
    // HINT: [older_messages_count] messages are only in the database, because there are too many to show
    data class ReceiveMessagesBulkWithClear(val messages: List<UIGroupMessage>, val groupid: String,
                                            val older_messages_count: Int) : GroupMessageAction
    data class ReceiveGroupMessage(val groupmessage: UIGroupMessage) : GroupMessageAction
    data class ClearGroup(val groupmessage: Int) : GroupMessageAction
    data class DeleteGroupMessage(val messageId: Long) : GroupMessageAction
}

data class GroupMessageState(
    val groupmessages: SnapshotStateList<UIGroupMessage> = mutableStateListOf(),
    // how many older messages of this group are in the database but not in the list
    val older_messages_count: MutableIntState = mutableIntStateOf(0)
)

const val maxGroupMessages = MAX_GROUP_MESSAGES_TO_SHOW

fun groupchatReducer(state: GroupMessageState, action: GroupMessageAction): GroupMessageState {
    Snapshot.withMutableSnapshot {
        val messages = state.groupmessages

        when (action) {
            is GroupMessageAction.ReceiveMessagesBulkWithClear -> {
                messages.clear()
                messages.addAll(action.messages)
                state.older_messages_count.intValue = action.older_messages_count
            }
            is GroupMessageAction.SendMessagesBulk -> {
                messages.addAll(action.messages)
            }
            is GroupMessageAction.SendGroupMessage -> {
                // HINT: the list can be loaded from the database just before this.
                //       The same message twice would crash the message list
                if (messages.none { it.msgDatabaseId == action.groupmessage.msgDatabaseId })
                {
                    messages.add(action.groupmessage)
                }
            }
            is GroupMessageAction.ReceiveGroupMessage -> {
                messages.add(action.groupmessage)
            }
            is GroupMessageAction.ClearGroup -> {
                messages.clear()
                state.older_messages_count.intValue = 0
            }
            is GroupMessageAction.DeleteGroupMessage -> {
                messages.removeIf { it.id == action.messageId }
            }
            else ->
            {
                Log.i(com.zoffcc.applications.trifa.TAG, "GroupMessageAction.Default -> Clear (should never get here)")
                messages.clear()
            }
        }
        if (!groupstore.state.fullHistoryActive)
        {
            // Global trimming logic: Keeps the code clean and handles any action size safely
            val excess = messages.size - maxGroupMessages
            if (excess > 0)
            {
                messages.removeRange(0, excess)
                state.older_messages_count.intValue = state.older_messages_count.intValue + excess
            }
        }
    }
    return state
}
