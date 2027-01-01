@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.IgnoredErrors
import com.zoffcc.applications.sorm.GroupDB
import com.zoffcc.applications.trifa.HelperGeneric
import com.zoffcc.applications.trifa.Log
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import com.zoffcc.applications.trifa.MainActivity
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_founder_set_voice_state
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_get_chat_id
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_get_voice_state
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_join
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_new
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_offline_peer_count
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_reconnect
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_self_get_peer_id
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_self_set_name
import com.zoffcc.applications.trifa.RandomNameGenerator
import com.zoffcc.applications.trifa.TRIFAGlobals
import com.zoffcc.applications.trifa.TRIFAGlobals.UINT32_MAX_JAVA
import com.zoffcc.applications.trifa.ToxVars
import com.zoffcc.applications.trifa.ToxVars.TOX_GROUP_CHAT_ID_SIZE
import com.zoffcc.applications.trifa.TrifaToxService.Companion.orma
import com.zoffcc.applications.trifa.lists.GroupItem
import com.zoffcc.applications.trifa.lists.GroupPeerItem
import java.nio.ByteBuffer
import java.util.Random
import com.zoffcc.applications.trifa.HelperGeneric.force_update_group_peerlist_ui
import com.zoffcc.applications.trifa.HelperGeneric.update_savedata_file_wrapper
import com.zoffcc.applications.trifa.HelperGroup
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_by_public_key
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_invite_friend
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_mod_kick_peer
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_mod_set_role
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_peer_by_public_key
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

/*
 * What the user can do to a group or to the peers in it, apart from
 * sending text (that is in GroupMessageSending.kt).
 *
 * peer list menu / dialogs -> GroupActions -> Tox core (MainActivity.tox_group_...)
 *
 * The UI gives the group id and public keys. Tox works with numbers, so
 * every function here first looks up the group number and peer number.
 *
 * All functions block until Tox has answered, so call them from a
 * background thread or coroutine. They never throw. They return false
 * if something went wrong.
 */
private const val TAG = "trifa.GroupActions"
// HINT: what Tox gives back when kick, set role or invite worked. Errors are 0 or less
private const val TOX_GROUP_ACTION_OK = 1

object GroupActions
{
    /**
     * Removes a peer from the group. We must be moderator or founder.
     */
    fun kick_peer(groupId: String, peer_pubkey: String): Boolean
    {
        try
        {
            val group_num = HelperGroup.tox_group_by_groupid__wrapper(groupId)
            val peernum = tox_group_peer_by_public_key(group_num, peer_pubkey)
            val result = tox_group_mod_kick_peer(group_num, peernum)
            force_update_group_peerlist_ui(groupId)
            if (result == TOX_GROUP_ACTION_OK)
            {
                // HINT: Tox sends no "peer exit" event for a peer that we have kicked, and it
                //       still has the peer for a moment. So take him out of the list here
                grouppeerstore.remove(GroupPeerItem(groupID = groupId, name = "", connectionStatus = 0, pubkey = peer_pubkey, peerRole = 2))
            }
            return result == TOX_GROUP_ACTION_OK
        }
        catch (_: Exception)
        {
            return false
        }
    }

    /**
     * Gives a peer a new role. [role] is a value of ToxVars.Tox_Group_Role.
     * We must be moderator or founder.
     */
    fun set_peer_role(groupId: String, peer_pubkey: String, role: Int): Boolean
    {
        try
        {
            val group_num = HelperGroup.tox_group_by_groupid__wrapper(groupId)
            val peernum = tox_group_peer_by_public_key(group_num, peer_pubkey)
            val result = tox_group_mod_set_role(group_num, peernum, role)
            force_update_group_peerlist_ui(groupId)
            return result == TOX_GROUP_ACTION_OK
        }
        catch (_: Exception)
        {
            return false
        }
    }

    /**
     * Invites a friend into a group, then saves the Tox data file.
     */
    fun invite_friend(groupId: String, friend_pubkey: String): Boolean
    {
        try
        {
            val group_num = HelperGroup.tox_group_by_groupid__wrapper(groupId)
            val friend_num = tox_friend_by_public_key(friend_pubkey)
            val result = tox_group_invite_friend(group_num, friend_num)
            update_savedata_file_wrapper()
            return result == TOX_GROUP_ACTION_OK
        }
        catch (_: Exception)
        {
            return false
        }
    }

    /**
     * Joins the group with this id (hex text). We get a random name in
     * the group. The group is saved in the database and added to the
     * group list under [group_name].
     */
    fun join_group(group_id_hex: String, group_name: String): Boolean
    {
        try
        {
            val join_chat_id_buffer: ByteBuffer = ByteBuffer.allocateDirect(TOX_GROUP_CHAT_ID_SIZE)
            val data_join: ByteArray = HelperGroup.hex_to_bytes(group_id_hex.uppercase())
            join_chat_id_buffer.put(data_join)
            join_chat_id_buffer.rewind()
            val new_group_num = tox_group_join(join_chat_id_buffer, TOX_GROUP_CHAT_ID_SIZE.toLong(),
                RandomNameGenerator.getFullName(Random()), null)

            update_savedata_file_wrapper()

            if ((new_group_num < 0) || (new_group_num >= UINT32_MAX_JAVA))
            {
                return false
            }

            try
            {
                val new_privacy_state = MainActivity.tox_group_get_privacy_state(new_group_num)
                val group_num_peers = MainActivity.tox_group_peer_count(new_group_num)

                try
                {
                    val group_new = GroupDB()
                    group_new.group_identifier = group_id_hex.lowercase()
                    group_new.privacy_state = new_privacy_state
                    group_new.name = group_name
                    group_new.notification_silent = false
                    orma!!.insertIntoGroupDB(group_new)
                }
                catch (e: Exception)
                {
                    IgnoredErrors.log("GroupActions.kt:join_group", e)
                }

                groupstore.add(item = GroupItem(numPeers = group_num_peers.toInt(),
                    name = group_name, isConnected = 0,
                    groupId = group_id_hex.lowercase(),
                    privacyState = new_privacy_state))
            }
            catch (e: Exception)
            {
                IgnoredErrors.log("GroupActions.kt:join_group#2", e)
            }
            return true
        }
        catch (_: Exception)
        {
            return false
        }
    }

    /**
     * Makes a new public group with this name and adds it to the group
     * list. We get a random name in the group.
     */
    fun create_public_group(group_name: String): Boolean
    {
        try
        {
            val my_peername = RandomNameGenerator.getFullName(Random())
            val new_group_num = tox_group_new(
                ToxVars.TOX_GROUP_PRIVACY_STATE.TOX_GROUP_PRIVACY_STATE_PUBLIC.value,
                group_name,
                my_peername)

            update_savedata_file_wrapper()

            if ((new_group_num < 0) || (new_group_num >= UINT32_MAX_JAVA))
            {
                return false
            }

            var group_identifier = ""
            val groupid_buf: ByteBuffer = ByteBuffer.allocateDirect(TRIFAGlobals.GROUP_ID_LENGTH * 2)
            if (tox_group_get_chat_id(new_group_num, groupid_buf) == 0)
            {
                val groupid_buffer = ByteArray(TRIFAGlobals.GROUP_ID_LENGTH)
                groupid_buf.clear()
                groupid_buf.get(groupid_buffer, 0, TRIFAGlobals.GROUP_ID_LENGTH)
                group_identifier = HelperGeneric.bytesToHex(groupid_buffer, 0, TRIFAGlobals.GROUP_ID_LENGTH).lowercase()
            }

            try
            {
                tox_group_self_set_name(new_group_num, my_peername)
                update_savedata_file_wrapper()
            }
            catch (e: Exception)
            {
                IgnoredErrors.log("GroupActions.kt:create_public_group", e)
            }

            try
            {
                val new_privacy_state = MainActivity.tox_group_get_privacy_state(new_group_num)
                val group_num_peers = MainActivity.tox_group_peer_count(new_group_num)
                groupstore.add(item = GroupItem(numPeers = group_num_peers.toInt(),
                    name = group_name, isConnected = 0,
                    groupId = group_identifier.lowercase(),
                    privacyState = new_privacy_state))
            }
            catch (e: Exception)
            {
                IgnoredErrors.log("GroupActions.kt:create_public_group#2", e)
            }
            return true
        }
        catch (_: Exception)
        {
            return false
        }
    }

    /**
     * Tells Tox to connect to the group again.
     */
    fun reconnect(groupId: String): Boolean
    {
        try
        {
            val group_num = HelperGroup.tox_group_by_groupid__wrapper(groupId)
            tox_group_reconnect(group_num)
            return true
        }
        catch (_: Exception)
        {
            return false
        }
    }

    /**
     * How many peers of the group are known but offline. This only reads a number and does not block.
     */
    fun offline_peer_count(groupId: String): Long
    {
        val group_num = HelperGroup.tox_group_by_groupid__wrapper(groupId)
        return tox_group_offline_peer_count(group_num)
    }

    /**
     * Our own name in this group, or "" if it can not be read.
     */
    fun own_name(groupId: String?): String
    {
        try
        {
            val group_num = HelperGroup.tox_group_by_groupid__wrapper(groupId)
            val self_peernum = tox_group_self_get_peer_id(group_num)
            return MainActivity.tox_group_peer_get_name(group_num, self_peernum)!!
        }
        catch (e: Exception)
        {
            e.printStackTrace()
            return ""
        }
    }

    /**
     * Changes our own name in this group and saves the Tox data file.
     */
    fun set_own_name(groupId: String?, new_name: String): Boolean
    {
        try
        {
            val group_num = HelperGroup.tox_group_by_groupid__wrapper(groupId)
            if (group_num == -1L)
            {
                return false
            }
            if (tox_group_self_set_name(group_num, new_name) != 1)
            {
                return false
            }
            HelperGeneric.update_savedata_file_wrapper()
            return true
        }
        catch (_: Exception)
        {
            return false
        }
    }

    /**
     * Who may talk in the group, as a value of ToxVars.Tox_Group_Voice_State.
     * Returns null if it can not be read.
     */
    fun voice_state(groupId: String?): Int?
    {
        try
        {
            val group_num = HelperGroup.tox_group_by_groupid__wrapper(groupId!!.lowercase())
            val state = tox_group_get_voice_state(group_num)
            if ((state >= ToxVars.Tox_Group_Voice_State.TOX_GROUP_VOICE_STATE_ALL.value)
                && (state <= ToxVars.Tox_Group_Voice_State.TOX_GROUP_VOICE_STATE_FOUNDER.value))
            {
                return state
            }
            return null
        }
        catch (_: Exception)
        {
            return null
        }
    }

    /**
     * Sets who may talk in the group. Only the founder can do this.
     */
    fun set_voice_state(groupId: String, new_state: Int): Boolean
    {
        try
        {
            val group_num = HelperGroup.tox_group_by_groupid__wrapper(groupId.lowercase())
            tox_group_founder_set_voice_state(group_num, new_state)
            update_savedata_file_wrapper()
            return true
        }
        catch (_: Exception)
        {
            return false
        }
    }

    /**
     * Leaves a group and deletes it with all its messages. The entry leaves
     * the group list at once, the rest runs in the background.
     */
    @OptIn(DelicateCoroutinesApi::class)
    fun delete_group(group_id: String)
    {
        groupstore.remove(item = GroupItem(privacyState = 0, name = "", isConnected = 0, groupId = group_id, numPeers = 0))
        GlobalScope.launch(Dispatchers.IO) {
            try
            {
                HelperGeneric.delete_group_wrapper(group_id)
            }
            catch (e: Exception)
            {
                Log.i(TAG, "delete_group:EE:" + e.message)
            }
        }
    }

    /**
     * Like [kick_peer], but does not block the caller. A toast tells if it failed.
     */
    @OptIn(DelicateCoroutinesApi::class)
    fun kick_peer_in_background(group_id: String, peer_pubkey: String)
    {
        GlobalScope.launch(Dispatchers.IO) {
            try
            {
                if (!kick_peer(group_id, peer_pubkey))
                {
                    SnackBarToast(i18n("ui.peer.kick_failed"))
                }
            }
            catch (e: Exception)
            {
                Log.i(TAG, "kick_peer_in_background:EE:" + e.message)
            }
        }
    }

    /**
     * Like [set_peer_role], but does not block the caller. A toast tells if it failed.
     */
    @OptIn(DelicateCoroutinesApi::class)
    fun set_peer_role_in_background(group_id: String, peer_pubkey: String, role: Int)
    {
        GlobalScope.launch(Dispatchers.IO) {
            try
            {
                if (!set_peer_role(group_id, peer_pubkey, role))
                {
                    SnackBarToast(i18n("ui.peer.role_failed"))
                }
            }
            catch (e: Exception)
            {
                Log.i(TAG, "set_peer_role_in_background:EE:" + e.message)
            }
        }
    }
}
