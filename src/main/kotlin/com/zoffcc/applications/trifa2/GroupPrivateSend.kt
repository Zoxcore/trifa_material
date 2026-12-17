@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.HelperGroup
import com.zoffcc.applications.trifa.MainActivity
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_self_get_public_key
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_send_private_message_by_peerpubkey
import com.zoffcc.applications.trifa.TRIFAGlobals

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
    try
    {
        val timestamp = System.currentTimeMillis()
        val groupnum: Long = HelperGroup.tox_group_by_groupid__wrapper(groupId)
        val my_group_peerpk = tox_group_self_get_public_key(groupnum)

        val res = tox_group_send_private_message_by_peerpubkey(groupnum, peer_pubkey, 0, text)
        if (res < 0)
        {
            SnackBarToast("Sending Group Message failed")
            return false
        }

        var peer_role = -1
        try
        {
            val self_peer_role = MainActivity.tox_group_self_get_role(groupnum)
            if (self_peer_role >= 0)
            {
                peer_role = self_peer_role
            }
        }
        catch (_: Exception)
        {
        }

        val message_id_tox = HelperGroup.fourbytes_of_long_to_hex(res)
        val db_msgid = MainActivity.sent_groupmessage_to_db(
            groupid = groupId,
            message_timestamp = timestamp,
            group_message = text,
            message_id = res,
            peer_role = peer_role,
            was_synced = false,
            is_private_message = 1,
            sent_privately_to_tox_group_peer_pubkey = peer_pubkey.uppercase()
        )
        groupmessagestore.send(
            GroupMessageAction.SendGroupMessage(
                UIGroupMessage(
                    was_synced = false,
                    is_private_msg = 1,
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
                    sent_privately_to_tox_group_peer_pubkey = peer_pubkey.uppercase()
                )
            )
        )
        return true
    }
    catch (_: Exception)
    {
        SnackBarToast("Sending Group Message failed")
        return false
    }
}
