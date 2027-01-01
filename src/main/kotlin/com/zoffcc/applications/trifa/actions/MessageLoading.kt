@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.HelperMessageEdit
import com.zoffcc.applications.trifa.HelperMessageReaction
import com.zoffcc.applications.trifa.IgnoredErrors
import com.zoffcc.applications.sorm.GroupMessage
import com.zoffcc.applications.sorm.Message
import com.zoffcc.applications.trifa.FriendAlias
import com.zoffcc.applications.trifa.HelperGeneric.PeerPubkeyShort
import com.zoffcc.applications.trifa.HelperGroup
import com.zoffcc.applications.trifa.HelperGroup.group_get_last_know_peername
import com.zoffcc.applications.trifa.HelperGroup.update_group_peername_in_all_missing_messages
import com.zoffcc.applications.trifa.Log
import com.zoffcc.applications.trifa.MainActivity
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_by_public_key
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_get_name
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_peer_get_name
import com.zoffcc.applications.trifa.SqliteEscapeLikeString
import com.zoffcc.applications.trifa.TAG
import com.zoffcc.applications.trifa.TRIFAGlobals
import com.zoffcc.applications.trifa.TrifaToxService.Companion.orma
import java.util.*

/*
 * Loads saved messages from the database into the message lists of the UI.
 *
 * database -> load_messages_for_friend() -> messagestore      -> Messages()
 * database -> load_groupmessages()       -> groupmessagestore -> GroupMessages()
 *
 * Called when a friend or a group is selected. New messages do not come this way,
 * they are added to the stores by MainActivity when Tox receives them.
 */

private const val TAG = "trifa.MessageLoading"

/**
 * How many of [message_count] messages are too old to be shown at first.
 * The button "load older messages" shows this number.
 */
private fun count_older_messages(message_count: Int, full_history: Boolean, max_messages_to_show: Int): Int
{
    if (full_history || (message_count <= max_messages_to_show))
    {
        return 0
    }
    return message_count - max_messages_to_show
}

fun load_messages_for_friend(selectedContactPubkey: String?, full_history: Boolean = false)
{
    if (selectedContactPubkey != null)
    {
        try
        {
            val toxpk = selectedContactPubkey.uppercase()
            try {
                orma!!.updateMessage().tox_friendpubkeyEq(toxpk).is_new(false).execute()
            } catch(e: Exception) {
                IgnoredErrors.log("MessageLoading.kt:load_messages_for_friend", e)
            }
            val uimessages = ArrayList<UIMessage>()
            var messages: MutableList<Message>? = null
            val filter_active = contactstore.state.messageFilterActive
            val filter_value_raw = contactstore.state.messageFilterString
            val filter_value = SqliteEscapeLikeString(filter_value_raw)
            if ((filter_active) &&
                (!filter_value_raw.isNullOrEmpty()) &&
                (filter_value_raw.isNotBlank()) &&
                (filter_value_raw.length > 0))
            {
                messages = orma!!.
                selectFromMessage().
                tox_friendpubkeyEq(toxpk).
                textLike("%" + filter_value + "%").
                orderBySent_timestampAsc().toList()
            }
            else
            {
                messages = orma!!.
                selectFromMessage().
                tox_friendpubkeyEq(toxpk).
                orderBySent_timestampAsc().toList()
            }
            val older_messages_count = count_older_messages(messages.size, full_history, MAX_ONE_ON_ONE_MESSAGES_TO_SHOW)
            val edited_messages = HelperMessageEdit.find_edited_messages(toxpk)
            val reactions = HelperMessageReaction.find_reactions_of_friend(toxpk)
            messages
                .drop(older_messages_count)
                .forEach() {
                when (it.direction)
                {
                    TRIFAGlobals.TRIFA_MSG_DIRECTION.TRIFA_MSG_DIRECTION_RECVD.value ->
                    {
                        val friendnum = tox_friend_by_public_key(it.tox_friendpubkey.uppercase())
                        val fname = tox_friend_get_name(friendnum)
                        val friend_user = User(FriendAlias.display_name(it.tox_friendpubkey, fname), picture = "friend_avatar.png", toxpk = selectedContactPubkey)
                        uimessages.add(UIMessage(direction = TRIFAGlobals.TRIFA_MSG_DIRECTION.TRIFA_MSG_DIRECTION_RECVD.value,
                            user = friend_user, timeMs = it.rcvd_timestamp,
                            read = it.read,
                            sent_push = it.sent_push,
                            msg_id_hash = it.msg_id_hash,
                            msg_idv3_hash = it.msg_idv3_hash,
                            msg_version = it.msg_version,
                            recvTimeMs = it.rcvd_timestamp,
                            sentTimeMs = it.sent_timestamp,
                            text = it.text, toxpk = it.tox_friendpubkey.uppercase(),
                            trifaMsgType = it.TRIFA_MESSAGE_TYPE, msgDatabaseId = it.id,
                            filename_fullpath = it.filename_fullpath, file_state = it.state,
                            is_edited = edited_messages.is_edited(it),
                            reactions = reactions[it.msg_id_hash] ?: NO_REACTIONS))
                    }
                    TRIFAGlobals.TRIFA_MSG_DIRECTION.TRIFA_MSG_DIRECTION_SENT.value ->
                    {
                        uimessages.add(UIMessage(direction = TRIFAGlobals.TRIFA_MSG_DIRECTION.TRIFA_MSG_DIRECTION_SENT.value,
                            user = myUser, timeMs = it.sent_timestamp,
                            recvTimeMs = it.rcvd_timestamp,
                            sentTimeMs = it.sent_timestamp,
                            read = it.read,
                            sent_push = it.sent_push,
                            msg_id_hash = it.msg_id_hash,
                            msg_idv3_hash = it.msg_idv3_hash,
                            msg_version = it.msg_version,
                            text = it.text, toxpk = it.tox_friendpubkey.uppercase(),
                            trifaMsgType = it.TRIFA_MESSAGE_TYPE, msgDatabaseId = it.id,
                            filename_fullpath = it.filename_fullpath, file_state = it.state,
                            is_edited = edited_messages.is_edited(it),
                            reactions = reactions[it.msg_id_hash] ?: NO_REACTIONS))
                    }
                    else ->
                    {
                    }
                }
            }
            messagestore.send(MessageAction.ReceiveMessagesBulkWithClear(uimessages, toxpk, older_messages_count))
        } catch (e: Exception)
        {
            e.printStackTrace()
        }
    }
}

fun load_groupmessages(selectedGroupId: String?, full_history: Boolean = false)
{
    if (selectedGroupId != null)
    {
        try
        {
            val groupid = selectedGroupId.lowercase()
            try {
                orma!!.updateGroupMessage().group_identifierEq(selectedGroupId)
                    .is_new(false).execute()
            } catch(e: Exception) {
                IgnoredErrors.log("MessageLoading.kt:load_groupmessages", e)
            }
            val uigroupmessages = ArrayList<UIGroupMessage>()
            var messages: MutableList<GroupMessage>? = null
            val filter_active = groupstore.state.groupmessageFilterActive
            val filter_value_raw = groupstore.state.groupmessageFilterString
            val filter_value = SqliteEscapeLikeString(filter_value_raw)
            if ((filter_active) &&
                (!filter_value_raw.isNullOrEmpty()) &&
                (filter_value_raw.isNotBlank()) &&
                (filter_value_raw.length > 0))
            {
                messages = orma!!
                    .selectFromGroupMessage()
                    .group_identifierEq(selectedGroupId)
                    .textLike("%" + filter_value + "%")
                    .orderBySent_timestampAsc()
                    .toList()
            }
            else
            {
                messages = orma!!
                    .selectFromGroupMessage()
                    .group_identifierEq(selectedGroupId)
                    .orderBySent_timestampAsc()
                    .toList()
                    //***********// .toList(arrayOf<String>("id","tox_group_peername","tox_group_peer_pubkey","direction","TOX_MESSAGE_TYPE","group_identifier","TRIFA_MESSAGE_TYPE"))
            }
            val older_messages_count = count_older_messages(messages.size, full_history, MAX_GROUP_MESSAGES_TO_SHOW)
            messages
                .drop(older_messages_count)
                .forEach() { // 0 -> msg received, 1 -> msg sent
                when (it.direction)
                {
                    TRIFAGlobals.TRIFA_MSG_DIRECTION.TRIFA_MSG_DIRECTION_RECVD.value ->
                    {
                        if (it.tox_group_peername.isNullOrEmpty())
                        {
                            // we do not have a peername for this message, try to fix now
                            try
                            {
                                val group_num = HelperGroup.tox_group_by_groupid__wrapper(selectedGroupId)
                                val peernum = MainActivity.tox_group_peer_by_public_key(group_num, it.tox_group_peer_pubkey)
                                val peername_try = tox_group_peer_get_name(group_num, peernum)
                                // HINT: write found peername back to message in DB
                                if (!peername_try.isNullOrEmpty()) {
                                    it.tox_group_peername = peername_try
                                    Log.i(TAG, "load_groupmessages:fill in name=" + it.tox_group_peername)
                                    orma!!.updateGroupMessage().group_identifierEq(selectedGroupId)
                                        .tox_group_peer_pubkeyEq(it.tox_group_peer_pubkey)
                                        .idEq(it.id)
                                        .tox_group_peername(it.tox_group_peername)
                                        .execute()
                                }
                            }
                            catch (e: Exception)
                            {
                                IgnoredErrors.log("MessageLoading.kt:load_groupmessages#2", e)
                            }
                        }

                        if (it.tox_group_peername.isNullOrEmpty())
                        {
                            // we still do not have a peername for this message, try to get it from previous messages in this group
                            val last_know_peername = group_get_last_know_peername(it.group_identifier, it.tox_group_peer_pubkey)
                            if (!last_know_peername.isNullOrEmpty())
                            {
                                it.tox_group_peername = last_know_peername
                                update_group_peername_in_all_missing_messages(it.group_identifier, it.tox_group_peer_pubkey, it.tox_group_peername)
                            }
                        }

                        val friend_user = User(it.tox_group_peername + " / " + PeerPubkeyShort(it.tox_group_peer_pubkey), picture = "friend_avatar.png", toxpk = it.tox_group_peer_pubkey.uppercase())
                        when (it.TRIFA_MESSAGE_TYPE)
                        {
                            TRIFAGlobals.TRIFA_MSG_TYPE.TRIFA_MSG_TYPE_TEXT.value ->
                                uigroupmessages.add(UIGroupMessage(was_synced = it.was_synced,
                                    is_private_msg = it.private_message,
                                    sentTimeMs = it.sent_timestamp,
                                    rcvdTimeMs = it.rcvd_timestamp,
                                    syncdTimeMs = it.rcvd_timestamp,
                                    peer_role = it.tox_group_peer_role,
                                    msg_id_hash = it.msg_id_hash, message_id_tox = it.message_id_tox,
                                    msgDatabaseId = it.id, user = friend_user, timeMs = it.sent_timestamp,
                                    text = it.text ?: "",
                                    toxpk = it.tox_group_peer_pubkey.uppercase(), groupId = it.group_identifier.lowercase(), trifaMsgType = it.TRIFA_MESSAGE_TYPE, filename_fullpath = it.filename_fullpath,
                                    sent_privately_to_tox_group_peer_pubkey = it.sent_privately_to_tox_group_peer_pubkey))
                            TRIFAGlobals.TRIFA_MSG_TYPE.TRIFA_MSG_FILE.value ->
                                uigroupmessages.add(UIGroupMessage(was_synced = it.was_synced,
                                    is_private_msg = it.private_message,
                                    sentTimeMs = it.sent_timestamp,
                                    rcvdTimeMs = it.rcvd_timestamp,
                                    syncdTimeMs = it.rcvd_timestamp,
                                    peer_role = it.tox_group_peer_role,
                                    msg_id_hash = it.msg_id_hash, message_id_tox = it.message_id_tox,
                                    msgDatabaseId = it.id, user = friend_user, timeMs = it.sent_timestamp,
                                    text = it.text ?: "",
                                    toxpk = it.tox_group_peer_pubkey.uppercase(), groupId = it.group_identifier.lowercase(), trifaMsgType = it.TRIFA_MESSAGE_TYPE, filename_fullpath = it.filename_fullpath,
                                    sent_privately_to_tox_group_peer_pubkey = it.sent_privately_to_tox_group_peer_pubkey))

                        }
                    }
                    TRIFAGlobals.TRIFA_MSG_DIRECTION.TRIFA_MSG_DIRECTION_SENT.value ->
                    {
                        when (it.TRIFA_MESSAGE_TYPE)
                        {
                            TRIFAGlobals.TRIFA_MSG_TYPE.TRIFA_MSG_TYPE_TEXT.value ->
                                uigroupmessages.add(UIGroupMessage(was_synced = it.was_synced,
                                    is_private_msg = it.private_message,
                                    sentTimeMs = it.sent_timestamp,
                                    rcvdTimeMs = it.rcvd_timestamp,
                                    syncdTimeMs = it.rcvd_timestamp,
                                    peer_role = it.tox_group_peer_role,
                                    msg_id_hash = it.msg_id_hash, message_id_tox = it.message_id_tox,
                                    msgDatabaseId = it.id, user = myUser, timeMs = it.sent_timestamp,
                                    text = it.text ?: "",
                                    toxpk = it.tox_group_peer_pubkey.uppercase(), groupId = it.group_identifier.lowercase(), trifaMsgType = it.TRIFA_MESSAGE_TYPE, filename_fullpath = it.filename_fullpath,
                                    sent_privately_to_tox_group_peer_pubkey = it.sent_privately_to_tox_group_peer_pubkey))
                            TRIFAGlobals.TRIFA_MSG_TYPE.TRIFA_MSG_FILE.value ->
                                uigroupmessages.add(UIGroupMessage(was_synced = it.was_synced,
                                    is_private_msg = it.private_message,
                                    sentTimeMs = it.sent_timestamp,
                                    rcvdTimeMs = it.rcvd_timestamp,
                                    syncdTimeMs = it.rcvd_timestamp,
                                    peer_role = it.tox_group_peer_role,
                                    msg_id_hash = it.msg_id_hash, message_id_tox = it.message_id_tox,
                                    msgDatabaseId = it.id, user = myUser, timeMs = it.sent_timestamp,
                                    text = it.text ?: "",
                                    toxpk = it.tox_group_peer_pubkey.uppercase(), groupId = it.group_identifier.lowercase(), trifaMsgType = it.TRIFA_MESSAGE_TYPE, filename_fullpath = it.filename_fullpath,
                                    sent_privately_to_tox_group_peer_pubkey = it.sent_privately_to_tox_group_peer_pubkey))
                        }
                    }
                    else ->
                    {
                    }
                }
            }
            groupmessagestore.send(GroupMessageAction.ReceiveMessagesBulkWithClear(uigroupmessages, groupid, older_messages_count))
        } catch (e: Exception)
        {
            IgnoredErrors.log("MessageLoading.kt:load_groupmessages#3", e)
        }
    }
}
