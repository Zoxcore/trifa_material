@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa.design

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/*
 * The look of the app in one place.
 *
 *     AppTheme.colors.chat.my_message      a color
 *
 * An AppLook is one complete look (today: only colors, text styles,
 * shapes and sizes follow). The app has one look, DEFAULT_LOOK. To add a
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
    val colors: AppColors = AppColors()
)

val DEFAULT_LOOK = AppLook(name = "light")

object AppTheme
{
    private var current_look by mutableStateOf(DEFAULT_LOOK)

    val look: AppLook
        get() = current_look

    val colors: AppColors
        get() = current_look.colors

    /**
     * Switches the whole app to another look.
     */
    fun use_look(new_look: AppLook)
    {
        current_look = new_look
    }
}
