@file:Suppress("PropertyName", "LocalVariableName")

package com.zoffcc.applications.trifa.design

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/*
 * The text styles of the app. A style is complete: size, weight and line
 * height. The UI reads a style like this:
 *
 *     AppText("Settings", style = AppTheme.type.page_title)
 *
 * (AppTheme.text.small and its friends in AppText.kt are only sizes, for
 * a text that changes one thing of its style.)
 *
 * The values are the standard styles of Material 3 without extra space
 * between the letters. The body styles have no fixed line height.
 * Material 3 components (buttons, text fields, menus) use the same
 * styles, see AppThemeRoot.kt
 *
 * To change a style, give another one to a look:
 *
 *     type = AppTextStyles(page_title = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold))
 */

private val MATERIAL3_STANDARD = Typography()

private fun without_letter_spacing(style: TextStyle): TextStyle
{
    return style.copy(letterSpacing = 0.sp)
}

private fun body_style(style: TextStyle): TextStyle
{
    return style.copy(letterSpacing = 0.sp, lineHeight = TextUnit.Unspecified)
}

class AppTextStyles(
    // the headline of a page: "Settings", "Tox Profiler" (28 sp)
    val page_title: TextStyle = without_letter_spacing(MATERIAL3_STANDARD.headlineMedium),
    // the headline of a dialog (24 sp)
    val dialog_title: TextStyle = without_letter_spacing(MATERIAL3_STANDARD.headlineSmall),
    // a headline inside a page or a dialog (22 sp)
    val section_title: TextStyle = without_letter_spacing(MATERIAL3_STANDARD.titleLarge),
    // a small headline, a little bolder than body text (16 sp, medium weight)
    val subtitle: TextStyle = without_letter_spacing(MATERIAL3_STANDARD.titleMedium),
    // normal text of lists, messages and text fields (16 sp)
    val body_large: TextStyle = body_style(MATERIAL3_STANDARD.bodyLarge),
    // normal text of dialogs (14 sp)
    val body: TextStyle = body_style(MATERIAL3_STANDARD.bodyMedium),
    // small notes and error texts (12 sp)
    val body_small: TextStyle = body_style(MATERIAL3_STANDARD.bodySmall),
    // the text on a button (14 sp, medium weight)
    val button: TextStyle = without_letter_spacing(MATERIAL3_STANDARD.labelLarge),
    // the number in a small badge (11 sp, medium weight)
    val badge: TextStyle = without_letter_spacing(MATERIAL3_STANDARD.labelSmall)
)
{
    // HINT: the styles with a font are made once and kept
    private var styles_with_font: AppTextStyles? = null
    private var font_of_styles_with_font: FontFamily? = null

    /**
     * The same styles, drawn with [font]. With null the styles stay as
     * they are (the font files could not be loaded).
     */
    fun with_font(font: FontFamily?): AppTextStyles
    {
        if (font == null)
        {
            return this
        }
        var result = styles_with_font
        if ((result == null) || (font_of_styles_with_font !== font))
        {
            result = AppTextStyles(
                page_title = page_title.copy(fontFamily = font),
                dialog_title = dialog_title.copy(fontFamily = font),
                section_title = section_title.copy(fontFamily = font),
                subtitle = subtitle.copy(fontFamily = font),
                body_large = body_large.copy(fontFamily = font),
                body = body.copy(fontFamily = font),
                body_small = body_small.copy(fontFamily = font),
                button = button.copy(fontFamily = font),
                badge = badge.copy(fontFamily = font)
            )
            styles_with_font = result
            font_of_styles_with_font = font
        }
        return result
    }
}
