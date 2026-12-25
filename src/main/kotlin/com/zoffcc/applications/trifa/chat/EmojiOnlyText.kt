@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.vanniktech.emoji.emojiInformation
import com.zoffcc.applications.trifa.IgnoredErrors

/*
 * Finds out if a message has only emojis in it, and no other text.
 */

// HINT: this emoji (a small "i") counts as a letter, but it is an emoji
private const val INFORMATION_EMOJI_CHAR = '\u2139'
// the last character of the normal keyboard characters (ASCII)
private const val LAST_ASCII_CHAR = '\u007F'
// the keyboard characters that are a part of some emojis (keycaps)
private const val ASCII_CHARS_IN_EMOJIS = "0123456789#*"

/**
 * Returns true if [text] has only emojis in it. Never throws.
 *
 * The emoji library compares the text with thousands of emojis, that
 * takes many milliseconds for a long text. So the quick check comes
 * first, it is enough for nearly every message.
 */
fun is_only_emojis(text: String): Boolean
{
    if (!could_be_only_emojis(text))
    {
        return false
    }
    try
    {
        return text.emojiInformation().isOnlyEmojis
    }
    catch (e: Exception)
    {
        IgnoredErrors.log("EmojiOnlyText.kt:is_only_emojis", e)
    }
    return false
}

/**
 * The quick check. Returns false if [text] has a character that is in no
 * emoji, or if it has only normal keyboard characters.
 */
private fun could_be_only_emojis(text: String): Boolean
{
    var has_special_char = false
    for (c in text)
    {
        if (c > LAST_ASCII_CHAR)
        {
            if (c.isLetter() && (c != INFORMATION_EMOJI_CHAR))
            {
                return false
            }
            has_special_char = true
        }
        else if ((!c.isWhitespace()) && (c !in ASCII_CHARS_IN_EMOJIS))
        {
            return false
        }
    }
    // HINT: every emoji has at least one character that is not ASCII
    return has_special_char
}
