@file:Suppress("FunctionName")

package com.zoffcc.applications.trifa.design.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.zoffcc.applications.trifa.design.AppTheme

/*
 * The buttons of the app. Every screen uses these two, so the look of all
 * buttons can be changed here (shape: AppTheme.shapes.button, fill color:
 * "primary" in AppColors.kt).
 */

/**
 * A filled button. [danger] makes it red, for actions that delete something.
 * [content] is what is inside the button, normally a Text.
 */
@Composable
fun AppButton(onClick: () -> Unit,
              modifier: Modifier = Modifier,
              enabled: Boolean = true,
              danger: Boolean = false,
              content: @Composable RowScope.() -> Unit)
{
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
        modifier = modifier,
        enabled = enabled,
        shape = AppTheme.shapes.button,
        colors = colors,
        content = content
    )
}

/**
 * A button without a fill color, for the less important choice (for example "Cancel").
 */
@Composable
fun AppTextButton(onClick: () -> Unit,
                  modifier: Modifier = Modifier,
                  enabled: Boolean = true,
                  content: @Composable RowScope.() -> Unit)
{
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = AppTheme.shapes.button,
        content = content
    )
}
