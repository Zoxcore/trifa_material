@file:Suppress("LocalVariableName", "ConvertToStringTemplate")

package com.zoffcc.applications.trifa

import java.util.concurrent.ConcurrentHashMap

/**
 * Alias names for friends.
 *
 * The user can give a friend an alias name. The alias is stored in the
 * "alias_name" column of the FriendList table. If a friend has an alias,
 * the alias is shown everywhere instead of the name the friend chose.
 *
 * All functions here never throw.
 */
object FriendAlias
{
    // the longest alias name that is saved, in characters
    const val MAX_ALIAS_LENGTH = 100

    // HINT: a small cache "public key" -> "alias", so that showing many messages
    //       does not need one database query per message.
    //       An empty string in the cache means: this friend has no alias.
    private val alias_cache = ConcurrentHashMap<String, String>()

    /**
     * Returns the alias of the friend, or an empty string if there is none.
     */
    fun get_alias(friend_pubkey: String?): String
    {
        if (friend_pubkey.isNullOrEmpty())
        {
            return ""
        }
        val key = friend_pubkey.uppercase()

        val cached_alias = alias_cache[key]
        if (cached_alias != null)
        {
            return cached_alias
        }

        try
        {
            val friend_list = TrifaToxService.orma!!.selectFromFriendList().tox_public_key_stringEq(key).toList()
            if (friend_list.isEmpty())
            {
                // HINT: friend not in the database yet. do not cache, try again next time
                return ""
            }
            var alias = friend_list[0].alias_name
            if (alias == null)
            {
                alias = ""
            }
            alias = alias.trim()
            alias_cache[key] = alias
            return alias
        }
        catch (_: Exception)
        {
            // HINT: database not ready. do not cache, try again next time
            return ""
        }
    }

    /**
     * Returns the name to show for a friend: the alias if there is one,
     * otherwise the name the friend chose (tox_name).
     */
    fun display_name(friend_pubkey: String?, tox_name: String?): String
    {
        val alias = get_alias(friend_pubkey)
        if (alias.isNotEmpty())
        {
            return alias
        }
        if (tox_name == null)
        {
            return ""
        }
        return tox_name
    }

    /**
     * Saves a new alias for the friend. An empty alias removes the alias.
     * Returns true if it was saved.
     */
    fun set_alias(friend_pubkey: String?, new_alias: String?): Boolean
    {
        if (friend_pubkey.isNullOrEmpty())
        {
            return false
        }
        val key = friend_pubkey.uppercase()
        val clean_alias = clean_alias_text(new_alias)

        try
        {
            TrifaToxService.orma!!.updateFriendList().tox_public_key_stringEq(key).alias_name(clean_alias).execute()
        }
        catch (e: Exception)
        {
            e.printStackTrace()
            return false
        }

        alias_cache[key] = clean_alias
        return true
    }

    /**
     * Makes an alias safe to save: one line, no spaces at the start or end,
     * and not longer than MAX_ALIAS_LENGTH.
     */
    fun clean_alias_text(text: String?): String
    {
        if (text == null)
        {
            return ""
        }
        var result = text.replace("\r", " ").replace("\n", " ").replace("\t", " ")
        result = result.trim()
        if (result.length > MAX_ALIAS_LENGTH)
        {
            result = result.take(MAX_ALIAS_LENGTH).trim()
        }
        return result
    }
}
