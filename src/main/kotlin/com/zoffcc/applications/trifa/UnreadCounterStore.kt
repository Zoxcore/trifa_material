@file:Suppress("FunctionName", "LocalVariableName", "PropertyName")

package com.zoffcc.applications.trifa

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/*
 * Counts the unread messages per chat. There are two of these stores:
 *
 *     globalfrndstoreunreadmsgs   key = public key of the friend
 *     globalgrpstoreunreadmsgs    key = group id
 *
 * Both are created in chat/ChatApp.kt. The only difference between them is
 * the database question "how many unread messages has this chat?".
 */

/**
 * The unread counts at one moment. A chat that is not in the map has no
 * unread messages.
 */
data class UnreadCounts(
    val count_per_chat: Map<String, Int> = emptyMap()
)
{
    fun count_of(chat_key: String?): Int
    {
        if (chat_key == null)
        {
            return 0
        }
        return count_per_chat[chat_key] ?: 0
    }
}

/**
 * @param count_unread_in_database asks the database how many unread
 *        messages the chat with this key has. May throw, that is handled.
 */
class UnreadCounterStore(
    private val count_unread_in_database: (chat_key: String) -> Int
)
{
    private val mutable_state_flow = MutableStateFlow(UnreadCounts())

    val stateFlow: StateFlow<UnreadCounts> = mutable_state_flow

    val state: UnreadCounts
        get() = stateFlow.value

    /**
     * One more unread message for this chat.
     */
    fun increase(chat_key: String)
    {
        mutable_state_flow.update { old ->
            val new_counts = HashMap(old.count_per_chat)
            new_counts[chat_key] = old.count_of(chat_key) + 1
            UnreadCounts(new_counts)
        }
    }

    fun count_of(chat_key: String?): Int
    {
        return state.count_of(chat_key)
    }

    /**
     * Sets the count of this chat to zero, without a look into the database.
     */
    fun hard_clear(chat_key: String)
    {
        set_count(chat_key, 0)
    }

    /**
     * Sets the count of this chat to what the database says. Use it after
     * messages were marked as read. Never throws.
     */
    fun try_clear(chat_key: String?)
    {
        if (chat_key == null)
        {
            return
        }
        var unread_count = 0
        try
        {
            unread_count = count_unread_in_database(chat_key)
        }
        catch (e: Exception)
        {
            // HINT: no database (yet) means: nothing unread that we know of
        }
        set_count(chat_key, unread_count)
    }

    private fun set_count(chat_key: String, new_count: Int)
    {
        mutable_state_flow.update { old ->
            val new_counts = HashMap(old.count_per_chat)
            if (new_count > 0)
            {
                new_counts[chat_key] = new_count
            }
            else
            {
                new_counts.remove(chat_key)
            }
            UnreadCounts(new_counts)
        }
    }
}

/**
 * How many received messages of this friend are still marked as new.
 */
fun count_unread_friend_messages_in_database(friend_pubkey: String): Int
{
    return TrifaToxService.orma!!.selectFromMessage()
        .tox_friendpubkeyEq(friend_pubkey.uppercase())
        .directionEq(TRIFAGlobals.TRIFA_MSG_DIRECTION.TRIFA_MSG_DIRECTION_RECVD.value)
        .is_newEq(true).count()
}

/**
 * How many received messages of this group are still marked as new.
 */
fun count_unread_group_messages_in_database(group_id: String): Int
{
    return TrifaToxService.orma!!.selectFromGroupMessage()
        .group_identifierEq(group_id.lowercase())
        .directionEq(TRIFAGlobals.TRIFA_MSG_DIRECTION.TRIFA_MSG_DIRECTION_RECVD.value)
        .is_newEq(true).count()
}
