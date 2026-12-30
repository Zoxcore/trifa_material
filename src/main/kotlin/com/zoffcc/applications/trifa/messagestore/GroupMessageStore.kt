import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.launch

/*
 * The messages of the open group. Changes come in as GroupMessageAction
 * objects and are applied by groupchatReducer() in GroupMessageReducer.kt.
 */

interface GroupMessageStore
{
    fun send(action: GroupMessageAction)
    fun remove(messageId: Long)
    val stateFlow: StateFlow<GroupMessageState>
    val state get() = stateFlow.value
}

fun CoroutineScope.createGroupMessageStore(): GroupMessageStore
{
    val mutableStateFlow = MutableStateFlow(GroupMessageState())
    val groupmessagechannel: Channel<GroupMessageAction> = Channel(Channel.UNLIMITED)

    return object : GroupMessageStore
    {
        init
        {
            launch {
                groupmessagechannel.consumeAsFlow().collect { action ->
                    if (is_for_open_group(action))
                    {
                        mutableStateFlow.value = groupchatReducer(mutableStateFlow.value, action)
                    }
                }
            }
        }

        // HINT: trySend() never waits, because the channel has no limit. Do not start
        //       a coroutine here: two of them can overtake each other, and then
        //       the messages are in the wrong order
        override fun send(action: GroupMessageAction)
        {
            groupmessagechannel.trySend(action)
        }

        override fun remove(messageId: Long)
        {
            groupmessagechannel.trySend(GroupMessageAction.DeleteGroupMessage(messageId))
        }

        override val stateFlow: StateFlow<GroupMessageState> = mutableStateFlow
    }
}

/** Returns false for a received message that is not shown now: another group is open, or it does not fit the search. */
private fun is_for_open_group(action: GroupMessageAction): Boolean
{
    if (action is GroupMessageAction.ReceiveGroupMessage)
    {
        val groups = groupstore.state
        return (groups.selectedGroupId == action.groupmessage.groupId) &&
            message_fits_search(groups.groupmessageFilterActive, groups.groupmessageFilterString, action.groupmessage.text)
    }
    return true
}
