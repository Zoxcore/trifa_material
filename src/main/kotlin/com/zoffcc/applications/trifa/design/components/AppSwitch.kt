@file:Suppress("FunctionName")

package com.zoffcc.applications.trifa.design.components

import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * The on/off switch of the app. Every screen uses this one, so the look
 * of all switches can be changed here.
 */
@Composable
fun AppSwitch(checked: Boolean,
              onCheckedChange: ((Boolean) -> Unit)?,
              modifier: Modifier = Modifier,
              enabled: Boolean = true)
{
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        // HINT: a switch that is off must still be easy to see
        colors = SwitchDefaults.colors(
            uncheckedThumbColor = AppTheme.colors.base.text_soft,
            uncheckedTrackColor = AppTheme.colors.base.inactive_background,
            uncheckedBorderColor = AppTheme.colors.base.text_soft
        )
    )
}
