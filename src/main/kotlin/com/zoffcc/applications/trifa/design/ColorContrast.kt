@file:Suppress("FunctionName")

package com.zoffcc.applications.trifa.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/*
 * Helpers to check if a text color can be read on a background color.
 * Use them when you choose colors for a new look.
 */

// HINT: the smallest contrast for normal text in the WCAG 2 rules, level AA
const val MIN_TEXT_CONTRAST = 4.5

/**
 * The contrast between 2 colors as the WCAG 2 rules define it:
 * 1.0 (no contrast, same color) up to 21.0 (black on white).
 */
fun contrast_ratio(color_a: Color, color_b: Color): Double
{
    val luminance_a = color_a.luminance().toDouble()
    val luminance_b = color_b.luminance().toDouble()
    val lighter = maxOf(luminance_a, luminance_b)
    val darker = minOf(luminance_a, luminance_b)
    return (lighter + 0.05) / (darker + 0.05)
}

/**
 * True if text in [text_color] can be read on [background].
 */
fun is_readable_text(text_color: Color, background: Color): Boolean
{
    return contrast_ratio(text_color, background) >= MIN_TEXT_CONTRAST
}
