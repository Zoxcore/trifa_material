@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection", "PackageDirectoryMismatch")

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

/*
 * Folds the text of long messages: only the first part is drawn, it fades out
 * at the end, and below it is "Show more".
 *
 * "Long" means the real height of the text on the screen. So line breaks, the
 * width of the window and the text size all count.
 */

// the height of a folded text, about 12 lines in the normal text size
private val FOLDED_TEXT_HEIGHT = 210.dp
// a text is only folded if at least this much is hidden then, about 4 lines
private val MIN_HIDDEN_HEIGHT = 70.dp
// the text starts to fade out at this part of its height (0 is the top, 1 the bottom)
private const val FADE_OUT_START = 0.45f

// the sizes of the button "Show more"
private val FOLD_BUTTON_GAP = 3.dp
private val FOLD_BUTTON_PADDING_START = 9.dp
private val FOLD_BUTTON_PADDING_END = 5.dp
private val FOLD_BUTTON_PADDING_VERTICAL = 1.dp
private val FOLD_BUTTON_ARROW_SIZE = 14.dp

/**
 * The messages that the user has unfolded in the open chat.
 * It is empty again when another chat is opened.
 */
object UnfoldedMessages
{
    private var chat_id: String? = null
    private val message_ids = mutableStateMapOf<Long, Boolean>()

    fun chat_is_shown(shown_chat_id: String?)
    {
        if (shown_chat_id != chat_id)
        {
            chat_id = shown_chat_id
            message_ids.clear()
        }
    }

    fun is_unfolded(message_id: Long): Boolean
    {
        return message_ids.containsKey(message_id)
    }

    fun set_unfolded(message_id: Long, unfolded: Boolean)
    {
        if (unfolded)
        {
            message_ids[message_id] = true
        }
        else
        {
            message_ids.remove(message_id)
        }
    }
}

/** The list in which the messages are. null means: do not fold any message. */
val LocalFoldingList = compositionLocalOf<LazyListState?> { null }

/**
 * Draws the text of a message ([content]), folded if it is too high. In this
 * case "Show more" is below it, in the middle of the bubble.
 */
@Composable
fun ColumnScope.FoldableText(message_id: Long, ui_scale: Float, content: @Composable () -> Unit)
{
    val list_state = LocalFoldingList.current
    if (list_state == null)
    {
        content()
        return
    }

    val is_unfolded = UnfoldedMessages.is_unfolded(message_id)
    // how much higher the text is when it is unfolded, in pixels. 0 if the text is not long
    var hidden_height by remember { mutableIntStateOf(0) }

    Box(Modifier
        .fade_out_at_the_end { (hidden_height > 0) && (!is_unfolded) }
        .layout { text, constraints ->
            val folded_height = FOLDED_TEXT_HEIGHT.roundToPx()
            val full_height = text.maxIntrinsicHeight(constraints.maxWidth)
            hidden_height = full_height - folded_height
            if (hidden_height < MIN_HIDDEN_HEIGHT.roundToPx())
            {
                hidden_height = 0
            }

            var text_height = full_height
            if (!is_unfolded)
            {
                text_height = full_height - hidden_height
            }
            val text_placeable = text.measure(constraints.copy(minHeight = 0, maxHeight = text_height))
            layout(text_placeable.width, text_height) {
                text_placeable.place(0, 0)
            }
        })
    {
        content()
    }

    // HINT: for a text that is not long the button has no size, so it can not be seen or clicked
    FoldButton(
        is_unfolded = is_unfolded,
        ui_scale = ui_scale,
        modifier = Modifier.align(Alignment.CenterHorizontally).only_if { hidden_height > 0 },
        onClick = { change_folding(list_state, message_id, !is_unfolded, hidden_height) }
    )
}

/**
 * The small round button "Show more" or "Show less" below the text.
 * It has the same colors as the round "jump to bottom" button of the chat.
 */
@Composable
private fun FoldButton(is_unfolded: Boolean, ui_scale: Float, modifier: Modifier, onClick: () -> Unit)
{
    var button_text = i18n("ui.bubble.show_more")
    var arrow = Icons.Filled.KeyboardArrowDown
    if (is_unfolded)
    {
        button_text = i18n("ui.bubble.show_less")
        arrow = Icons.Filled.KeyboardArrowUp
    }
    Row(
        modifier = modifier
            .padding(vertical = FOLD_BUTTON_GAP)
            .clip(AppTheme.shapes.pill)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onClick)
            .padding(start = FOLD_BUTTON_PADDING_START * ui_scale, end = FOLD_BUTTON_PADDING_END * ui_scale,
                top = FOLD_BUTTON_PADDING_VERTICAL * ui_scale, bottom = FOLD_BUTTON_PADDING_VERTICAL * ui_scale),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppText(
            text = button_text,
            style = AppTheme.type.subtitle.copy(fontSize = AppTheme.text.caption * ui_scale, lineHeight = TextUnit.Unspecified),
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1
        )
        Icon(
            imageVector = arrow,
            contentDescription = button_text,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(FOLD_BUTTON_ARROW_SIZE * ui_scale)
        )
    }
}

/** Takes no space and draws nothing while [is_visible] is false. */
private fun Modifier.only_if(is_visible: () -> Boolean): Modifier
{
    return this.layout { button, constraints ->
        val button_placeable = button.measure(constraints)
        if (is_visible())
        {
            layout(button_placeable.width, button_placeable.height) {
                button_placeable.place(0, 0)
            }
        }
        else
        {
            layout(0, 0) { }
        }
    }
}

/**
 * Folds or unfolds a message. The end of the message stays where it is on the
 * screen, so a list that is at the bottom also stays at the bottom.
 */
private fun change_folding(list_state: LazyListState, message_id: Long, unfold: Boolean, hidden_height: Int)
{
    UnfoldedMessages.set_unfolded(message_id, unfold)

    val message_in_list = list_state.layoutInfo.visibleItemsInfo.find { it.key == message_id }
    if (message_in_list == null)
    {
        return
    }
    var new_top = message_in_list.offset + hidden_height
    if (unfold)
    {
        new_top = message_in_list.offset - hidden_height
    }
    // HINT: the list wants to know how far the message is moved up, so it is "minus"
    list_state.requestScrollToItem(message_in_list.index, -new_top)
}

/** While [is_fading] is true the lower part gets more and more transparent. */
private fun Modifier.fade_out_at_the_end(is_fading: () -> Boolean): Modifier
{
    return this.drawWithContent {
        if (!is_fading())
        {
            drawContent()
        }
        else
        {
            // HINT: draw into an own layer, so that only the text fades and not the bubble
            drawContext.canvas.saveLayer(size.toRect(), Paint())
            drawContent()
            drawRect(
                brush = Brush.verticalGradient(
                    FADE_OUT_START to Color.Black,
                    1f to Color.Transparent
                ),
                blendMode = BlendMode.DstIn
            )
            drawContext.canvas.restore()
        }
    }
}
