@file:Suppress("FunctionName", "LocalVariableName", "PropertyName", "PrivatePropertyName")

package com.zoffcc.applications.trifa

import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_is_connected
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_reconnect
import com.zoffcc.applications.trifa.TRIFAGlobals.global_self_last_went_online_timestamp
import groupstore

/**
 * A workaround for NGC groups that do not connect again by themselves.
 *
 * If we are online and a group is "connecting" for 20 seconds, then we tell Tox
 * to connect to it again. This is done up to 3 times for each group.
 *
 * The tries start from zero again when the group was connected, or when we
 * were offline. Groups that we have left are not in the group list anymore,
 * and groups that are "disconnected" are never touched.
 *
 * Used by: the main tox loop in TrifaToxService. Every start of Tox makes a new one.
 */
class GroupAutoReconnect
{
    /**
     * A group that is "connecting" right now.
     *
     * waiting_since_ms: when we saw this first, or the time of our last reconnect
     */
    private class ConnectingGroup(var waiting_since_ms: Long)
    {
        var tries = 0
    }

    private var last_check_ms = 0L
    // the key is the group id
    private val connecting_groups = HashMap<String, ConnectingGroup>()
    private var known_online_since = -1L

    /**
     * HINT: this is called on every run of the main tox loop, so it must return fast.
     *       The real work is only done every 5 seconds, and only while we are online.
     */
    fun check_if_due()
    {
        val current_time_ms = System.currentTimeMillis()
        if ((current_time_ms - last_check_ms) < CHECK_INTERVAL_MS)
        {
            return
        }
        last_check_ms = current_time_ms

        try
        {
            check_all_groups(current_time_ms)
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("GroupAutoReconnect.kt:check_if_due", e)
        }
    }

    private fun check_all_groups(current_time_ms: Long)
    {
        if (global_self_last_went_online_timestamp != known_online_since)
        {
            // we went online or offline since the last check, so all groups start from zero
            known_online_since = global_self_last_went_online_timestamp
            connecting_groups.clear()
        }

        if (known_online_since == -1L)
        {
            return
        }

        val group_ids = groupstore.state.groups.map { it.groupId }
        // forget the groups that we have left
        connecting_groups.keys.retainAll(group_ids.toSet())
        for (group_id in group_ids)
        {
            check_group(group_id, current_time_ms)
        }
    }

    private fun check_group(group_id: String, current_time_ms: Long)
    {
        val group_number = HelperGroup.tox_group_by_groupid__wrapper(group_id)
        if (group_number < 0)
        {
            connecting_groups.remove(group_id)
            return
        }

        val connection_state = tox_group_is_connected(group_number)
        if (connection_state != GROUP_CONNECTING)
        {
            val old_group = connecting_groups.remove(group_id)
            if ((old_group != null) && (old_group.tries > 0))
            {
                Log.i(TAG, "group " + group_id.take(6) + " has state " + connection_state +
                        " after " + old_group.tries + " tries")
            }
            return
        }

        val group = connecting_groups.getOrPut(group_id) { ConnectingGroup(current_time_ms) }
        val waited_ms = current_time_ms - group.waiting_since_ms
        if ((waited_ms < WAIT_BEFORE_RECONNECT_MS) || (group.tries >= MAX_RECONNECT_TRIES))
        {
            return
        }

        group.tries++
        group.waiting_since_ms = current_time_ms
        val result = tox_group_reconnect(group_number)
        Log.i(TAG, "reconnect group " + group_id.take(6) + ": try " + group.tries +
                " of " + MAX_RECONNECT_TRIES + ", result=" + result)
    }

    companion object
    {
        private const val TAG = "trifa.GrpReconnect"

        private const val CHECK_INTERVAL_MS = 5 * 1000L
        private const val WAIT_BEFORE_RECONNECT_MS = 20 * 1000L
        private const val MAX_RECONNECT_TRIES = 3

        // tox_group_is_connected() returns 0: connecting, 1: connected, or a negative number
        private const val GROUP_CONNECTING = 0
    }
}
