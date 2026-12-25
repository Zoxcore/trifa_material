@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Scrolls the message list with the Page Up and Page Down keys.
 *
 * HINT: Compose can do that too, but a key that is held down sends about
 *       25 key presses per second. Compose scrolls one page for each of
 *       them, also when that takes longer than the time between two
 *       presses. Then the presses pile up: the window has no time to
 *       draw, and the list goes on scrolling after the key is released.
 *
 *       Here the next page only comes when the page before it was drawn.
 *       The key presses in between are left out.
 */
class PageKeyScroller(private val listState: LazyListState, private val scope: CoroutineScope)
{
    // true from the start of a scroll until the list was drawn again
    private var busy = false

    /**
     * Returns true if the key was used here. Has to be called for every
     * key press in the list, before the list itself gets the key.
     */
    fun handle_key(event: KeyEvent): Boolean
    {
        val with_other_key = event.isCtrlPressed || event.isAltPressed || event.isMetaPressed || event.isShiftPressed
        if ((event.type != KeyEventType.KeyDown) || with_other_key)
        {
            return false
        }
        when (event.key)
        {
            Key.PageUp ->
            {
                scroll_one_page(-1)
            }
            Key.PageDown ->
            {
                scroll_one_page(1)
            }
            else ->
            {
                return false
            }
        }
        return true
    }

    // HINT: direction is -1 for up and 1 for down
    private fun scroll_one_page(direction: Int)
    {
        if (busy)
        {
            return
        }
        busy = true
        scope.launch {
            try
            {
                val page_height = listState.layoutInfo.viewportSize.height
                // HINT: "UserInput" stops an automatic scroll that is running,
                //       the same as turning the mouse wheel does
                listState.scroll(MutatePriority.UserInput) {
                    scrollBy((direction * page_height).toFloat())
                    // wait for the next picture of the window
                    withFrameNanos { }
                }
            }
            finally
            {
                busy = false
            }
        }
    }
}
