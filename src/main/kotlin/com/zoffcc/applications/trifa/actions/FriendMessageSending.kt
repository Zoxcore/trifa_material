@file:Suppress("FunctionName", "LocalVariableName", "PackageDirectoryMismatch")

import com.zoffcc.applications.trifa.HelperGeneric.max_message_bytes_for_friend
import com.zoffcc.applications.trifa.HelperGeneric.send_message_onclick
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

/*
 * Sending text to a friend. For groups see GroupMessageSending.kt
 */

/**
 * Sends what the user typed into the input field of a friend chat.
 *
 * Returns true if the text was sent or is saved to be sent later. If not,
 * a toast tells the user why.
 */
fun send_friend_chat_text(friend_pubkey: String?, text: String): Boolean
{
    if (friend_pubkey == null)
    {
        return false
    }
    if (!message_length_ok(text, max_message_bytes_for_friend(friend_pubkey)))
    {
        return false
    }
    if (!send_message_onclick(text, friend_pubkey))
    {
        SnackBarToast(i18n("ui.chat.sending_failed"))
        return false
    }
    return true
}
