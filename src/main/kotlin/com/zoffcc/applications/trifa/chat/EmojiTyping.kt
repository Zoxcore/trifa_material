@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.vanniktech.emoji.search.SearchEmojiManager
import com.zoffcc.applications.trifa.IgnoredErrors

/*
 * Typing an emoji by its name, for example ":smi".
 *
 *     find_emoji_query()   finds the name that is typed at the cursor
 *     search_emojis()      finds the emojis that fit to it
 *     insert_emoji()       puts the emoji into the text
 *
 * Nothing in this file draws anything. The popup with the emojis is in
 * EmojiSuggestionPopup.kt.
 */

// so many letters must follow the ":" before emojis are suggested
private const val EMOJI_NAME_MIN_LETTERS = 2
// a longer text after the ":" is not an emoji name
private const val EMOJI_NAME_MAX_LETTERS = 40
// not more than this many emojis are suggested
const val EMOJI_SUGGESTIONS_MAX = 9
// letters and digits can be in an emoji name, and also these
private const val EMOJI_NAME_EXTRA_CHARS = "_-+"
// invisible, it says that the symbol before it is shown as an emoji
private const val EMOJI_STYLE_CHAR = '\uFE0F'

/**
 * An emoji name that is typed right now. For "hi :smi" [name] is "smi",
 * [start] is the position of the ":" and [end] the position of the cursor.
 */
data class EmojiQuery(val start: Int, val end: Int, val name: String)

/**
 * One suggested emoji: the emoji itself and its name without the ":".
 */
data class EmojiSuggestion(val emoji: String, val name: String)

/**
 * Finds the emoji name that ends at the cursor. Returns null if there is
 * none. The ":" must be the first character of the text or have a space,
 * a new line or another emoji before it, so "12:30" or "http://" is no
 * emoji name.
 */
fun find_emoji_query(input: TextFieldValue): EmojiQuery?
{
    // HINT: no suggestions while a part of the text is selected
    if (!input.selection.collapsed)
    {
        return null
    }
    val text = input.text
    val cursor = input.selection.start.coerceIn(0, text.length)
    // HINT: go from the cursor to the left, over all characters of the name
    var pos = cursor - 1
    while ((pos >= 0) && is_emoji_name_char(text[pos]))
    {
        pos--
    }
    if ((pos < 0) || (text[pos] != ':'))
    {
        return null
    }
    if ((pos > 0) && (!can_be_before_emoji_name(text[pos - 1])))
    {
        return null
    }
    val name = text.substring(pos + 1, cursor)
    if ((name.length < EMOJI_NAME_MIN_LETTERS) || (name.length > EMOJI_NAME_MAX_LETTERS))
    {
        return null
    }
    return EmojiQuery(start = pos, end = cursor, name = name)
}

// HINT: most emojis are made of two "surrogate" characters, some are one
//       symbol, and some end with the character EMOJI_STYLE_CHAR
private fun can_be_before_emoji_name(c: Char): Boolean
{
    return c.isWhitespace() || c.isSurrogate() || (c.category == CharCategory.OTHER_SYMBOL) || (c == EMOJI_STYLE_CHAR)
}

private fun is_emoji_name_char(c: Char): Boolean
{
    return c.isLetterOrDigit() || (c in EMOJI_NAME_EXTRA_CHARS)
}

/**
 * Returns the emojis that fit to [name], the best ones first: the emoji
 * with exactly this name, then the names that start with it, then all
 * others. Of equally good names the shorter one is first. Never throws.
 */
fun search_emojis(name: String): List<EmojiSuggestion>
{
    try
    {
        val found: List<EmojiSuggestion> = SearchEmojiManager().search(query = name).map {
            EmojiSuggestion(emoji = it.emoji.unicode, name = it.shortcode)
        }
        return found
            .sortedWith(compareBy({ emoji_match_rank(it, name) }, { it.name.length }))
            // HINT: an emoji can have more than one name, show it only once
            .distinctBy { it.emoji }
            .take(EMOJI_SUGGESTIONS_MAX)
    }
    catch (e: Exception)
    {
        IgnoredErrors.log("EmojiTyping.kt:search_emojis", e)
    }
    return emptyList()
}

// HINT: a smaller number is a better match
private fun emoji_match_rank(suggestion: EmojiSuggestion, name: String): Int
{
    if (suggestion.name.equals(name, ignoreCase = true))
    {
        return 0
    }
    if (suggestion.name.startsWith(name, ignoreCase = true))
    {
        return 1
    }
    return 2
}

/**
 * Replaces the typed name ([query], with its ":") by [emoji]. The text
 * before and after it stays, the cursor is behind the emoji.
 */
fun insert_emoji(input: TextFieldValue, query: EmojiQuery, emoji: String): TextFieldValue
{
    // HINT: the text could have changed since the query was made
    val end = query.end.coerceIn(0, input.text.length)
    val start = query.start.coerceIn(0, end)
    val new_text = input.text.substring(0, start) + emoji + input.text.substring(end)
    return TextFieldValue(text = new_text, selection = TextRange(start + emoji.length))
}
