@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

package com.zoffcc.applications.trifa.lists

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The group list and the peer list can be made narrow with the arrow
 * button of the sidebar. This file makes that change smooth in both
 * directions.
 *
 * The column changes its width step by step. The list inside is not
 * squeezed, the column only shows the left part of it, like a curtain
 * that is pulled over the list:
 *
 *     getting narrow: the wide rows stay until the column has reached
 *                     its narrow width, only then the narrow rows come
 *     getting wide:   the wide rows come at once and are uncovered
 */

// how long the change of the width takes
private const val LIST_COLLAPSE_ANIMATION_MS = 250
// HINT: the narrow rows come when the column is this close to its
//       narrow width. A width that is animated may stop a hair before
//       its target, so this must not be zero
private val LIST_NARROW_ROWS_TOLERANCE = 1.dp

/**
 * A column that changes smoothly between [expanded_width] and
 * [collapsed_width]. [content] draws the list, it is told if it has to
 * draw its narrow rows now. The list must set its own width (wide or
 * narrow), it is never squeezed.
 */
@Composable
fun CollapsibleListColumn(collapsed: Boolean,
                          expanded_width: Dp,
                          collapsed_width: Dp,
                          content: @Composable (show_narrow_rows: Boolean) -> Unit)
{
    var target_width = expanded_width
    if (collapsed)
    {
        target_width = collapsed_width
    }
    val column_width by animateDpAsState(
        targetValue = target_width,
        animationSpec = tween(durationMillis = LIST_COLLAPSE_ANIMATION_MS)
    )
    val column_is_narrow = (column_width <= collapsed_width + LIST_NARROW_ROWS_TOLERANCE)
    val show_narrow_rows = collapsed && column_is_narrow
    // HINT: clipToBounds cuts off the part of the list that does not fit.
    //       wrapContentWidth lets the list keep its own width and puts
    //       its left edge at the left edge of the column
    Box(modifier = Modifier.fillMaxHeight()
        .width(column_width)
        .clipToBounds()
        .wrapContentWidth(align = Alignment.Start, unbounded = true)) {
        content(show_narrow_rows)
    }
}
