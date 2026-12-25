@file:Suppress("FunctionName")

package com.zoffcc.applications.trifa.mainwindow

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.zoffcc.applications.trifa.IgnoredErrors
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.ui.Tooltip
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import global_prefs

/*
 * The user can hide most of the top bar, so that the chat has more room.
 * Only the start/stop button and the state buttons stay. The choice is
 * saved in the preferences (not in the database), so it also works
 * before the database is unlocked.
 *
 *     top_bar_hidden_pref()       reads the saved choice
 *     save_top_bar_hidden_pref()  saves the choice
 *     TopBarHideButton            the small arrow button that switches it
 *     animated_top_bar_open_state makes hiding and showing smooth
 *
 * While a call is running or coming in the top bar is always shown in
 * full, because the call buttons are in it (see TrifaMain.kt).
 */

// HINT: the setting that remembers if the top bar is hidden
private const val PREF_TOP_BAR_HIDDEN = "main.top_bar_hidden"

/**
 * Returns true if the user has hidden the top bar. Never throws.
 */
fun top_bar_hidden_pref(): Boolean
{
    try
    {
        return global_prefs.getBoolean(PREF_TOP_BAR_HIDDEN, false)
    }
    catch (e: Exception)
    {
        IgnoredErrors.log("TopBarHide.kt:top_bar_hidden_pref", e)
    }
    return false
}

/**
 * Remembers if the user has hidden the top bar. Never throws.
 */
fun save_top_bar_hidden_pref(hidden: Boolean)
{
    try
    {
        global_prefs.putBoolean(PREF_TOP_BAR_HIDDEN, hidden)
    }
    catch (e: Exception)
    {
        IgnoredErrors.log("TopBarHide.kt:save_top_bar_hidden_pref", e)
    }
}

// HINT: the parts that fade with the top bar never get fainter than
//       this. So faint that nobody can see them, but they still get painted
const val TOP_BAR_MIN_ALPHA = 0.02f
// how long hiding or showing the top bar takes
private const val TOP_BAR_HIDE_ANIMATION_MS = 250

/**
 * How far the top bar is open right now.
 */
class TopBarOpenState(
    // the height of the top bar at this moment
    val height: Dp,
    // HINT: 0.0 (only the small bar) to 1.0 (fully open)
    val open_fraction: Float,
    // HINT: true while the parts of the full top bar have to be drawn.
    //       That is also the case while the bar is still closing
    val show_full_content: Boolean
)

/**
 * Changes the height of the top bar step by step between [small_height]
 * and [full_height], so that hiding and showing it looks smooth.
 * With [show_full] true the bar opens, with false it closes.
 *
 * While the bar closes its parts stay until the bar has reached the
 * small height. They only get covered more and more, like by a curtain.
 *
 * Opening has two steps. First the parts of the full bar are drawn
 * while the bar is still small, that takes a moment. Only one picture
 * later the height starts to grow. Without the first step the bar would
 * stand still for that moment and then jump.
 */
@Composable
fun animated_top_bar_open_state(show_full: Boolean, full_height: Dp, small_height: Dp): TopBarOpenState
{
    // HINT: true as soon as the parts of the full bar had time to be drawn.
    //       At the start of the app nothing has to wait
    var full_content_is_drawn by remember { mutableStateOf(show_full) }
    LaunchedEffect(show_full) {
        if (show_full)
        {
            // wait for the next picture of the window
            withFrameNanos { }
            full_content_is_drawn = true
        }
        else
        {
            full_content_is_drawn = false
        }
    }
    var target_height = small_height
    if (show_full && full_content_is_drawn)
    {
        target_height = full_height
    }
    val height by animateDpAsState(
        targetValue = target_height,
        animationSpec = tween(durationMillis = TOP_BAR_HIDE_ANIMATION_MS)
    )
    var open_fraction = 0f
    if (show_full)
    {
        open_fraction = 1f
    }
    // HINT: no division if both heights are the same
    if (full_height > small_height)
    {
        open_fraction = ((height - small_height) / (full_height - small_height)).coerceIn(0f, 1f)
    }
    return TopBarOpenState(
        height = height,
        open_fraction = open_fraction,
        // HINT: "show_full" draws the parts before the bar starts to open
        show_full_content = (show_full || (open_fraction > 0f))
    )
}

/**
 * The small arrow button that hides the top bar or shows it again.
 * With [enabled] false (a call is active) a click does nothing.
 * It only uses its parameters.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TopBarHideButton(hidden: Boolean, enabled: Boolean, onToggle: () -> Unit)
{
    var tooltip = i18n("ui.topbar.hide")
    var icon: ImageVector = Icons.Filled.KeyboardArrowUp
    if (hidden)
    {
        tooltip = i18n("ui.topbar.show")
        icon = Icons.Filled.KeyboardArrowDown
    }
    var icon_tint = AppTheme.colors.base.icon
    if (!enabled)
    {
        icon_tint = AppTheme.colors.base.text_soft
    }
    // HINT: a square box as high as the buttons next to it
    Tooltip(text = tooltip) {
        Box(modifier = Modifier.size(TOP_BAR_CARD_CONTROL_HEIGHT)
            .clip(AppTheme.shapes.button)
            .clickable(enabled = enabled, onClick = onToggle),
            contentAlignment = Alignment.Center) {
            Icon(
                modifier = Modifier.size(AppTheme.sizes.icon_button),
                imageVector = icon,
                tint = icon_tint,
                contentDescription = tooltip)
        }
    }
}
