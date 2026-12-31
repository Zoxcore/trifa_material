@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")

package com.zoffcc.applications.trifa

import MessageAction
import com.zoffcc.applications.sorm.Message
import com.zoffcc.applications.sorm.MessageEdit
import com.zoffcc.applications.trifa.HelperFriend.send_friend_msg_receipt_v2_wrapper
import com.zoffcc.applications.trifa.HelperGeneric.bytesToHex
import com.zoffcc.applications.trifa.HelperGeneric.bytebuffer_to_hexstring
import com.zoffcc.applications.trifa.HelperGeneric.hexstring_to_bytebuffer
import com.zoffcc.applications.trifa.HelperGeneric.is_friend_online_real
import com.zoffcc.applications.trifa.HelperFriend.main_get_friend
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_by_public_key
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_messagev2_correct_wrap
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_messagev2_get_message_alter_id
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_messagev2_get_message_text
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_messagev2_get_ts_ms
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_messagev2_get_ts_sec
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_messagev2_size
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_util_friend_can_correct_message_v2
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_util_friend_send_correct_message_v2
import com.zoffcc.applications.trifa.TrifaToxService.Companion.orma
import contactstore
import load_messages_for_friend
import messagestore
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentLinkedQueue

/*
 * Editing of msgV2 text messages (MessageV2 "correct").
 *
 * Every edit is saved in the table MessageEdit. "Message.text" always has the
 * newest text. At the first edit the original text is also saved in
 * MessageEdit, in that row "msg_id_hash" and "alter_id_hash" are the same.
 *
 * HINT: everything that changes the database here runs in the tox thread. So
 *       two edits can never be handled at the same time, and no lock is needed.
 */
object HelperMessageEdit
{
    private const val TAG = "trifa.Hlp.MsgEdit"
    private const val MAX_RESEND_PER_ROUND = 10

    private val DIRECTION_RECEIVED = TRIFAGlobals.TRIFA_MSG_DIRECTION.TRIFA_MSG_DIRECTION_RECVD.value
    private val DIRECTION_SENT = TRIFAGlobals.TRIFA_MSG_DIRECTION.TRIFA_MSG_DIRECTION_SENT.value

    /** The user wants to change the text of this message. */
    private class NewText(val message_db_id: Long, val text: String)

    // HINT: filled by the UI, emptied by the tox thread
    private val new_texts = ConcurrentLinkedQueue<NewText>()

    /**
     * Can the user edit this message now? Only own text messages that were sent as msgV2, and
     * only if the friend can use edits. A message that was not sent yet can always be edited.
     */
    fun can_edit_message(message_db_id: Long): Boolean
    {
        try
        {
            val message = orma!!.selectFromMessage().idEq(message_db_id).toList()?.firstOrNull() ?: return false
            if ((message.direction != DIRECTION_SENT) || (message.msg_version != 1) ||
                (message.TRIFA_MESSAGE_TYPE != TRIFAGlobals.TRIFA_MSG_TYPE.TRIFA_MSG_TYPE_TEXT.value))
            {
                return false
            }
            return message.msg_id_hash.isNullOrEmpty() || friend_can_use_edits(message.tox_friendpubkey)
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("HelperMessageEdit.kt:can_edit_message", e)
            return false
        }
    }

    /**
     * Changes the text of an own message. Can be called from the UI, the work is done in the
     * tox thread. Returns false if this is not possible, also if the new text is too long: an
     * edit is always only one message and never split.
     */
    fun edit_message(message_db_id: Long, new_text: String): Boolean
    {
        val length_in_bytes = new_text.toByteArray(Charsets.UTF_8).size
        if (new_text.isBlank() || (length_in_bytes > ToxVars.TOX_MESSAGEV2_MAX_TEXT_LENGTH) ||
            (!can_edit_message(message_db_id)))
        {
            return false
        }
        new_texts.add(NewText(message_db_id, new_text))
        return true
    }

    /** HINT: only for the tox thread. It is called very often, almost always there is nothing to do. */
    fun send_new_edits()
    {
        while (true)
        {
            val new_text = new_texts.poll() ?: return
            try
            {
                use_new_text(new_text)
            }
            catch (e: Exception)
            {
                IgnoredErrors.log("HelperMessageEdit.kt:send_new_edits", e)
            }
        }
    }

    private fun use_new_text(new_text: NewText)
    {
        val message = orma!!.selectFromMessage().idEq(new_text.message_db_id).toList()?.firstOrNull() ?: return
        if (message.text == new_text.text)
        {
            return
        }

        if (message.msg_id_hash.isNullOrEmpty())
        {
            // the message was not sent yet, so just send it with the new text later
            show_new_text(message, new_text.text, is_edited = false)
            return
        }

        val edit = make_edit(message, new_text.text) ?: return
        save_edit(edit)
        use_newest_edit(edit.tox_friendpubkey, edit.direction, edit.alter_id_hash)
        send_edit(edit)
    }

    private fun make_edit(message: Message, new_text: String): MessageEdit?
    {
        val alter_id = hexstring_to_bytebuffer(message.msg_id_hash) ?: return null
        val text_bytes = new_text.toByteArray(Charsets.UTF_8)
        val text_buffer = ByteBuffer.allocateDirect(text_bytes.size)
        text_buffer.put(text_bytes)

        // HINT: the edit with the newest time wins. If the clock of this computer was changed
        //       then the new edit must still be newer than the last one
        var time_ms = System.currentTimeMillis()
        val last_edit = find_newest_edit(message.tox_friendpubkey, message.direction, message.msg_id_hash)
        if (last_edit != null)
        {
            time_ms = maxOf(time_ms, (last_edit.ts_sec * 1000) + last_edit.ts_ms + 1)
        }

        val raw_size = tox_messagev2_size(text_bytes.size.toLong(),
            ToxVars.TOX_FILE_KIND.TOX_FILE_KIND_MESSAGEV2_ALTER.value.toLong(),
            ToxVars.TOX_MESSAGEV2_ALTER_TYPE_CORRECT.toLong())
        val raw_buffer = ByteBuffer.allocateDirect(raw_size.toInt())
        val edit_id = ByteBuffer.allocateDirect(ToxVars.TOX_HASH_LENGTH)
        val raw_length = tox_messagev2_correct_wrap(text_buffer, text_bytes.size.toLong(), alter_id,
            time_ms / 1000, time_ms % 1000, raw_buffer, edit_id)
        if (raw_length < 1)
        {
            Log.i(TAG, "make_edit: error " + raw_length)
            return null
        }

        val edit = MessageEdit()
        edit.tox_friendpubkey = message.tox_friendpubkey
        edit.direction = message.direction
        edit.alter_id_hash = message.msg_id_hash
        edit.msg_id_hash = bytebuffer_to_hexstring(edit_id, true)
        edit.ts_sec = time_ms / 1000
        edit.ts_ms = time_ms % 1000
        edit.text = new_text
        edit.raw_msgv2_bytes = bytebuffer_to_hexstring(raw_buffer, true)
        return edit
    }

    /**
     * Sends an edit to the friend, or to his relay if he is offline. Returns false if that is not
     * possible now. It is sent again later until we get a receipt.
     */
    private fun send_edit(edit: MessageEdit): Boolean
    {
        var receiver_number = tox_friend_by_public_key(edit.tox_friendpubkey)
        if (is_friend_online_real(receiver_number) == 0)
        {
            if (edit.msg_at_relay)
            {
                return false
            }
            val relay_pubkey = HelperRelay.get_relay_for_friend(edit.tox_friendpubkey) ?: return false
            receiver_number = tox_friend_by_public_key(relay_pubkey)
        }
        // HINT: this is also false if the friend (or relay) is offline
        if (tox_util_friend_can_correct_message_v2(receiver_number) != 1)
        {
            return false
        }
        val raw_buffer = hexstring_to_bytebuffer(edit.raw_msgv2_bytes) ?: return false
        return tox_util_friend_send_correct_message_v2(receiver_number, raw_buffer, raw_buffer.capacity().toLong()) == 0
    }

    /** Sends all edits without a receipt again, the oldest first. HINT: only for the tox thread. */
    fun resend_edits()
    {
        try
        {
            val edits = orma!!.selectFromMessageEdit().directionEq(DIRECTION_SENT).readEq(false)
                .orderByTs_secAsc().orderByTs_msAsc().toList() ?: return
            var sent_count = 0
            for (edit in edits)
            {
                if (send_edit(edit))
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
            IgnoredErrors.log("HelperMessageEdit.kt:resend_edits", e)
        }
    }

    /**
     * We got a msgV2 receipt. Returns true if it was for an edit.
     *
     * [sender_pubkey] is the friend, or the relay that keeps the edit for him until he is online.
     */
    @JvmStatic
    fun receipt_for_edit(sender_pubkey: String, edit_id_hash: String): Boolean
    {
        try
        {
            if (find_sent_edit(sender_pubkey, edit_id_hash) != null)
            {
                orma!!.updateMessageEdit().tox_friendpubkeyEq(sender_pubkey).directionEq(DIRECTION_SENT)
                    .msg_id_hashEq(edit_id_hash).read(true).raw_msgv2_bytes("").execute()
                return true
            }

            val friend_pubkey = HelperRelay.get_friend_of_relay(sender_pubkey) ?: return false
            if (find_sent_edit(friend_pubkey, edit_id_hash) != null)
            {
                orma!!.updateMessageEdit().tox_friendpubkeyEq(friend_pubkey).directionEq(DIRECTION_SENT)
                    .msg_id_hashEq(edit_id_hash).msg_at_relay(true).execute()
                return true
            }
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("HelperMessageEdit.kt:receipt_for_edit", e)
        }
        return false
    }

    private fun find_sent_edit(friend_pubkey: String, edit_id_hash: String): MessageEdit?
    {
        return orma!!.selectFromMessageEdit().tox_friendpubkeyEq(friend_pubkey).directionEq(DIRECTION_SENT)
            .msg_id_hashEq(edit_id_hash).readEq(false).toList()?.firstOrNull()
    }

    private fun friend_can_use_edits(friend_pubkey: String): Boolean
    {
        val friend_number = tox_friend_by_public_key(friend_pubkey)
        if (is_friend_online_real(friend_number) != 0)
        {
            return tox_util_friend_can_correct_message_v2(friend_number) == 1
        }
        // the friend is offline. use what we have saved when he was online the last time
        val capabilities = main_get_friend(friend_pubkey)?.capabilities ?: ToxVars.TOX_CAPABILITY_BASIC
        return (capabilities and ToxVars.TOX_CAPABILITY_MSGV2_CORRECT) != 0L
    }

    /**
     * A friend has sent a new text for one of his older messages.
     *
     * Returns true if the friend should get a receipt. It is false if the edit could
     * not be saved, then the friend sends it again later.
     */
    fun receive_edit(friend_pubkey: String, raw_message: ByteArray): Boolean
    {
        try
        {
            val raw_buffer = ByteBuffer.allocateDirect(raw_message.size)
            raw_buffer.put(raw_message)
            val raw_length = raw_message.size.toLong()

            val alter_id = ByteBuffer.allocateDirect(ToxVars.TOX_HASH_LENGTH)
            val text_buffer = ByteBuffer.allocateDirect(raw_message.size)
            val text_length = tox_messagev2_get_message_text(raw_buffer, raw_length, 1,
                ToxVars.TOX_MESSAGEV2_ALTER_TYPE_CORRECT.toLong(), text_buffer)
            if ((tox_messagev2_get_message_alter_id(raw_buffer, raw_length, alter_id) != 0) || (text_length < 1))
            {
                Log.i(TAG, "receive_edit: this edit is broken, ignore it")
                return true
            }
            val text_bytes = ByteArray(text_length.toInt())
            text_buffer.rewind()
            text_buffer.get(text_bytes)

            val edit = MessageEdit()
            edit.tox_friendpubkey = friend_pubkey.uppercase()
            edit.direction = DIRECTION_RECEIVED
            edit.alter_id_hash = bytebuffer_to_hexstring(alter_id, true)
            // HINT: the raw message starts with the id of the edit
            edit.msg_id_hash = bytesToHex(raw_message, 0, ToxVars.TOX_HASH_LENGTH)
            edit.ts_sec = tox_messagev2_get_ts_sec(raw_buffer)
            edit.ts_ms = tox_messagev2_get_ts_ms(raw_buffer)
            edit.rcvd_timestamp = System.currentTimeMillis()
            edit.text = String(text_bytes, Charsets.UTF_8)

            save_edit(edit)
            use_newest_edit(edit.tox_friendpubkey, edit.direction, edit.alter_id_hash)
            return true
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("HelperMessageEdit.kt:receive_edit", e)
            return false
        }
    }

    /**
     * We have just saved a new message. An edit can be faster than its message, for example if
     * the message comes from our relay and the edit directly from the friend.
     */
    fun use_waiting_edits(friend_pubkey: String, message_id_hash: String)
    {
        try
        {
            use_newest_edit(friend_pubkey.uppercase(), DIRECTION_RECEIVED, message_id_hash)
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("HelperMessageEdit.kt:use_waiting_edits", e)
        }
    }

    /** Tells the friend that we have his edit. If he is offline he gets the receipt when he sends it again. */
    fun send_edit_receipt(friend_number: Long, raw_message: ByteArray)
    {
        val edit_id = ByteBuffer.allocateDirect(ToxVars.TOX_HASH_LENGTH)
        edit_id.put(raw_message, 0, ToxVars.TOX_HASH_LENGTH)
        send_friend_msg_receipt_v2_wrapper(friend_number, 1, edit_id, System.currentTimeMillis() / 1000)
    }

    /**
     * Saves an edit. The same edit is saved only once, even if we get it from the
     * friend and also from our relay.
     */
    private fun save_edit(edit: MessageEdit)
    {
        val already_saved = orma!!.selectFromMessageEdit()
            .tox_friendpubkeyEq(edit.tox_friendpubkey)
            .directionEq(edit.direction)
            .msg_id_hashEq(edit.msg_id_hash)
            .count()
        if (already_saved > 0)
        {
            return
        }
        orma!!.insertIntoMessageEdit(edit)
    }

    /**
     * Shows the newest text of a message, if there are edits for it.
     *
     * HINT: does nothing if we do not have the message. It can still come later, or
     *       the user has deleted it.
     */
    private fun use_newest_edit(friend_pubkey: String, direction: Int, message_id_hash: String)
    {
        val message = find_message(friend_pubkey, direction, message_id_hash) ?: return
        val newest_edit = find_newest_edit(friend_pubkey, direction, message_id_hash) ?: return

        save_original_text(message)
        show_new_text(message, newest_edit.text, is_edited = true)

        // HINT: the user can delete the message at the same time. Then the edits must not stay
        if (find_message(friend_pubkey, direction, message_id_hash) == null)
        {
            delete_edits_of_message(message)
        }
    }

    private fun show_new_text(message: Message, new_text: String, is_edited: Boolean)
    {
        orma!!.updateMessage().idEq(message.id).text(new_text).execute()
        val contacts = contactstore.state
        if (contacts.messageFilterActive && (contacts.selectedContactPubkey == message.tox_friendpubkey))
        {
            // HINT: a search is open, and the message can fit to it now or not fit anymore
            load_messages_for_friend(message.tox_friendpubkey, contacts.fullHistoryActive)
            return
        }
        messagestore.send(MessageAction.EditMessageText(toxpk = message.tox_friendpubkey,
            messageId = message.id, text = new_text, is_edited = is_edited))
    }

    /**
     * Deletes all texts of a message that was edited.
     *
     * HINT: always delete the message first and then the edits. See the end of use_newest_edit()
     */
    fun delete_edits_of_message(message: Message)
    {
        if (message.msg_id_hash.isNullOrEmpty())
        {
            return
        }
        orma!!.deleteFromMessageEdit()
            .tox_friendpubkeyEq(message.tox_friendpubkey)
            .directionEq(message.direction)
            .alter_id_hashEq(message.msg_id_hash)
            .execute()
    }

    private fun find_message(friend_pubkey: String, direction: Int, message_id_hash: String): Message?
    {
        // HINT: files have no text that can be edited
        return orma!!.selectFromMessage()
            .tox_friendpubkeyEq(friend_pubkey)
            .directionEq(direction)
            .msg_id_hashEq(message_id_hash)
            .TRIFA_MESSAGE_TYPEEq(TRIFAGlobals.TRIFA_MSG_TYPE.TRIFA_MSG_TYPE_TEXT.value)
            .toList()?.firstOrNull()
    }

    private fun find_newest_edit(friend_pubkey: String, direction: Int, message_id_hash: String): MessageEdit?
    {
        // HINT: the row with the original text is not an edit
        return orma!!.selectFromMessageEdit()
            .tox_friendpubkeyEq(friend_pubkey)
            .directionEq(direction)
            .alter_id_hashEq(message_id_hash)
            .msg_id_hashNotEq(message_id_hash)
            .orderByTs_secDesc().orderByTs_msDesc().orderByIdDesc()
            .limit(1)
            .toList()?.firstOrNull()
    }

    /**
     * All messages of a friend that were edited. Use is_edited() to ask for one message.
     * It is only one question to the database for the whole chat.
     */
    class EditedMessages(edits: List<MessageEdit>)
    {
        private val received = edits.filter { it.direction == DIRECTION_RECEIVED }.map { it.alter_id_hash }.toSet()
        private val sent = edits.filter { it.direction == DIRECTION_SENT }.map { it.alter_id_hash }.toSet()

        fun is_edited(message: Message): Boolean
        {
            if (message.direction == DIRECTION_SENT)
            {
                return message.msg_id_hash in sent
            }
            return message.msg_id_hash in received
        }
    }

    fun find_edited_messages(friend_pubkey: String): EditedMessages
    {
        var edits: List<MessageEdit>? = null
        try
        {
            edits = orma!!.selectFromMessageEdit().tox_friendpubkeyEq(friend_pubkey)
                .toList(arrayOf("direction", "alter_id_hash"))
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("HelperMessageEdit.kt:find_edited_messages", e)
        }
        return EditedMessages(edits ?: emptyList())
    }

    /** One text of an edited message, for the window with the older texts. */
    class MessageTextVersion(val text: String, val timeMs: Long, val is_original: Boolean, val is_delivered: Boolean)

    /** All texts that this message ever had, the newest first. */
    fun find_all_texts(message_db_id: Long): List<MessageTextVersion>
    {
        try
        {
            val message = orma!!.selectFromMessage().idEq(message_db_id).toList()?.firstOrNull() ?: return emptyList()
            val edits = orma!!.selectFromMessageEdit()
                .tox_friendpubkeyEq(message.tox_friendpubkey)
                .directionEq(message.direction)
                .alter_id_hashEq(message.msg_id_hash)
                .orderByTs_secDesc().orderByTs_msDesc().orderByIdDesc()
                .toList() ?: return emptyList()
            // HINT: the original is always the oldest, also if the clock of the sender was wrong
            val (originals, newer) = edits.partition { it.msg_id_hash == it.alter_id_hash }
            return (newer + originals).map { edit ->
                MessageTextVersion(
                    text = edit.text,
                    timeMs = (edit.ts_sec * 1000) + edit.ts_ms,
                    is_original = (edit.msg_id_hash == edit.alter_id_hash),
                    is_delivered = (edit.direction == DIRECTION_RECEIVED) || edit.read
                )
            }
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("HelperMessageEdit.kt:find_all_texts", e)
            return emptyList()
        }
    }

    /** Before the text of a message is changed for the first time, the original text is saved. */
    private fun save_original_text(message: Message)
    {
        val original = MessageEdit()
        original.tox_friendpubkey = message.tox_friendpubkey
        original.direction = message.direction
        original.alter_id_hash = message.msg_id_hash
        original.msg_id_hash = message.msg_id_hash
        original.ts_sec = message.sent_timestamp / 1000
        original.ts_ms = message.sent_timestamp % 1000
        original.rcvd_timestamp = message.rcvd_timestamp
        original.text = message.text ?: ""
        original.read = true // this is never sent again
        save_edit(original)
    }
}
