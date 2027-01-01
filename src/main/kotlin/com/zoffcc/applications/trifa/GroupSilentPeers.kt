@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")

package com.zoffcc.applications.trifa

import androidx.compose.runtime.mutableIntStateOf
import com.zoffcc.applications.sorm.GroupPeerDB
import com.zoffcc.applications.trifa.TrifaToxService.Companion.orma
import java.util.concurrent.ConcurrentHashMap

/**
 * Peers of a group that do not create notifications. Only the user of this
 * computer knows about it, nothing is sent to the group.
 *
 * It is saved in the database table GroupPeerDB in the column "notification_silent".
 * A peer gets a row there when the user switches the notifications off the first time.
 *
 * Group ids are always used in lower case and peer keys in upper case.
 */
object GroupSilentPeers
{
    private const val TAG = "trifa.GroupSilentPeers"

    // groupId -> public keys. So the database is asked only once for each group
    private val silent_peers = ConcurrentHashMap<String, Set<String>>()

    // HINT: the UI reads this too, so it is drawn again after every change
    private val change_counter = mutableIntStateOf(0)

    /** The public keys of all silent peers of this group. */
    fun get_silent_peers(groupId: String): Set<String>
    {
        change_counter.intValue
        val group_key = groupId.lowercase()
        val known_peers = silent_peers[group_key]
        if (known_peers != null)
        {
            return known_peers
        }

        try
        {
            val saved_peers = load_from_db(group_key)
            // HINT: if set_silent() was faster in another thread, its newer value stays
            silent_peers.putIfAbsent(group_key, saved_peers)
            return saved_peers
        }
        catch (e: Exception)
        {
            // HINT: for example the database is not open yet, so ask again the next time
            Log.i(TAG, "get_silent_peers:EE:" + e.message)
            return emptySet()
        }
    }

    fun is_silent(groupId: String, peer_pubkey: String): Boolean
    {
        return peer_pubkey.uppercase() in get_silent_peers(groupId)
    }

    /** Switches the notifications for this peer off ([silent] is true) or on again. */
    fun set_silent(groupId: String, peer_pubkey: String, silent: Boolean)
    {
        val group_key = groupId.lowercase()
        try
        {
            save_to_db(group_key, peer_pubkey.uppercase(), silent)
            silent_peers[group_key] = load_from_db(group_key)
        }
        catch (e: Exception)
        {
            Log.i(TAG, "set_silent:EE:" + e.message)
        }
        change_counter.intValue++
    }

    /** The user has left this group. */
    @JvmStatic
    fun forget_group(groupId: String)
    {
        val group_key = groupId.lowercase()
        orma!!.deleteFromGroupPeerDB().group_identifierEq(group_key).execute()
        silent_peers.remove(group_key)
    }

    private fun load_from_db(group_key: String): Set<String>
    {
        val rows = orma!!.selectFromGroupPeerDB()
            .group_identifierEq(group_key)
            .notification_silentEq(true)
            .toList()
        return rows.map { it.tox_group_peer_pubkey }.toSet()
    }

    private fun save_to_db(group_key: String, peer_key: String, silent: Boolean)
    {
        val row_count = orma!!.selectFromGroupPeerDB()
            .group_identifierEq(group_key)
            .tox_group_peer_pubkeyEq(peer_key)
            .count()
        if (row_count > 0)
        {
            orma!!.updateGroupPeerDB()
                .group_identifierEq(group_key)
                .tox_group_peer_pubkeyEq(peer_key)
                .notification_silent(silent)
                .last_update_timestamp(System.currentTimeMillis())
                .execute()
        }
        else
        {
            val new_row = GroupPeerDB()
            new_row.group_identifier = group_key
            new_row.tox_group_peer_pubkey = peer_key
            new_row.notification_silent = silent
            new_row.last_update_timestamp = System.currentTimeMillis()
            orma!!.insertIntoGroupPeerDB(new_row)
        }
    }
}
