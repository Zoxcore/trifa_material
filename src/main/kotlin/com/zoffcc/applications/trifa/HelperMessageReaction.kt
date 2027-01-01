@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")

package com.zoffcc.applications.trifa

import com.zoffcc.applications.sorm.Message
import com.zoffcc.applications.sorm.MessageReaction
import com.zoffcc.applications.trifa.HelperGeneric.bytesToHex
import com.zoffcc.applications.trifa.HelperGeneric.bytebuffer_to_hexstring
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_messagev2_get_reaction
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_messagev2_get_ts_ms
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_messagev2_get_ts_sec
import com.zoffcc.applications.trifa.TrifaToxService.Companion.orma
import java.nio.ByteBuffer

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

    // HINT: a raw msgV2 starts with: id of the message, seconds (4 bytes), milliseconds (2 bytes)
    private const val ALTER_TYPE_POSITION = ToxVars.TOX_HASH_LENGTH + 4 + 2

    private val DIRECTION_RECEIVED = TRIFAGlobals.TRIFA_MSG_DIRECTION.TRIFA_MSG_DIRECTION_RECVD.value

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

            save_if_newer(reaction)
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
