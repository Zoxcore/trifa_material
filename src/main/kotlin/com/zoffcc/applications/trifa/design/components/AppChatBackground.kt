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
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.times
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import androidx.compose.ui.res.useResource
import com.zoffcc.applications.trifa.IgnoredErrors
import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.painter.BitmapPainter
import com.zoffcc.applications.trifa.design.OwnChatBackground

/**
 * What is behind the messages of a chat: the picture that the user has
 * chosen (OwnChatBackground), or else the background of the current look.
 * It is made darker or lighter as the user wants it.
 */
@Composable
fun AppChatBackground(modifier: Modifier = Modifier)
{
    Box(modifier = modifier) {
        val own_picture = OwnChatBackground.picture
        if (own_picture != null)
        {
            val painter = remember(own_picture) { BitmapPainter(own_picture) }
            ChatBackgroundPicture(large_picture = painter, modifier = Modifier.fillMaxSize())
        }
        else
        {
            LookChatBackground(modifier = Modifier.fillMaxSize())
        }
        if (OwnChatBackground.brightness != 0f)
        {
            Box(Modifier.fillMaxSize().background(OwnChatBackground.brightness_color()))
        }
    }
}

/**
 * The background of the current look (AppTheme.look.chat_background): one
 * picture that fills the area, or a color with a small pattern picture
 * that is repeated all over it.
 */
@Composable
private fun LookChatBackground(modifier: Modifier)
{
    val background = AppTheme.look.chat_background
    val picture = background.picture
    if (picture != null)
    {
        ChatBackgroundPicture(large_picture = painterResource(picture), modifier = modifier)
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

// HINT: the scaled copy is made when the size of the chat area has not
//       changed for this time
private const val PICTURE_SCALE_DELAY_MS = 300L

/**
 * Shows [large_picture] so that it fills the whole area.
 *
 * The window is painted again for every letter that is typed. Scaling a
 * large picture each time made typing slow. So a copy that has exactly
 * the size of the area is made once, and only that copy is painted.
 * Until it is ready, and while the window changes its size, the large
 * picture is painted. Only one copy is kept.
 */
@Composable
private fun ChatBackgroundPicture(large_picture: Painter, modifier: Modifier)
{
    var area_size by remember { mutableStateOf(IntSize.Zero) }
    var scaled_copy by remember(large_picture) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(large_picture, area_size) {
        delay(PICTURE_SCALE_DELAY_MS)
        scaled_copy = withContext(Dispatchers.Default) { scale_to_fill(large_picture, area_size) }
    }
    val copy = scaled_copy
    val copy_fits = (copy != null) && (copy.width == area_size.width) && (copy.height == area_size.height)
    val area_modifier = modifier.onSizeChanged { area_size = it }
    if (copy_fits)
    {
        Canvas(modifier = area_modifier) {
            drawImage(copy)
        }
    }
    else
    {
        Image(large_picture, modifier = area_modifier, contentDescription = null, contentScale = ContentScale.Crop)
    }
}

/**
 * Returns a copy of [picture] with exactly the size [area]. It fills the
 * area, what does not fit is cut off on both sides (ContentScale.Crop).
 * Returns null if that is not possible. Never throws.
 */
private fun scale_to_fill(picture: Painter, area: IntSize): ImageBitmap?
{
    val picture_size = picture.intrinsicSize
    if ((area.width <= 0) || (area.height <= 0) || (!picture_size.isSpecified) || picture_size.isEmpty())
    {
        return null
    }
    try
    {
        val copy = ImageBitmap(area.width, area.height)
        val area_size = area.toSize()
        val scale = ContentScale.Crop.computeScaleFactor(picture_size, area_size)
        val scaled_size = picture_size * scale
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(copy), area_size) {
            // HINT: rounded to whole pixels, the same as Image() does it. So
            //       nothing moves when the copy takes the place of the picture
            val left = ((area_size.width - scaled_size.width) / 2f).roundToInt().toFloat()
            val top = ((area_size.height - scaled_size.height) / 2f).roundToInt().toFloat()
            translate(left = left, top = top) {
                with(picture) {
                    draw(scaled_size)
                }
            }
        }
        return copy
    }
    catch (e: Exception)
    {
        IgnoredErrors.log("AppChatBackground.kt:scale_to_fill", e)
    }
    return null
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
