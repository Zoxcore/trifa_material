@file:Suppress("PropertyName")

package com.zoffcc.applications.trifa.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * How round the corners are. The UI reads a shape like this:
 *
 *     shape = AppTheme.shapes.large
 *
 * Change a value here and every corner of that kind follows.
 */
class AppShapes(
    val corner_tiny: Dp = 2.dp,
    val corner_small: Dp = 4.dp,
    val corner_medium: Dp = 8.dp,
    val corner_medium_plus: Dp = 10.dp,
    val corner_large: Dp = 12.dp,
    val corner_extra_large: Dp = 16.dp,
    val corner_sheet: Dp = 24.dp,
    val corner_dialog: Dp = 16.dp
)
{
    // small marks and bars
    val tiny = RoundedCornerShape(corner_tiny)
    val small = RoundedCornerShape(corner_small)
    val medium = RoundedCornerShape(corner_medium)
    // boxes with a thin border (video boxes, emoji suggestions)
    val medium_plus = RoundedCornerShape(corner_medium_plus)
    // buttons, text fields, small cards
    val large = RoundedCornerShape(corner_large)
    val extra_large = RoundedCornerShape(corner_extra_large)
    val sheet = RoundedCornerShape(corner_sheet)
    val dialog = RoundedCornerShape(corner_dialog)
    // every AppButton and AppTextButton
    val button = RoundedCornerShape(corner_medium_plus)
    // every text field and every selector
    val field = RoundedCornerShape(corner_medium_plus)
    // a card that holds a group of rows (settings, forms)
    val card = RoundedCornerShape(corner_large)
    // fully round ends
    val pill = RoundedCornerShape(percent = 50)
}
