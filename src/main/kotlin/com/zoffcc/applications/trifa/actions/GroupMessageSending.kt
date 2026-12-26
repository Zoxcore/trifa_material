@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.IgnoredErrors
import com.zoffcc.applications.trifa.HelperGroup
import com.zoffcc.applications.trifa.MainActivity
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_self_get_public_key
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_send_message
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_send_private_message_by_peerpubkey
import com.zoffcc.applications.trifa.TRIFAGlobals
import com.zoffcc.applications.trifa.ToxVars

/*
 * Sending text into a group. This is the ONLY place that sends group text.
 *
 * group input field -> send_group_chat_text() -+-> send_private_group_message()  (group is locked to a peer)
 *                                              +-> send_public_group_message()   (everybody in the group)
 *
 * Both ways end in send_group_text(): Tox sends the text, then it is saved
 * in the database and added to the message list (groupmessagestore).
 *
 * SECURITY: a locked group (see GroupPrivateLock) must never send to
 *           everybody. That rule is in send_group_chat_text() and nowhere else.
 */

const val GROUP_MESSAGE_SEND_FAILED_TEXT = "Sending Group Message failed"
// the value that is saved when our own role in the group is not known
const val GROUP_PEER_ROLE_UNKNOWN = -1
// values of the "is private message" column
const val GROUP_MESSAGE_IS_PUBLIC = 0
const val GROUP_MESSAGE_IS_PRIVATE = 1
// the Tox message type of a private group message (0 means a normal text message)
const val TOX_PRIVATE_GROUP_MESSAGE_TYPE_NORMAL = 0

/**
 * Sends what the user typed into the group input field.
 *
 * If the group is locked to one peer, the text goes ONLY to that peer.
 * Otherwise it goes to the whole group.
 *
 * Returns true if the text was sent. This function never throws.
 */
fun send_group_chat_text(groupId: String?, text: String): Boolean
{
    if (groupId == null)
    {
        return false
    }

    val locked_pubkey = GroupPrivateLock.get_locked_peer(groupId)
    if (locked_pubkey != null)
    {
        // HINT: the group is locked to one peer. This message must never go to the whole group
        return send_private_group_message(groupId, locked_pubkey, text)
    }

    return send_public_group_message(groupId, text)
}

/**
 * Send a text message to everybody in a group.
 *
 * Returns true if the message was sent. If sending fails, a toast is shown
 * and false is returned. This function never throws.
 */
fun send_public_group_message(groupId: String, text: String): Boolean
{
    return send_group_text(groupId = groupId, private_to_pubkey = null, text = text)
}

/**
 * Send a private text message to one peer of a group. The message is also
 * saved in the database and added to the message list of the group.
 *
 * Returns true if the message was sent. If sending fails, a toast is shown
 * and false is returned. This function never throws.
 */
fun send_private_group_message(groupId: String, peer_pubkey: String, text: String): Boolean
{
    if (text.isBlank())
    {
        return false
    }
    return send_group_text(groupId = groupId, private_to_pubkey = peer_pubkey, text = text)
}

/**
 * Sends the text with Tox, saves it and shows it in the message list.
 * [private_to_pubkey] is the public key of the only receiver, or null to
 * send to everybody in the group.
 */
private fun send_group_text(groupId: String, private_to_pubkey: String?, text: String): Boolean
{
    if (!message_length_ok(text, ToxVars.TOX_MAX_MESSAGE_LENGTH))
    {
        return false
    }
    try
    {
        val timestamp = System.currentTimeMillis()
        val groupnum: Long = HelperGroup.tox_group_by_groupid__wrapper(groupId)
        val my_group_peerpk = tox_group_self_get_public_key(groupnum)

        // ---------- 1. send with Tox ----------
        val message_id: Long
        var is_private = GROUP_MESSAGE_IS_PUBLIC
        var private_to_pubkey_upper: String? = null
        if (private_to_pubkey != null)
        {
            is_private = GROUP_MESSAGE_IS_PRIVATE
            private_to_pubkey_upper = private_to_pubkey.uppercase()
            message_id = tox_group_send_private_message_by_peerpubkey(groupnum, private_to_pubkey, TOX_PRIVATE_GROUP_MESSAGE_TYPE_NORMAL, text)
        }
        else
        {
            message_id = tox_group_send_message(groupnum, ToxVars.TOX_MESSAGE_TYPE.TOX_MESSAGE_TYPE_NORMAL.value, text)
        }
        if (message_id < 0)
        {
            SnackBarToast(GROUP_MESSAGE_SEND_FAILED_TEXT)
            return false
        }

        var peer_role = GROUP_PEER_ROLE_UNKNOWN
        try
        {
            val self_peer_role = MainActivity.tox_group_self_get_role(groupnum)
            if (self_peer_role >= 0)
            {
                peer_role = self_peer_role
            }
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("GroupMessageSending.kt:send_group_text", e)
        }

        // ---------- 2. save in the database ----------
        val message_id_tox = HelperGroup.fourbytes_of_long_to_hex(message_id)
        val db_msgid = MainActivity.sent_groupmessage_to_db(
            groupid = groupId,
            message_timestamp = timestamp,
            group_message = text,
            message_id = message_id,
            peer_role = peer_role,
            was_synced = false,
            is_private_message = is_private,
            sent_privately_to_tox_group_peer_pubkey = private_to_pubkey_upper
        )

        // ---------- 3. show in the message list ----------
        groupmessagestore.send(
            GroupMessageAction.SendGroupMessage(
                UIGroupMessage(
                    was_synced = false,
                    is_private_msg = is_private,
                    sentTimeMs = timestamp,
                    rcvdTimeMs = timestamp,
                    syncdTimeMs = timestamp,
                    peer_role = peer_role,
                    msg_id_hash = "",
                    message_id_tox = message_id_tox,
                    msgDatabaseId = db_msgid,
                    user = myUser,
                    timeMs = timestamp,
                    text = text,
                    toxpk = my_group_peerpk,
                    groupId = groupId.lowercase(),
                    trifaMsgType = TRIFAGlobals.TRIFA_MSG_TYPE.TRIFA_MSG_TYPE_TEXT.value,
                    filename_fullpath = null,
                    sent_privately_to_tox_group_peer_pubkey = private_to_pubkey_upper
                )
            )
        )
        return true
    }
    catch (_: Exception)
    {
        SnackBarToast(GROUP_MESSAGE_SEND_FAILED_TEXT)
        return false
    }
}
