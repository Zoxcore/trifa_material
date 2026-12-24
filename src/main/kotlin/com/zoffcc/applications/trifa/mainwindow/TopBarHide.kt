@file:Suppress("FunctionName")

package com.zoffcc.applications.trifa.mainwindow

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.zoffcc.applications.trifa.IgnoredErrors
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.components.AppIconButton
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
    // HINT: AppIconButton shows [contentDescription] as its tooltip
    AppIconButton(
        icon = icon,
        iconSize = AppTheme.sizes.icon_button,
        iconTint = AppTheme.colors.base.icon,
        enabled = enabled,
        contentDescription = tooltip,
        onClick = onToggle
    )
}
