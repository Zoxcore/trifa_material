@file:Suppress("LocalVariableName", "FunctionName", "SpellCheckingInspection", "PackageDirectoryMismatch")

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/*
 * Where the action bar of a message (reply, copy, delete, emoji) is shown.
 *
 *   1. Beside the bubble, in the middle of its height:
 *
 *          [ bubble ] [ bar ]                         [ bar ] [ my bubble ]
 *
 *   2. A long message leaves no free space beside it. Then the bar sits on the top edge:
 *
 *                                                      [ bar ]
 *          [ long bubble ........................................ ]
 *
 *          [ bar ]
 *          [ my long bubble ..................................... ]
 *
 * The bar only floats above the messages. It never changes the size of a bubble or a row.
 */

private val GAP_BESIDE_BUBBLE = 8.dp
// HINT: the bar overlaps the top edge of a long bubble a bit, so that the mouse can move from
//       the bubble to the bar without a gap. It is less than the padding inside of the bubble,
//       so no text is covered
private val OVERLAP_ON_TOP_EDGE = 4.dp

/**
 * Remembers where something is on the screen. Compose fills it in while it draws.
 * It is not a "state", because nothing needs to be drawn again when it changes.
 */
class PlaceOnScreen
{
    var coordinates: LayoutCoordinates? = null

    /** The area of it as seen from [other], or null if it is not on the screen (anymore). */
    fun area_seen_from(other: LayoutCoordinates?): Rect?
    {
        val my_coordinates = coordinates
        if ((my_coordinates == null) || (other == null))
        {
            return null
        }
        if (!my_coordinates.isAttached || !other.isAttached)
        {
            return null
        }
        return other.localBoundingBoxOf(my_coordinates, clipBounds = false)
    }
}

/** The visible part of the message list. MessageList() fills it in. */
val LocalMessageListPlace = staticCompositionLocalOf { PlaceOnScreen() }

/**
 * Finds the place for the top left corner of the bar. All values are pixels, and are seen from
 * the top left corner of the message row (so a value can also be negative).
 *
 * @param list the visible part of the message list, the bar always stays inside of it
 */
fun message_action_bar_place(isMyMessage: Boolean, bubble: Rect, list: Rect, bar: IntSize,
                             gap: Float, overlap: Float): IntOffset
{
    var free_space = list.right - bubble.right
    var x = bubble.right + gap
    if (isMyMessage)
    {
        free_space = bubble.left - list.left
        x = bubble.left - gap - bar.width
    }

    // HINT: a tall picture can be only partly visible, so use the middle of the visible part
    val visible_top = maxOf(bubble.top, list.top)
    val visible_bottom = minOf(bubble.bottom, list.bottom)
    var y = ((visible_top + visible_bottom) / 2) - (bar.height / 2f)

    if (free_space < (bar.width + gap))
    {
        // HINT: the message above is often short and from the same person. So use the other end
        //       of the top edge, then the bar does not cover it
        x = bubble.right - bar.width
        if (isMyMessage)
        {
            x = bubble.left
        }
        y = bubble.top - bar.height + overlap
    }

    // HINT: do not use coerceIn() here, it throws an exception if the list is smaller than the bar
    x = maxOf(minOf(x, list.right - bar.width), list.left)
    y = maxOf(minOf(y, list.bottom - bar.height), list.top)
    return IntOffset(x.roundToInt(), y.roundToInt())
}

/**
 * Puts the [bar] at the right place for a message. It has to be the last child of the Box of
 * the message row.
 */
@Composable
fun BoxScope.PlaceMessageActionBar(isMyMessage: Boolean, bubble_place: PlaceOnScreen,
                                   bar: @Composable () -> Unit)
{
    val list_place = LocalMessageListPlace.current
    Layout(content = bar, modifier = Modifier.matchParentSize()) { measurables, constraints ->
        // HINT: the bar can be higher than a small message, so do not limit its size to the row
        val placeables = measurables.map { it.measure(Constraints()) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            // HINT: there is nothing to do while the bar is hidden
            for (placeable in placeables)
            {
                val row = coordinates
                val row_area = Rect(0f, 0f, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
                val place = message_action_bar_place(
                    isMyMessage = isMyMessage,
                    bubble = bubble_place.area_seen_from(row) ?: row_area,
                    list = list_place.area_seen_from(row) ?: row_area,
                    bar = IntSize(placeable.width, placeable.height),
                    gap = GAP_BESIDE_BUBBLE.toPx(),
                    overlap = OVERLAP_ON_TOP_EDGE.toPx()
                )
                placeable.place(place)
            }
        }
    }
}

/**
 * Tells [onHoverChanged] when the mouse enters or leaves the [content].
 *
 * On the top edge of a long message the bar is outside of the message row. So the row does not
 * know that the mouse is still on the bar, and the bar has to tell it.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun HoverWatcher(onHoverChanged: (Boolean) -> Unit, content: @Composable () -> Unit)
{
    // HINT: when the content is removed under the mouse, there is no "Exit" event
    DisposableEffect(Unit) {
        onDispose { onHoverChanged(false) }
    }
    Box(
        Modifier
            .onPointerEvent(PointerEventType.Enter) { onHoverChanged(true) }
            .onPointerEvent(PointerEventType.Exit) { onHoverChanged(false) }
    ) {
        content()
    }
}
