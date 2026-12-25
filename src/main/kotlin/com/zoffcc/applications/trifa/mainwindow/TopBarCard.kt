@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

package com.zoffcc.applications.trifa.mainwindow

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.design.AppTheme

/*
 * The top bar is made of cards that stand side by side: the Tox
 * controls, the call area and the device selectors.
 * All cards have the same look, it is defined here.
 */

// the space between the border of a card and the things inside it
val TOP_BAR_CARD_PADDING = 6.dp
// the width of the first card (start button, data folder, Tox ID)
val TOP_BAR_CONTROL_CARD_WIDTH = 316.dp
// buttons and other controls inside a card all have this height
val TOP_BAR_CARD_CONTROL_HEIGHT = 36.dp

/**
 * One card of the top bar: a box with round corners, a thin border and
 * the background of a text field. [modifier] sets its size.
 */
@Composable
fun TopBarCard(modifier: Modifier = Modifier, content: @Composable () -> Unit)
{
    Box(modifier = modifier
        .clip(AppTheme.shapes.card)
        .background(AppTheme.colors.base.text_field_background)
        .border(AppTheme.sizes.border_thin, AppTheme.colors.base.field_border, AppTheme.shapes.card)) {
        content()
    }
}

/**
 * The thin line between two rows of a card.
 */
@Composable
fun TopBarCardDivider()
{
    Box(modifier = Modifier.fillMaxWidth()
        .height(AppTheme.sizes.border_thin)
        .background(AppTheme.colors.base.field_border))
}
