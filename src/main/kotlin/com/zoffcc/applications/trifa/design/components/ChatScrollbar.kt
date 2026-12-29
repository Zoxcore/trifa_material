@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa.design.components

import androidx.compose.foundation.LocalScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.design.AppTheme

/**
 * The scrollbar of a chat. The user can choose any picture as the chat
 * background, so the knob has a thin line around it: on every picture
 * either the knob or the line can be seen.
 *
 * HINT: the standard scrollbar of Compose can not draw a line around its knob.
 *       So there are two of them, exactly on top of each other: the one
 *       behind has the color of the line, the one in front has a knob that is
 *       a bit smaller on all sides. Only the one in front gets the mouse.
 */
@Composable
fun ChatScrollbar(list_state: LazyListState, interaction_source: MutableInteractionSource, modifier: Modifier = Modifier)
{
    val colors = AppTheme.colors.base
    val adapter = rememberScrollbarAdapter(list_state)

    Box(modifier) {
        VerticalScrollbar(
            adapter = adapter,
            modifier = Modifier.fillMaxHeight(),
            style = LocalScrollbarStyle.current.copy(
                shape = KnobShape(space = 0.dp),
                unhoverColor = colors.chat_scrollbar_line,
                hoverColor = colors.chat_scrollbar_line
            )
        )
        VerticalScrollbar(
            adapter = adapter,
            modifier = Modifier.fillMaxHeight(),
            style = LocalScrollbarStyle.current.copy(
                shape = KnobShape(space = AppTheme.sizes.border_thin),
                unhoverColor = colors.chat_scrollbar,
                hoverColor = colors.chat_scrollbar_hover
            ),
            interactionSource = interaction_source
        )
    }
}

/** A knob with round ends, with some empty [space] on all sides. */
private data class KnobShape(val space: Dp) : Shape
{
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline
    {
        // HINT: never more than half of the knob, so it can not get a size below 0
        val space_px = with(density) { space.toPx() }.coerceAtMost(size.minDimension / 2f)
        val width = size.width - (2f * space_px)
        return Outline.Rounded(
            RoundRect(
                left = space_px,
                top = space_px,
                right = size.width - space_px,
                bottom = size.height - space_px,
                cornerRadius = CornerRadius(width / 2f)
            )
        )
    }
}
