@file:Suppress("PropertyName")

package com.zoffcc.applications.trifa.design

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The free space between and around the parts of the UI: paddings, gaps
 * and spacers. The UI reads a space like this:
 *
 *     Modifier.padding(AppTheme.spacing.small)
 *     Spacer(Modifier.height(AppTheme.spacing.large))
 *
 * Change a value here and every space of that step follows, so a look
 * can be made more compact or more roomy in one place.
 *
 * (A space that only one part needs is a named constant in the file of
 * that part. No space at all is written as 0.dp)
 */
class AppSpacing(
    // ---- the main steps ----
    val tiny: Dp = 2.dp,
    val extra_small: Dp = 4.dp,
    val small: Dp = 8.dp,
    val medium: Dp = 12.dp,
    val large: Dp = 16.dp,
    val extra_large: Dp = 24.dp,
    val huge: Dp = 32.dp,

    // ---- steps in between ----
    // HINT: the UI uses these today. A redesign should try to replace
    //       them by the main steps, so that fewer different spaces remain
    val hairline: Dp = 1.dp,
    val tiny_plus: Dp = 3.dp,
    val extra_small_plus: Dp = 5.dp,
    val small_minus: Dp = 6.dp,
    val small_plus: Dp = 10.dp,
    val medium_plus: Dp = 14.dp,
    val large_minus: Dp = 15.dp,
    val large_plus: Dp = 20.dp,
    val extra_large_plus: Dp = 30.dp
)
