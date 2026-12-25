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
import androidx.compose.foundation.ExperimentalFoundationApi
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
