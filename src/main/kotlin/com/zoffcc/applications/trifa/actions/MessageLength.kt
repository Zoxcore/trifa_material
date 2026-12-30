@file:Suppress("FunctionName", "LocalVariableName", "PackageDirectoryMismatch")

import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18nF

/*
 * A Tox message has a largest size in bytes. Many letters are one byte, but
 * for example a Cyrillic letter is 2 bytes and an emoji 4 bytes or more.
 */

/**
 * How many letters at the end of [text] do not fit into [max_bytes].
 * 0 means that the whole text fits.
 */
fun count_letters_too_many(text: String, max_bytes: Int): Int
{
    var used_bytes = 0
    var position = 0
    while (position < text.length)
    {
        val letter = text.codePointAt(position)
        used_bytes = used_bytes + utf8_size_of_letter(letter)
        if (used_bytes > max_bytes)
        {
            return text.codePointCount(position, text.length)
        }
        position = position + Character.charCount(letter)
    }
    return 0
}

private fun utf8_size_of_letter(letter: Int): Int
{
    if (letter < 0x80)
    {
        return 1
    }
    if (letter < 0x800)
    {
        return 2
    }
    if (letter < 0x10000)
    {
        return 3
    }
    return 4
}

/**
 * Returns true if [text] fits into a message. If not, a toast tells the
 * user how much shorter it has to be.
 */
fun message_length_ok(text: String, max_bytes: Int): Boolean
{
    val letters_too_many = count_letters_too_many(text, max_bytes)
    if (letters_too_many > 0)
    {
        show_message_too_long(letters_too_many)
        return false
    }
    return true
}

/** A toast that tells the user how much shorter the text has to be. */
fun show_message_too_long(letters_too_many: Int)
{
    SnackBarToast(i18nF("ui.chat.message_too_long", letters_too_many))
}
