@file:Suppress("FunctionName", "LocalVariableName")

/**
 * True if a message that has just arrived belongs into the message list.
 * While the user searches, only messages with the search text are shown.
 * The others are in the database and appear when the search is closed.
 */
fun message_fits_search(search_is_open: Boolean, search_text: String?, message_text: String?): Boolean
{
    if ((!search_is_open) || search_text.isNullOrBlank())
    {
        return true
    }
    if (message_text == null)
    {
        return false
    }
    return message_text.contains(search_text, ignoreCase = true)
}
