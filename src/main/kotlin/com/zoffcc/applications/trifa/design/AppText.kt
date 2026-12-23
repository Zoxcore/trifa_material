@file:Suppress("PropertyName")

package com.zoffcc.applications.trifa.design

import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/*
 * The text sizes of the app, from smallest to largest. The UI reads a
 * size like this:
 *
 *     fontSize = AppTheme.text.small
 *
 * Change a value here and every text of that size follows.
 */
class AppTextSizes(
    val micro: TextUnit = 8.sp,
    val tiny: TextUnit = 9.sp,
    val very_small: TextUnit = 10.sp,
    val small: TextUnit = 11.sp,
    val caption: TextUnit = 12.sp,
    val body_small: TextUnit = 13.sp,
    val body: TextUnit = 14.sp,
    val body_plus: TextUnit = 15.sp,
    val body_large: TextUnit = 16.sp,
    val subtitle: TextUnit = 18.sp,
    val title_small: TextUnit = 20.sp,
    val title: TextUnit = 22.sp,
    // one emoji in the emoji popup
    val emoji: TextUnit = 30.sp
)
