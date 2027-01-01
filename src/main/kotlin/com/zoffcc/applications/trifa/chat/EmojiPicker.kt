@file:Suppress("FunctionName", "LocalVariableName")

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterEnd
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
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
import com.zoffcc.applications.trifa.ui.Tooltip
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * The box with all emojis, sorted into categories. It is used above the
 * message input field, and as a popup to react to a message. The emojis come
 * from EmojiData.kt.
 */

private val EMOJI_PICKER_WIDTH = 250.dp
val EMOJI_PICKER_HEIGHT = 230.dp
private val EMOJI_PICKER_GAP = 8.dp
private val EMOJI_BUTTON_SIZE = 40.dp
private val EMOJI_CATEGORY_BUTTON_SIZE = 30.dp
// HINT: an emoji is first drawn as an empty text and filled in a moment later,
//       so that opening a list of many emojis does not block the UI
private const val EMOJI_GLYPH_SHOW_DELAY_MS = 62L

/** [on_pick] gets the emoji that was clicked. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EmojiPicker(on_pick: (String) -> Unit)
{
    var cur_emoji_cat by remember { mutableStateOf(0) }
    Box(
        Modifier
            .size(EMOJI_PICKER_WIDTH, EMOJI_PICKER_HEIGHT)
            .padding(top = AppTheme.spacing.hairline, bottom = AppTheme.spacing.hairline)
            .background(MaterialTheme.colorScheme.background)
            .border(AppTheme.sizes.border_thin, color = AppTheme.colors.chat.emoji_suggestion_border, AppTheme.shapes.medium_plus)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(top = AppTheme.spacing.extra_small, bottom = AppTheme.spacing.extra_small, end = AppTheme.spacing.hairline),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Row() {
                for(k in 0..(emojis_cat_all_gropued.size - 1))
                {
                    Tooltip(text = emojis_cat_all_cat_names.get(k)) {
                        IconButton(modifier = Modifier.width(EMOJI_CATEGORY_BUTTON_SIZE).height(EMOJI_CATEGORY_BUTTON_SIZE),
                            onClick = { cur_emoji_cat = k }) {
                            AppText(text = emojis_cat_all_cat_emoji.get(k),
                                fontFamily = NotoEmojiFont,
                                color = AppTheme.colors.chat.emoji_text, fontSize = AppTheme.text.title_small, maxLines = 1)
                        }
                    }
                }
            }
            Spacer(Modifier.fillMaxWidth().height(AppTheme.spacing.tiny).background(AppTheme.colors.chat.emoji_suggestion_divider))
            val listState = rememberLazyListState()
            Box(Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(start = AppTheme.spacing.hairline, end = AppTheme.spacing.small_plus),
                    verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.extra_small_plus),
                    state = listState,
                ) {
                    items(items = emojis_cat_all_gropued.get(cur_emoji_cat)) {
                        Row(modifier = Modifier.fillMaxWidth().height(EMOJI_BUTTON_SIZE)) {
                            for (k in 0..(it.size - 1))
                            {
                                val emojistr = it[k]
                                val placeholder = "?"
                                var curtext by remember { mutableStateOf(placeholder) }
                                val scope = rememberCoroutineScope()
                                Tooltip(text = if (emojistr.name.isEmpty()) "" else emojistr.name) {
                                    IconButton(modifier = Modifier.width(EMOJI_BUTTON_SIZE).height(EMOJI_BUTTON_SIZE),
                                        onClick = { on_pick(emojistr.char) }
                                    ) {
                                        AppText(text = curtext, fontFamily = NotoEmojiFont, color = AppTheme.colors.chat.emoji_text, fontSize = AppTheme.text.emoji, maxLines = 1)
                                        scope.launch {
                                            delay(EMOJI_GLYPH_SHOW_DELAY_MS)
                                            curtext = emojistr.char
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                VerticalScrollbar(
                    adapter = rememberScrollbarAdapter(listState),
                    modifier = Modifier.fillMaxHeight().align(Alignment.CenterEnd).width(AppTheme.sizes.scrollbar_width)
                )
            }
        }
    }
}

/** All emojis above or below a message. A click outside of it or the key Escape closes it. */
@Composable
fun EmojiPickerPopup(isMyMessage: Boolean, onPick: (String) -> Unit, onDismiss: () -> Unit)
{
    val gap_px = with(LocalDensity.current) { EMOJI_PICKER_GAP.roundToPx() }
    val position = remember(isMyMessage, gap_px) { BesideMessagePosition(isMyMessage, gap_px) }
    Popup(popupPositionProvider = position, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        EmojiPicker(on_pick = onPick)
    }
}

/** Above the message, or below it if there is not enough space. Never outside of the window. */
private class BesideMessagePosition(private val isMyMessage: Boolean, private val gap_px: Int) : PopupPositionProvider
{
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize,
                                   layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset
    {
        var x = anchorBounds.left + gap_px
        if (isMyMessage)
        {
            x = anchorBounds.right - popupContentSize.width - gap_px
        }
        var y = anchorBounds.top - popupContentSize.height - gap_px
        if (y < 0)
        {
            y = anchorBounds.bottom + gap_px
        }
        x = x.coerceAtMost(windowSize.width - popupContentSize.width)
        y = y.coerceAtMost(windowSize.height - popupContentSize.height)
        return IntOffset(x.coerceAtLeast(0), y.coerceAtLeast(0))
    }
}
