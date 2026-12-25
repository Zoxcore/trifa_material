@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.res.useResource
import com.zoffcc.applications.trifa.IgnoredErrors
import java.util.concurrent.ConcurrentHashMap

// HINT: only pictures from the resources of the app are in here, that is
//       just the head icon. So this can not grow large
private val loaded_pictures = ConcurrentHashMap<String, ImageBitmap>()

/**
 * The picture next to a message, from the resources of the app.
 *
 * It is loaded only once. painterResource() would load it again for every
 * message that comes into view, and that made scrolling slow.
 */
@Composable
fun avatar_picture_painter(resource_name: String): Painter
{
    return remember(resource_name) { BitmapPainter(load_avatar_picture(resource_name)) }
}

// HINT: never throws. An empty picture is used if there is an error
private fun load_avatar_picture(resource_name: String): ImageBitmap
{
    val loaded_picture = loaded_pictures[resource_name]
    if (loaded_picture != null)
    {
        return loaded_picture
    }
    try
    {
        val picture = useResource(resource_name) { loadImageBitmap(it) }
        loaded_pictures[resource_name] = picture
        return picture
    }
    catch (e: Exception)
    {
        IgnoredErrors.log("AvatarPicture.kt:load_avatar_picture", e)
    }
    return ImageBitmap(1, 1)
}
