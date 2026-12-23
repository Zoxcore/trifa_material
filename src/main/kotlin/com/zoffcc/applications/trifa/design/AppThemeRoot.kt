@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa.design

import DefaultFont
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/*
 * Gives the Material components (buttons, text fields, dialogs ...) the
 * colors and the font of the current AppLook. Everything that is drawn
 * must be inside AppThemeRoot { }.
 */

/**
 * The colors that the Material 3 components use by themselves (for
 * example the fill color of a button), made from the colors of a look.
 * [is_light] chooses the light or the dark Material 3 colors for
 * everything that the look does not name.
 */
fun material3_colors_from(colors: AppColors, is_light: Boolean): ColorScheme
{
    if (is_light)
    {
        return lightColorScheme(
            primary = colors.base.primary,
            onPrimary = colors.base.on_primary,
            background = colors.base.window_background,
            onBackground = colors.base.text
        )
    }
    return darkColorScheme(
        primary = colors.base.primary,
        onPrimary = colors.base.on_primary,
        background = colors.base.window_background,
        onBackground = colors.base.text
    )
}

@Composable
fun AppThemeRoot(content: @Composable () -> Unit)
{
    MaterialTheme(
        colorScheme = AppTheme.look.material3_colors,
        typography = app_typography(),
        content = content
    )
}

/**
 * The Material 3 text styles with the font of the app. The letters are
 * not spread out, and the body text has no fixed line height.
 */
private fun app_typography(): Typography
{
    // HINT: DefaultFont is null when the font files could not be loaded (macOS)
    val font: FontFamily? = DefaultFont
    val standard = Typography()
    return Typography(
        displayLarge = app_text_style(standard.displayLarge, font, standard.displayLarge.lineHeight),
        displayMedium = app_text_style(standard.displayMedium, font, standard.displayMedium.lineHeight),
        displaySmall = app_text_style(standard.displaySmall, font, standard.displaySmall.lineHeight),
        headlineLarge = app_text_style(standard.headlineLarge, font, standard.headlineLarge.lineHeight),
        headlineMedium = app_text_style(standard.headlineMedium, font, standard.headlineMedium.lineHeight),
        headlineSmall = app_text_style(standard.headlineSmall, font, standard.headlineSmall.lineHeight),
        titleLarge = app_text_style(standard.titleLarge, font, standard.titleLarge.lineHeight),
        titleMedium = app_text_style(standard.titleMedium, font, standard.titleMedium.lineHeight),
        titleSmall = app_text_style(standard.titleSmall, font, standard.titleSmall.lineHeight),
        bodyLarge = app_text_style(standard.bodyLarge, font, TextUnit.Unspecified),
        bodyMedium = app_text_style(standard.bodyMedium, font, TextUnit.Unspecified),
        bodySmall = app_text_style(standard.bodySmall, font, TextUnit.Unspecified),
        labelLarge = app_text_style(standard.labelLarge, font, standard.labelLarge.lineHeight),
        labelMedium = app_text_style(standard.labelMedium, font, standard.labelMedium.lineHeight),
        labelSmall = app_text_style(standard.labelSmall, font, standard.labelSmall.lineHeight)
    )
}

private fun app_text_style(standard: TextStyle, font: FontFamily?, line_height: TextUnit): TextStyle
{
    return standard.copy(fontFamily = font, letterSpacing = 0.sp, lineHeight = line_height)
}
