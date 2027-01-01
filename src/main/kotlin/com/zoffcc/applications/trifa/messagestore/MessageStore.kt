@file:Suppress("LocalVariableName")

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.launch

/*
 * The messages of the open friend chat. Changes come in as MessageAction
 * objects and are applied by chatReducer() in MessageReducer.kt.
 */

interface MessageStore
{
    fun send(action: MessageAction)
    fun remove(messageId: Long)
    fun removeAllForPubkey(ContactPubkey: String?)
    val stateFlow: MutableStateFlow<MessageState>
    val state get() = stateFlow.value
}

fun CoroutineScope.createMessageStore(): MessageStore
{
    val mutableStateFlow = MutableStateFlow(MessageState())
    val channel: Channel<MessageAction> = Channel(Channel.UNLIMITED)

    return object : MessageStore
    {
        init
        {
            launch {
                channel.consumeAsFlow().collect { action ->
                    if (is_for_open_chat(action))
                    {
                        mutableStateFlow.value = chatReducer(mutableStateFlow.value, action)
                    }
                }
            }
        }

        // HINT: trySend() never waits, because the channel has no limit. Do not start
        //       a coroutine here: two of them can overtake each other, and then
        //       the messages are in the wrong order
        override fun send(action: MessageAction)
        {
            channel.trySend(action)
        }

        override fun remove(messageId: Long)
        {
            channel.trySend(MessageAction.DeleteMessage(messageId))
        }

        override fun removeAllForPubkey(ContactPubkey: String?)
        {
            if ((!ContactPubkey.isNullOrEmpty()) && (contactstore.state.selectedContactPubkey == ContactPubkey))
            {
                channel.trySend(MessageAction.DeleteAllMessagesForPubkey(ContactPubkey))
            }
        }

        override val stateFlow: MutableStateFlow<MessageState> = mutableStateFlow
    }
}

/** Returns false for a change that is not shown now: another chat is open, or the message does not fit the search. */
private fun is_for_open_chat(action: MessageAction): Boolean
{
    val contacts = contactstore.state
    if (action is MessageAction.ReceiveMessage)
    {
        return (contacts.selectedContactPubkey == action.message.toxpk) &&
            message_fits_search(contacts.messageFilterActive, contacts.messageFilterString, action.message.text)
    }
    if (action is MessageAction.UpdateMessage)
    {
        return contacts.selectedContactPubkey == action.message_db.tox_friendpubkey
    }
    if (action is MessageAction.UpdateTextMessage)
    {
        return contacts.selectedContactPubkey == action.message_db.tox_friendpubkey
    }
    if (action is MessageAction.EditMessageText)
    {
        return contacts.selectedContactPubkey == action.toxpk
    }
    if (action is MessageAction.UpdateReactions)
    {
        return contacts.selectedContactPubkey == action.toxpk
    }
    if (action is MessageAction.ReceiveMessagesBulkWithClear)
    {
        return contacts.selectedContactPubkey == action.toxpk
    }
    return true
}
