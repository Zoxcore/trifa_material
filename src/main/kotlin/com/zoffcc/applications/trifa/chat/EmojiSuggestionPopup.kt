@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.components.AppText

/*
 * The popup with the suggested emojis above the input field. It is open
 * while an emoji name like ":smi" is typed. One emoji is selected:
 *
 *     Left, Right    select another emoji
 *     Enter, Tab     put the selected emoji into the text
 *     Escape         close the popup, the text stays as it is typed
 *
 *     EmojiSuggestionState    remembers what is selected
 *     handle_emoji_key()      what the keys do
 *     EmojiSuggestionPopup    draws the popup
 */

// HINT: sizes and texts that only this file uses
private val SUGGESTION_SIZE = 36.dp
private val SUGGESTION_CORNER = 8.dp
private val POPUP_PADDING = 6.dp
private val POPUP_GAP = 8.dp
// the arrow keys left and right, and the Enter key
private const val KEYS_HINT_TEXT = "\u2190 \u2192  Enter"

/**
 * What the popup has to remember while the user types.
 */
class EmojiSuggestionState
{
    // the position of the selected emoji in the row, 0 is the first
    private var selected by mutableStateOf(0)
    // true after Escape, until the emoji name is finished or deleted
    var closed by mutableStateOf(false)
        private set
    // HINT: the last search is kept, so the same name is not searched
    //       again and again
    private var last_name = ""
    private var last_suggestions: List<EmojiSuggestion> = emptyList()

    /**
     * Returns the emojis to show for [input]. An empty list means that
     * the popup is not open.
     */
    fun suggestions(input: TextFieldValue): List<EmojiSuggestion>
    {
        val query = find_emoji_query(input)
        if ((query == null) || closed)
        {
            return emptyList()
        }
        if (query.name != last_name)
        {
            last_suggestions = search_emojis(query.name)
            last_name = query.name
        }
        return last_suggestions
    }

    /**
     * Returns the position of the selected emoji in a row of [count].
     */
    fun selected_index(count: Int): Int
    {
        return selected.coerceIn(0, (count - 1).coerceAtLeast(0))
    }

    /**
     * Has to be called when the user has changed the text.
     */
    fun text_changed(input: TextFieldValue)
    {
        val query = find_emoji_query(input)
        if (query == null)
        {
            closed = false
        }
        if (query?.name != last_name)
        {
            // HINT: other letters, other emojis: start at the first again
            selected = 0
        }
    }

    /**
     * Selects the emoji [step] places to the right (or left, if it is
     * negative). After the last emoji comes the first one again.
     */
    fun move(step: Int, count: Int)
    {
        if (count > 0)
        {
            selected = (selected_index(count) + step + count) % count
        }
    }

    fun close()
    {
        closed = true
    }
}

/**
 * Handles the keys of the popup. Returns true if the key was used, the
 * input field must ignore it then. While the popup is closed it does
 * nothing. [on_pick] gets the emoji that the user has chosen.
 */
fun handle_emoji_key(event: KeyEvent, input: TextFieldValue, state: EmojiSuggestionState,
                     on_pick: (EmojiSuggestion) -> Unit): Boolean
{
    val with_other_key = event.isCtrlPressed || event.isAltPressed || event.isMetaPressed || event.isShiftPressed
    if ((event.type != KeyEventType.KeyDown) || with_other_key)
    {
        return false
    }
    val suggestions = state.suggestions(input)
    if (suggestions.isEmpty())
    {
        return false
    }
    when (event.key)
    {
        Key.DirectionLeft ->
        {
            state.move(-1, suggestions.size)
        }
        Key.DirectionRight ->
        {
            state.move(1, suggestions.size)
        }
        Key.Enter, Key.NumPadEnter, Key.Tab ->
        {
            on_pick(suggestions[state.selected_index(suggestions.size)])
        }
        Key.Escape ->
        {
            state.close()
        }
        else ->
        {
            return false
        }
    }
    return true
}

/**
 * Draws the popup above the element it is in. A click on an emoji calls
 * [on_pick]. Draws nothing if there is nothing to suggest.
 */
@Composable
fun EmojiSuggestionPopup(input: TextFieldValue, state: EmojiSuggestionState, on_pick: (EmojiSuggestion) -> Unit)
{
    val suggestions = state.suggestions(input)
    if (suggestions.isEmpty())
    {
        return
    }
    val gap_px = with(LocalDensity.current) { POPUP_GAP.roundToPx() }
    val position = remember(gap_px) { AboveInputPosition(gap_px) }
    // HINT: not focusable, so the keys still go to the input field
    Popup(popupPositionProvider = position, properties = PopupProperties(focusable = false)) {
        EmojiSuggestionRow(
            suggestions = suggestions,
            selected = state.selected_index(suggestions.size),
            on_pick = on_pick
        )
    }
}

/**
 * Draws the row of emojis, and below it the name of the selected one.
 * It only uses its parameters.
 */
@Composable
fun EmojiSuggestionRow(suggestions: List<EmojiSuggestion>, selected: Int, on_pick: (EmojiSuggestion) -> Unit)
{
    Column(modifier = Modifier
        .clip(AppTheme.shapes.card)
        .background(AppTheme.colors.base.panel_background)
        .border(AppTheme.sizes.border_thin, AppTheme.colors.base.field_border, AppTheme.shapes.card)
        .padding(POPUP_PADDING)) {
        Row {
            suggestions.forEachIndexed { index, suggestion ->
                var background = Color.Transparent
                if (index == selected)
                {
                    background = AppTheme.colors.lists.selected_row_background
                }
                Box(modifier = Modifier.size(SUGGESTION_SIZE)
                    .clip(RoundedCornerShape(SUGGESTION_CORNER))
                    .background(background)
                    .clickable { on_pick(suggestion) },
                    contentAlignment = Alignment.Center) {
                    AppText(text = suggestion.emoji, fontFamily = NotoEmojiFont,
                        color = AppTheme.colors.chat.emoji_text,
                        fontSize = AppTheme.text.title, maxLines = 1)
                }
            }
        }
        // HINT: always as wide as a full row, so the popup does not
        //       change its width while the user types
        Row(modifier = Modifier.width(SUGGESTION_SIZE * EMOJI_SUGGESTIONS_MAX)
            .padding(start = POPUP_PADDING, end = POPUP_PADDING, top = AppTheme.spacing.extra_small),
            horizontalArrangement = Arrangement.SpaceBetween) {
            AppText(text = ":" + suggestions[selected].name + ":",
                modifier = Modifier.weight(1f),
                fontSize = AppTheme.text.caption, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            AppText(text = KEYS_HINT_TEXT, color = AppTheme.colors.base.text_soft,
                fontSize = AppTheme.text.caption, maxLines = 1)
        }
    }
}

/**
 * Puts a popup directly above the element it is in, also when that
 * element gets higher (an input field with more than one line).
 */
private class AboveInputPosition(private val gap_px: Int) : PopupPositionProvider
{
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize,
                                   layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset
    {
        // HINT: never outside of the window
        val x = (anchorBounds.left + gap_px).coerceAtMost(windowSize.width - popupContentSize.width)
        val y = anchorBounds.top - popupContentSize.height - gap_px
        return IntOffset(x.coerceAtLeast(0), y.coerceAtLeast(0))
    }
}
