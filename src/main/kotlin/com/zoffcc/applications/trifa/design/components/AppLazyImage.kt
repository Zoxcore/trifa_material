@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa.design.components

import ImageloaderDispatcher
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.zoffcc.applications.trifa.IgnoredErrors
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image as SkiaImage
import org.jetbrains.skia.SamplingMode
import java.io.File

/*
 * Pictures that load lazily: the UI is drawn at once with a placeholder,
 * the picture is read and made smaller on a background thread and shown
 * when it is ready.
 *
 * Loaded pictures are kept in a SMALL cache in memory (ImageMemoryCache),
 * so that scrolling back to a picture does not read the file again.
 * Nothing is written to disk.
 */

/**
 * A small "least recently used" cache: when it is full, the picture that
 * was not used for the longest time is dropped. It is limited by the
 * number of pictures AND by the memory they need. Safe to use from any thread.
 */
object ImageMemoryCache
{
    private const val MAX_PICTURES = 64
    private const val MAX_BYTES = 32L * 1024L * 1024L
    private const val BYTES_PER_PIXEL = 4L
    private const val INITIAL_CAPACITY = 16
    private const val LOAD_FACTOR = 0.75f

    // HINT: "true" makes the map remember the order in which entries were last used
    private val pictures = LinkedHashMap<String, ImageBitmap>(INITIAL_CAPACITY, LOAD_FACTOR, true)
    private var used_bytes = 0L

    private fun bytes_of(picture: ImageBitmap): Long
    {
        return picture.width.toLong() * picture.height.toLong() * BYTES_PER_PIXEL
    }

    @Synchronized
    fun get(key: String): ImageBitmap?
    {
        return pictures[key]
    }

    @Synchronized
    fun put(key: String, picture: ImageBitmap)
    {
        val size = bytes_of(picture)
        if (size > MAX_BYTES)
        {
            // HINT: too large for the cache, it is simply loaded again next time
            return
        }
        val old = pictures.put(key, picture)
        if (old != null)
        {
            used_bytes -= bytes_of(old)
        }
        used_bytes += size
        // drop the pictures that were not used for the longest time
        val iterator = pictures.entries.iterator()
        while (((pictures.size > MAX_PICTURES) || (used_bytes > MAX_BYTES)) && iterator.hasNext())
        {
            val oldest = iterator.next()
            if (oldest.key != key)
            {
                used_bytes -= bytes_of(oldest.value)
                iterator.remove()
            }
        }
    }

    @Synchronized
    fun clear()
    {
        pictures.clear()
        used_bytes = 0L
    }
}

/**
 * Decodes a picture (PNG, JPEG, GIF, WEBP ...) and makes it smaller, so
 * that its longer side is at most [max_side] pixels. A smaller picture
 * is not made larger. Returns null if [encoded_picture] is not a picture.
 * Never throws. Call this on a background thread.
 */
fun decode_picture_scaled(encoded_picture: ByteArray, max_side: Int): ImageBitmap?
{
    try
    {
        val image = SkiaImage.makeFromEncoded(encoded_picture)
        val longer_side = maxOf(image.width, image.height)
        if ((longer_side <= max_side) || (longer_side <= 0) || (max_side <= 0))
        {
            return image.toComposeImageBitmap()
        }
        val scale = max_side.toFloat() / longer_side.toFloat()
        val width = (image.width * scale).toInt().coerceAtLeast(1)
        val height = (image.height * scale).toInt().coerceAtLeast(1)
        val small = Bitmap()
        if (!small.allocN32Pixels(width, height))
        {
            return null
        }
        val pixels = small.peekPixels()
        if (pixels == null)
        {
            return null
        }
        if (!image.scalePixels(pixels, SamplingMode.LINEAR, false))
        {
            return null
        }
        return small.asComposeImageBitmap()
    }
    catch (e: Throwable)
    {
        // HINT: Throwable, because a broken or huge picture can also end in an OutOfMemoryError
        IgnoredErrors.log("AppLazyImage.kt:decode_picture_scaled", e)
        return null
    }
}

/**
 * A key for ImageMemoryCache that changes when the file changes.
 */
fun picture_cache_key(file: File, max_side: Int): String
{
    return "file:" + file.absolutePath + ":" + file.lastModified() + ":" + file.length() + ":" + max_side
}

/**
 * Shows a picture that is loaded in the background.
 *
 * [cache_key] names the picture in ImageMemoryCache; a new key loads a
 * new picture. [load_encoded] returns the bytes of the picture file (or
 * null if there is none), it runs on a background thread.
 * While the picture loads, and if it can not be loaded, [placeholder] is shown.
 */
@Composable
fun AppLazyImage(cache_key: String,
                 max_side: Int,
                 load_encoded: () -> ByteArray?,
                 contentDescription: String,
                 modifier: Modifier = Modifier,
                 contentScale: ContentScale = ContentScale.Fit,
                 placeholder: @Composable () -> Unit)
{
    val picture: ImageBitmap? by produceState(initialValue = ImageMemoryCache.get(cache_key), cache_key) {
        // HINT: when the key changes, the picture of the old key must not stay on screen
        val cached = ImageMemoryCache.get(cache_key)
        value = cached
        if (cached == null)
        {
            value = withContext(ImageloaderDispatcher) {
                var loaded: ImageBitmap? = null
                try
                {
                    val encoded = load_encoded()
                    if (encoded != null)
                    {
                        loaded = decode_picture_scaled(encoded, max_side)
                    }
                }
                catch (e: Exception)
                {
                    IgnoredErrors.log("AppLazyImage.kt:AppLazyImage", e)
                }
                if (loaded != null)
                {
                    ImageMemoryCache.put(cache_key, loaded)
                }
                loaded
            }
        }
    }

    val loaded_picture = picture
    if (loaded_picture != null)
    {
        Image(
            painter = remember(loaded_picture) { BitmapPainter(loaded_picture) },
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
    else
    {
        placeholder()
    }
}
