@file:Suppress("LocalVariableName")

package com.zoffcc.applications.trifa.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/*
 * Keeps the position of a list (friends, groups) while another screen is shown.
 *
 * The list can change in that time: rows can be sorted again, added or
 * removed. So a scroll position alone does not help. Instead we remember which
 * rows were visible, and how far each one was from the top of the list.
 * When the list comes back, one of these rows is put at the same place again:
 * the selected row if it was visible, or else the one at the top.
 *
 * If the list was at the very top it stays there. So the user can see friends
 * that came online, they are sorted to the top.
 */

/** A row that was visible, and its distance from the top of the list in pixels. */
private class VisibleRow(val key: Any, val distance_from_top: Int)

/** This must be remembered by a screen that stays while the list is gone. */
class ListPosition
{
    // HINT: the best row to find the old position again is the first one
    private var visible_rows: List<VisibleRow> = emptyList()
    private var was_at_the_very_top = true

    /** Call this when the list goes away. */
    fun save(list_state: LazyListState, selected_key: Any?)
    {
        was_at_the_very_top = !list_state.canScrollBackward
        val rows = list_state.layoutInfo.visibleItemsInfo.map { VisibleRow(it.key, it.offset) }
        // HINT: the selected row is the one the user cares about most, so it comes first.
        //       The others stay in their order, from top to bottom
        visible_rows = rows.sortedByDescending { it.key == selected_key }
    }

    /** Call this when the list comes back. [keys] are the keys of all rows it has now. */
    fun restore(keys: List<Any>): LazyListState
    {
        if (was_at_the_very_top)
        {
            return LazyListState()
        }
        for (row in visible_rows)
        {
            val index = keys.indexOf(row.key)
            if (index >= 0)
            {
                // HINT: the offset says how much of the row is hidden above the top of the
                //       list, so it is negative when the row is further down
                return LazyListState(
                    firstVisibleItemIndex = index,
                    firstVisibleItemScrollOffset = -row.distance_from_top
                )
            }
        }
        // none of the rows is there anymore
        return LazyListState()
    }
}

/** The scroll state for a list that keeps its position in [position]. */
@Composable
fun rememberListStateWithPosition(position: ListPosition, keys: List<Any>, selected_key: Any?): LazyListState
{
    val list_state = remember { position.restore(keys) }
    val current_selected_key by rememberUpdatedState(selected_key)
    DisposableEffect(Unit) {
        onDispose {
            position.save(list_state, current_selected_key)
        }
    }
    return list_state
}
