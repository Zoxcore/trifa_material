@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa.design

import DefaultFont
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/*
 * The look of the app in one place.
 *
 *     AppTheme.colors.chat.my_message      a color      (AppColors.kt)
 *     AppTheme.type.page_title             a text style (AppTextStyles.kt)
 *     AppTheme.text.small                  a text size  (AppText.kt)
 *     AppTheme.shapes.large                a shape      (AppShapes.kt)
 *     AppTheme.sizes.contact_column_width  a size       (AppSizes.kt)
 *     AppTheme.spacing.small               a free space (AppSpacing.kt)
 *
 * An AppLook is one complete look. The looks of the app are DEFAULT_LOOK
 * and DARK_LOOK (AppLooks.kt). To add another one, make an AppLook and call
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
    // HINT: the name is saved in the settings, do not change it later
    val name: String,
    // HINT: what the user sees in the list of looks
    val display_name: String,
    // HINT: false for a dark look. Some charts pick other colors then
    val is_light: Boolean = true,
    val colors: AppColors = AppColors(),
    val text: AppTextSizes = AppTextSizes(),
    val type: AppTextStyles = AppTextStyles(),
    val shapes: AppShapes = AppShapes(),
    val sizes: AppSizes = AppSizes(),
    val spacing: AppSpacing = AppSpacing(),
    val material3_colors: ColorScheme = material3_colors_from(colors, is_light),
    val chat_background: ChatBackgroundLook = ChatBackgroundLook()
)

/**
 * What is behind the messages of a chat.
 * Either [picture] (a picture from the resources that fills the area), or,
 * if [picture] is null, [color] with [pattern_tile] repeated all over it.
 * The pattern pictures are made by tools/recreate_chat_wallpaper.sh
 */
class ChatBackgroundLook(
    val picture: String? = "background.jpg",
    val color: Color = Color.Transparent,
    val pattern_tile: String? = null
)

val DEFAULT_LOOK = AppLook(name = "light", display_name = "Light")

object AppTheme
{
    private var current_look by mutableStateOf(DEFAULT_LOOK)

    val look: AppLook
        get() = current_look

    val colors: AppColors
        get() = current_look.colors

    val text: AppTextSizes
        get() = current_look.text

    // HINT: the text styles with the font of the app (DefaultFont is
    //       loaded at the start, it is null when the font files are missing)
    val type: AppTextStyles
        get() = current_look.type.with_font(DefaultFont)

    val shapes: AppShapes
        get() = current_look.shapes

    val sizes: AppSizes
        get() = current_look.sizes

    val spacing: AppSpacing
        get() = current_look.spacing

    /**
     * Switches the whole app to another look.
     */
    fun use_look(new_look: AppLook)
    {
        current_look = new_look
    }
}
