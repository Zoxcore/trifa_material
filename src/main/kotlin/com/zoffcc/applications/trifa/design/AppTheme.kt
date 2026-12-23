@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa.design

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/*
 * The look of the app in one place.
 *
 *     AppTheme.colors.chat.my_message      a color      (AppColors.kt)
 *     AppTheme.text.small                  a text size  (AppText.kt)
 *     AppTheme.shapes.large                a shape      (AppShapes.kt)
 *     AppTheme.sizes.contact_column_width  a size       (AppSizes.kt)
 *
 * An AppLook is one complete look. The app has one look, DEFAULT_LOOK. To add a
 * second one (for example a dark look), make another AppLook and call
 *
 *     AppTheme.use_look(my_dark_look)
 *
 * Everything on screen is then drawn again with the new look. This works
 * because the current look is kept in a Compose state.
 *
 * AppTheme can be read from any code, also outside of @Composable functions.
 */

/**
 * One complete look of the app.
 */
class AppLook(
    val name: String,
    // HINT: false for a dark look. Some charts pick other colors then
    val is_light: Boolean = true,
    val colors: AppColors = AppColors(),
    val text: AppTextSizes = AppTextSizes(),
    val shapes: AppShapes = AppShapes(),
    val sizes: AppSizes = AppSizes(),
    val material3_colors: ColorScheme = material3_colors_from(colors, is_light)
)

val DEFAULT_LOOK = AppLook(name = "light")

object AppTheme
{
    private var current_look by mutableStateOf(DEFAULT_LOOK)

    val look: AppLook
        get() = current_look

    val colors: AppColors
        get() = current_look.colors

    val text: AppTextSizes
        get() = current_look.text

    val shapes: AppShapes
        get() = current_look.shapes

    val sizes: AppSizes
        get() = current_look.sizes

    /**
     * Switches the whole app to another look.
     */
    fun use_look(new_look: AppLook)
    {
        current_look = new_look
    }
}
