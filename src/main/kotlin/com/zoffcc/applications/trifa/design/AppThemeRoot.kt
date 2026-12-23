@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa.design

import androidx.compose.foundation.LocalScrollbarStyle
import androidx.compose.foundation.defaultScrollbarStyle
import androidx.compose.runtime.CompositionLocalProvider
import DefaultFont
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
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
        typography = app_typography()
    ) {
        // HINT: every VerticalScrollbar inside gets the scrollbar colors of the look.
        //       All other values are the standard ones of Compose
        val scrollbar_style = defaultScrollbarStyle().copy(
            unhoverColor = AppTheme.colors.base.scrollbar,
            hoverColor = AppTheme.colors.base.scrollbar_hover
        )
        CompositionLocalProvider(LocalScrollbarStyle provides scrollbar_style) {
            content()
        }
    }
}

/**
 * The text styles that the Material 3 components use by themselves (for
 * example the text of a button). The styles that the app has a name for
 * come from AppTheme.type, the others are the Material 3 standard with
 * the font of the app.
 */
private fun app_typography(): Typography
{
    // HINT: DefaultFont is null when the font files could not be loaded (macOS)
    val font: FontFamily? = DefaultFont
    val standard = Typography()
    val type = AppTheme.type
    return Typography(
        displayLarge = standard_text_style(standard.displayLarge, font),
        displayMedium = standard_text_style(standard.displayMedium, font),
        displaySmall = standard_text_style(standard.displaySmall, font),
        headlineLarge = standard_text_style(standard.headlineLarge, font),
        headlineMedium = type.page_title,
        headlineSmall = type.dialog_title,
        titleLarge = type.section_title,
        titleMedium = type.subtitle,
        titleSmall = standard_text_style(standard.titleSmall, font),
        bodyLarge = type.body_large,
        bodyMedium = type.body,
        bodySmall = type.body_small,
        labelLarge = type.button,
        labelMedium = standard_text_style(standard.labelMedium, font),
        labelSmall = type.badge
    )
}

private fun standard_text_style(standard: TextStyle, font: FontFamily?): TextStyle
{
    return standard.copy(fontFamily = font, letterSpacing = 0.sp)
}
