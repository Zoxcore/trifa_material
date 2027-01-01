@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")

package com.zoffcc.applications.trifa

import MessageAction
import MessageReactions
import com.zoffcc.applications.sorm.Message
import com.zoffcc.applications.sorm.MessageReaction
import com.zoffcc.applications.trifa.HelperFriend.main_get_friend
import com.zoffcc.applications.trifa.HelperGeneric.bytesToHex
import com.zoffcc.applications.trifa.HelperGeneric.bytebuffer_to_hexstring
import com.zoffcc.applications.trifa.HelperGeneric.hexstring_to_bytebuffer
import com.zoffcc.applications.trifa.HelperGeneric.is_friend_online_real
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_by_public_key
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_get_name
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_messagev2_get_reaction
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_messagev2_get_ts_ms
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_messagev2_get_ts_sec
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_messagev2_reaction_wrap
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_messagev2_size
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_util_friend_can_correct_message_v2
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_util_friend_can_reaction_v2
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_util_friend_send_reaction_v2
import com.zoffcc.applications.trifa.TrifaToxService.Companion.orma
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18nF
import contactstore
import globalstore
import messagestore
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentLinkedQueue

/*
 * Emoji reactions to msgV2 text messages (MessageV2 "reaction").
 *
 * Everybody has only one reaction for each message, the newest one. They are
 * saved in the table MessageReaction. A removed reaction is saved with an empty
 * emoji, or else an older reaction that comes late would bring it back.
 *
 * HINT: everything that changes the database here runs in the tox thread. So
 *       two reactions can never be handled at the same time, and no lock is needed.
 */
object HelperMessageReaction
{
    private const val TAG = "trifa.Hlp.MsgReact"
    private const val MS_PER_SEC = 1000L
    private const val MSG_VERSION_V2 = 1
    private const val MAX_RESEND_PER_ROUND = 10
    // HINT: the receiver is the friend himself, or the relay of the friend
    private const val TO_FRIEND = 0
    private const val TO_RELAY = 1
    // HINT: the action is sent before the emoji
    private const val ACTION_LENGTH = 1L

    // HINT: a raw msgV2 starts with: id of the message, seconds (4 bytes), milliseconds (2 bytes)
    private const val ALTER_TYPE_POSITION = ToxVars.TOX_HASH_LENGTH + 4 + 2

    private val DIRECTION_RECEIVED = TRIFAGlobals.TRIFA_MSG_DIRECTION.TRIFA_MSG_DIRECTION_RECVD.value
    private val DIRECTION_SENT = TRIFAGlobals.TRIFA_MSG_DIRECTION.TRIFA_MSG_DIRECTION_SENT.value

    /** The user wants to react to this message. An empty emoji removes the reaction. */
    private class NewReaction(val message_db_id: Long, val emoji: String)

    // HINT: filled by the UI, emptied by the tox thread
    private val new_reactions = ConcurrentLinkedQueue<NewReaction>()

    /**
     * Can the user react to this message now? Only to text messages that were sent as msgV2, and
     * only if the friend can use reactions. An older app would take the emoji as the new text of
     * the message.
     */
    fun can_react_to_message(message_db_id: Long): Boolean
    {
        try
        {
            val message = find_message(message_db_id) ?: return false
            return (message.msg_version == MSG_VERSION_V2) &&
                    (message.TRIFA_MESSAGE_TYPE == TRIFAGlobals.TRIFA_MSG_TYPE.TRIFA_MSG_TYPE_TEXT.value) &&
                    (!message.msg_id_hash.isNullOrEmpty()) &&
                    friend_can_use_reactions(message.tox_friendpubkey)
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("HelperMessageReaction.kt:can_react_to_message", e)
            return false
        }
    }

    private fun friend_can_use_reactions(friend_pubkey: String): Boolean
    {
        val friend_number = tox_friend_by_public_key(friend_pubkey)
        if (is_friend_online_real(friend_number) != 0)
        {
            return tox_util_friend_can_reaction_v2(friend_number) == 1
        }
        // the friend is offline. use what we have saved when he was online the last time
        val capabilities = main_get_friend(friend_pubkey)?.capabilities ?: ToxVars.TOX_CAPABILITY_BASIC
        return (capabilities and ToxVars.TOX_CAPABILITY_MSGV2_REACTION) != 0L
    }

    /**
     * Sets or changes our reaction to a message, an empty [emoji] removes it. Can be called from
     * the UI, the work is done in the tox thread.
     */
    fun react_to_message(message_db_id: Long, emoji: String)
    {
        new_reactions.add(NewReaction(message_db_id, emoji))
    }

    /** HINT: only for the tox thread. It is called very often, almost always there is nothing to do. */
    fun send_new_reactions()
    {
        while (true)
        {
            val new_reaction = new_reactions.poll() ?: return
            try
            {
                use_new_reaction(new_reaction)
            }
            catch (e: Exception)
            {
                IgnoredErrors.log("HelperMessageReaction.kt:send_new_reactions", e)
            }
        }
    }

    private fun use_new_reaction(new_reaction: NewReaction)
    {
        if (!can_react_to_message(new_reaction.message_db_id))
        {
            return
        }
        val message = find_message(new_reaction.message_db_id) ?: return
        val reaction = make_reaction(message, new_reaction.emoji) ?: return
        if (save_if_newer(reaction))
        {
            show_reactions(reaction.tox_friendpubkey, reaction.message_id_hash)
            send_reaction(reaction)
        }
    }

    /** Returns null if nothing would change, or if it is not possible. */
    private fun make_reaction(message: Message, emoji: String): MessageReaction?
    {
        val last = find_reaction(message.tox_friendpubkey, DIRECTION_SENT, message.msg_id_hash)
        val last_emoji = last?.emoji ?: ""
        if (emoji == last_emoji)
        {
            return null
        }

        // HINT: the reaction with the newest time wins. If the clock of this computer was changed
        //       then the new reaction must still be newer than the last one
        var time_ms = System.currentTimeMillis()
        if (last != null)
        {
            time_ms = maxOf(time_ms, time_of(last) + 1)
        }

        val emoji_bytes = emoji.toByteArray(Charsets.UTF_8)
        var action = ToxVars.TOX_MESSAGEV2_REACTION_ACTION_REMOVE
        var emoji_buffer: ByteBuffer? = null
        if (emoji_bytes.isNotEmpty())
        {
            action = ToxVars.TOX_MESSAGEV2_REACTION_ACTION_SET
            emoji_buffer = ByteBuffer.allocateDirect(emoji_bytes.size)
            emoji_buffer.put(emoji_bytes)
        }

        val alter_id = hexstring_to_bytebuffer(message.msg_id_hash) ?: return null
        val raw_size = tox_messagev2_size(ACTION_LENGTH + emoji_bytes.size,
            ToxVars.TOX_FILE_KIND.TOX_FILE_KIND_MESSAGEV2_ALTER.value.toLong(),
            ToxVars.TOX_MESSAGEV2_ALTER_TYPE_REACTION.toLong())
        val raw_buffer = ByteBuffer.allocateDirect(raw_size.toInt())
        val reaction_id = ByteBuffer.allocateDirect(ToxVars.TOX_HASH_LENGTH)
        val raw_length = tox_messagev2_reaction_wrap(action, emoji_buffer, emoji_bytes.size.toLong(), alter_id,
            time_ms / MS_PER_SEC, time_ms % MS_PER_SEC, raw_buffer, reaction_id)
        if (raw_length < 1)
        {
            Log.i(TAG, "make_reaction: error " + raw_length)
            return null
        }

        val reaction = MessageReaction()
        reaction.tox_friendpubkey = message.tox_friendpubkey
        reaction.direction = DIRECTION_SENT
        reaction.message_id_hash = message.msg_id_hash
        reaction.msg_id_hash = bytebuffer_to_hexstring(reaction_id, true)
        reaction.ts_sec = time_ms / MS_PER_SEC
        reaction.ts_ms = time_ms % MS_PER_SEC
        reaction.emoji = emoji
        reaction.raw_msgv2_bytes = bytebuffer_to_hexstring(raw_buffer, true)
        return reaction
    }

    /**
     * Sends a reaction to the friend, or to his relay if he is offline. Returns false if that is
     * not possible now. It is sent again later until we get a receipt.
     */
    private fun send_reaction(reaction: MessageReaction): Boolean
    {
        // HINT: always check the friend, also if it is sent to his relay. The relay can not know
        //       if the app of the friend is too old
        if (!friend_can_use_reactions(reaction.tox_friendpubkey))
        {
            return false
        }

        var receiver_type = TO_FRIEND
        var receiver_number = tox_friend_by_public_key(reaction.tox_friendpubkey)
        if (is_friend_online_real(receiver_number) == 0)
        {
            if (reaction.msg_at_relay)
            {
                return false
            }
            val relay_pubkey = HelperRelay.get_relay_for_friend(reaction.tox_friendpubkey) ?: return false
            receiver_type = TO_RELAY
            receiver_number = tox_friend_by_public_key(relay_pubkey)
            // HINT: this is also not 1 if the relay is offline
            if (tox_util_friend_can_correct_message_v2(receiver_number) != 1)
            {
                return false
            }
        }
        val raw_buffer = hexstring_to_bytebuffer(reaction.raw_msgv2_bytes) ?: return false
        return tox_util_friend_send_reaction_v2(receiver_number, receiver_type, raw_buffer,
            raw_buffer.capacity().toLong()) == 0
    }

    /** Sends all reactions without a receipt again, the oldest first. HINT: only for the tox thread. */
    fun resend_reactions()
    {
        try
        {
            val reactions = orma!!.selectFromMessageReaction().directionEq(DIRECTION_SENT).readEq(false)
                .orderByTs_secAsc().orderByTs_msAsc().toList() ?: return
            var sent_count = 0
            for (reaction in reactions)
            {
                if (send_reaction(reaction))
                {
                    sent_count++
                }
                if (sent_count >= MAX_RESEND_PER_ROUND)
                {
                    break
                }
            }
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("HelperMessageReaction.kt:resend_reactions", e)
        }
    }

    /**
     * We got a msgV2 receipt. Returns true if it was for a reaction.
     *
     * [sender_pubkey] is the friend, or the relay that keeps the reaction for him until he is online.
     */
    @JvmStatic
    fun receipt_for_reaction(sender_pubkey: String, reaction_id_hash: String): Boolean
    {
        try
        {
            val reaction = find_sent_reaction(sender_pubkey, reaction_id_hash)
            if (reaction != null)
            {
                orma!!.updateMessageReaction().idEq(reaction.id).msg_id_hashEq(reaction_id_hash)
                    .read(true).raw_msgv2_bytes("").execute()
                show_reactions(reaction.tox_friendpubkey, reaction.message_id_hash)
                return true
            }

            val friend_pubkey = HelperRelay.get_friend_of_relay(sender_pubkey) ?: return false
            val reaction_at_relay = find_sent_reaction(friend_pubkey, reaction_id_hash)
            if (reaction_at_relay != null)
            {
                orma!!.updateMessageReaction().idEq(reaction_at_relay.id).msg_id_hashEq(reaction_id_hash)
                    .msg_at_relay(true).execute()
                return true
            }
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("HelperMessageReaction.kt:receipt_for_reaction", e)
        }
        return false
    }

    private fun find_sent_reaction(friend_pubkey: String, reaction_id_hash: String): MessageReaction?
    {
        return orma!!.selectFromMessageReaction().tox_friendpubkeyEq(friend_pubkey).directionEq(DIRECTION_SENT)
            .msg_id_hashEq(reaction_id_hash).readEq(false).toList()?.firstOrNull()
    }

    /** Edits and reactions are both changes to an older message. Is this one a reaction? */
    fun is_reaction(raw_message: ByteArray): Boolean
    {
        return (raw_message.size > ALTER_TYPE_POSITION) &&
                (raw_message[ALTER_TYPE_POSITION].toInt() == ToxVars.TOX_MESSAGEV2_ALTER_TYPE_REACTION)
    }

    /**
     * A friend has reacted to a message, or has removed his reaction.
     *
     * Returns true if the friend should get a receipt. It is false if the reaction could
     * not be saved, then the friend sends it again later.
     */
    fun receive_reaction(friend_pubkey: String, raw_message: ByteArray): Boolean
    {
        if (raw_message.size < ToxVars.TOX_HASH_LENGTH)
        {
            // it has no id, so there can not be a receipt for it
            return false
        }

        try
        {
            val raw_buffer = ByteBuffer.allocateDirect(raw_message.size)
            raw_buffer.put(raw_message)
            val alter_id = ByteBuffer.allocateDirect(ToxVars.TOX_HASH_LENGTH)
            val emoji_buffer = ByteBuffer.allocateDirect(ToxVars.TOX_MESSAGEV2_REACTION_MAX_EMOJI_LENGTH)
            val emoji_length = tox_messagev2_get_reaction(raw_buffer, raw_message.size.toLong(), alter_id, emoji_buffer)
            val emoji = get_emoji(emoji_buffer, emoji_length)
            if (emoji == null)
            {
                // HINT: he still gets a receipt, or else he would send it again forever
                Log.i(TAG, "receive_reaction: this reaction is broken, ignore it")
                return true
            }

            val reaction = MessageReaction()
            reaction.tox_friendpubkey = friend_pubkey.uppercase()
            reaction.direction = DIRECTION_RECEIVED
            reaction.message_id_hash = bytebuffer_to_hexstring(alter_id, true)
            // HINT: the raw message starts with the id of the reaction
            reaction.msg_id_hash = bytesToHex(raw_message, 0, ToxVars.TOX_HASH_LENGTH)
            reaction.ts_sec = tox_messagev2_get_ts_sec(raw_buffer)
            reaction.ts_ms = tox_messagev2_get_ts_ms(raw_buffer)
            reaction.rcvd_timestamp = System.currentTimeMillis()
            reaction.emoji = emoji

            if (save_if_newer(reaction))
            {
                show_reactions(reaction.tox_friendpubkey, reaction.message_id_hash)
                notify_about_reaction(reaction)
            }
            return true
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("HelperMessageReaction.kt:receive_reaction", e)
            return false
        }
    }

    /** Returns the emoji, an empty text if the reaction was removed, or null if it is broken. */
    private fun get_emoji(emoji_buffer: ByteBuffer, emoji_length: Int): String?
    {
        if ((emoji_length < 0) || (emoji_length > ToxVars.TOX_MESSAGEV2_REACTION_MAX_EMOJI_LENGTH))
        {
            return null
        }
        if (emoji_length == 0)
        {
            return ""
        }

        val emoji_bytes = ByteArray(emoji_length)
        emoji_buffer.rewind()
        emoji_buffer.get(emoji_bytes)
        return ReactionEmoji.from_bytes(emoji_bytes)
    }

    /**
     * Saves a reaction, it replaces the older one of the same person to the same message.
     * The same reaction can also come twice, from the friend and from our relay.
     *
     * Returns false if we already have this one or a newer one.
     */
    private fun save_if_newer(reaction: MessageReaction): Boolean
    {
        val last = find_reaction(reaction.tox_friendpubkey, reaction.direction, reaction.message_id_hash)
        if (last == null)
        {
            orma!!.insertIntoMessageReaction(reaction)
            return true
        }
        if (time_of(reaction) <= time_of(last))
        {
            return false
        }
        orma!!.updateMessageReaction().idEq(last.id)
            .msg_id_hash(reaction.msg_id_hash)
            .ts_sec(reaction.ts_sec)
            .ts_ms(reaction.ts_ms)
            .rcvd_timestamp(reaction.rcvd_timestamp)
            .emoji(reaction.emoji)
            .raw_msgv2_bytes(reaction.raw_msgv2_bytes)
            .read(reaction.read)
            .msg_at_relay(reaction.msg_at_relay)
            .execute()
        return true
    }

    /** Deletes the reactions of both persons to this message. HINT: delete the message first. */
    fun delete_reactions_of_message(message: Message)
    {
        if (message.msg_id_hash.isNullOrEmpty())
        {
            // not a msgV2 message, or it was not sent yet. so there are no reactions
            return
        }
        orma!!.deleteFromMessageReaction()
            .tox_friendpubkeyEq(message.tox_friendpubkey)
            .message_id_hashEq(message.msg_id_hash)
            .execute()
    }

    private fun time_of(reaction: MessageReaction): Long
    {
        return (reaction.ts_sec * MS_PER_SEC) + reaction.ts_ms
    }

    /**
     * All reactions in the chat with this friend, the key is the msgV2 id of the message.
     * It is only one question to the database for the whole chat.
     */
    fun find_reactions_of_friend(friend_pubkey: String): Map<String, MessageReactions>
    {
        try
        {
            val reactions = orma!!.selectFromMessageReaction().tox_friendpubkeyEq(friend_pubkey)
                .toList(arrayOf("direction", "message_id_hash", "emoji", "ts_sec", "ts_ms", "read")) ?: return emptyMap()
            return reactions.groupBy { it.message_id_hash }.mapValues { for_ui(it.value) }
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("HelperMessageReaction.kt:find_reactions_of_friend", e)
            return emptyMap()
        }
    }

    /** [reactions] are the reactions of both persons to one message. */
    private fun for_ui(reactions: List<MessageReaction>): MessageReactions
    {
        val own = reactions.find { it.direction == DIRECTION_SENT }
        val friend = reactions.find { it.direction == DIRECTION_RECEIVED }
        return MessageReactions(
            own_emoji = own?.emoji ?: "",
            own_time_ms = if (own == null) 0L else time_of(own),
            own_is_delivered = own?.read ?: false,
            friend_emoji = friend?.emoji ?: "",
            friend_time_ms = if (friend == null) 0L else time_of(friend)
        )
    }

    /**
     * Shows the reactions of a message in the open chat. Also call this for a new message: a
     * reaction can be faster than its message, if the message comes from our relay.
     *
     * HINT: does nothing if we do not have the message (yet).
     */
    fun show_reactions(friend_pubkey: String, message_id_hash: String)
    {
        try
        {
            val reactions = orma!!.selectFromMessageReaction().tox_friendpubkeyEq(friend_pubkey.uppercase())
                .message_id_hashEq(message_id_hash).toList()
            if (reactions.isNullOrEmpty())
            {
                return
            }
            val message = find_message_by_hash(friend_pubkey.uppercase(), message_id_hash) ?: return
            messagestore.send(MessageAction.UpdateReactions(toxpk = message.tox_friendpubkey,
                messageId = message.id, reactions = for_ui(reactions)))
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("HelperMessageReaction.kt:show_reactions", e)
        }
    }

    /** Only if the friend has reacted to one of our messages, not if he has removed his reaction. */
    private fun notify_about_reaction(reaction: MessageReaction)
    {
        try
        {
            val message = find_message_by_hash(reaction.tox_friendpubkey, reaction.message_id_hash) ?: return
            if ((message.direction != DIRECTION_SENT) || reaction.emoji.isEmpty() || sees_chat(reaction.tox_friendpubkey))
            {
                return
            }
            val friend_number = tox_friend_by_public_key(reaction.tox_friendpubkey)
            val friend_name = FriendAlias.display_name(reaction.tox_friendpubkey, tox_friend_get_name(friend_number))
            HelperNotification.displayNotification(i18nF("ui.notify.new_reaction", friend_name ?: ""))
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("HelperMessageReaction.kt:notify_about_reaction", e)
        }
    }

    /** HINT: the same rule as for the notification of a new message, see received_message_to_db(). */
    private fun sees_chat(friend_pubkey: String): Boolean
    {
        return globalstore.isFocused() && (!globalstore.isMinimized()) &&
                contactstore.state.visible && (contactstore.state.selectedContactPubkey == friend_pubkey)
    }

    private fun find_message_by_hash(friend_pubkey: String, message_id_hash: String): Message?
    {
        return orma!!.selectFromMessage()
            .tox_friendpubkeyEq(friend_pubkey)
            .msg_id_hashEq(message_id_hash)
            .TRIFA_MESSAGE_TYPEEq(TRIFAGlobals.TRIFA_MSG_TYPE.TRIFA_MSG_TYPE_TEXT.value)
            .toList()?.firstOrNull()
    }

    private fun find_message(message_db_id: Long): Message?
    {
        return orma!!.selectFromMessage().idEq(message_db_id).toList()?.firstOrNull()
    }

    /** The reaction of one person to this message. */
    private fun find_reaction(friend_pubkey: String, direction: Int, message_id_hash: String): MessageReaction?
    {
        return orma!!.selectFromMessageReaction()
            .tox_friendpubkeyEq(friend_pubkey)
            .directionEq(direction)
            .message_id_hashEq(message_id_hash)
            .limit(1)
            .toList()?.firstOrNull()
    }
}
