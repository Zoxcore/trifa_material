@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.HelperGeneric.force_update_group_peerlist_ui
import com.zoffcc.applications.trifa.HelperGeneric.update_savedata_file_wrapper
import com.zoffcc.applications.trifa.HelperGroup
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_by_public_key
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_invite_friend
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_mod_kick_peer
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_mod_set_role
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_peer_by_public_key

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
            tox_group_mod_kick_peer(group_num, peernum)
            force_update_group_peerlist_ui(groupId)
            return true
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
            tox_group_mod_set_role(group_num, peernum, role)
            force_update_group_peerlist_ui(groupId)
            return true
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
            tox_group_invite_friend(group_num, friend_num)
            update_savedata_file_wrapper()
            return true
        }
        catch (_: Exception)
        {
            return false
        }
    }
}
