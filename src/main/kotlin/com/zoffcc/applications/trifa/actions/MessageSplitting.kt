@file:Suppress("FunctionName", "LocalVariableName", "PackageDirectoryMismatch")

/*
 * A text that is too long for one Tox message is sent as several messages.
 *
 * The input field uses split_message() to show the user how many messages it
 * will be, and send_text_in_parts() to send them.
 */

// the user can not send more messages than this with one click
const val MAX_MESSAGE_PARTS = 10

// HINT: every message must have its own time, because the message list is
//       sorted by it. For the largest text this is less than 0.2 seconds in all
private const val WAIT_BETWEEN_PARTS_MS = 20L

// one letter as the user sees it. An emoji can have many code points, for example a family
private val ONE_VISIBLE_LETTER = Regex("\\X")

/** One message of a longer text. [start] is where it starts in the longer text. */
class MessagePart(val text: String, val start: Int)

/**
 * The messages for a text. If the text is too long even for [MAX_MESSAGE_PARTS]
 * messages, [letters_too_many] is larger than 0 and the text can not be sent.
 */
class SplitMessage(val parts: List<MessagePart>, val letters_too_many: Int)

/**
 * Splits [text] into messages with at most [max_bytes] bytes each.
 * A text that fits into one message is not changed.
 */
fun split_message(text: String, max_bytes: Int): SplitMessage
{
    if (count_letters_too_many(text, max_bytes) == 0)
    {
        return SplitMessage(parts = listOf(MessagePart(text, 0)), letters_too_many = 0)
    }

    val parts = ArrayList<MessagePart>()
    var start = 0
    while (start < text.length)
    {
        if (parts.size == MAX_MESSAGE_PARTS)
        {
            // HINT: empty space at the end does not need a message
            val rest = text.substring(start).trimEnd()
            return SplitMessage(parts = parts, letters_too_many = rest.codePointCount(0, rest.length))
        }
        val end = find_end_of_part(text, start, max_bytes)
        // HINT: the empty space at the end of a message is not needed, the next one is a new message anyway
        val part_text = text.substring(start, end).trimEnd()
        if (part_text.isNotEmpty())
        {
            parts.add(MessagePart(part_text, start))
        }
        start = end
    }
    return SplitMessage(parts = parts, letters_too_many = 0)
}

/**
 * Where the message that begins at [start] has to end. The best place is after
 * a line, then after a word. If there is none, a long word is cut.
 */
private fun find_end_of_part(text: String, start: Int, max_bytes: Int): Int
{
    var used_bytes = 0
    var end_of_letter = start
    var end_of_line = start
    var end_of_word = start
    // HINT: a line or a word that ends very early is not used, or else there
    //       would be many tiny messages
    val min_bytes = max_bytes / 2

    var letter = ONE_VISIBLE_LETTER.find(text, start)
    while (letter != null)
    {
        used_bytes = used_bytes + letter.value.toByteArray(Charsets.UTF_8).size
        if (used_bytes > max_bytes)
        {
            break
        }
        end_of_letter = letter.range.last + 1
        if (used_bytes >= min_bytes)
        {
            if ((letter.value == "\n") || (letter.value == "\r\n"))
            {
                end_of_line = end_of_letter
            }
            else if (letter.value.isBlank())
            {
                end_of_word = end_of_letter
            }
        }
        letter = letter.next()
    }

    if (letter == null)
    {
        // all the rest fits
        return text.length
    }
    if (end_of_line > start)
    {
        return end_of_line
    }
    if (end_of_word > start)
    {
        return end_of_word
    }
    if (end_of_letter > start)
    {
        return end_of_letter
    }
    // HINT: a single letter with so many code points that it does not fit into a message.
    //       Nobody types that, but it must not make an endless loop
    val rest = text.substring(start)
    val code_points_that_fit = rest.codePointCount(0, rest.length) - count_letters_too_many(rest, max_bytes)
    return text.offsetByCodePoints(start, code_points_that_fit)
}

/**
 * Sends [text] with one or more calls of [send_message]. It has to return
 * false if a message could not be sent, and tell the user why.
 *
 * HINT: this must stay one call on the UI thread. Then nobody can lock a group to
 *       another peer while only some of the messages are sent.
 *
 * Returns the text that was not sent. It is empty if everything was sent.
 */
fun send_text_in_parts(text: String, max_bytes: Int, send_message: (String) -> Boolean): String
{
    val message = split_message(text, max_bytes)
    if (message.letters_too_many > 0)
    {
        show_message_too_long(message.letters_too_many)
        return text
    }
    for (part in message.parts)
    {
        if (part.start > 0)
        {
            Thread.sleep(WAIT_BETWEEN_PARTS_MS)
        }
        if (!send_message(part.text))
        {
            return text.substring(part.start)
        }
    }
    return ""
}
