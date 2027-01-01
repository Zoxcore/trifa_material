@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection", "PackageDirectoryMismatch")

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import com.zoffcc.applications.trifa.design.AppTheme

/*
 * Marks the found text in the messages while the user searches in a chat.
 */

/** What the user searches for in the open chat. null means: no search. */
val LocalSearchText = compositionLocalOf<String?> { null }

/**
 * Returns [search_text], or null if the user does not search. An empty search
 * field does not count as a search, then all messages are shown.
 */
fun active_search_text(search_is_open: Boolean, search_text: String?): String?
{
    if ((!search_is_open) || search_text.isNullOrBlank())
    {
        return null
    }
    return search_text
}

/** Returns [text] with a marker on every place where the searched text is. */
@Composable
fun with_search_marks(text: AnnotatedString): AnnotatedString
{
    val search_text = LocalSearchText.current
    if (search_text.isNullOrEmpty())
    {
        return text
    }
    val mark_style = SpanStyle(
        background = AppTheme.colors.chat.search_mark_background,
        color = AppTheme.colors.chat.search_mark_text
    )
    return buildAnnotatedString {
        append(text)
        var start = text.text.indexOf(search_text, 0, ignoreCase = true)
        while (start >= 0)
        {
            val end = start + search_text.length
            addStyle(mark_style, start, end)
            start = text.text.indexOf(search_text, end, ignoreCase = true)
        }
    }
}
