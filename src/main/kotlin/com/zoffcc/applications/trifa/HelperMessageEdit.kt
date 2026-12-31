@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")

package com.zoffcc.applications.trifa

import MessageAction
import com.zoffcc.applications.sorm.Message
import com.zoffcc.applications.sorm.MessageEdit
import com.zoffcc.applications.trifa.HelperFriend.send_friend_msg_receipt_v2_wrapper
import com.zoffcc.applications.trifa.HelperGeneric.bytesToHex
import com.zoffcc.applications.trifa.HelperGeneric.bytebuffer_to_hexstring
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_messagev2_get_message_alter_id
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_messagev2_get_message_text
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_messagev2_get_ts_ms
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_messagev2_get_ts_sec
import com.zoffcc.applications.trifa.TrifaToxService.Companion.orma
import messagestore
import java.nio.ByteBuffer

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

    private val DIRECTION_RECEIVED = TRIFAGlobals.TRIFA_MSG_DIRECTION.TRIFA_MSG_DIRECTION_RECVD.value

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
        orma!!.updateMessage().idEq(message.id).text(newest_edit.text).execute()
        messagestore.send(MessageAction.EditMessageText(toxpk = friend_pubkey,
            messageId = message.id, text = newest_edit.text))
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
