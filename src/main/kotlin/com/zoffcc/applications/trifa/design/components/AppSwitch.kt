@file:Suppress("FunctionName")

package com.zoffcc.applications.trifa.design.components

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
        enabled = enabled
    )
}
