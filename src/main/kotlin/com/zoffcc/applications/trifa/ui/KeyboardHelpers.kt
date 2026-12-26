@file:Suppress("LocalVariableName", "FunctionName")

package com.zoffcc.applications.trifa.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import com.zoffcc.applications.trifa.IgnoredErrors

/*
 * Small helpers to use dialogs and forms with the keyboard.
 */

/**
 * Calls [action] when the user presses Enter in a text field with one line.
 */
fun Modifier.on_enter_key(action: () -> Unit): Modifier
{
    return this.onPreviewKeyEvent { event ->
        val is_enter = (event.key == Key.Enter) || (event.key == Key.NumPadEnter)
        if (is_enter && (event.type == KeyEventType.KeyDown))
        {
            action()
        }
        // HINT: true means that nobody else gets this key
        is_enter
    }
}

/**
 * A FocusRequester that gets the focus once, when the dialog opens. Give it
 * to the first text field, so the user can type without a click. With
 * [enabled] false it does nothing.
 */
@Composable
fun remember_first_field_focus(enabled: Boolean = true): FocusRequester
{
    val focus_requester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        try
        {
            if (enabled)
            {
                focus_requester.requestFocus()
            }
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("KeyboardHelpers.kt:remember_first_field_focus", e)
        }
    }
    return focus_requester
}
