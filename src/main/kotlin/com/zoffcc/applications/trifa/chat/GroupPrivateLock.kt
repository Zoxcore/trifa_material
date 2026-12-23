@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")

import androidx.compose.runtime.mutableStateMapOf

/**
 * A short text that is shown above the group input bar after a private
 * chat lock was opened. [is_error] is true if the lock opened by itself.
 */
data class PrivateLockNotice(val text: String, val is_error: Boolean)

/**
 * Remembers which peer a group is locked to for private messages.
 *
 * While a group is locked, everything typed in its input bar is sent to
 * that one peer only. The lock belongs to one group, so other groups stay
 * plain. It lives in memory only, after an app restart all groups are open.
 *
 * Group ids are always stored in lower case and peer keys in upper case.
 * The maps are snapshot state, so the UI updates when they change.
 */
object GroupPrivateLock
{
    // groupId -> public key of the peer that gets all messages
    private val locked_peers = mutableStateMapOf<String, String>()

    // groupId -> text to show above the input bar
    private val notices = mutableStateMapOf<String, PrivateLockNotice>()

    /**
     * The public key of the locked peer of this group, or null if the
     * group is not locked.
     */
    fun get_locked_peer(groupId: String?): String?
    {
        if (groupId == null)
        {
            return null
        }
        return locked_peers[groupId.lowercase()]
    }

    /**
     * True if this peer is the locked peer of its group.
     */
    fun is_locked_peer(groupId: String, peer_pubkey: String): Boolean
    {
        val locked_pubkey = locked_peers[groupId.lowercase()]
        if (locked_pubkey == null)
        {
            return false
        }
        return (locked_pubkey == peer_pubkey.uppercase())
    }

    /**
     * Lock the group to this peer. If the group is already locked, the
     * lock moves to the new peer.
     */
    fun lock(groupId: String, peer_pubkey: String)
    {
        if (groupId.isEmpty())
        {
            return
        }
        if (peer_pubkey.isEmpty())
        {
            return
        }
        locked_peers[groupId.lowercase()] = peer_pubkey.uppercase()
        notices.remove(groupId.lowercase())
    }

    /**
     * Open the lock of this group and leave a [notice_text] for the user.
     */
    fun unlock(groupId: String, notice_text: String, is_error: Boolean)
    {
        locked_peers.remove(groupId.lowercase())
        notices[groupId.lowercase()] = PrivateLockNotice(notice_text, is_error)
    }

    /**
     * The text to show above the input bar of this group, or null.
     */
    fun get_notice(groupId: String?): PrivateLockNotice?
    {
        if (groupId == null)
        {
            return null
        }
        return notices[groupId.lowercase()]
    }

    /**
     * Hide the text above the input bar of this group.
     */
    fun clear_notice(groupId: String)
    {
        notices.remove(groupId.lowercase())
    }
}
