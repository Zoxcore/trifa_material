@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa.design

import DefaultFont
import androidx.compose.material.LocalTextStyle
import androidx.compose.material.MaterialTheme
import androidx.compose.material.ProvideTextStyle
import androidx.compose.material.Typography
import androidx.compose.material.lightColors
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp

/*
 * Gives the Material components (buttons, text fields, dialogs ...) the
 * colors and the font of the current AppLook. Everything that is drawn
 * must be inside AppThemeRoot { }.
 */

/**
 * The colors that the Material 3 components use by themselves (for
 * example the fill color of a button). A new look can replace them.
 */
fun default_material3_colors(): ColorScheme
{
    return lightColorScheme()
}

@Composable
fun AppThemeRoot(content: @Composable () -> Unit)
{
    // HINT: DefaultFont is null when the font files could not be loaded (macOS)
    var typography = MaterialTheme.typography
    val default_font = DefaultFont
    if (default_font != null)
    {
        typography = Typography(defaultFontFamily = default_font)
    }

    androidx.compose.material3.MaterialTheme(colorScheme = AppTheme.look.material3_colors) {
        MaterialTheme(
            typography = typography,
            colors = lightColors(
                surface = AppTheme.colors.base.surface,
                background = AppTheme.colors.base.window_background,
            ),
        ) {
            ProvideTextStyle(LocalTextStyle.current.copy(letterSpacing = 0.sp)) {
                content()
            }
        }
    }
}
