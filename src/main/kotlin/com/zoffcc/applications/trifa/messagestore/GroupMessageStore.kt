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
                    mutableStateFlow.value = groupchatReducer(mutableStateFlow.value, action)
                }
            }
        }

        override fun send(action: GroupMessageAction)
        {
            launch {
                global_semaphore_groupmessagelist_ui.acquire((Throwable().stackTrace[0].fileName + ":" + Throwable().stackTrace[0].lineNumber))
                if (action is GroupMessageAction.ReceiveGroupMessage)
                {
                    val groups = groupstore.state
                    if ((groups.selectedGroupId == action.groupmessage.groupId) &&
                        message_fits_search(groups.groupmessageFilterActive, groups.groupmessageFilterString, action.groupmessage.text))
                    {
                        groupmessagechannel.send(action)
                    }
                } else
                {
                    groupmessagechannel.send(action)
                }
                global_semaphore_groupmessagelist_ui.release()
            }
        }

        override fun remove(messageId: Long)
        {
            launch {
                global_semaphore_groupmessagelist_ui.acquire((Throwable().stackTrace[0].fileName + ":" + Throwable().stackTrace[0].lineNumber))
                groupmessagechannel.send(GroupMessageAction.DeleteGroupMessage(messageId))
                global_semaphore_groupmessagelist_ui.release()
            }
        }

        override val stateFlow: StateFlow<GroupMessageState> = mutableStateFlow
    }
}
