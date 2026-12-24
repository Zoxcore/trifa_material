@file:Suppress("FunctionName")

package com.zoffcc.applications.trifa.design.components

import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import com.zoffcc.applications.trifa.design.AppTheme

/*
 * The buttons of the app. Every screen uses these two, so the look of all
 * buttons can be changed here (shape: AppTheme.shapes.button, height:
 * AppTheme.sizes.button_height, fill color: "primary" in AppColors.kt).
 *
 *   AppButton      the main action, filled with the main color
 *   AppTextButton  the second choice, with a soft fill ("Cancel")
 */

/**
 * A filled button. [danger] makes it red, for actions that delete something.
 * [round] gives it fully round ends, for a button that floats over other
 * content (for example "Load Older Messages" over the chat background).
 * [content] is what is inside the button, normally a Text.
 */
@Composable
fun AppButton(onClick: () -> Unit,
              modifier: Modifier = Modifier,
              enabled: Boolean = true,
              danger: Boolean = false,
              round: Boolean = false,
              content: @Composable RowScope.() -> Unit)
{
    var shape: Shape = AppTheme.shapes.button
    if (round)
    {
        shape = AppTheme.shapes.pill
    }
    var colors = ButtonDefaults.buttonColors()
    if (danger)
    {
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError
        )
    }
    Button(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = AppTheme.sizes.button_height),
        enabled = enabled,
        shape = shape,
        colors = colors,
        content = content
    )
}

/**
 * A button with a soft fill and a thin border, for the less important
 * choice (for example "Cancel"). Same shape and height as AppButton.
 */
@Composable
fun AppTextButton(onClick: () -> Unit,
                  modifier: Modifier = Modifier,
                  enabled: Boolean = true,
                  content: @Composable RowScope.() -> Unit)
{
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = AppTheme.sizes.button_height),
        enabled = enabled,
        shape = AppTheme.shapes.button,
        border = BorderStroke(AppTheme.sizes.border_thin, MaterialTheme.colorScheme.outlineVariant),
        content = content
    )
}
