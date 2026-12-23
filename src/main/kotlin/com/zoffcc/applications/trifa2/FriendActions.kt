@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.HelperFriend
import com.zoffcc.applications.trifa.HelperGeneric
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_add
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_by_public_key
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_get_name
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_get_public_key
import com.zoffcc.applications.trifa.TRIFAGlobals.UINT32_MAX_JAVA
import org.briarproject.briar.desktop.contact.ContactItem

/*
 * What the user can do with friends, apart from sending messages.
 *
 * UI -> FriendActions -> Tox core (MainActivity.tox_friend_...) and HelperFriend
 *
 * Deleting a friend is in HelperGeneric.delete_friend_wrapper().
 * The functions never throw.
 */
object FriendActions
{
    /**
     * Sends a friend request to a Tox ID. [message] is the greeting the
     * other side sees. The new friend is saved and added to the friend
     * list under "[list_name_prefix] #number" until its real name arrives.
     *
     * Returns true if the request was sent.
     */
    fun add_friend(toxid: String, message: String, list_name_prefix: String): Boolean
    {
        try
        {
            val friendnum: Long = tox_friend_add(toxid, message)
            if ((friendnum < 0) || (friendnum == UINT32_MAX_JAVA))
            {
                return false
            }
            HelperGeneric.update_savedata_file_wrapper()
            try
            {
                val friend_pubkey = tox_friend_get_public_key(friendnum)
                try
                {
                    HelperFriend.add_friend_real(friend_pubkey)
                }
                catch (_: Exception)
                {
                }
                contactstore.add(item = ContactItem(name = list_name_prefix + " #" + friendnum,
                    isConnected = 0,
                    pubkey = friend_pubkey!!,
                    push_url = "",
                    is_relay = false))
            }
            catch (_: Exception)
            {
            }
            return true
        }
        catch (_: Exception)
        {
            return false
        }
    }

    /**
     * The name the friend chose for itself (not the alias), or null if it is not known.
     */
    fun friend_name(friend_pubkey: String?): String?
    {
        try
        {
            return tox_friend_get_name(tox_friend_by_public_key(friend_pubkey))
        }
        catch (_: Exception)
        {
            return null
        }
    }
}
