@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa.design.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.useResource
import com.zoffcc.applications.trifa.IgnoredErrors
import com.zoffcc.applications.trifa.design.AppTheme

/**
 * What is behind the messages of a chat. The current look decides:
 * one picture that fills the area, or a color with a small pattern
 * picture that is repeated all over it (AppTheme.look.chat_background).
 */
@Composable
fun AppChatBackground(modifier: Modifier = Modifier)
{
    val background = AppTheme.look.chat_background
    val picture = background.picture
    if (picture != null)
    {
        Image(painterResource(picture), modifier = modifier, contentDescription = null, contentScale = ContentScale.Crop)
        return
    }

    val pattern_tile = background.pattern_tile
    val pattern = remember(pattern_tile) { load_pattern_tile(pattern_tile) }
    var area_modifier = modifier.background(background.color)
    if (pattern != null)
    {
        val pattern_brush = remember(pattern) { ShaderBrush(ImageShader(pattern, TileMode.Repeated, TileMode.Repeated)) }
        area_modifier = area_modifier.background(pattern_brush)
    }
    Box(modifier = area_modifier)
}

/**
 * Loads the pattern picture from the resources of the app. Returns null
 * if there is none or it can not be loaded. Never throws.
 */
private fun load_pattern_tile(resource_name: String?): ImageBitmap?
{
    if (resource_name == null)
    {
        return null
    }
    try
    {
        return useResource(resource_name) { loadImageBitmap(it) }
    }
    catch (e: Exception)
    {
        IgnoredErrors.log("AppChatBackground.kt:load_pattern_tile", e)
        return null
    }
}
