@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.HelperMessageEdit
import com.zoffcc.applications.trifa.HelperMessageReaction
import com.zoffcc.applications.trifa.TrifaToxService.Companion.orma

/*
 * Small database questions and changes that the UI needs.
 *
 * UI -> MessageRepository -> database (orma)
 *
 * Loading the messages of a chat is in MessageLoading.kt. Saving a message
 * that was sent or received is done where it is sent or received
 * (GroupMessageSending.kt, HelperGeneric, MainActivity).
 *
 * The functions never throw. The count functions return null and the
 * others return false if the database can not be used.
 */
object MessageRepository
{
    /**
     * Deletes one message of a friend chat from the database, with all its older texts and reactions.
     */
    fun delete_friend_message(friend_pubkey: String?, message_db_id: Long): Boolean
    {
        try
        {
            val message = orma!!.selectFromMessage()
                .tox_friendpubkeyEq(friend_pubkey)
                .idEq(message_db_id)
                .toList()?.firstOrNull()
            orma!!.deleteFromMessage()
                .tox_friendpubkeyEq(friend_pubkey)
                .idEq(message_db_id)
                .execute()
            if (message != null)
            {
                HelperMessageEdit.delete_edits_of_message(message)
                HelperMessageReaction.delete_reactions_of_message(message)
            }
            return true
        }
        catch (e: Exception)
        {
            e.printStackTrace()
            return false
        }
    }

    /**
     * Deletes one message of a group from the database.
     */
    fun delete_group_message(groupId: String?, message_db_id: Long): Boolean
    {
        try
        {
            orma!!.deleteFromGroupMessage()
                .group_identifierEq(groupId)
                .idEq(message_db_id)
                .execute()
            return true
        }
        catch (e: Exception)
        {
            e.printStackTrace()
            return false
        }
    }

    /**
     * How many messages are saved for this friend.
     */
    fun count_friend_messages(friend_pubkey: String?): Int?
    {
        try
        {
            return orma!!.selectFromMessage().tox_friendpubkeyEq(friend_pubkey!!.uppercase()).count()
        }
        catch (_: Exception)
        {
            return null
        }
    }

    /**
     * How many messages are saved for this group.
     */
    fun count_group_messages(groupId: String?): Int?
    {
        try
        {
            return orma!!.selectFromGroupMessage().group_identifierEq(groupId!!.lowercase()).count()
        }
        catch (_: Exception)
        {
            return null
        }
    }

    /**
     * How many friend messages are saved in total.
     */
    fun count_all_friend_messages(): Int?
    {
        try
        {
            return orma!!.selectFromMessage().count()
        }
        catch (_: Exception)
        {
            return null
        }
    }

    /**
     * How many group messages are saved in total.
     */
    fun count_all_group_messages(): Int?
    {
        try
        {
            return orma!!.selectFromGroupMessage().count()
        }
        catch (_: Exception)
        {
            return null
        }
    }

    /**
     * How many friends are saved.
     */
    fun count_friends(): Int?
    {
        try
        {
            return orma!!.selectFromFriendList().count()
        }
        catch (_: Exception)
        {
            return null
        }
    }

    /**
     * True if notifications are switched off for this group.
     */
    fun is_group_notification_silent(groupId: String?): Boolean
    {
        try
        {
            return orma!!.selectFromGroupDB().group_identifierEq(groupId).get(0).notification_silent
        }
        catch (_: Exception)
        {
            return false
        }
    }

    /**
     * Switches notifications for this group off (true) or on (false).
     */
    fun set_group_notification_silent(groupId: String?, silent: Boolean): Boolean
    {
        try
        {
            orma!!.updateGroupDB().group_identifierEq(groupId).notification_silent(silent).execute()
            return true
        }
        catch (_: Exception)
        {
            return false
        }
    }
}
