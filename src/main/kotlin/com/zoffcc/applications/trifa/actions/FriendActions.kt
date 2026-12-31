@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.IgnoredErrors
import com.zoffcc.applications.trifa.HelperGeneric.delete_friend_wrapper
import com.zoffcc.applications.trifa.HelperGeneric.delete_only_msgs_and_files_friend_wrapper
import com.zoffcc.applications.trifa.HelperRelay.delete_relay
import com.zoffcc.applications.trifa.HelperRelay.is_any_relay
import com.zoffcc.applications.trifa.HelperRelay.is_own_relay
import com.zoffcc.applications.trifa.HelperRelay.remove_own_relay_in_db
import com.zoffcc.applications.trifa.Log
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import com.zoffcc.applications.trifa.HelperFriend
import com.zoffcc.applications.trifa.HelperGeneric
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_add
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_add_norequest
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_by_public_key
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_delete
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_get_connection_status
import com.zoffcc.applications.trifa.ToxVars
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_get_name
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_get_public_key
import com.zoffcc.applications.trifa.TRIFAGlobals.UINT32_MAX_JAVA
import com.zoffcc.applications.trifa.lists.ContactItem
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

/*
 * What the user can do with friends, apart from sending messages.
 *
 * UI -> FriendActions -> Tox core (MainActivity.tox_friend_...) and HelperFriend
 *
 * The functions never throw.
 */
private const val TAG = "trifa.FriendActions"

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
                catch (e: Exception)
                {
                    IgnoredErrors.log("FriendActions.kt:add_friend", e)
                }
                contactstore.add(item = ContactItem(name = list_name_prefix + " #" + friendnum,
                    isConnected = 0,
                    pubkey = friend_pubkey!!,
                    push_url = "",
                    is_relay = false))
            }
            catch (e: Exception)
            {
                IgnoredErrors.log("FriendActions.kt:add_friend#2", e)
            }
            return true
        }
        catch (_: Exception)
        {
            return false
        }
    }

    /**
     * True if this public key is already in our friend list.
     */
    fun is_friend(friend_pubkey: String): Boolean
    {
        try
        {
            return tox_friend_by_public_key(friend_pubkey) >= 0L
        }
        catch (_: Exception)
        {
            return false
        }
    }

    /**
     * True if a friend told us that this public key is his relay. It could
     * also be a real person, we can not know that.
     */
    fun is_relay_of_a_friend(pubkey: String): Boolean
    {
        return is_any_relay(pubkey) && !is_own_relay(pubkey)
    }

    /**
     * The user adds somebody that we only know as the relay of a friend. From
     * now on it is a normal contact, and not the relay of the friend anymore.
     * No messages are deleted.
     *
     * Returns true if it worked.
     */
    fun add_relay_as_friend(toxid: String, message: String): Boolean
    {
        try
        {
            val pubkey = toxid.take(ToxVars.TOX_PUBLIC_KEY_SIZE * 2)
            val friendnum = tox_friend_by_public_key(pubkey)
            if (tox_friend_get_connection_status(friendnum) == ToxVars.TOX_CONNECTION.TOX_CONNECTION_NONE.value)
            {
                // HINT: Tox added the relay without a friend request, so the other side
                //       may not know us. To send a request it must be added again
                tox_friend_delete(friendnum)
                val new_friendnum = tox_friend_add(toxid, message)
                if ((new_friendnum < 0) || (new_friendnum == UINT32_MAX_JAVA))
                {
                    // HINT: the request could not be sent. Put it back as it was before
                    tox_friend_add_norequest(pubkey)
                    HelperGeneric.update_savedata_file_wrapper()
                    return false
                }
                HelperGeneric.update_savedata_file_wrapper()
            }
            delete_relay(pubkey, false)
            HelperGeneric.show_as_normal_contact(pubkey)
            return true
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("FriendActions.kt:add_relay_as_friend", e)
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

    /**
     * Removes a friend (or a relay) with all its messages and files. The
     * entry leaves the friend list at once, the rest runs in the background.
     */
    @OptIn(DelicateCoroutinesApi::class)
    fun delete_friend_or_relay(pubkey: String)
    {
        contactstore.remove(item = ContactItem(name = "",
            isConnected = 0,
            is_relay = false,
            push_url = "",
            pubkey = pubkey))
        GlobalScope.launch(Dispatchers.IO) {
            try
            {
                if (is_any_relay(pubkey))
                {
                    if (is_own_relay(pubkey))
                    {
                        remove_own_relay_in_db()
                    }
                    else
                    {
                        delete_relay(pubkey, true)
                    }
                }
                else
                {
                    delete_friend_wrapper(pubkey, i18n("ui.toast.friend_removed"))
                }
            }
            catch (e: Exception)
            {
                Log.i(TAG, "delete_friend_or_relay:EE:" + e.message)
            }
        }
    }

    /**
     * Deletes all messages and files of a friend, in the background. The friend stays.
     */
    @OptIn(DelicateCoroutinesApi::class)
    fun delete_all_messages_and_files(pubkey: String)
    {
        GlobalScope.launch(Dispatchers.IO) {
            try
            {
                delete_only_msgs_and_files_friend_wrapper(pubkey, i18n("ui.toast.messages_removed"))
                messagestore.removeAllForPubkey(pubkey)
            }
            catch (e: Exception)
            {
                Log.i(TAG, "delete_all_messages_and_files:EE:" + e.message)
            }
        }
    }
}
